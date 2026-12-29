package com.gft.tsbo.agenttools.facts.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/** What an Extractor found: an entity, or a relation between two of them. */
public sealed interface Fact permits Entity, Relation {

    String kind();

    /** {@code <name>@<version>} of the Extractor that found it. */
    String extractor();

    /** The Fact as it is written, one JSON object. */
    Map<String, Object> toTree();

    /** The {@code attrs} of a Fact as it is written; empty when it has none. */
    static Map<String, Object> attrs(Map<?, ?> tree) {
        var attrs = new LinkedHashMap<String, Object>();
        if (tree.get("attrs") instanceof Map<?, ?> map) {
            map.forEach((name, value) -> attrs.put(String.valueOf(name), value));
        }
        return attrs;
    }
}
