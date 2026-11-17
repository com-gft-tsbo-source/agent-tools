package com.gft.tsbo.agenttools.common.domain.filter;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * How a Filter Expression compares one field of one Document Type (Filter Expressions): by its schema type.
 *
 * @param shape what the field holds
 * @param ranks for an enum, each value's rank in schema order (values may share one); empty otherwise
 */
public record FieldKind(Shape shape, Map<String, Integer> ranks) {

    public enum Shape {
        /** A free string: equality and glob only. */
        TEXT,
        NUMBER,
        /** An ISO-8601 instant ({@code format: date-time}). */
        TIMESTAMP,
        ENUM,
        BOOLEAN,
        /** An object or a list of objects: only {@code exists()}. */
        STRUCTURE
    }

    public static final FieldKind TEXT = new FieldKind(Shape.TEXT, Map.of());
    public static final FieldKind NUMBER = new FieldKind(Shape.NUMBER, Map.of());
    public static final FieldKind TIMESTAMP = new FieldKind(Shape.TIMESTAMP, Map.of());
    public static final FieldKind BOOLEAN = new FieldKind(Shape.BOOLEAN, Map.of());
    public static final FieldKind STRUCTURE = new FieldKind(Shape.STRUCTURE, Map.of());

    /** The Virtual Field {@code state}: a Task's status, whose open sub-states share the rank of {@code open}. */
    public static final FieldKind STATE = new FieldKind(Shape.ENUM, ranked(List.of(
            List.of("waiting", "ready", "blocked", "open"), List.of("in-progress"), List.of("in-review"),
            List.of("done"), List.of("cancelled"))));

    private static final Pattern DURATION = Pattern.compile("(\\d+)([smhdw])");

    public FieldKind {
        ranks = Collections.unmodifiableMap(new LinkedHashMap<>(ranks));
    }

    /** An enum ordered as listed. */
    public static FieldKind enumOf(List<?> values) {
        return new FieldKind(Shape.ENUM, ranked(values.stream().map(v -> List.of(String.valueOf(v))).toList()));
    }

    /** The kind of a field with this schema; a free-form object (no properties) and anything below it is text. */
    public static FieldKind of(Schema schema) {
        if (!schema.enumValues().isEmpty()) {
            return enumOf(schema.enumValues());
        }
        if (schema.isArray()) {
            return schema.items() == null ? TEXT : of(schema.items());
        }
        if (schema.isTimestamp()) {
            return TIMESTAMP;
        }
        if ("integer".equals(schema.type()) || "number".equals(schema.type())) {
            return NUMBER;
        }
        if (schema.isBoolean()) {
            return BOOLEAN;
        }
        return schema.properties().isEmpty() ? TEXT : STRUCTURE;
    }

    public boolean ordered() {
        return shape == Shape.NUMBER || shape == Shape.TIMESTAMP || shape == Shape.ENUM;
    }

    /** Whether the kind checks values; a free string takes any. */
    public boolean typed() {
        return shape != Shape.TEXT && shape != Shape.STRUCTURE;
    }

    /** Whether a filter value is one this field can hold. */
    public boolean accepts(String value) {
        return switch (shape) {
            case TEXT -> true;
            case NUMBER -> number(value).isPresent();
            case TIMESTAMP -> instant(value).isPresent() || duration(value).isPresent();
            case ENUM -> ranks.containsKey(value);
            case BOOLEAN -> value.equals("true") || value.equals("false");
            case STRUCTURE -> false;
        };
    }

    /** A short name for help texts: {@code text}, {@code number}, {@code timestamp}, {@code a|b|c}, … */
    public String describe() {
        return switch (shape) {
            case ENUM -> String.join("|", ranks.keySet());
            case STRUCTURE -> "object";
            default -> shape.name().toLowerCase(Locale.ROOT);
        };
    }

    static Optional<BigDecimal> number(Object value) {
        try {
            return Optional.of(new BigDecimal(String.valueOf(value)));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** An ISO-8601 instant or offset date-time, or a date alone meaning 00:00 UTC. */
    static Optional<Instant> instant(Object value) {
        var text = String.valueOf(value);
        try {
            return Optional.of(OffsetDateTime.parse(text).toInstant());
        } catch (DateTimeParseException e) {
            try {
                return Optional.of(LocalDate.parse(text).atStartOfDay().toInstant(ZoneOffset.UTC));
            } catch (DateTimeParseException e2) {
                return Optional.empty();
            }
        }
    }

    /** A number plus {@code s}, {@code m}, {@code h}, {@code d} or {@code w}. */
    static Optional<Duration> duration(String value) {
        var m = DURATION.matcher(value);
        if (!m.matches()) {
            return Optional.empty();
        }
        long n = Long.parseLong(m.group(1));
        return Optional.of(switch (m.group(2)) {
            case "s" -> Duration.ofSeconds(n);
            case "m" -> Duration.ofMinutes(n);
            case "h" -> Duration.ofHours(n);
            case "d" -> Duration.ofDays(n);
            default -> Duration.ofDays(7 * n);
        });
    }

    private static Map<String, Integer> ranked(List<List<String>> groups) {
        var ranks = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < groups.size(); i++) {
            for (var value : groups.get(i)) {
                ranks.put(value, i);
            }
        }
        return ranks;
    }
}
