package com.gft.tsbo.agenttools.doc.domain;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * One {@code --where <field><op><value>} filter (Document queries). On a list, {@code =} and {@code ~} match when
 * any element matches; {@code !=} matches when none equals the value, so an absent field matches it too.
 */
public record Condition(String field, Operator operator, String value) {

    public enum Operator {
        EQUALS("="), NOT_EQUALS("!="), GLOB("~");

        private final String symbol;

        Operator(String symbol) {
            this.symbol = symbol;
        }

        public String symbol() {
            return symbol;
        }
    }

    private static final Pattern SYNTAX = Pattern.compile("([A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+)*)(!=|=|~)(.*)",
            Pattern.DOTALL);

    /** Empty when the text is not {@code <field><op><value>}. */
    public static Optional<Condition> parse(String text) {
        var m = SYNTAX.matcher(text);
        if (!m.matches()) {
            return Optional.empty();
        }
        var operator = switch (m.group(2)) {
            case "=" -> Operator.EQUALS;
            case "!=" -> Operator.NOT_EQUALS;
            default -> Operator.GLOB;
        };
        return Optional.of(new Condition(m.group(1), operator, m.group(3)));
    }

    public boolean matches(Map<String, Object> frontmatter) {
        var values = FieldPath.values(frontmatter, field).stream().map(String::valueOf).toList();
        return switch (operator) {
            case EQUALS -> values.contains(value);
            case NOT_EQUALS -> !values.contains(value);
            case GLOB -> values.stream().anyMatch(Glob.of(value)::matches);
        };
    }
}
