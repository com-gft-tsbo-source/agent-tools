package com.gft.tsbo.agenttools.promptrunner.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A Task as a Run sees it.
 *
 * @param stage   the Stage it is in or that comes next; empty when it has none, in review only without a pending
 *                Quality check
 * @param role    the role of that Stage
 * @param vars    its variables, merged with its Group's and the Workspace's
 * @param command the rendered command of a Command Task; empty for any other
 * @param update  whether it is an Update Task
 */
public record RunTarget(String handle, String id, long revision, String status, Optional<String> stage,
                        Optional<String> role, Map<String, Object> vars,
                        Optional<String> command, boolean update, List<History.Entry> history) {

    public RunTarget {
        vars = Map.copyOf(vars);
        history = List.copyOf(history);
    }

    /** Whether its review comes next, by whomever: it is in review, and no Quality check is pending. */
    public boolean reviewDue() {
        return "in-review".equals(status) && stage.isEmpty();
    }
}
