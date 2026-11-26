package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.RelDefinition;
import com.gft.tsbo.agenttools.common.domain.graph.Graph;
import com.gft.tsbo.agenttools.common.domain.graph.Graph.Line;
import com.gft.tsbo.agenttools.common.domain.graph.Graph.Shape;
import com.gft.tsbo.agenttools.common.domain.graph.Mermaid;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.domain.document.Scope;
import com.gft.tsbo.agenttools.common.usecase.Documents;
import java.time.Clock;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The Document graph ({@code at-doc graph}, The Document graph): the Documents {@code list} selects, by lifecycle
 * status in one subgraph per Document Type, and one edge per ref, labelled with its rel. A ref target not drawn is a
 * stub labelled with the ref's id as stored, {@code missing} as well when its type lives in the store but it does
 * not. Node keys are Document IDs for Documents in the store, else the ref's id.
 */
public final class DocumentGraph {

    /**
     * The Document graph's own style classes with their built-in styles; {@code stub}, {@code missing} and
     * {@code depends-on} are shared.
     */
    public static final Map<String, String> CLASSES = Collections.unmodifiableMap(classes());

    private static final Set<String> STATUSES = Set.of("draft", "review", "approved", "superseded");

    private final DocumentStore store;
    private final Documents documents;

    /** @param hidden the statuses left out without {@code --all}, as in {@code list} */
    public DocumentGraph(DocumentStore store, Clock clock, Set<String> hidden) {
        this.store = store;
        this.documents = new Documents(store, clock, hidden);
    }

    private static Map<String, String> classes() {
        var styles = new LinkedHashMap<String, String>();
        // nodes
        styles.put("draft", "fill:#f3f4f6,stroke:#6b7280,color:#111827");
        styles.put("review", "fill:#ede9fe,stroke:#7c3aed,color:#4c1d95");
        styles.put("approved", "fill:#dcfce7,stroke:#16a34a,color:#14532d");
        styles.put("superseded", "fill:#f3f4f6,stroke:#9ca3af,color:#6b7280,stroke-dasharray:4 2");
        // edges
        styles.put("derives-from", "stroke:#0284c7,stroke-width:1.5px");
        styles.put("implements", "stroke:#2563eb,stroke-width:1.5px");
        styles.put("supersedes", "stroke:#6b7280,stroke-width:3px");
        styles.put("reviews", "stroke:#7c3aed,stroke-width:1.5px");
        styles.put("rel", "stroke:#9ca3af,stroke-width:1.5px");
        return styles;
    }

    /** {@code {mermaid}}: the graph of the Documents {@code filters} select, styled by {@code styles}. */
    public Map<String, Object> graph(Documents.Filters filters, Map<String, String> styles) {
        var selected = documents.select(Scope.DOC, filters);
        var graph = new Graph();
        for (var e : selected) {
            graph.subgraph(e.type(), e.type());
            graph.node(e.id().toString(), e.handle() + ": " + e.frontmatter().get("title"), Shape.BOX,
                    e.frontmatter().get("status") instanceof String s && STATUSES.contains(s) ? s : null, e.type());
        }
        var index = store.index();
        for (var e : selected) {
            if (!(e.frontmatter().get("refs") instanceof List<?> refs)) {
                continue;
            }
            for (var ref : refs) {
                if (ref instanceof Map<?, ?> m && m.get("id") instanceof String id && m.get("rel") instanceof String rel) {
                    graph.edge(e.id().toString(), target(graph, index, id), rel.equals("supersedes") ? Line.THICK
                            : Line.SOLID, rel, RelDefinition.BUILT_IN.contains(rel) ? rel : "rel");
                }
            }
        }
        return Map.of("mermaid", Mermaid.write(graph, styles));
    }

    /** The key of the node {@code id} names, adding it as a stub in its type's subgraph when not drawn yet. */
    private String target(Graph graph, DocumentIndex index, String id) {
        var found = index.find(id);
        var key = found.map(e -> e.id().toString()).orElse(id);
        if (!graph.has(key)) {
            var type = found.map(Entry::type).or(() -> type(id));
            type.ifPresent(t -> graph.subgraph(t, t));
            graph.node(key, id, Shape.BOX, "stub", type.orElse(null));
            if (found.isEmpty() && type.filter(store::owns).isPresent()) {
                graph.addClass(key, "missing");
            }
        }
        return key;
    }

    /** The type an id or Handle names by its prefix. */
    private Optional<String> type(String id) {
        return store.types().typeOf(id).map(DocumentType::name);
    }
}
