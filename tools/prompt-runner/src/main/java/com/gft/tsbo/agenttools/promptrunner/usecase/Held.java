package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.domain.RunUsage;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The Run that was held.
 *
 * @param taskStatus the Task's status afterwards; {@code null} for a ticket
 * @param record     the path of the Run record
 * @param usage      what it took
 * @param atLimit    the usage or credit limit ended it
 */
public record Held(String run, RunSubject subject, RunOutcome outcome, String taskStatus, String record,
                   List<String> warnings, RunUsage usage, boolean atLimit) {

    static Held of(String run, RunSubject subject, RunOutcome outcome, String taskStatus,
            ExecuteRun.Executed executed, boolean atLimit) {
        var warnings = executed.record().document().frontmatter().get("warnings") instanceof List<?> all
                ? all.stream().map(String::valueOf).toList() : List.<String>of();
        return new Held(run, subject, outcome, taskStatus, executed.record().entry().path(), warnings,
                usage(executed), atLimit);
    }

    /** The cost is the record's, which for a resumed session is not what the AI CLI reported. */
    private static RunUsage usage(ExecuteRun.Executed executed) {
        var cost = executed.record().document().frontmatter().get("cost-usd") instanceof Number n
                ? Optional.of(new BigDecimal(n.toString())) : Optional.<BigDecimal>empty();
        return new RunUsage(executed.result().process().duration(), executed.result().tokens(), cost);
    }

    public Map<String, Object> toTree() {
        var tree = new LinkedHashMap<String, Object>();
        tree.put("run", run);
        tree.put(subject.kind().field(), subject.handle());
        if (subject.stage() != null) {
            tree.put("stage", subject.stage());
        }
        tree.put("outcome", outcome.status().key());
        if (outcome.reason() != null) {
            tree.put("reason", outcome.reason());
        }
        if (taskStatus != null) {
            tree.put("task-status", taskStatus);
        }
        tree.put("record", record);
        tree.put("warnings", warnings);
        return tree;
    }

    /** Whether the Run ended without a success: released, or failed at its {@code finish}. */
    public boolean unsuccessful() {
        return outcome.status() == RunOutcome.Status.FAILED || outcome.status() == RunOutcome.Status.ABORTED;
    }
}
