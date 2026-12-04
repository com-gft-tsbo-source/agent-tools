package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns parsed JSON Schema trees (maps and lists) into {@link Schema}s; shared by contracts and type schemas. */
public final class SchemaTrees {

    private SchemaTrees() {
    }

    /**
     * Replaces every {@code {$ref: '#/...'}} by its target in {@code root}; sibling keys override the target's.
     * Non-local, recursive and dangling references are reported, not thrown.
     */
    public static Object resolveRefs(Map<?, ?> root, List<String> violations) {
        return new RefResolver(root, violations).resolve(root, "#", new ArrayList<>());
    }

    /** Reads a resolved schema tree; keywords the model does not keep are ignored. */
    public static Schema toSchema(Object raw) {
        var s = map(raw);
        var properties = new LinkedHashMap<String, Schema>();
        map(s.get("properties")).forEach((name, property) -> properties.put(name, toSchema(property)));
        var required = list(s.get("required")).stream().map(String::valueOf).toList();
        var items = s.get("items") instanceof Map<?, ?> ? toSchema(s.get("items")) : null;
        var enumValues = list(s.get("enum"));
        var minItems = s.get("minItems") instanceof Number n ? Integer.valueOf(n.intValue()) : null;
        var anyOf = list(s.get("anyOf")).stream().map(SchemaTrees::toSchema).toList();
        var ifSchema = s.get("if") instanceof Map<?, ?> ? toSchema(s.get("if")) : null;
        var thenSchema = s.get("then") instanceof Map<?, ?> ? toSchema(s.get("then")) : null;
        return new Schema(type(s.get("type")), string(s.get("description")), properties, required, items,
                enumValues, s.get("default"), string(s.get("x-cli-name")), Boolean.TRUE.equals(s.get("x-cli-map")),
                string(s.get("format")), Boolean.FALSE.equals(s.get("additionalProperties")), minItems, anyOf,
                ifSchema, thenSchema, string(s.get("x-required-from")));
    }

    /** OpenAPI 3.1 and JSON Schema allow {@code type: [string, 'null']}; the first non-null type counts. */
    private static String type(Object type) {
        if (type instanceof List<?> types) {
            return types.stream().map(String::valueOf).filter(t -> !"null".equals(t)).findFirst().orElse(null);
        }
        return string(type);
    }

    private record RefResolver(Map<?, ?> root, List<String> violations) {

        private Object resolve(Object node, String at, List<String> stack) {
            if (node instanceof Map<?, ?> map) {
                if (map.get("$ref") instanceof String ref) {
                    return resolveRef(map, ref, at, stack);
                }
                var out = new LinkedHashMap<String, Object>();
                map.forEach((k, v) -> out.put(String.valueOf(k), resolve(v, at + "/" + k, stack)));
                return out;
            }
            if (node instanceof List<?> list) {
                var out = new ArrayList<>();
                for (int i = 0; i < list.size(); i++) {
                    out.add(resolve(list.get(i), at + "/" + i, stack));
                }
                return out;
            }
            return node;
        }

        private Object resolveRef(Map<?, ?> map, String ref, String at, List<String> stack) {
            if (!ref.startsWith("#/")) {
                violations.add(at + ": $ref '" + ref + "' is not local; schemas must be self-contained.");
                return Map.of();
            }
            if (stack.contains(ref)) {
                violations.add(at + ": $ref '" + ref + "' is recursive, which is not supported.");
                return Map.of();
            }
            Object target = root;
            for (var token : ref.substring(2).split("/")) {
                var key = token.replace("~1", "/").replace("~0", "~");
                target = target instanceof Map<?, ?> m ? m.get(key) : null;
            }
            if (target == null) {
                violations.add(at + ": $ref '" + ref + "' points to nothing.");
                return Map.of();
            }
            stack.add(ref);
            var resolved = resolve(target, ref, stack);
            stack.remove(stack.size() - 1);
            if (map.size() == 1 || !(resolved instanceof Map<?, ?> resolvedMap)) {
                return resolved;
            }
            var merged = new LinkedHashMap<String, Object>();
            resolvedMap.forEach((k, v) -> merged.put(String.valueOf(k), v));
            map.forEach((k, v) -> {
                if (!"$ref".equals(k)) {
                    merged.put(String.valueOf(k), resolve(v, at + "/" + k, stack));
                }
            });
            return merged;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object node) {
        return node instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object node) {
        return node instanceof List<?> l ? (List<Object>) l : List.of();
    }

    private static String string(Object node) {
        return node == null ? null : String.valueOf(node);
    }
}
