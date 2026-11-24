package com.gft.tsbo.agenttools.promptrunner.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.promptrunner.usecase.StubResolve;

import java.util.Map;

/** Composition root of the prompt runner, a Stub Owner of {@code run} until P3: only {@code resolve}. */
public final class PromptRunnerModule implements ToolModule {

    static final String EXECUTABLE = "at-prompt-runner";

    @Override
    public String name() {
        return "prompt-runner";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of("resolve", this::resolve);
    }

    private Result resolve(OperationRequest request, InvocationContext context) {
        var types = new LoadTypes(context.files(), new GsonJsonCodec()).require(context.environment().installation(),
                context.workspace(), context.executables());
        var results = new StubResolve(types, EXECUTABLE).resolve(request.strings("refs")).stream()
                .map(Resolution::toTree).toList();
        return Result.ok(Map.of("results", results));
    }
}
