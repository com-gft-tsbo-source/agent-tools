package com.gft.tsbo.agenttools.common.domain.filter;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A dot path into frontmatter ({@code refs.rel}, {@code evidence.path}); lists are walked element by element. */
public final class FieldPath {

    private FieldPath() {
    }

    /** Every value at {@code path}, lists flattened; empty when the field is absent. */
    public static List<Object> values(Map<String, Object> frontmatter, String path) {
        List<Object> current = List.of(frontmatter);
        for (var name : path.split("\\.")) {
            var next = new ArrayList<Object>();
            for (var node : current) {
                if (node instanceof Map<?, ?> map && map.containsKey(name)) {
                    flatten(map.get(name), next);
                }
            }
            current = next;
        }
        return current;
    }

    private static void flatten(Object value, List<Object> out) {
        if (value instanceof List<?> list) {
            list.forEach(item -> flatten(item, out));
        } else if (value != null) {
            out.add(value);
        }
    }

    /** Whether {@code schema} declares {@code path}; below a free-form object any name is declared. */
    public static boolean declared(Schema schema, String path) {
        var current = schema;
        for (var name : path.split("\\.")) {
            while (current.isArray() && current.items() != null) {
                current = current.items();
            }
            if (current.properties().isEmpty()) {
                return "object".equals(current.type());
            }
            current = current.properties().get(name);
            if (current == null) {
                return false;
            }
        }
        return true;
    }

    /** The schema of the field at {@code path}; empty below a free-form object or when undeclared. */
    public static Optional<Schema> schema(Schema schema, String path) {
        var current = schema;
        for (var name : path.split("\\.")) {
            while (current.isArray() && current.items() != null) {
                current = current.items();
            }
            current = current.properties().get(name);
            if (current == null) {
                return Optional.empty();
            }
        }
        return Optional.of(current);
    }
}
