package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.Durations;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.promptrunner.domain.RunEnding;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.domain.RunTarget;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig;
import com.gft.tsbo.agenttools.promptrunner.port.AiCliAdapter;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import com.gft.tsbo.agenttools.promptrunner.port.Prompts;
import com.gft.tsbo.agenttools.promptrunner.port.Tasks;
import com.gft.tsbo.agenttools.promptrunner.port.Tasks.StalePreflight;
import com.gft.tsbo.agenttools.promptrunner.usecase.ExecuteRun.Verdict;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@code run --task}: one Run of a Task in its current Stage (prompt-runner and source-inventory in P6 items 1 to 4).
 * The Prompt is rendered before the Task is started, so one that does not render leaves the Task alone. What the Agent
 * did decides the outcome; a Task it left running is released.
 */
public final class RunTask {

    /** The key of a Task's {@code vars} that overrides {@code prompt-runner.timeout}. */
    public static final String TIMEOUT_VAR = "run-timeout";
    /** What the Lease lasts beyond the timeout: the time to kill the AI CLI and to write the record. */
    static final long LEASE_MARGIN_MINUTES = 10;
    /** The variables of the Agent's process its commands read (The Run in the Agent's environment). */
    static final String RUN_VARIABLE = "AGENT_TOOLS_COMMON_RUN";
    static final String AUTHOR_VARIABLE = "AGENT_TOOLS_COMMON_AUTHOR";

    private final Tasks tasks;
    private final Prompts prompts;
    private final RunRecords records;
    private final ExecuteRun executor;
    private final AiCliAdapter adapter;
    private final RunnerConfig config;
    private final Interruption interruption;
    private final Path root;
    private final Map<String, String> environment;

    /**
     * @param root        the Workspace root, the Agent's working directory
     * @param environment variables every Agent gets, beside its Run and its author
     */
    public RunTask(Tasks tasks, Prompts prompts, RunRecords records, ExecuteRun executor, AiCliAdapter adapter,
            RunnerConfig config, Interruption interruption, Path root, Map<String, String> environment) {
        this.tasks = tasks;
        this.prompts = prompts;
        this.records = records;
        this.executor = executor;
        this.adapter = adapter;
        this.config = config;
        this.interruption = interruption;
        this.root = root;
        this.environment = Map.copyOf(environment);
    }

    /**
     * The Run that was held.
     *
     * @param taskStatus the Task's status afterwards
     * @param record     the path of the Run record
     * @param atLimit    the usage or credit limit ended it
     */
    public record Held(String run, String task, String stage, RunOutcome outcome, String taskStatus, String record,
                       List<String> warnings, boolean atLimit) {

        public Map<String, Object> toTree() {
            var tree = new LinkedHashMap<String, Object>();
            tree.put("run", run);
            tree.put("task", task);
            tree.put("stage", stage);
            tree.put("outcome", outcome.status().key());
            if (outcome.reason() != null) {
                tree.put("reason", outcome.reason());
            }
            tree.put("task-status", taskStatus);
            tree.put("record", record);
            tree.put("warnings", warnings);
            return tree;
        }

        /** Whether the Run ended without a success: released, or failed at its {@code finish}. */
        public boolean unsuccessful() {
            return outcome.status() == RunOutcome.Status.FAILED || outcome.status() == RunOutcome.Status.ABORTED;
        }
    }

    private record Started(RunTarget task, Prompts.Prompt prompt) {
    }

    /** @throws ToolException when the Task cannot be started; no Run was held then and none is recorded */
    public Held run(String ref) {
        var task = tasks.read(ref);
        if (task.command()) {
            throw new ToolException(Problem.rejected(task.handle() + " is a Command Task; run takes only Tasks with a "
                    + "Prompt."));
        }
        var timeout = timeout(task);
        return interruption.guard(() -> {
            var handle = records.reserve();
            Started started;
            try {
                started = start(task, handle, timeout);
            } catch (RuntimeException e) {
                records.giveBack(handle);
                throw e;
            }
            return hold(handle, started, timeout);
        });
    }

    private Duration timeout(RunTarget task) {
        Object value = task.vars().get(TIMEOUT_VAR);
        return value == null ? config.timeout() : Durations.parse(value).filter(d -> !d.isZero())
                .orElseThrow(() -> ToolException.usage("The variable " + TIMEOUT_VAR + " of " + task.handle() + ", '"
                        + value + "', must be a number of seconds, or like 30s, 10m, 1h, above 0."));
    }

    /** Renders, then starts; once more when the Preflight Pin was stale, for the Preflight that is now due. */
    private Started start(RunTarget task, Handle run, Duration timeout) {
        long lease = timeout.plusSeconds(59).toMinutes() + LEASE_MARGIN_MINUTES;
        try {
            return start(task, run, lease);
        } catch (StalePreflight stale) {
            try {
                return start(tasks.read(task.handle()), run, lease);
            } catch (StalePreflight again) {
                throw new ToolException(Problem.conflict(again.getMessage()), again);
            }
        }
    }

    private Started start(RunTarget task, Handle run, long lease) throws StalePreflight {
        var prompt = prompts.ofTask(task.handle());
        return new Started(tasks.start(task.handle(), task.revision(), run.toString(), lease), prompt);
    }

    private Held hold(Handle run, Started started, Duration timeout) {
        var task = started.task();
        String stage = task.stage().orElseThrow();
        String role = task.role().orElse(RunnerConfig.DEFAULT_ROLE);
        var variables = new LinkedHashMap<>(environment);
        variables.put(RUN_VARIABLE, run.toString());
        variables.put(AUTHOR_VARIABLE, "agent:" + task.role().orElse("agent"));
        var request = RunRequest.of(started.prompt().text(), root, config.chosen().access(role), timeout)
                .withModel(config.chosen().model()).withEnvironment(variables);
        var verdict = new Verdict[1];
        var limit = new boolean[1];
        ExecuteRun.Executed executed;
        try {
            executed = executor.run(run, RunSubject.task(task.id(), task.handle(), stage), adapter, request,
                    Optional.ofNullable(started.prompt().template()), result -> {
                        verdict[0] = judge(task.handle(), run.toString(), result);
                        limit[0] = verdict[0].outcome().status() == RunOutcome.Status.ABORTED
                                && RunEnding.atLimit(result);
                        return verdict[0];
                    });
        } catch (RuntimeException e) {
            if (verdict[0] == null) {
                releaseAfter(e, task.handle(), run.toString());
            }
            throw e;
        }
        var warnings = executed.record().document().frontmatter().get("warnings") instanceof List<?> all
                ? all.stream().map(String::valueOf).toList() : List.<String>of();
        return new Held(run.toString(), task.handle(), stage, verdict[0].outcome(),
                tasks.read(task.handle()).status(), executed.record().entry().path(), warnings, limit[0]);
    }

    /** The runner itself failed before it could judge the Run: the Task does not stay running. */
    private void releaseAfter(RuntimeException cause, String task, String run) {
        try {
            tasks.release(task, run, RunOutcome.Status.ABORTED.key(), "the prompt-runner failed: " + cause.getMessage());
        } catch (ToolException e) {
            cause.addSuppressed(e);
        }
    }

    /**
     * What the Agent Commands of the Run say, whatever became of the AI CLI after them, which is a warning then; else
     * the Task still runs and is released.
     */
    private Verdict judge(String task, String run, RunResult result) {
        var recorded = RunEnding.recorded(tasks.read(task).history(), run);
        if (recorded.isPresent()) {
            return new Verdict(recorded.get(), RunEnding.problem(result).map(p -> "The Run had already ended when the "
                    + "AI CLI ended badly: " + p.reason()).stream().toList());
        }
        var outcome = RunEnding.unended(result);
        var warnings = new ArrayList<String>();
        try {
            tasks.release(task, run, outcome.status().key(), outcome.reason());
        } catch (ToolException e) {
            // The record is written all the same; the Lease ends the Run in the Task List.
            warnings.add("The Task was not released: " + e.problem().detail());
        }
        return new Verdict(outcome, warnings);
    }
}
