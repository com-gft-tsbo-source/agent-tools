package com.gft.tsbo.agenttools.template.domain;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@code --set <path>=<value>}: a string put at a dot path of the template data. Each segment is a map key; the maps
 * on the path are copied (the data may hold read-only maps) and missing ones created; the last segment replaces
 * whatever is there.
 */
public final class Overrides {

    private Overrides() {
    }

    /**
     * @param data       the template data, changed in place
     * @param assignment {@code <path>=<value>}, split at the first {@code =}
     * @return the path set
     * @throws ToolException usage (exit 2) for a malformed assignment or a path passing through a list or a scalar
     */
    public static String set(Map<String, Object> data, String assignment) {
        int eq = assignment.indexOf('=');
        if (eq <= 0) {
            throw ToolException.usage("--set takes <path>=<value>, not '" + assignment + "'.");
        }
        String path = assignment.substring(0, eq);
        String[] segments = path.split("\\.", -1);
        for (var segment : segments) {
            if (segment.isEmpty()) {
                throw ToolException.usage("--set " + path + ": a path has no empty segments.");
            }
        }
        Map<String, Object> node = data;
        for (int i = 0; i < segments.length - 1; i++) {
            var child = node.get(segments[i]);
            if (child != null && !(child instanceof Map<?, ?>)) {
                throw ToolException.usage("--set " + path + ": " + String.join(".", Arrays.copyOf(segments, i + 1))
                        + " is not a map.");
            }
            var copy = new LinkedHashMap<String, Object>();
            if (child instanceof Map<?, ?> map) {
                map.forEach((k, v) -> copy.put(String.valueOf(k), v));
            }
            node.put(segments[i], copy);
            node = copy;
        }
        node.put(segments[segments.length - 1], assignment.substring(eq + 1));
        return path;
    }
}
