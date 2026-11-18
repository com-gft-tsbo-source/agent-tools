package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentId;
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
import com.gft.tsbo.agenttools.doc.domain.Scope;
import java.time.Clock;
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

    private static final Set<String> STATUSES = Set.of("draft", "review", "approved", "superseded");

    private final DocumentStore store;
    private final Documents documents;

    public DocumentGraph(DocumentStore store, Clock clock) {
        this.store = store;
        this.documents = new Documents(store, clock);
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
            if (found.isEmpty() && type.filter(Scope::stored).isPresent()) {
                graph.addClass(key, "missing");
            }
        }
        return key;
    }

    /** The type an id or Handle names by its prefix. */
    private Optional<String> type(String id) {
        return DocumentId.parse(id).map(DocumentId::prefix).or(() -> Handle.parse(id).map(Handle::prefix))
                .flatMap(p -> store.types().byPrefix(p)).map(DocumentType::name);
    }
}
