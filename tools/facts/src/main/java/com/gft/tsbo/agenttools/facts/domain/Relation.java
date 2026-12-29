package com.gft.tsbo.agenttools.facts.domain;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A Fact connecting two entities (Source inventory facts item 2).
 *
 * @param from      the id of the entity it goes out from
 * @param to        the id of the entity it goes to
 * @param location  where it occurs, e.g. the line of an import; {@code null} when it is written nowhere
 * @param extractor {@code <name>@<version>} of the Extractor that found it
 * @param attrs     what its kind declares beyond that
 */
public record Relation(String kind, String from, String to, Location location, String extractor,
                       Map<String, Object> attrs) implements Fact {

    /** The order in a Scan: by kind, ends, attributes and location. */
    public static final Comparator<Relation> ORDER = Comparator.comparing(Relation::kind)
            .thenComparing(Relation::from).thenComparing(Relation::to).thenComparing(r -> r.attrs().toString())
            .thenComparing(r -> String.valueOf(r.location()));

    public Relation {
        attrs = Collections.unmodifiableMap(new LinkedHashMap<>(attrs));
    }

    /** The relation {@link #toTree()} wrote. */
    public static Relation of(Map<?, ?> tree) {
        return new Relation((String) tree.get("kind"), (String) tree.get("from"), (String) tree.get("to"),
                Location.of(tree), (String) tree.get("extractor"), Fact.attrs(tree));
    }

    @Override
    public Map<String, Object> toTree() {
        var tree = new LinkedHashMap<String, Object>();
        tree.put("kind", kind);
        tree.put("from", from);
        tree.put("to", to);
        if (location != null) {
            location.addTo(tree);
        }
        tree.put("extractor", extractor);
        if (!attrs.isEmpty()) {
            tree.put("attrs", attrs);
        }
        return tree;
    }
}
