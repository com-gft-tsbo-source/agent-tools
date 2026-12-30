package com.gft.tsbo.agenttools.doc.adapter.task;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.doc.port.Tasks;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/** {@link Tasks} through {@code at-task}'s contract, called in-process (ADR 0006). */
public final class AtTaskTasks implements Tasks {

    static final String AT_TASK = "at-task";

    private final InvocationContext context;

    public AtTaskTasks(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Task show(String ref) {
        var shown = map(context.call(AT_TASK, "show", Map.of("task", ref), null));
        return new Task(Objects.toString(shown.get("id"), null), Objects.toString(shown.get("handle"), null),
                Objects.toString(shown.get("state"), null),
                shown.get("revision") instanceof Number n ? n.longValue() : 0L);
    }

    /** Through a leaf operation, since {@code at-task show} reads Documents through {@code at-doc}. */
    @Override
    public Set<String> linkedReports(String task) {
        var reports = new TreeSet<String>();
        try {
            var listed = map(context.call(AT_TASK, "review.list", Map.of("task", task), null));
            if (listed.get("reviews") instanceof List<?> reviews) {
                reviews.forEach(r -> reports.add(String.valueOf(map(r).get("report"))));
            }
        } catch (ToolException e) {
            if (e.problem().exit() != ExitCode.NOT_FOUND) {
                throw e;
            }
        }
        return reports;
    }

    @Override
    public Map<String, Object> submitReview(String task, String report, long revision) {
        return map(context.call(AT_TASK, "review.submit", Map.of("task", task, "report", report,
                "revision", revision), null));
    }

    private static Map<String, Object> map(Object tree) {
        var out = new LinkedHashMap<String, Object>();
        if (tree instanceof Map<?, ?> m) {
            m.forEach((k, v) -> out.put(String.valueOf(k), v));
        }
        return out;
    }
}
