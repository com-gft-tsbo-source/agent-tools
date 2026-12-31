package com.gft.tsbo.agenttools.facts.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The relations of one kind the rules found but a Scan does not hold, since not exactly one entity has the kind and
 * name they lead to (Extractors and chunks item 4).
 *
 * @param unresolved no entity has them
 * @param ambiguous  several have them
 */
public record LeftOut(long unresolved, long ambiguous) {

    public LeftOut plus(LeftOut other) {
        return new LeftOut(unresolved + other.unresolved, ambiguous + other.ambiguous);
    }

    public Map<String, Object> toTree() {
        var tree = new LinkedHashMap<String, Object>();
        tree.put("unresolved", unresolved);
        tree.put("ambiguous", ambiguous);
        return tree;
    }

    /** What {@link #toTree()} wrote. */
    public static LeftOut of(Map<?, ?> tree) {
        return new LeftOut(((Number) tree.get("unresolved")).longValue(), ((Number) tree.get("ambiguous")).longValue());
    }
}
