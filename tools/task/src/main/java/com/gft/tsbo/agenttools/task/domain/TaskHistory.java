package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.History.Change;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the changes of a Task's {@link History} mean: starts, finishes and Failed Runs over {@link TaskState}. */
public final class TaskHistory {

    /** The message of a Quality-check start, which tells it from an Execute start from {@code open}. */
    public static final String QUALITY_CHECK_STARTED = "started the Quality check";
    /** The end of the message of an Execute finish that leads to a Quality check. */
    public static final String QUALITY_CHECK_DUE = "; Quality check due";

    /** How the message of a {@code review submit} begins, by its verdict; the Handle of the report follows. */
    public static final String APPROVED_IN = "approved in ";
    public static final String APPROVED_BY_AGENT_IN = "approved by an Agent in ";
    public static final String CHANGES_REQUESTED_IN = "changes requested in ";

    /** What {@code review submit} writes for each verdict, up to the report's Handle. */
    private static final Pattern LINKED = Pattern.compile("(?:" + APPROVED_IN + "|" + APPROVED_BY_AGENT_IN + "|"
            + CHANGES_REQUESTED_IN + ")([A-Z0-9-]+)(?:;.*)?");

    /** A {@code review submit}: the Handle of the Review Report it linked and the History line. */
    public record Review(String report, History.Entry line) {
    }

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

    /**
     * Whether a History line enters a Stage, for the consult limit and the Consult Level {@code required} (Drafts and
     * Consult Levels item 7): a move into {@code draft} (the Preflight) or {@code open} (Execute), except the return of
     * {@code resume} from {@code awaiting-human}, a Run released into the entry status of its own Stage (any move out of
     * {@code in-progress} but {@code finish}) and an Execute finish into a due Quality check. Rework, reopening (a
     * {@code redo} from {@code awaiting-human} included), a stale Pin and the end of the Preflight into {@code open}
     * enter one.
     */
    public static boolean entersStage(History.Entry line) {
        if (line.from() == null || line.to() == null || line.from().equals(line.to())) {
            return false;
        }
        boolean draft = TaskState.DRAFT.text().equals(line.to());
        if (!draft && !TaskState.OPEN.text().equals(line.to())) {
            return false;
        }
        if (TaskState.AWAITING_HUMAN.text().equals(line.from()) && Operations.RESUME.name().equals(line.operation())) {
            return false;
        }
        if (TaskState.IN_PROGRESS.text().equals(line.from())
                && !Operations.FINISH.name().equals(line.operation())) {
            return false;
        }
        return draft || !line.text().endsWith(QUALITY_CHECK_DUE);
    }

    /** The History lines since the Task last entered its current Stage; all of them when it was created into it. */
    public static List<History.Entry> sinceStageEntry(String body) {
        var lines = History.parsed(body);
        return lines.subList(stageEntry(lines), lines.size());
    }

    /** The same lines as written, for a Prompt to show. */
    public static List<String> linesSinceStageEntry(String body) {
        var lines = History.entries(body);
        return lines.subList(stageEntry(History.parsed(body)), lines.size());
    }

    private static int stageEntry(List<History.Entry> lines) {
        int from = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (entersStage(lines.get(i))) {
                from = i + 1;
            }
        }
        return from;
    }

    /** The {@code consult}s since the Task last entered its Stage, which the consult limit counts. */
    public static long consultsInStage(String body) {
        return sinceStageEntry(body).stream().filter(l -> Operations.CONSULT.name().equals(l.operation())).count();
    }

    /**
     * Whether a Dialogue was held since the Task last entered its Stage: a {@code consult} or a {@code dialogue}
     * line; a {@code log} line does not count (Stages and Dialogues in the one value item 5).
     */
    public static boolean dialogueInStage(String body) {
        return sinceStageEntry(body).stream().anyMatch(l -> Operations.CONSULT.name().equals(l.operation())
                || Operations.DIALOGUE.name().equals(l.operation()));
    }

    /**
     * The {@code review submit}s of the Task, oldest first: each linked a Review Report to it, which no longer counts
     * as open from then on (The human's report after an Agent's approval).
     */
    public static List<Review> reviews(String body) {
        return History.parsed(body).stream().filter(l -> Operations.REVIEW_SUBMIT.name().equals(l.operation()))
                .flatMap(l -> Optional.of(LINKED.matcher(l.text())).filter(Matcher::matches).stream()
                        .map(m -> new Review(m.group(1), l))).toList();
    }

    /** Whether a {@code finish} of the Task ever succeeded, to done or into review. */
    public static boolean finishedOnce(String body) {
        return History.changes(body).stream().anyMatch(TaskHistory::isFinish);
    }
}
