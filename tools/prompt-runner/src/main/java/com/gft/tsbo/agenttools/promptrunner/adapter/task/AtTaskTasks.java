package com.gft.tsbo.agenttools.promptrunner.adapter.task;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.promptrunner.domain.RunTarget;
import com.gft.tsbo.agenttools.promptrunner.port.Tasks;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** {@link Tasks} on {@code at-task}, called in this JVM. */
public final class AtTaskTasks implements Tasks {

    private static final String AT_TASK = "at-task";

    private final InvocationContext context;

    public AtTaskTasks(InvocationContext context) {
        this.context = context;
    }

    @Override
    public RunTarget read(String task) {
        return target(call("show", Map.of("task", task)));
    }

    @Override
    public RunTarget start(String task, long revision, String run, long leaseMinutes) throws StalePreflight {
        try {
            return target(call("start", Map.of("task", task, "revision", revision, "run", run, "lease-minutes",
                    leaseMinutes)));
        } catch (ToolException e) {
            if (e.problem().exit() == ExitCode.CONFLICT && e.problem().extensions().get("problem")
                    instanceof Map<?, ?> problem && problem.containsKey("stale")) {
                throw new StalePreflight(e.problem().detail(), e);
            }
            throw e;
        }
    }

    @Override
    public void claimReview(String task, long revision, String run, long leaseMinutes) {
        call("review.claim", Map.of("task", task, "revision", revision, "run", run, "lease-minutes", leaseMinutes));
    }

    @Override
    public boolean holds(String task, String run) {
        return run.equals(call("show", Map.of("task", task)).get("run"));
    }

    @Override
    public void release(String task, String run, String outcome, String reason) {
        call("release", Map.of("task", task, "run", run, "outcome", outcome, "reason", reason));
    }

    /** {@code at-task} refuses a step of the human's only to an Agent, and the caller may be the human. */
    @Override
    public String approve(String task) {
        var shown = call("show", Map.of("task", task));
        if (!"awaiting-approval".equals(shown.get("status")) || !(shown.get("interaction") instanceof Map<?, ?> mode)
                || !Boolean.FALSE.equals(mode.get("human"))) {
            throw new ToolException(Problem.rejected("The approval of " + task + " is no Agent's step any more."));
        }
        return String.valueOf(call("approve", Map.of("task", task, "revision",
                ((Number) shown.get("revision")).longValue())).get("status"));
    }

    @Override
    public void log(String task, String message) {
        call("log", Map.of("task", task, "message", message));
    }

    @Override
    public void finish(String task, String summary) {
        call("finish", Map.of("task", task, "summary", summary));
    }

    private Map<?, ?> call(String operation, Map<String, Object> parameters) {
        return (Map<?, ?>) context.call(AT_TASK, operation, parameters, null);
    }

    private static RunTarget target(Map<?, ?> task) {
        var stage = text(task.get("stage"));
        var vars = new LinkedHashMap<String, Object>();
        if (task.get("vars") instanceof Map<?, ?> given) {
            given.forEach((key, value) -> {
                if (value != null) {
                    vars.put(String.valueOf(key), value);
                }
            });
        }
        return new RunTarget(String.valueOf(task.get("handle")), String.valueOf(task.get("id")),
                ((Number) task.get("revision")).longValue(), String.valueOf(task.get("status")), stage,
                stage.flatMap(s -> role(task, s)), vars, text(task.get("command")), task.get("update") != null,
                history(task.get("history")));
    }

    /** The role of the Stage's block, for Execute and a block without one the Task's own. */
    private static Optional<String> role(Map<?, ?> task, String stage) {
        return Optional.ofNullable(task.get(stage) instanceof Map<?, ?> block ? block.get("role") : null)
                .flatMap(AtTaskTasks::text).or(() -> text(task.get("role")));
    }

    private static List<History.Entry> history(Object lines) {
        return lines instanceof List<?> list ? History.parsed(History.HEADING + "\n\n" + list.stream()
                .map(line -> "- " + line).collect(Collectors.joining("\n"))) : List.of();
    }

    private static Optional<String> text(Object value) {
        return value instanceof String s && !s.isBlank() ? Optional.of(s) : Optional.empty();
    }
}
