package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.History.Change;
import java.util.Optional;

/** What the changes of a Task's {@link History} mean: starts, finishes and Failed Runs over {@link TaskState}. */
public final class TaskHistory {

    /** The message of a Quality-check start, which tells it from an Execute start from {@code open}. */
    public static final String QUALITY_CHECK_STARTED = "started the Quality check";
    /** The end of the message of an Execute finish that leads to a Quality check. */
    public static final String QUALITY_CHECK_DUE = "; Quality check due";

    private TaskHistory() {
    }

    public static boolean isStart(Change change) {
        return TaskState.IN_PROGRESS.text().equals(change.to());
    }

    /**
     * The start of an Execute Run; a start from {@code draft} is a Preflight start and one whose message names the
     * Quality check a Quality-check start, neither of which produces the Task's outputs (Stages and Dialogues in the
     * one value item 2).
     */
    public static boolean isExecuteStart(Change change) {
        return isStart(change) && !TaskState.DRAFT.text().equals(change.from())
                && !change.text().startsWith(QUALITY_CHECK_STARTED);
    }

    /**
     * A successful {@code finish}: from in progress to done or into review, or an Execute finish whose output checks
     * passed into a due Quality check.
     */
    public static boolean isFinish(Change change) {
        if (!TaskState.IN_PROGRESS.text().equals(change.from())) {
            return false;
        }
        return TaskState.DONE.text().equals(change.to()) || TaskState.IN_REVIEW.text().equals(change.to())
                || TaskState.OPEN.text().equals(change.to()) && change.text().endsWith(QUALITY_CHECK_DUE);
    }

    public static boolean isFailedRun(Change change) {
        return TaskState.IN_PROGRESS.text().equals(change.from()) && change.text().startsWith("failed run:");
    }

    /**
     * Whether the Task's last Run failed its output checks: a Failed Run with no start after it. Edits in between,
     * such as updates, do not count (Reviewing a done Task).
     */
    public static boolean lastRunFailed(String body) {
        boolean failed = false;
        for (var change : History.changes(body)) {
            if (isFailedRun(change)) {
                failed = true;
            } else if (isStart(change)) {
                failed = false;
            }
        }
        return failed;
    }

    /** The instant of the Task's first Execute start, if it ever started one. */
    public static Optional<String> firstStart(String body) {
        return History.changes(body).stream().filter(TaskHistory::isExecuteStart).map(Change::instant).findFirst();
    }

    /**
     * The instant the current round started: the first Execute start after the last successful {@code finish}, or the
     * first one when the Task never finished; empty when no round has started since (Detailing which Findings finish
     * counts).
     */
    public static Optional<String> roundStart(String body) {
        String start = null;
        for (var change : History.changes(body)) {
            if (isFinish(change)) {
                start = null;
            } else if (isExecuteStart(change) && start == null) {
                start = change.instant();
            }
        }
        return Optional.ofNullable(start);
    }

    /** The instant of the last start of a Run of any Stage, if the Task ever started one. */
    public static Optional<String> lastStart(String body) {
        String start = null;
        for (var change : History.changes(body)) {
            if (isStart(change)) {
                start = change.instant();
            }
        }
        return Optional.ofNullable(start);
    }

    /**
     * Whether the Task's last change of status is a successful {@code finish}: its last Execute succeeded and nothing
     * came since, no rework, no Failed Run, no new start.
     */
    public static boolean lastChangeFinished(String body) {
        var changes = History.changes(body);
        return !changes.isEmpty() && isFinish(changes.get(changes.size() - 1));
    }

    /** Whether a {@code finish} of the Task ever succeeded, to done or into review. */
    public static boolean finishedOnce(String body) {
        return History.changes(body).stream().anyMatch(TaskHistory::isFinish);
    }
}
