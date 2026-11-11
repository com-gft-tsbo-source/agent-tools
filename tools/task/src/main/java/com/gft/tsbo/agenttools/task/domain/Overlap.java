package com.gft.tsbo.agenttools.task.domain;

import java.util.List;
import java.util.Map;

/**
 * The output-overlap rule (Recovering from aborted Runs): two Tasks overlap if they write the same Document
 * ({@code enrich} the same {@code id}) or their output globs overlap; conservatively, when the fixed prefix of one
 * glob (before its first wildcard) is a prefix of the other glob. Overlapping Tasks never run at the same time.
 */
public final class Overlap {

    private Overlap() {
    }

    public static boolean overlaps(List<Map<String, Object>> outputsA, List<Map<String, Object>> outputsB) {
        for (var a : outputsA) {
            for (var b : outputsB) {
                if (a.get("id") instanceof String idA && idA.equals(b.get("id"))) {
                    return true;
                }
                if (a.get("glob") instanceof String globA && b.get("glob") instanceof String globB
                        && globsOverlap(globA, globB)) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean globsOverlap(String a, String b) {
        String prefixA = fixedPrefix(a);
        String prefixB = fixedPrefix(b);
        return b.startsWith(prefixA) || a.startsWith(prefixB) || prefixA.startsWith(prefixB)
                || prefixB.startsWith(prefixA);
    }

    /** The part before the first wildcard character. */
    static String fixedPrefix(String glob) {
        for (int i = 0; i < glob.length(); i++) {
            if ("*?[{".indexOf(glob.charAt(i)) >= 0) {
                return glob.substring(0, i);
            }
        }
        return glob;
    }
}
