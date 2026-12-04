package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Checks a JSON tree against the part of a schema the contract model keeps: type, enum, required
 * properties, undeclared ones where {@code additionalProperties} is false, {@code minItems}, {@code anyOf},
 * {@code if}/{@code then}, and the
 * schemas of properties and array items, at any depth. A property with {@code x-required-from} is checked for
 * {@code required} and its {@code minItems} only once its object's {@code status} has reached that status in the
 * order of the {@code status} enum (Sources after create); a status outside the enum, or none, counts as before. Every adapter validates
 * request bodies with it, so handlers receive only well-shaped values.
 */
public final class SchemaValidation {

    private SchemaValidation() {
    }

    /**
     * @param path names the value in messages, e.g. {@code body}
     * @return one message per violation, empty when the value conforms
     */
    public static List<String> validate(Schema schema, Object value, String path) {
        var violations = new ArrayList<String>();
        check(schema, value, path, violations);
        return violations;
    }

    private static void check(Schema schema, Object value, String path, List<String> violations) {
        if (schema == null) {
            return;
        }
        if (schema.type() != null && !hasType(schema.type(), value)) {
            violations.add(path + " must be " + article(schema.type()) + ", not " + describe(value) + ".");
            return;
        }
        if (!schema.enumValues().isEmpty() && schema.enumValues().stream().noneMatch(e -> sameValue(e, value))) {
            violations.add(path + " must be one of " + schema.enumValues() + ", not " + value + ".");
        }
        if (value instanceof Map<?, ?> map) {
            for (var required : schema.required()) {
                if (!map.containsKey(required) && !beforeRequired(schema, map, required)) {
                    violations.add(path + "." + required + " is required.");
                }
            }
            var undeclared = map.keySet().stream().map(String::valueOf)
                    .filter(key -> !schema.properties().containsKey(key)).toList();
            if (schema.closed() && !undeclared.isEmpty()) {
                violations.add(path + " has no " + undeclared + "; it takes " + schema.properties().keySet() + ".");
            }
            for (var property : schema.properties().entrySet()) {
                if (map.containsKey(property.getKey())) {
                    var propertySchema = beforeRequired(schema, map, property.getKey())
                            ? property.getValue().withoutMinItems() : property.getValue();
                    check(propertySchema, map.get(property.getKey()), path + "." + property.getKey(), violations);
                }
            }
        }
        if (value instanceof List<?> list) {
            if (schema.minItems() != null && list.size() < schema.minItems()) {
                violations.add(path + " must have at least " + schema.minItems()
                        + (schema.minItems() == 1 ? " item" : " items") + ", not " + list.size() + ".");
            }
            if (schema.items() != null) {
                for (int i = 0; i < list.size(); i++) {
                    check(schema.items(), list.get(i), path + "[" + i + "]", violations);
                }
            }
        }
        if (!schema.anyOf().isEmpty()) {
            var unmatched = new ArrayList<String>();
            for (var branch : schema.anyOf()) {
                var branchViolations = validate(branch, value, path);
                if (branchViolations.isEmpty()) {
                    return;
                }
                branchViolations.forEach(v -> unmatched.add(v.endsWith(".") ? v.substring(0, v.length() - 1) : v));
            }
            violations.add(path + " matches none of its anyOf schemas: " + String.join("; ", unmatched) + ".");
        }
        if (schema.ifSchema() != null && validate(schema.ifSchema(), value, path).isEmpty()) {
            check(schema.thenSchema(), value, path, violations);
        }
    }

    /**
     * Whether {@code field} of {@code object} is still before its {@code x-required-from}: the object's
     * {@code status} comes earlier in the {@code status} enum, is not in it, or is missing.
     */
    private static boolean beforeRequired(Schema schema, Map<?, ?> object, String field) {
        var property = schema.properties().get(field);
        if (property == null || property.requiredFrom() == null) {
            return false;
        }
        var status = schema.properties().get("status");
        var order = status == null ? List.<String>of() : status.enumValues().stream().map(String::valueOf).toList();
        int reached = object.get("status") == null ? -1 : order.indexOf(String.valueOf(object.get("status")));
        int from = order.indexOf(property.requiredFrom());
        return reached < 0 || reached < from;
    }

    private static boolean hasType(String type, Object value) {
        return switch (type) {
            case "string" -> value instanceof String;
            case "integer" -> value instanceof Long || value instanceof Integer;
            case "number" -> value instanceof Number;
            case "boolean" -> value instanceof Boolean;
            case "object" -> value instanceof Map;
            case "array" -> value instanceof List;
            case "null" -> value == null;
            default -> true;
        };
    }

    private static boolean sameValue(Object allowed, Object value) {
        if (allowed instanceof Number a && value instanceof Number v) {
            return a.doubleValue() == v.doubleValue();
        }
        return String.valueOf(allowed).equals(String.valueOf(value));
    }

    private static String article(String type) {
        return switch (type) {
            case "integer", "object", "array" -> "an " + type;
            default -> "a " + type;
        };
    }

    private static String describe(Object value) {
        return switch (value) {
            case null -> "null";
            case String s -> "the string \"" + s + "\"";
            case Map<?, ?> m -> "an object";
            case List<?> l -> "an array";
            default -> value.toString();
        };
    }
}
