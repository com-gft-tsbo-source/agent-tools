package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.graph.Graph;
import com.gft.tsbo.agenttools.common.domain.graph.Graph.Line;
import com.gft.tsbo.agenttools.common.domain.graph.Graph.Shape;
import com.gft.tsbo.agenttools.common.domain.graph.Mermaid;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The roadmap graph ({@code at-roadmap graph}, The roadmap contract item 12; Detailing the roadmap scope commands
 * items 7 and 8), the human's view: one subgraph per Map holding the Map as a hexagon and its tickets by status,
 * {@code frontier} on the takeable ones; {@code depends-on} edges, and dotted {@code amends} and {@code supersedes}
 * edges labelled with the rel. Detail tickets only on request, as flags, with their dotted {@code details} edges
 * (Detailing T-0068). A target not drawn is a stub labelled with its Handle, {@code missing} as well when
 * the store does not have it. Node keys are Document IDs for Documents in the store, else the ref's id.
 */
public final class RoadmapGraph {

    /**
     * The roadmap graph's own style classes with their built-in styles; {@code stub}, {@code missing} and
     * {@code depends-on} are shared.
     */
    public static final Map<String, String> CLASSES = Collections.unmodifiableMap(classes());

    private static final Set<String> DOTTED = Set.of(RoadmapPolicy.AMENDS, "supersedes", RoadmapPolicy.DETAILS);

    private final DocumentStore store;

    public RoadmapGraph(DocumentStore store) {
        this.store = store;
    }

    private static Map<String, String> classes() {
        var styles = new LinkedHashMap<String, String>();
        // nodes; frontier after open, so that it wins on a takeable ticket
        styles.put("open", "fill:#f3f4f6,stroke:#6b7280,color:#111827");
        styles.put("frontier", "fill:#dbeafe,stroke:#2563eb,color:#1e3a8a,stroke-width:2px");
        styles.put("claimed", "fill:#fef3c7,stroke:#d97706,color:#78350f");
        styles.put("resolved", "fill:#dcfce7,stroke:#16a34a,color:#14532d");
        styles.put("out-of-scope", "fill:#f3f4f6,stroke:#9ca3af,color:#6b7280,stroke-dasharray:4 2");
        styles.put("withdrawn", "fill:#ffffff,stroke:#d1d5db,color:#9ca3af,stroke-dasharray:2 2");
        styles.put("reached", "fill:#dcfce7,stroke:#16a34a,color:#14532d,stroke-width:3px");
        return styles;
    }

    /**
     * {@code {mermaid}}: the Map, or every active Map without one, styled by {@code styles}.
     *
     * @param map a Map's Handle or Document ID, or {@code null}
     * @param all     also the reached Maps and the withdrawn tickets
     * @param details also the Detail tickets
     */
    public Map<String, Object> graph(String map, boolean all, boolean details, Map<String, String> styles) {
        var index = store.index();
        var entries = List.copyOf(index.entries());
        var blocking = new Claims.Graph(entries);
        List<Entry> maps;
        if (map != null) {
            var given = store.read(map).entry();
            if (!RoadmapPolicy.MAP.equals(given.type())) {
                throw ToolException.usage(given.handle()
                        + " is a ticket; graph takes a Map, or none for every active Map.");
            }
            maps = List.of(given);
        } else {
            maps = entries.stream().filter(e -> RoadmapPolicy.MAP.equals(e.type()))
                    .filter(e -> all || !"reached".equals(e.frontmatter().get("status")))
                    .sorted(Comparator.comparing(Entry::handle)).toList();
        }
        var graph = new Graph();
        var drawn = new ArrayList<Entry>();
        for (var m : maps) {
            var key = m.id().toString();
            graph.subgraph(key, m.handle() + ": " + m.frontmatter().get("title"));
            graph.node(key, m.handle().toString(), Shape.HEXAGON,
                    "reached".equals(m.frontmatter().get("status")) ? "reached" : null, key);
            for (var t : blocking.ticketsOf(m)) {
                var status = String.valueOf(t.frontmatter().get("status"));
                var detail = Claims.detail(t);
                if (!all && RoadmapScope.HIDDEN.contains(status) || detail && !details) {
                    continue;
                }
                graph.node(t.id().toString(), t.handle() + ": " + t.frontmatter().get("title"),
                        detail ? Shape.ASYMMETRIC : Shape.BOX, CLASSES.containsKey(status) ? status : null, key);
                if (!detail && blocking.takeable(t)) {
                    graph.addClass(t.id().toString(), "frontier");
                }
                drawn.add(t);
            }
        }
        for (var t : drawn) {
            for (var ref : RoadmapPolicy.refs(t.frontmatter())) {
                if (!(ref.get("id") instanceof String id) || !(ref.get("rel") instanceof String rel)) {
                    continue;
                }
                if (RoadmapPolicy.DEPENDS_ON.equals(rel)) {
                    graph.edge(t.id().toString(), target(graph, index, ref, id), Line.SOLID, null,
                            RoadmapPolicy.DEPENDS_ON);
                } else if (DOTTED.contains(rel)) {
                    graph.edge(t.id().toString(), target(graph, index, ref, id), Line.DOTTED, rel, rel);
                }
            }
        }
        return Map.of("mermaid", Mermaid.write(graph, styles));
    }

    /** The key of the node a ref names, adding it as a stub when not drawn yet. */
    private String target(Graph graph, DocumentIndex index, Map<String, Object> ref, String id) {
        var found = index.find(id);
        var key = found.map(e -> e.id().toString()).orElse(id);
        if (!graph.has(key)) {
            var label = found.map(e -> e.handle().toString())
                    .orElse(ref.get("handle") instanceof String h ? h : id);
            graph.node(key, label, Shape.BOX, "stub", null);
            if (found.isEmpty() && store.types().typeOf(id).map(DocumentType::name).filter(store::owns).isPresent()) {
                graph.addClass(key, "missing");
            }
        }
        return key;
    }
}
