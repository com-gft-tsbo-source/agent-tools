package com.gft.tsbo.agenttools.common.domain.filter;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.filter.FieldKind.Shape;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A Filter Expression (Filter Expressions): tests on fields, {@code field op value} with {@code =}, {@code !=},
 * {@code ~} (glob), {@code <}, {@code <=}, {@code >}, {@code >=}, or {@code exists(field)}, combined with
 * {@code not}, {@code and}, {@code or} (in that precedence) and parentheses; two tests side by side are combined with
 * {@code and}. Several expressions are combined with {@code and}.
 *
 * <p>Fields are checked against the types in scope when the expression is built, so a typo is a usage error rather
 * than an empty result. Each object is then compared by the kind its own type gives the field.
 */
public final class FilterExpression {

    private static final List<String> OPERATORS = List.of("=", "!=", "~", "<", "<=", ">", ">=");
    private static final Set<String> KEYWORDS = Set.of("and", "or", "not");
    private static final Pattern FIELD = Pattern.compile("[A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+)*");
    private static final Pattern BARE = Pattern.compile("[A-Za-z0-9._:/*?-]");

    private sealed interface Node permits And, Or, Not, Test, Exists {
    }

    private record And(Node left, Node right) implements Node {
    }

    private record Or(Node left, Node right) implements Node {
    }

    private record Not(Node node) implements Node {
    }

    private record Test(String field, String operator, String value) implements Node {
    }

    private record Exists(String field) implements Node {
    }

    private final Node root;
    /** Per field, the kind each type in scope that declares it gives it. */
    private final Map<String, Map<String, FieldKind>> kinds;
    private final Clock clock;

    private FilterExpression(Node root, Map<String, Map<String, FieldKind>> kinds, Clock clock) {
        this.root = root;
        this.kinds = kinds;
        this.clock = clock;
    }

    /**
     * Parses and checks the expressions, combined with AND; none matches everything.
     *
     * @throws ToolException usage (exit 2) on a syntax error (naming its position), a field no type in scope
     *                       declares, an operator the field does not support, or a value no type in scope knows
     */
    public static FilterExpression of(List<String> expressions, List<FilterType> scope, Clock clock) {
        Node root = null;
        for (var text : expressions) {
            var node = new Parser(text).parse();
            root = root == null ? node : new And(root, node);
        }
        var kinds = new LinkedHashMap<String, Map<String, FieldKind>>();
        if (root != null) {
            check(root, scope, kinds);
        }
        return new FilterExpression(root, kinds, clock);
    }

    /** The fields the expression tests. */
    public Set<String> fields() {
        return kinds.keySet();
    }

    public boolean matches(Subject subject) {
        return root == null || evaluate(root, subject);
    }

    // --- checking

    private static void check(Node node, List<FilterType> scope, Map<String, Map<String, FieldKind>> kinds) {
        switch (node) {
            case And(var l, var r) -> {
                check(l, scope, kinds);
                check(r, scope, kinds);
            }
            case Or(var l, var r) -> {
                check(l, scope, kinds);
                check(r, scope, kinds);
            }
            case Not(var n) -> check(n, scope, kinds);
            case Exists(var field) -> declared(field, scope, kinds);
            case Test(var field, var op, var value) -> {
                var byType = declared(field, scope, kinds).values();
                if (byType.stream().allMatch(k -> k.shape() == Shape.STRUCTURE)) {
                    throw ToolException.usage("--filter: '" + field + "' is not a scalar field; test it with exists("
                            + field + ") or a dot path into it.");
                }
                var ordering = op.startsWith("<") || op.startsWith(">");
                if (ordering && byType.stream().noneMatch(FieldKind::ordered)) {
                    throw ToolException.usage("--filter: '" + field + "' has no order; use =, != or ~ on it.");
                }
                if (op.equals("~")) {
                    return;
                }
                var typed = byType.stream().filter(k -> ordering ? k.ordered() : k.typed()).toList();
                if (!typed.isEmpty() && typed.stream().noneMatch(k -> k.accepts(value))) {
                    throw ToolException.usage("--filter: '" + value + "' is not a value of '" + field + "' ("
                            + typed.stream().map(FieldKind::describe).distinct().collect(Collectors.joining("; "))
                            + ").");
                }
            }
        }
    }

    private static Map<String, FieldKind> declared(String field, List<FilterType> scope,
                                                   Map<String, Map<String, FieldKind>> kinds) {
        var byType = new LinkedHashMap<String, FieldKind>();
        for (var type : scope) {
            type.kind(field).ifPresent(kind -> byType.put(type.name(), kind));
        }
        if (byType.isEmpty()) {
            throw ToolException.usage("--filter: no type among " + scope.stream().map(FilterType::name)
                    .collect(Collectors.joining(", ")) + " has the field '" + field + "'.");
        }
        kinds.put(field, byType);
        return byType;
    }

    // --- evaluating

    private boolean evaluate(Node node, Subject subject) {
        return switch (node) {
            case And(var l, var r) -> evaluate(l, subject) && evaluate(r, subject);
            case Or(var l, var r) -> evaluate(l, subject) || evaluate(r, subject);
            case Not(var n) -> !evaluate(n, subject);
            case Exists(var field) -> kind(field, subject) != null && !subject.values(field).isEmpty();
            case Test(var field, var op, var value) -> test(field, op, value, subject);
        };
    }

    private FieldKind kind(String field, Subject subject) {
        return kinds.get(field).get(subject.type());
    }

    private boolean test(String field, String op, String value, Subject subject) {
        if (op.equals("!=")) {
            return !test(field, "=", value, subject);
        }
        var kind = kind(field, subject);
        if (kind == null) {
            return false;
        }
        var values = subject.values(field);
        return switch (op) {
            case "=" -> values.stream().anyMatch(v -> same(kind, v, value));
            case "~" -> values.stream().anyMatch(v -> Glob.of(value).matches(String.valueOf(v)));
            default -> kind.ordered() && kind.accepts(value) && values.stream().anyMatch(v -> {
                var c = compare(kind, v, value);
                return c != null && switch (op) {
                    case "<" -> c < 0;
                    case "<=" -> c <= 0;
                    case ">" -> c > 0;
                    default -> c >= 0;
                };
            });
        };
    }

    private boolean same(FieldKind kind, Object stored, String value) {
        if ((kind.shape() == Shape.NUMBER || kind.shape() == Shape.TIMESTAMP) && kind.accepts(value)) {
            var c = compare(kind, stored, value);
            if (c != null) {
                return c == 0;
            }
        }
        return String.valueOf(stored).equals(value);
    }

    /** The sign of {@code stored} against {@code value} by the field's kind; {@code null} when not comparable. */
    private Integer compare(FieldKind kind, Object stored, String value) {
        return switch (kind.shape()) {
            case NUMBER -> FieldKind.number(stored).map(n -> n.compareTo(FieldKind.number(value).orElseThrow()))
                    .orElse(null);
            case TIMESTAMP -> FieldKind.instant(stored).map(at -> FieldKind.duration(value)
                    .map(d -> Duration.between(at, clock.instant()).compareTo(d))
                    .orElseGet(() -> at.compareTo(FieldKind.instant(value).orElseThrow()))).orElse(null);
            case ENUM -> {
                var rank = kind.ranks().get(String.valueOf(stored));
                yield rank == null ? null : Integer.compare(rank, kind.ranks().get(value));
            }
            default -> null;
        };
    }

    // --- parsing

    private record Token(Kind kind, String text, int position) {

        enum Kind { WORD, QUOTED, OPERATOR, OPEN, CLOSE, END }

        boolean is(Kind k, String t) {
            return kind == k && text.equals(t);
        }
    }

    private static final class Parser {

        private final String source;
        private final List<Token> tokens;
        private int next;

        Parser(String source) {
            this.source = source;
            this.tokens = tokenize(source);
        }

        Node parse() {
            var node = or();
            if (peek().kind() != Token.Kind.END) {
                throw error(peek(), "expected and, or or the end, found '" + peek().text() + "'");
            }
            return node;
        }

        private Node or() {
            var node = and();
            while (peek().is(Token.Kind.WORD, "or")) {
                next++;
                node = new Or(node, and());
            }
            return node;
        }

        private Node and() {
            var node = unary();
            while (true) {
                var t = peek();
                if (t.is(Token.Kind.WORD, "and")) {
                    next++;
                } else if (!(t.kind() == Token.Kind.OPEN || (t.kind() == Token.Kind.WORD && !t.text().equals("or")))) {
                    return node;
                }
                node = new And(node, unary());
            }
        }

        private Node unary() {
            if (peek().is(Token.Kind.WORD, "not")) {
                next++;
                return new Not(unary());
            }
            return primary();
        }

        private Node primary() {
            var t = take();
            if (t.kind() == Token.Kind.OPEN) {
                var node = or();
                expect(Token.Kind.CLOSE, "expected ')'");
                return node;
            }
            if (t.kind() != Token.Kind.WORD || KEYWORDS.contains(t.text())) {
                throw error(t, "expected a test such as status = open");
            }
            if (t.text().equals("exists") && peek().kind() == Token.Kind.OPEN) {
                next++;
                var field = field(take());
                expect(Token.Kind.CLOSE, "expected ')'");
                return new Exists(field);
            }
            var field = field(t);
            var op = take();
            if (op.kind() != Token.Kind.OPERATOR) {
                throw error(op, "expected an operator (" + String.join(", ", OPERATORS) + ")");
            }
            var value = take();
            if (value.kind() == Token.Kind.WORD && KEYWORDS.contains(value.text())) {
                throw error(value, "'" + value.text() + "' is a keyword; quote it to compare with it");
            }
            if (value.kind() != Token.Kind.WORD && value.kind() != Token.Kind.QUOTED) {
                throw error(value, "expected a value");
            }
            return new Test(field, op.text(), value.text());
        }

        private String field(Token t) {
            if (t.kind() != Token.Kind.WORD || !FIELD.matcher(t.text()).matches()) {
                throw error(t, "expected a field name");
            }
            return t.text();
        }

        private void expect(Token.Kind kind, String message) {
            var t = take();
            if (t.kind() != kind) {
                throw error(t, message);
            }
        }

        private Token peek() {
            return tokens.get(next);
        }

        private Token take() {
            var t = tokens.get(next);
            if (t.kind() != Token.Kind.END) {
                next++;
            }
            return t;
        }

        private ToolException error(Token at, String message) {
            return error(source, at.position(), message);
        }

        private static ToolException error(String source, int position, String message) {
            return ToolException.usage("--filter '" + source + "': at position " + position + ", " + message + ".");
        }

        private static List<Token> tokenize(String source) {
            var tokens = new ArrayList<Token>();
            int i = 0;
            while (i < source.length()) {
                char c = source.charAt(i);
                int position = i + 1;
                if (Character.isWhitespace(c)) {
                    i++;
                } else if (c == '(' || c == ')') {
                    tokens.add(new Token(c == '(' ? Token.Kind.OPEN : Token.Kind.CLOSE, String.valueOf(c), position));
                    i++;
                } else if (c == '\'' || c == '"') {
                    int end = source.indexOf(c, i + 1);
                    if (end < 0) {
                        throw error(source, position, "the quote is not closed");
                    }
                    tokens.add(new Token(Token.Kind.QUOTED, source.substring(i + 1, end), position));
                    i = end + 1;
                } else if ("=!<>~".indexOf(c) >= 0) {
                    var two = i + 1 < source.length() ? source.substring(i, i + 2) : "";
                    var op = OPERATORS.contains(two) ? two : String.valueOf(c);
                    if (!OPERATORS.contains(op)) {
                        throw error(source, position, "'" + op + "' is not an operator");
                    }
                    tokens.add(new Token(Token.Kind.OPERATOR, op, position));
                    i += op.length();
                } else if (BARE.matcher(String.valueOf(c)).matches()) {
                    int end = i;
                    while (end < source.length() && BARE.matcher(String.valueOf(source.charAt(end))).matches()) {
                        end++;
                    }
                    tokens.add(new Token(Token.Kind.WORD, source.substring(i, end), position));
                    i = end;
                } else {
                    throw error(source, position, "unexpected '" + c + "'; quote a value holding it");
                }
            }
            tokens.add(new Token(Token.Kind.END, "", source.length() + 1));
            return tokens;
        }
    }
}
