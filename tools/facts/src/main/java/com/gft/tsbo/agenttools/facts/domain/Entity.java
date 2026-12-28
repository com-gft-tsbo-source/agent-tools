package com.gft.tsbo.agenttools.facts.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A Fact about one thing in the sources (Source inventory facts item 2).
 *
 * @param id        {@code <kind>:<key>}, the same in every Scan
 * @param name      how a human calls it
 * @param location  where it is
 * @param extractor {@code <name>@<version>} of the Extractor that found it
 * @param attrs     what its kind declares beyond that
 */
public record Entity(String id, String kind, String name, Location location, String extractor,
                     Map<String, Object> attrs) {

    public Entity {
        attrs = Collections.unmodifiableMap(new LinkedHashMap<>(attrs));
    }

    /** The id of the thing {@code key} of {@code kind}. */
    public static String id(String kind, String key) {
        return kind + ":" + key;
    }

    /** The Fact as it is written, one JSON object. */
    public Map<String, Object> toTree() {
        var tree = new LinkedHashMap<String, Object>();
        tree.put("id", id);
        tree.put("kind", kind);
        tree.put("name", name);
        location.addTo(tree);
        tree.put("extractor", extractor);
        if (!attrs.isEmpty()) {
            tree.put("attrs", attrs);
        }
        return tree;
    }
}
