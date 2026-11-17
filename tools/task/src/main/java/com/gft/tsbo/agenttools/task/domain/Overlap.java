package com.gft.tsbo.agenttools.task.domain;

import java.util.List;
import java.util.Map;

/**
 * The output-overlap rule (Outputs as a contract): two Tasks overlap if they name the same file ({@code path}) or
 * the same Document ({@code id}). Overlapping Tasks never run at the same time; writes outside the outputs are not
 * detected.
 */
public final class Overlap {

    private Overlap() {
    }

    public static boolean overlaps(List<Map<String, Object>> outputsA, List<Map<String, Object>> outputsB) {
        for (var a : outputsA) {
            for (var b : outputsB) {
                if (same(a, b, "id") || same(a, b, "path")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean same(Map<String, Object> a, Map<String, Object> b, String key) {
        return a.get(key) instanceof String value && value.equals(b.get(key));
    }
}
