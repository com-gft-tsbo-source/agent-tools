package com.gft.tsbo.agenttools.promptrunner.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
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
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.promptrunner.adapter.ai.Adapters;
import com.gft.tsbo.agenttools.promptrunner.adapter.doc.AtDocPlans;
import com.gft.tsbo.agenttools.promptrunner.adapter.exec.ExecAdapter;
import com.gft.tsbo.agenttools.promptrunner.adapter.roadmap.AtRoadmapRoadmap;
import com.gft.tsbo.agenttools.promptrunner.adapter.roadmap.AtRoadmapTickets;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.JdkProcessLauncher;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.NioRunDirectories;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.ShutdownInterruption;
import com.gft.tsbo.agenttools.promptrunner.adapter.task.AtTaskQueue;
import com.gft.tsbo.agenttools.promptrunner.adapter.task.AtTaskTasks;
import com.gft.tsbo.agenttools.promptrunner.adapter.template.AtTemplatePrompts;
import com.gft.tsbo.agenttools.promptrunner.domain.LoopLimits;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import com.gft.tsbo.agenttools.promptrunner.port.ProcessLauncher;
import com.gft.tsbo.agenttools.promptrunner.usecase.ExecuteRun;
import com.gft.tsbo.agenttools.promptrunner.usecase.Held;
import com.gft.tsbo.agenttools.promptrunner.usecase.NextUp;
import com.gft.tsbo.agenttools.promptrunner.usecase.ResolveRuns;
import com.gft.tsbo.agenttools.promptrunner.usecase.RunLoop;
import com.gft.tsbo.agenttools.promptrunner.usecase.RunRecords;
import com.gft.tsbo.agenttools.promptrunner.usecase.RunStarted;
import com.gft.tsbo.agenttools.promptrunner.usecase.RunTask;
import com.gft.tsbo.agenttools.promptrunner.usecase.RunTicket;
import com.gft.tsbo.agenttools.promptrunner.usecase.StopSummary;
import com.gft.tsbo.agenttools.promptrunner.usecase.Turn;

import java.io.File;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.logging.Level;

/** Composition root of the prompt runner. */
public final class PromptRunnerModule implements ToolModule {

    /** As {@code at-task}'s default of {@code task.shell}, which only its own configuration carries. */
    private static final String DEFAULT_SHELL = "bash";
    /** As {@code at-task}'s defaults of {@code task.attempts-limit} and {@code task.rework-limit}. */
    private static final long DEFAULT_LIMIT = 2;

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
        return Map.of("resolve", this::resolve, "run", this::run, "next", this::next,
                "loop", this::loop);
    }

    private Result resolve(OperationRequest request, InvocationContext context) {
        var types = new LoadTypes(context.files(), new GsonJsonCodec()).require(context.environment().installation(),
                context.workspace(), context.executables());
        var records = context.workspace().map(workspace -> records(workspace, types, context));
        var results = new ResolveRuns(types, records).resolve(request.strings("refs")).stream()
                .map(Resolution::toTree).toList();
        return Result.ok(Map.of("results", results));
    }

    private Result next(OperationRequest request, InvocationContext context) {
        context.requireWorkspace();
        return switch (nextUp(context, Optional.empty()).next()) {
            case NextUp.HandOut handOut -> Result.ok(handOut.item().toTree());
            case NextUp.Stop stop -> Result.stopped(stop.reason(), stop.data());
        };
    }

    /** @param group the key of the one Group to be limited to; empty for all */
    private static NextUp nextUp(InvocationContext context, Optional<String> group) {
        return nextUp(context, new AtTaskQueue(context, group), group.isPresent());
    }

    private static NextUp nextUp(InvocationContext context, AtTaskQueue tasks, boolean oneGroup) {
        return new NextUp(tasks, new AtRoadmapRoadmap(context),
                new AtDocPlans(context, new CommonmarkMarkdownParser()), oneGroup);
    }

    private Result run(OperationRequest request, InvocationContext context) {
        var task = request.string("task");
        var ticket = request.string("ticket");
        boolean interactive = request.flag("interactive");
        if (task.isPresent() == ticket.isPresent()) {
            throw ToolException.usage("run takes one of --task and --ticket.");
        }
        if (task.isPresent() && interactive) {
            throw ToolException.usage("--interactive runs a ticket; a Task runs headless.");
        }
        var runs = runs(context, new ShutdownInterruption(), UnaryOperator.identity());
        var held = task.isPresent() ? runs.tasks().run(task.get()) : runs.tickets().run(ticket.get(), interactive);
        return held.atLimit() ? Result.stopped(StopReason.BUDGET_LIMIT, held.toTree())
                : Result.report(held.toTree(), held.unsuccessful());
    }

    private Result loop(OperationRequest request, InvocationContext context) {
        int places = places(request, context);
        var interruption = new ShutdownInterruption();
        var turn = new Turn();
        var runs = runs(context, interruption, turn::around);
        var tasks = new AtTaskTasks(context);
        var steps = new RunLoop.Steps() {
            @Override
            public Held task(String handle, RunStarted listener) {
                return turn.hold(() -> runs.tasks().run(handle, listener));
            }

            @Override
            public Held ticket(String handle, RunStarted listener) {
                return turn.hold(() -> runs.tickets().run(handle, false, listener));
            }

            @Override
            public String approve(String handle) {
                return turn.hold(() -> approved(tasks, handle, context));
            }

            @Override
            public boolean holds(String handle, String run) {
                return turn.hold(() -> tasks.holds(handle, run));
            }
        };
        var bounds = RunLoop.Bounds.of(limit(context, "attempts-limit"), limit(context, "rework-limit"));
        var flags = LoopLimits.of(request.parameters(), key -> "--" + key);
        var limits = runs.config().limits().with(flags);
        var group = request.string("group").map(ref -> AtTaskQueue.groupKey(context, ref));
        var next = nextUp(context, new AtTaskQueue(context, group, places > 1), group.isPresent());
        var loop = new RunLoop(() -> turn.hold(next::next), steps, new RunLoop.Scope(bounds, limits, group, places),
                context::emit, interruption, context.clock(), context.logger());
        var summary = new StopSummary(context.requireWorkspace(), context.files(), codec(),
                new TemplateSearchPath(context.files(), context.requireWorkspace().root(),
                        context.environment().installation(), TemplateSearchPath.configured(context.config()), List.of()),
                new StopSummary.Call(group, flags), context.clock(), context.logger());
        context.endsWhenInterrupted();
        NextUp.Stop stop;
        try {
            stop = summary.write(loop.run());
        } catch (ToolException e) {
            summary.write(e.problem());
            throw e;
        }
        return Result.stopped(stop.reason(), stop.data());
    }

    /**
     * Approves the Task and says in its History that the loop did: the author is whoever started the loop, so the
     * line of the approval alone looks like the human's.
     */
    private static String approved(AtTaskTasks tasks, String task, InvocationContext context) {
        String status = tasks.approve(task);
        try {
            tasks.log(task, "the loop of at-prompt-runner gave this approval");
        } catch (RuntimeException e) {
            // The Task is approved all the same.
            context.logger().log(Level.WARNING, "The History of " + task + " does not say who approved it", e);
        }
        return status;
    }

    /**
     * How many Runs may be active at once: one, unless the human grants Parallel Mode for this call (The loop of
     * at-prompt-runner item 9).
     */
    private static int places(OperationRequest request, InvocationContext context) {
        Object given = request.parameter("parallel").orElse(null);
        if (given == null) {
            return 1;
        }
        long places = ((Number) given).longValue();
        if (places < 1) {
            throw ToolException.usage("--parallel '" + given + "' must be a whole number above 0.");
        }
        if (context.actsAsAgent()) {
            throw new ToolException(Problem.rejected("Only a human grants Parallel Mode (--parallel)."));
        }
        return (int) Math.min(places, Integer.MAX_VALUE);
    }

    /** One of {@code at-task}'s limits, whose default only its own configuration carries. */
    private static long limit(InvocationContext context, String key) {
        return context.config().getString("task", key).map(v -> {
            try {
                return Long.parseLong(v.strip());
            } catch (NumberFormatException e) {
                throw ToolException.usage("Configuration task." + key + " must be a whole number, not '" + v + "'.");
            }
        }).orElse(DEFAULT_LIMIT);
    }

    /** What holds the Runs of this call, and the section of the configuration they follow. */
    private record Runs(RunnerConfig config, RunTask tasks, RunTicket tickets) {
    }

    /** @param around what is put around the launcher of the headless Runs */
    private static Runs runs(InvocationContext context, Interruption interruption,
            UnaryOperator<ProcessLauncher> around) {
        var workspace = context.requireWorkspace();
        var installation = context.environment().installation();
        var types = new LoadTypes(context.files(), new GsonJsonCodec()).require(installation, context.workspace(),
                context.executables());
        var config = RunnerConfig.of(context.config(), Adapters.NAMES);
        String shell = context.config().getString("task", "shell").orElse(DEFAULT_SHELL);
        var records = records(workspace, types, context);
        var launcher = new JdkProcessLauncher(interruption);
        var executor = new ExecuteRun(records, around.apply(launcher), context.clock(), context.author());
        var adapter = Adapters.chosen(config, installation, new GsonJsonCodec());
        var environment = environment(workspace, context);
        return new Runs(config, new RunTask(new AtTaskTasks(context),
                new AtTemplatePrompts(context, RunSubject.Kind.TASK), records, executor, adapter,
                command -> new ExecAdapter(shell, ShellFinder.system(), command), config,
                interruption, workspace.root(), environment),
                new RunTicket(new AtRoadmapTickets(context), new AtTemplatePrompts(context, RunSubject.Kind.TICKET),
                        records, executor, launcher, adapter, config, interruption, workspace.root(), environment));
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

    private static DocumentCodec codec() {
        return new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());
    }

    static RunRecords records(Workspace workspace, TypeRegistry types, InvocationContext context) {
        var store = new DocumentStore(workspace, RunRecords.INDEX, List.of(RunRecords.directory(workspace)),
                RunRecords.POLICY, context.files(),
                codec(), new GsonJsonCodec(), types,
                context.clock(), new SecureRandom(),
                own -> new OwnerReferences(types, Set.of(RunRecords.EXECUTABLE), own, context));
        return new RunRecords(workspace, store, new NioRunDirectories(), context.files());
    }
}
