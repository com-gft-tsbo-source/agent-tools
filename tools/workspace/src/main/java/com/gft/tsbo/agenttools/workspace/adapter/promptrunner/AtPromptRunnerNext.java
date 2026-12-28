package com.gft.tsbo.agenttools.workspace.adapter.promptrunner;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.workspace.port.NextItem;
import java.util.LinkedHashMap;
import java.util.Map;

/** {@link NextItem} on {@code at-prompt-runner next}, called in this JVM; what it answers is passed on as it is. */
public final class AtPromptRunnerNext implements NextItem {

    private final InvocationContext context;

    public AtPromptRunnerNext(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Map<String, Object> next() {
        var next = new LinkedHashMap<String, Object>();
        Object data = switch (context.callOrStop("at-prompt-runner", "next", Map.of(), null)) {
            case Result.Ok ok -> ok.body();
            case Result.Stopped stopped -> {
                next.put("stopped", stopped.reason().slug());
                yield stopped.data();
            }
            case Result.Report report -> throw new IllegalStateException("at-prompt-runner next reports nothing.");
        };
        if (data instanceof Map<?, ?> tree) {
            tree.forEach((key, value) -> next.put(String.valueOf(key), value));
        }
        return next;
    }
}
