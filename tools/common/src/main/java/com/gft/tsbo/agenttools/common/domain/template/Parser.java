package com.gft.tsbo.agenttools.common.domain.template;

import com.gft.tsbo.agenttools.common.domain.template.Lexer.Item;
import com.gft.tsbo.agenttools.common.domain.template.Lexer.Type;
import com.gft.tsbo.agenttools.common.domain.template.Node.ActionNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.BoolNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.BranchNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.BreakNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.ChainNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.CommandNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.ContinueNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.DotNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.ElseNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.EndNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.FieldNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.IdentifierNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.ListNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.NilNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.NumberNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.PipeNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.RangeNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.StringNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.TemplateNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.TextNode;
import com.gft.tsbo.agenttools.common.domain.template.Node.VariableNode;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException.Phase;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds parse trees, following Go's {@code text/template/parse/parse.go}. */
final class Parser {

    /** One named template: the root list plus the source it was parsed from (for error positions). */
    record Tree(String name, String parseName, String text, ListNode root) {

        boolean isEmpty() {
            return isEmpty(root);
        }

        private static boolean isEmpty(Node node) {
            return switch (node) {
                case ListNode list -> list.nodes().stream().allMatch(Tree::isEmpty);
                case TextNode text -> text.text().isBlank();
                default -> false;
            };
        }
    }

    private final String parseName;
    private final String text;
    private final List<Item> items;
    private final Set<String> functions;
    private final Map<String, Tree> trees = new LinkedHashMap<>();
    private int index;
    private List<String> vars = new ArrayList<>(List.of("$"));
    private int rangeDepth;

    private Parser(String parseName, String text, List<Item> items, Set<String> functions) {
        this.parseName = parseName;
        this.text = text;
        this.items = items;
        this.functions = functions;
    }

    /** Parses {@code text}; the result holds the top-level tree under {@code name} plus every definition. */
    static Map<String, Tree> parse(String name, String text, String leftDelim, String rightDelim,
            Set<String> functions) {
        var parser = new Parser(name, text, Lexer.lex(text, leftDelim, rightDelim), functions);
        var root = parser.parseTop();
        parser.add(new Tree(name, name, text, root));
        return parser.trees;
    }

    // --- token cursor

    private Item next() {
        Item item = items.get(Math.min(index, items.size() - 1));
        index++;
        if (item.type() == Type.ERROR) {
            throw error(item, item.val());
        }
        return item;
    }

    private void backup() {
        index--;
    }

    private Item peek() {
        Item item = next();
        backup();
        return item;
    }

    private Item nextNonSpace() {
        Item item;
        do {
            item = next();
        } while (item.type() == Type.SPACE);
        return item;
    }

    private Item peekNonSpace() {
        Item item = nextNonSpace();
        backup();
        return item;
    }

    private Item expect(Type expected, String context) {
        Item item = nextNonSpace();
        if (item.type() != expected) {
            throw unexpected(item, context);
        }
        return item;
    }

    // --- errors

    private int line(int pos) {
        int line = 1;
        for (int i = 0; i < Math.min(pos, text.length()); i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private TemplateException error(Item at, String message) {
        return new TemplateException(Phase.PARSE, "template: " + parseName + ":" + line(at.pos()) + ": " + message);
    }

    private TemplateException error(String message) {
        Item at = items.get(Math.max(0, Math.min(index - 1, items.size() - 1)));
        return error(at, message);
    }

    private TemplateException unexpected(Item item, String context) {
        if (item.type() == Type.ERROR) {
            return error(item, item.val());
        }
        return error(item, "unexpected " + item + " in " + context);
    }

    // --- structure

    private void add(Tree tree) {
        Tree existing = trees.get(tree.name());
        if (existing == null || existing.isEmpty()) {
            trees.put(tree.name(), tree);
            return;
        }
        if (!tree.isEmpty()) {
            throw new TemplateException(Phase.PARSE,
                    "template: " + parseName + ": template: multiple definition of template \"" + tree.name() + "\"");
        }
    }

    private ListNode parseTop() {
        var nodes = new ArrayList<Node>();
        int start = peek().pos();
        while (peek().type() != Type.EOF) {
            if (peek().type() == Type.LEFT_DELIM) {
                int mark = index;
                next();
                if (nextNonSpace().type() == Type.DEFINE) {
                    parseDefinition();
                    continue;
                }
                index = mark;
            }
            Node node = textOrAction();
            if (node instanceof EndNode || node instanceof ElseNode) {
                throw error("unexpected " + node);
            }
            nodes.add(node);
        }
        return new ListNode(start, nodes);
    }

    private void parseDefinition() {
        String context = "define clause";
        Item nameItem = nextNonSpace();
        if (nameItem.type() != Type.STRING && nameItem.type() != Type.RAW_STRING) {
            throw unexpected(nameItem, context);
        }
        String name = unquote(nameItem);
        expect(Type.RIGHT_DELIM, context);
        var saved = vars;
        vars = new ArrayList<>(List.of("$"));
        var result = itemList();
        vars = saved;
        if (!(result.end() instanceof EndNode)) {
            throw error("unexpected " + result.end() + " in " + context);
        }
        add(new Tree(name, parseName, text, result.list()));
    }

    private record ListResult(ListNode list, Node end) {
    }

    private ListResult itemList() {
        var nodes = new ArrayList<Node>();
        int start = peekNonSpace().pos();
        while (peekNonSpace().type() != Type.EOF) {
            Node node = textOrAction();
            if (node instanceof EndNode || node instanceof ElseNode) {
                return new ListResult(new ListNode(start, nodes), node);
            }
            nodes.add(node);
        }
        throw error("unexpected EOF");
    }

    private Node textOrAction() {
        Item item = nextNonSpace();
        return switch (item.type()) {
            case TEXT -> new TextNode(item.pos(), item.val());
            case LEFT_DELIM -> action();
            default -> throw unexpected(item, "input");
        };
    }

    private Node action() {
        Item item = nextNonSpace();
        switch (item.type()) {
            case BLOCK:
                return blockControl();
            case BREAK:
                return loopControl(item, true);
            case CONTINUE:
                return loopControl(item, false);
            case ELSE:
                return elseControl();
            case END:
                return new EndNode(expect(Type.RIGHT_DELIM, "end").pos());
            case IF:
                return branchControl(item, false);
            case RANGE:
                return rangeControl(item);
            case TEMPLATE:
                return templateControl();
            case WITH:
                return branchControl(item, true);
            default:
                backup();
                return new ActionNode(peek().pos(), pipeline("command", Type.RIGHT_DELIM));
        }
    }

    private Node loopControl(Item item, boolean isBreak) {
        String name = isBreak ? "{{break}}" : "{{continue}}";
        Item next = nextNonSpace();
        if (next.type() != Type.RIGHT_DELIM) {
            throw unexpected(next, name);
        }
        if (rangeDepth == 0) {
            throw error(name + " outside {{range}}");
        }
        return isBreak ? new BreakNode(item.pos()) : new ContinueNode(item.pos());
    }

    private Node elseControl() {
        Item peek = peekNonSpace();
        if (peek.type() == Type.IF || peek.type() == Type.WITH) {
            return new ElseNode(peek.pos());
        }
        return new ElseNode(expect(Type.RIGHT_DELIM, "else").pos());
    }

    private record Control(PipeNode pipe, ListNode list, ListNode elseList) {
    }

    private Control parseControl(String context) {
        int savedVars = vars.size();
        PipeNode pipe = pipeline(context, Type.RIGHT_DELIM);
        if (context.equals("range")) {
            rangeDepth++;
        }
        var result = itemList();
        if (context.equals("range")) {
            rangeDepth--;
        }
        ListNode elseList = null;
        if (result.end() instanceof ElseNode elseNode) {
            Type chained = context.equals("if") ? Type.IF : context.equals("with") ? Type.WITH : null;
            if (chained != null && peek().type() == chained) {
                Item keyword = next();
                elseList = new ListNode(elseNode.pos(), List.of(branchControl(keyword, chained == Type.WITH)));
            } else {
                var elseResult = itemList();
                if (!(elseResult.end() instanceof EndNode)) {
                    throw error("expected end; found " + elseResult.end());
                }
                elseList = elseResult.list();
            }
        }
        vars = new ArrayList<>(vars.subList(0, savedVars));
        return new Control(pipe, result.list(), elseList);
    }

    private Node branchControl(Item keyword, boolean isWith) {
        var control = parseControl(isWith ? "with" : "if");
        return new BranchNode(keyword.pos(), isWith, control.pipe(), control.list(), control.elseList());
    }

    private Node rangeControl(Item keyword) {
        var control = parseControl("range");
        return new RangeNode(keyword.pos(), control.pipe(), control.list(), control.elseList());
    }

    private Node templateControl() {
        String context = "template clause";
        Item nameItem = nextNonSpace();
        String name = templateName(nameItem, context);
        PipeNode pipe = null;
        if (nextNonSpace().type() != Type.RIGHT_DELIM) {
            backup();
            pipe = pipeline(context, Type.RIGHT_DELIM);
        }
        return new TemplateNode(nameItem.pos(), name, pipe);
    }

    private Node blockControl() {
        String context = "block clause";
        Item nameItem = nextNonSpace();
        String name = templateName(nameItem, context);
        PipeNode pipe = pipeline(context, Type.RIGHT_DELIM);
        var savedVars = vars;
        int savedRangeDepth = rangeDepth;
        vars = new ArrayList<>(List.of("$"));
        rangeDepth = 0;
        var result = itemList();
        vars = savedVars;
        rangeDepth = savedRangeDepth;
        if (!(result.end() instanceof EndNode)) {
            throw error("unexpected " + result.end() + " in " + context);
        }
        add(new Tree(name, parseName, text, result.list()));
        return new TemplateNode(nameItem.pos(), name, pipe);
    }

    private String templateName(Item item, String context) {
        if (item.type() != Type.STRING && item.type() != Type.RAW_STRING) {
            throw unexpected(item, context);
        }
        return unquote(item);
    }

    private String unquote(Item item) {
        try {
            return Quoting.unquote(item.val());
        } catch (IllegalArgumentException e) {
            throw error(item, e.getMessage());
        }
    }

    // --- pipelines

    private PipeNode pipeline(String context, Type end) {
        int pos = peekNonSpace().pos();
        boolean isAssign = false;
        var decl = new ArrayList<VariableNode>();
        boolean more = true;
        while (more) {
            more = false;
            if (peekNonSpace().type() != Type.VARIABLE) {
                break;
            }
            int mark = index;
            Item variable = nextNonSpace();
            Item next = peekNonSpace();
            if (next.type() == Type.ASSIGN || next.type() == Type.DECLARE) {
                isAssign = next.type() == Type.ASSIGN;
                nextNonSpace();
                decl.add(new VariableNode(variable.pos(), List.of(variable.val())));
                vars.add(variable.val());
            } else if (next.type() == Type.CHAR && next.val().equals(",")) {
                nextNonSpace();
                decl.add(new VariableNode(variable.pos(), List.of(variable.val())));
                vars.add(variable.val());
                if (context.equals("range") && decl.size() < 2) {
                    Type after = peekNonSpace().type();
                    if (after == Type.VARIABLE || after == Type.RIGHT_DELIM || after == Type.RIGHT_PAREN) {
                        more = true;
                        continue;
                    }
                    throw error("range can only initialize variables");
                }
                throw error("too many declarations in " + context);
            } else {
                index = mark;
            }
        }
        var cmds = new ArrayList<CommandNode>();
        while (true) {
            Item item = nextNonSpace();
            if (item.type() == end) {
                checkPipeline(cmds, context);
                return new PipeNode(pos, isAssign, decl, cmds);
            }
            switch (item.type()) {
                case BOOL, CHAR_CONSTANT, DOT, FIELD, IDENTIFIER, NUMBER, NIL, RAW_STRING, STRING, VARIABLE,
                        LEFT_PAREN -> {
                    backup();
                    cmds.add(command());
                }
                default -> throw unexpected(item, context);
            }
        }
    }

    private void checkPipeline(List<CommandNode> cmds, String context) {
        if (cmds.isEmpty()) {
            throw error("missing value for " + context);
        }
        for (int i = 1; i < cmds.size(); i++) {
            Node first = cmds.get(i).args().get(0);
            if (first instanceof BoolNode || first instanceof DotNode || first instanceof NilNode
                    || first instanceof NumberNode || first instanceof StringNode) {
                throw error("non executable command in pipeline stage " + (i + 1));
            }
        }
    }

    private CommandNode command() {
        int pos = peekNonSpace().pos();
        var args = new ArrayList<Node>();
        while (true) {
            peekNonSpace();
            Node operand = operand();
            if (operand != null) {
                args.add(operand);
            }
            Item item = next();
            if (item.type() == Type.SPACE) {
                continue;
            }
            if (item.type() == Type.RIGHT_DELIM || item.type() == Type.RIGHT_PAREN) {
                backup();
            } else if (item.type() != Type.PIPE) {
                throw unexpected(item, "operand");
            }
            break;
        }
        if (args.isEmpty()) {
            throw error("empty command");
        }
        return new CommandNode(pos, args);
    }

    private Node operand() {
        Node node = term();
        if (node == null) {
            return null;
        }
        if (peek().type() == Type.FIELD) {
            var fields = new ArrayList<String>();
            int pos = peek().pos();
            while (peek().type() == Type.FIELD) {
                fields.add(next().val().substring(1));
            }
            return switch (node) {
                case FieldNode field -> new FieldNode(field.pos(), concat(field.idents(), fields));
                case VariableNode variable -> new VariableNode(variable.pos(), concat(variable.idents(), fields));
                case BoolNode b -> throw error("unexpected . after term \"" + b + "\"");
                case StringNode s -> throw error("unexpected . after term \"" + s + "\"");
                case NumberNode n -> throw error("unexpected . after term \"" + n + "\"");
                case NilNode n -> throw error("unexpected . after term \"" + n + "\"");
                case DotNode d -> throw error("unexpected . after term \"" + d + "\"");
                default -> new ChainNode(pos, node, fields);
            };
        }
        return node;
    }

    private static List<String> concat(List<String> a, List<String> b) {
        var all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }

    private Node term() {
        Item item = nextNonSpace();
        switch (item.type()) {
            case IDENTIFIER:
                if (!functions.contains(item.val())) {
                    throw error(item, "function \"" + item.val() + "\" not defined");
                }
                return new IdentifierNode(item.pos(), item.val());
            case DOT:
                return new DotNode(item.pos());
            case NIL:
                return new NilNode(item.pos());
            case VARIABLE:
                if (!vars.contains(item.val())) {
                    throw error(item, "undefined variable \"" + item.val() + "\"");
                }
                return new VariableNode(item.pos(), List.of(item.val()));
            case FIELD:
                return new FieldNode(item.pos(), Arrays.asList(item.val().substring(1)));
            case BOOL:
                return new BoolNode(item.pos(), item.val().equals("true"));
            case CHAR_CONSTANT, NUMBER:
                return number(item);
            case LEFT_PAREN:
                return pipeline("parenthesized pipeline", Type.RIGHT_PAREN);
            case STRING, RAW_STRING:
                return new StringNode(item.pos(), item.val(), unquote(item));
            default:
                backup();
                return null;
        }
    }

    private NumberNode number(Item item) {
        String text = item.val();
        if (item.type() == Type.CHAR_CONSTANT) {
            try {
                return new NumberNode(item.pos(), (long) Quoting.unquoteChar(text), text);
            } catch (IllegalArgumentException e) {
                throw error(item, "malformed character constant: " + text);
            }
        }
        if (text.endsWith("i")) {
            throw error(item, "complex number constants are not supported: " + text);
        }
        boolean hex = text.matches("[+-]?0[xX].*");
        boolean floatSyntax = hex ? text.matches(".*[.pP].*") : text.matches(".*[.eE].*");
        if (!floatSyntax) {
            BigInteger value = parseInteger(text);
            if (value == null) {
                throw error(item, "illegal number syntax: \"" + text + "\"");
            }
            if (value.bitLength() > 63) {
                throw error(item, text + " overflows int");
            }
            return new NumberNode(item.pos(), value.longValue(), text);
        }
        try {
            String clean = text.replace("_", "");
            if (hex && !clean.matches(".*[pP].*")) {
                throw error(item, "hexadecimal mantissa requires a 'p' exponent: " + text);
            }
            double value = hex ? Double.parseDouble(clean) : new BigDecimal(clean).doubleValue();
            if (Double.isInfinite(value)) {
                throw error(item, "illegal number syntax: \"" + text + "\"");
            }
            return new NumberNode(item.pos(), value, text);
        } catch (NumberFormatException e) {
            throw error(item, "illegal number syntax: \"" + text + "\"");
        }
    }

    private static BigInteger parseInteger(String text) {
        String t = text;
        boolean negative = false;
        if (t.startsWith("+") || t.startsWith("-")) {
            negative = t.startsWith("-");
            t = t.substring(1);
        }
        if (t.startsWith("_") || t.endsWith("_") || t.contains("__")) {
            return null;
        }
        int radix = 10;
        String lower = t.toLowerCase();
        if (lower.startsWith("0x")) {
            radix = 16;
            t = t.substring(2);
        } else if (lower.startsWith("0o")) {
            radix = 8;
            t = t.substring(2);
        } else if (lower.startsWith("0b")) {
            radix = 2;
            t = t.substring(2);
        } else if (t.length() > 1 && t.startsWith("0")) {
            radix = 8;
            t = t.substring(1);
        }
        t = t.startsWith("_") ? t.substring(1) : t;
        t = t.replace("_", "");
        if (t.isEmpty()) {
            return null;
        }
        try {
            var value = new BigInteger(t, radix);
            return negative ? value.negate() : value;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
