package com.gft.tsbo.agenttools.wayfinder.adapter.doc;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.wayfinder.port.Adrs;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** {@link Adrs} through {@code at-doc show}, called in-process; each Handle is asked once per invocation. */
public final class AtDocAdrs implements Adrs {

    private final InvocationContext context;
    private final Map<String, Optional<String>> paths = new HashMap<>();

    public AtDocAdrs(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Optional<String> path(String handle) {
        return paths.computeIfAbsent(handle, this::show);
    }

    private Optional<String> show(String handle) {
        try {
            var shown = (Map<?, ?>) context.call("at-doc", "show", Map.of("document", handle), null);
            return Optional.of(String.valueOf(shown.get("path")));
        } catch (ToolException e) {
            if (e.problem().exit() == ExitCode.NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        }
    }
}
