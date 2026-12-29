package com.gft.tsbo.agenttools.workspace.adapter.facts;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.workspace.adapter.Trees;
import com.gft.tsbo.agenttools.workspace.domain.Drift;
import com.gft.tsbo.agenttools.workspace.port.FactBase;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** {@link FactBase} on {@code at-source-inventory status}, called in this JVM. */
public final class AtSourceInventoryFactBase implements FactBase {

    private final InvocationContext context;

    public AtSourceInventoryFactBase(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Optional<Drift> drift() {
        var status = (Map<?, ?>) context.call("at-source-inventory", "status", Map.of(), null);
        return status.get("scan") == null ? Optional.empty() : Optional.of(new Drift(Trees.text(status, "scan"),
                Trees.text(status, "created"), Boolean.TRUE.equals(status.get("drift")), size(status, "changed"),
                size(status, "added"), size(status, "removed")));
    }

    private static int size(Map<?, ?> status, String list) {
        return ((List<?>) status.get(list)).size();
    }
}
