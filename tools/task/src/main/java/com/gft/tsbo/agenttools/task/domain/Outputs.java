package com.gft.tsbo.agenttools.task.domain;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The shapes of a Task's outputs (Outputs as a contract): a named file {@code {path}}, a Document deriving from the
 * Task {@code {type, kind?}}, or an extended draft {@code {id, mode: enrich}}. Globs name no output.
 */
public final class Outputs {

    private static final Set<Set<String>> SHAPES = Set.of(Set.of("path"), Set.of("type"), Set.of("type", "kind"),
            Set.of("id", "mode"));

    private Outputs() {
    }

    /** Why an output has none of the shapes, or empty when it has one. */
    public static Optional<String> problem(Map<String, Object> output) {
        boolean shaped = SHAPES.contains(output.keySet())
                && output.values().stream().allMatch(v -> v instanceof String s && !s.isBlank())
                && (!output.containsKey("mode") || "enrich".equals(output.get("mode")));
        return shaped ? Optional.empty() : Optional.of("Output " + output + " must be {path}, {type, kind?} or "
                + "{id, mode: enrich}; outputs name files, not globs.");
    }
}
