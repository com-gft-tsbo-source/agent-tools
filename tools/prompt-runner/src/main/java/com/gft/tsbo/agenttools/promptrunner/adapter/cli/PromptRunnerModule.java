package com.gft.tsbo.agenttools.promptrunner.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.DiscoverWorkspace;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.common.usecase.OwnerReferences;
import com.gft.tsbo.agenttools.promptrunner.adapter.ai.Adapters;
import com.gft.tsbo.agenttools.promptrunner.adapter.exec.ExecAdapter;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.JdkProcessLauncher;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.NioRunDirectories;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.ShutdownInterruption;
import com.gft.tsbo.agenttools.promptrunner.adapter.task.AtTaskTasks;
import com.gft.tsbo.agenttools.promptrunner.adapter.template.AtTemplatePrompts;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig;
import com.gft.tsbo.agenttools.promptrunner.usecase.ExecuteRun;
import com.gft.tsbo.agenttools.promptrunner.usecase.ResolveRuns;
import com.gft.tsbo.agenttools.promptrunner.usecase.RunRecords;
import com.gft.tsbo.agenttools.promptrunner.usecase.RunTask;

import java.io.File;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Composition root of the prompt runner. */
public final class PromptRunnerModule implements ToolModule {

    /** As {@code at-task}'s default of {@code task.shell}, which only its own configuration carries. */
    private static final String DEFAULT_SHELL = "bash";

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
        return Map.of("resolve", this::resolve, "run", this::run);
    }

    private Result resolve(OperationRequest request, InvocationContext context) {
        var types = new LoadTypes(context.files(), new GsonJsonCodec()).require(context.environment().installation(),
                context.workspace(), context.executables());
        var records = context.workspace().map(workspace -> records(workspace, types, context));
        var results = new ResolveRuns(types, records).resolve(request.strings("refs")).stream()
                .map(Resolution::toTree).toList();
        return Result.ok(Map.of("results", results));
    }

    private Result run(OperationRequest request, InvocationContext context) {
        var workspace = context.requireWorkspace();
        var installation = context.environment().installation();
        var types = new LoadTypes(context.files(), new GsonJsonCodec()).require(installation, context.workspace(),
                context.executables());
        var config = RunnerConfig.of(context.config(), Adapters.NAMES);
        String shell = context.config().getString("task", "shell").orElse(DEFAULT_SHELL);
        var records = records(workspace, types, context);
        var interruption = new ShutdownInterruption();
        var held = new RunTask(new AtTaskTasks(context), new AtTemplatePrompts(context), records,
                new ExecuteRun(records, new JdkProcessLauncher(interruption), context.clock(), context.author()),
                Adapters.chosen(config, installation, new GsonJsonCodec()),
                command -> new ExecAdapter(shell, command), config, interruption, workspace.root(),
                environment(workspace, context)).run(request.string("task").orElseThrow());
        return held.atLimit() ? Result.stopped(StopReason.BUDGET_LIMIT, held.toTree())
                : Result.report(held.toTree(), held.unsuccessful());
    }

    /**
     * What the Agent's process gets beside its Run and its author: this Workspace, whatever the caller's variable
     * says, and the installation's launchers first on the {@code PATH}.
     */
    private static Map<String, String> environment(Workspace workspace, InvocationContext context) {
        var variables = new LinkedHashMap<String, String>();
        variables.put(DiscoverWorkspace.ENV, workspace.root().toString());
        context.environment().installation().ifPresent(home -> {
            var path = context.environment().variables().entrySet().stream()
                    .filter(v -> v.getKey().equalsIgnoreCase("PATH")).findFirst();
            variables.put(path.map(Map.Entry::getKey).orElse("PATH"), home.resolve("bin")
                    + path.map(v -> File.pathSeparator + v.getValue()).orElse(""));
        });
        return variables;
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
