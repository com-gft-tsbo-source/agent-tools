package com.gft.tsbo.agenttools.common.domain.template;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * The value model templates run on: {@code null}, {@code Boolean}, {@code Long} (Go {@code int}), {@code Double}
 * (Go {@code float64}), {@code String}, {@code List} and {@code Map} with string keys. Other numeric and
 * collection types are normalised on the way in.
 */
final class Values {

    private Values() {
    }

    static Object normalize(Object value) {
        return switch (value) {
            case Integer i -> i.longValue();
            case Short s -> s.longValue();
            case Byte b -> b.longValue();
            case Float f -> f.doubleValue();
            case BigInteger b when b.bitLength() < 64 -> b.longValue();
            case BigDecimal b -> b.doubleValue();
            case Collection<?> c when !(c instanceof List<?>) -> new ArrayList<>(c);
            case Object[] array -> Arrays.asList(array);
            case null, default -> value;
        };
    }

    static String typeName(Object value) {
        return switch (value) {
            case null -> "<nil>";
            case Long l -> "int";
            case Double d -> "float64";
            case String s -> "string";
            case Boolean b -> "bool";
            case List<?> l -> "[]interface {}";
            case Map<?, ?> m -> "map[string]interface {}";
            default -> value.getClass().getSimpleName();
        };
    }

    /** Go's truth: false, 0, nil and empty strings, lists and maps are false. */
    static boolean truth(Object value) {
        return switch (value) {
            case null -> false;
            case Boolean b -> b;
            case Long l -> l != 0;
            case Double d -> d != 0;
            case String s -> !s.isEmpty();
            case List<?> l -> !l.isEmpty();
            case Map<?, ?> m -> !m.isEmpty();
            default -> true;
        };
    }

    static boolean isComparable(Object value) {
        return value == null || value instanceof Boolean || value instanceof Long || value instanceof Double
                || value instanceof String;
    }
}
