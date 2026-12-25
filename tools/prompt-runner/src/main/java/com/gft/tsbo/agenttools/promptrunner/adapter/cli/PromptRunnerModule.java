package com.gft.tsbo.agenttools.promptrunner.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.common.usecase.OwnerReferences;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.NioRunDirectories;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig;
import com.gft.tsbo.agenttools.promptrunner.usecase.ResolveRuns;
import com.gft.tsbo.agenttools.promptrunner.usecase.RunRecords;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Composition root of the prompt runner. */
public final class PromptRunnerModule implements ToolModule {

    @Override
    public String name() {
        return "prompt-runner";
    }

    @Override
    public Map<String, Object> configDefaults() {
        return Map.of(RunnerConfig.SECTION, Map.of("adapter", RunnerConfig.DEFAULT_ADAPTER,
                "timeout", RunnerConfig.DEFAULT_TIMEOUT));
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of("resolve", this::resolve);
    }

    private Result resolve(OperationRequest request, InvocationContext context) {
        var types = new LoadTypes(context.files(), new GsonJsonCodec()).require(context.environment().installation(),
                context.workspace(), context.executables());
        var records = context.workspace().map(workspace -> records(workspace, types, context));
        var results = new ResolveRuns(types, records).resolve(request.strings("refs")).stream()
                .map(Resolution::toTree).toList();
        return Result.ok(Map.of("results", results));
    }

    static RunRecords records(Workspace workspace, TypeRegistry types, InvocationContext context) {
        var store = new DocumentStore(workspace, RunRecords.INDEX, List.of(RunRecords.directory(workspace)),
                RunRecords.POLICY, context.files(),
                new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser()), new GsonJsonCodec(), types,
                context.clock(), new SecureRandom(),
                own -> new OwnerReferences(types, Set.of(RunRecords.EXECUTABLE), own, context));
        return new RunRecords(workspace, store, new NioRunDirectories(), context.files());
    }
}
