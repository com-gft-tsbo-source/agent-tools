package com.gft.tsbo.agenttools.workspace.adapter.doc;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.workspace.adapter.Trees;
import com.gft.tsbo.agenttools.workspace.domain.Created;
import com.gft.tsbo.agenttools.workspace.domain.TargetArchitecture;
import com.gft.tsbo.agenttools.workspace.domain.TransformationKind;
import com.gft.tsbo.agenttools.workspace.port.Briefs;
import java.util.List;
import java.util.Map;

/** {@link Briefs} on {@code at-doc}, called in this JVM. */
public final class AtDocBriefs implements Briefs {

    private static final String AT_DOC = "at-doc";
    private static final String TYPE = "brief";

    private final InvocationContext context;

    public AtDocBriefs(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Created create(String title, TransformationKind kind, TargetArchitecture target) {
        return Trees.created(context.call(AT_DOC, "create", Map.of(), Map.of("type", TYPE, "title", title, "fields",
                Map.of("kind", kind.key(), "target-architecture", target.key()))));
    }

    @Override
    public List<Brief> unapproved() {
        var found = (Map<?, ?>) context.call(AT_DOC, "find", Map.of("type", List.of(TYPE), "filter",
                List.of("status = draft or status = review")), null);
        return Trees.maps(found.get("documents")).stream()
                .map(d -> new Brief(Trees.text(d, "handle"), Trees.text(d, "title"), Trees.text(d, "status"))).toList();
    }
}
