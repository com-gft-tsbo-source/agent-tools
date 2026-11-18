package com.gft.tsbo.agenttools.common.domain.graph;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The catalogue of graph style classes (The Document graph): every class the Task graph and the Document graph
 * draw, with its built-in style. Both graphs style from the whole catalogue, so {@code common.graph.styles.<class>}
 * may name a class only the other graph draws; {@link Mermaid#write} writes only the classes that occur. A name
 * shared by both graphs ({@code stub}, the {@code depends-on} edge) has one meaning and one style.
 */
public final class GraphStyles {

    /** The built-in style of every class, Task graph classes first. */
    public static final Map<String, String> DEFAULTS = Collections.unmodifiableMap(defaults());

    private GraphStyles() {
    }

    /**
     * The catalogue, each class overridden by {@code common.graph.styles.<class>}.
     *
     * @throws ToolException usage (exit 2) for a configured class outside the catalogue
     */
    public static Map<String, String> of(Config config) {
        return Mermaid.styles(DEFAULTS, config);
    }

    private static Map<String, String> defaults() {
        var styles = new LinkedHashMap<String, String>();
        // The Task graph: nodes
        styles.put("ready", "fill:#dbeafe,stroke:#2563eb,color:#1e3a8a");
        styles.put("waiting", "fill:#f3f4f6,stroke:#6b7280,color:#111827");
        styles.put("blocked", "fill:#fee2e2,stroke:#dc2626,color:#7f1d1d");
        styles.put("in-progress", "fill:#fef3c7,stroke:#d97706,color:#78350f");
        styles.put("in-review", "fill:#ede9fe,stroke:#7c3aed,color:#4c1d95");
        styles.put("done", "fill:#dcfce7,stroke:#16a34a,color:#14532d");
        styles.put("cancelled", "fill:#f3f4f6,stroke:#9ca3af,color:#6b7280,stroke-dasharray:4 2");
        styles.put("stub", "fill:#ffffff,stroke:#9ca3af,color:#6b7280,stroke-dasharray:3 3");
        styles.put("set", "stroke-width:3px");
        styles.put("loop", "stroke-width:3px");
        styles.put("file", "fill:#f9fafb,stroke:#6b7280,color:#111827");
        styles.put("document", "fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e");
        styles.put("placeholder", "fill:#ffffff,stroke:#0284c7,color:#0c4a6e,stroke-dasharray:4 2");
        styles.put("shared", "fill:#ffedd5,stroke:#ea580c,stroke-width:2px");
        // The Task graph: edges
        styles.put("depends-on", "stroke:#374151,stroke-width:1.5px");
        styles.put("owns", "stroke:#374151,stroke-width:3px");
        styles.put("writes", "stroke:#374151,stroke-width:1.5px");
        styles.put("reads", "stroke:#9ca3af,stroke-width:1px");
        styles.put("derived", "stroke:#9ca3af,stroke-width:1px");
        styles.put("against-order", "stroke:#dc2626,stroke-width:2px");
        styles.put("structural", "stroke:#9ca3af,stroke-width:1px");
        // The Document graph: nodes
        styles.put("draft", "fill:#f3f4f6,stroke:#6b7280,color:#111827");
        styles.put("review", "fill:#ede9fe,stroke:#7c3aed,color:#4c1d95");
        styles.put("approved", "fill:#dcfce7,stroke:#16a34a,color:#14532d");
        styles.put("superseded", "fill:#f3f4f6,stroke:#9ca3af,color:#6b7280,stroke-dasharray:4 2");
        styles.put("missing", "fill:#fee2e2,stroke:#dc2626,color:#7f1d1d,stroke-dasharray:3 3");
        // The Document graph: edges
        styles.put("derives-from", "stroke:#0284c7,stroke-width:1.5px");
        styles.put("implements", "stroke:#2563eb,stroke-width:1.5px");
        styles.put("supersedes", "stroke:#6b7280,stroke-width:3px");
        styles.put("reviews", "stroke:#7c3aed,stroke-width:1.5px");
        styles.put("rel", "stroke:#9ca3af,stroke-width:1.5px");
        return styles;
    }
}
