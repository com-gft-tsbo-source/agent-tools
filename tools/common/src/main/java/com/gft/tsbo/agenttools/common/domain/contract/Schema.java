package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of a JSON Schema the dispatcher needs to derive flags and convert values.
 * Keywords it does not use are ignored. No part of it can be modified, so that a loaded contract can be shared
 * (TICKET-0195).
 *
 * @param type        {@code string}, {@code integer}, {@code number}, {@code boolean}, {@code object},
 *                    {@code array}, or {@code null} when not given
 * @param properties  object properties in contract order
 * @param items       element schema of an array, or {@code null}
 * @param enumValues  allowed values, empty when unrestricted
 * @param defaultValue the {@code default}, or {@code null}
 * @param cliName     the {@code x-cli-name} of a body property, or {@code null}
 * @param cliMap      {@code x-cli-map}: a free-form object offered as a repeatable {@code key=value} flag
 * @param format      the {@code format}, e.g. {@code date-time} for a timestamp, or {@code null}
 * @param closed      {@code additionalProperties: false}: an object takes only the properties it declares
 * @param minItems    the {@code minItems} of an array, or {@code null}
 * @param anyOf       the {@code anyOf} schemas, of which a value must match at least one; empty when not given
 * @param ifSchema    the {@code if} schema: a value matching it must also match {@code thenSchema}; or {@code null}
 * @param thenSchema  the {@code then} schema, or {@code null}
 * @param requiredFrom {@code x-required-from} of a property: the status of its object from which on its
 *                    {@code required} and {@code minItems} apply, in the order of that object's {@code status}
 *                    enum; or {@code null}, when they always apply
 */
public record Schema(String type, String description, Map<String, Schema> properties, List<String> required,
                     Schema items, List<Object> enumValues, Object defaultValue, String cliName, boolean cliMap,
                     String format, boolean closed, Integer minItems, List<Schema> anyOf, Schema ifSchema,
                     Schema thenSchema, String requiredFrom) {

    public Schema {
        properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
        required = List.copyOf(required);
        enumValues = enumValues.stream().map(Schema::unmodifiable).toList();
        defaultValue = unmodifiable(defaultValue);
        anyOf = List.copyOf(anyOf);
    }

    public Schema(String type, String description, Map<String, Schema> properties, List<String> required,
                  Schema items, List<Object> enumValues, Object defaultValue, String cliName, boolean cliMap,
                  String format, boolean closed, Integer minItems, List<Schema> anyOf, Schema ifSchema,
                  Schema thenSchema) {
        this(type, description, properties, required, items, enumValues, defaultValue, cliName, cliMap, format,
                closed, minItems, anyOf, ifSchema, thenSchema, null);
    }

    public Schema(String type, String description, Map<String, Schema> properties, List<String> required,
                  Schema items, List<Object> enumValues, Object defaultValue, String cliName, boolean cliMap,
                  String format, boolean closed) {
        this(type, description, properties, required, items, enumValues, defaultValue, cliName, cliMap, format,
                closed, null, List.of(), null, null);
    }

    public Schema(String type, String description, Map<String, Schema> properties, List<String> required,
                  Schema items, List<Object> enumValues, Object defaultValue, String cliName, boolean cliMap) {
        this(type, description, properties, required, items, enumValues, defaultValue, cliName, cliMap, null, false);
    }

    /** A parsed value whose lists and maps, at every level, are unmodifiable copies; {@code null} stays allowed. */
    private static Object unmodifiable(Object value) {
        if (value instanceof Map<?, ?> map) {
            var copy = new LinkedHashMap<Object, Object>();
            map.forEach((k, v) -> copy.put(k, unmodifiable(v)));
            return Collections.unmodifiableMap(copy);
        }
        if (value instanceof List<?> list) {
            var copy = new ArrayList<Object>(list.size());
            list.forEach(v -> copy.add(unmodifiable(v)));
            return Collections.unmodifiableList(copy);
        }
        return value;
    }

    public static Schema ofType(String type) {
        return new Schema(type, null, Map.of(), List.of(), null, List.of(), null, null, false);
    }

    /** This schema without its {@code minItems}: what a property's value is checked against before its status. */
    public Schema withoutMinItems() {
        return new Schema(type, description, properties, required, items, enumValues, defaultValue, cliName, cliMap,
                format, closed, null, anyOf, ifSchema, thenSchema, requiredFrom);
    }

    public boolean isObject() {
        return "object".equals(type) || (type == null && !properties.isEmpty());
    }

    public boolean isArray() {
        return "array".equals(type);
    }

    /** A string holding an ISO-8601 instant ({@code format: date-time}). */
    public boolean isTimestamp() {
        return "string".equals(type) && "date-time".equals(format);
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
