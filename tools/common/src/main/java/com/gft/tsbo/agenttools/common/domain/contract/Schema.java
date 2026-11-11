package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of a JSON Schema the dispatcher needs to derive flags and convert values.
 * Keywords it does not use are ignored.
 *
 * @param type        {@code string}, {@code integer}, {@code number}, {@code boolean}, {@code object},
 *                    {@code array}, or {@code null} when not given
 * @param properties  object properties in contract order
 * @param items       element schema of an array, or {@code null}
 * @param enumValues  allowed values, empty when unrestricted
 * @param defaultValue the {@code default}, or {@code null}
 */
public record Schema(String type, String description, Map<String, Schema> properties, List<String> required,
                     Schema items, List<Object> enumValues, Object defaultValue) {

    public Schema {
        properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
        required = List.copyOf(required);
        enumValues = List.copyOf(enumValues);
    }

    public static Schema ofType(String type) {
        return new Schema(type, null, Map.of(), List.of(), null, List.of(), null);
    }

    public boolean isObject() {
        return "object".equals(type) || (type == null && !properties.isEmpty());
    }

    public boolean isArray() {
        return "array".equals(type);
    }

    public boolean isBoolean() {
        return "boolean".equals(type);
    }

    /** A string, number, integer or boolean. */
    public boolean isScalar() {
        return type != null && List.of("string", "integer", "number", "boolean").contains(type);
    }

    /** A scalar, or an array of scalars: the shapes that map to flags. */
    public boolean isFlagShaped() {
        return isScalar() || (isArray() && items != null && items.isScalar());
    }
}
