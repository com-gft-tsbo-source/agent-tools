package com.gft.tsbo.agenttools.common.domain.graph;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The catalogue of graph style classes (The Document graph, Detailing the neutral store): the shared classes every
 * graph may draw, with their built-in styles, plus the classes each Tool brings ({@code ToolModule.graphClasses}).
 * Every graph styles from the shared classes and those of all installed Tools, so {@code common.graph.styles.<class>}
 * may name a class only another Tool's graph draws; {@link Mermaid#write} writes only the classes that occur. A
 * shared name has one meaning and one style.
 */
public final class GraphStyles {

    /** The classes every graph may draw: a node drawn only as an edge's end, a missing target, a dependency edge. */
    public static final Map<String, String> SHARED = Collections.unmodifiableMap(shared());

    private GraphStyles() {
    }

    /**
     * The catalogue, the shared classes first and then {@code toolClasses}, each overridden by
     * {@code common.graph.styles.<class>}. A Tool class cannot change a shared one.
     *
     * @param toolClasses the classes of the installed Tools with their built-in styles
     * @throws ToolException usage (exit 2) for a configured class outside the catalogue
     */
    public static Map<String, String> of(Config config, Map<String, String> toolClasses) {
        var defaults = new LinkedHashMap<>(SHARED);
        toolClasses.forEach(defaults::putIfAbsent);
        return Mermaid.styles(defaults, config);
    }

    private static Map<String, String> shared() {
        var styles = new LinkedHashMap<String, String>();
        // nodes
        styles.put("stub", "fill:#ffffff,stroke:#9ca3af,color:#6b7280,stroke-dasharray:3 3");
        styles.put("missing", "fill:#fee2e2,stroke:#dc2626,color:#7f1d1d,stroke-dasharray:3 3");
        // edges
        styles.put("depends-on", "stroke:#374151,stroke-width:1.5px");
        return styles;
    }
}
