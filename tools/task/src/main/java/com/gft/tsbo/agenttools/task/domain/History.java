package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.LinkDefinitions;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The append-only {@code ## History} section at the end of a Task body: one line per transition, reorder or
 * log entry, {@code - <instant> [r<revision>] <author> [run <Run>] [<from> → <to>] — <text>}. Every write that
 * raises the Task's revision records the revision it wrote; a log entry raises none and records none, and older
 * lines have none either (Detailing the review submit Pin check). Only a transition that changes the status writes
 * the bracketed state change; a message cannot reach that position, so the marker cannot be forged (Outputs as a
 * contract).
 */
public final class History {

    public static final String HEADING = "## History";

    private static final Pattern REVISION = Pattern.compile("r(\\d+)");

    private History() {
    }

    /** A transition from one status to another, as its History line records it. */
    public record Change(String instant, String from, String to, String text) {

        public boolean isStart() {
            return TaskState.IN_PROGRESS.text().equals(to);
        }

        /** A successful {@code finish}: from in progress to done or into review. */
        public boolean isFinish() {
            return TaskState.IN_PROGRESS.text().equals(from)
                    && (TaskState.DONE.text().equals(to) || TaskState.IN_REVIEW.text().equals(to));
        }

        public boolean isFailedRun() {
            return TaskState.IN_PROGRESS.text().equals(from) && text.startsWith("failed run:");
        }
    }

    /** @param revision the revision the write raises the Task to, {@code null} for a log entry */
    public static String append(String body, String instant, Long revision, String author, String run, String text) {
        return append(body, instant, revision, author, run, null, null, text);
    }

    /**
     * @param revision the revision the write raises the Task to, {@code null} for a log entry
     * @param from     the status before a transition, or {@code null} when the status does not change
     * @param to       the status after it
     */
    public static String append(String body, String instant, Long revision, String author, String run, String from,
            String to, String text) {
        String base = LinkDefinitions.strip(body).stripTrailing();
        boolean hasHeading = headingAt(base) >= 0;
        var sb = new StringBuilder(base);
        if (!hasHeading) {
            sb.append(base.isEmpty() ? "" : "\n\n").append(HEADING).append("\n\n");
        } else if (base.endsWith(HEADING)) {
            sb.append("\n\n");
        } else {
            sb.append('\n');
        }
        sb.append("- ").append(instant).append(' ');
        if (revision != null) {
            sb.append('r').append(revision).append(' ');
        }
        sb.append(author);
        if (run != null) {
            sb.append(" run ").append(run);
        }
        if (from != null && to != null && !from.equals(to)) {
            sb.append(" [").append(from).append(" → ").append(to).append(']');
        }
        sb.append(" — ").append(text.replace("\n", " ")).append('\n');
        return sb.toString();
    }

    /** The History lines, oldest first. */
    public static List<String> entries(String body) {
        var lines = new ArrayList<String>();
        String text = LinkDefinitions.strip(body);
        int at = headingAt(text);
        if (at < 0) {
            return lines;
        }
        for (var line : text.substring(at + HEADING.length()).split("\n")) {
            if (line.startsWith("- ")) {
                lines.add(line.substring(2));
            }
        }
        return lines;
    }

    /** The revision a History line records, empty for a log entry or a line older than the marker. */
    public static Optional<Long> revisionOf(String entry) {
        String[] words = entry.split(" ", 3);
        if (words.length < 3) {
            return Optional.empty();
        }
        var matcher = REVISION.matcher(words[1]);
        return matcher.matches() ? Optional.of(Long.parseLong(matcher.group(1))) : Optional.empty();
    }

    /**
     * The History lines after the last line that records a revision at or below {@code revision}, oldest first, log
     * entries included: what changed since a reader saw the Task at that revision. Every line when none records
     * one.
     */
    public static List<String> since(String body, long revision) {
        var lines = entries(body);
        int from = 0;
        for (int i = 0; i < lines.size(); i++) {
            var recorded = revisionOf(lines.get(i));
            if (recorded.isPresent() && recorded.get() <= revision) {
                from = i + 1;
            }
        }
        return List.copyOf(lines.subList(from, lines.size()));
    }

    /**
     * Whether the Task's last Run failed its output checks: a Failed Run with no start after it. Edits in between,
     * such as updates, do not count (Reviewing a done Task).
     */
    public static boolean lastRunFailed(String body) {
        boolean failed = false;
        for (var change : changes(body)) {
            if (change.isFailedRun()) {
                failed = true;
            } else if (change.isStart()) {
                failed = false;
            }
        }
        return failed;
    }

    /** The instant of the Task's first start, if it ever started. */
    public static Optional<String> firstStart(String body) {
        return changes(body).stream().filter(Change::isStart).map(Change::instant).findFirst();
    }

    /**
     * The instant the current round started: the first start after the last successful {@code finish}, or the first
     * start when the Task never finished; empty when no round has started since (Detailing which Findings finish
     * counts).
     */
    public static Optional<String> roundStart(String body) {
        String start = null;
        for (var change : changes(body)) {
            if (change.isFinish()) {
                start = null;
            } else if (change.isStart() && start == null) {
                start = change.instant();
            }
        }
        return Optional.ofNullable(start);
    }

    /** Whether a {@code finish} of the Task ever succeeded, to done or into review. */
    public static boolean finishedOnce(String body) {
        return changes(body).stream().anyMatch(Change::isFinish);
    }

    /** The state changes the History records, oldest first: its marked lines; an unmarked line is a log or update. */
    public static List<Change> changes(String body) {
        var changes = new ArrayList<Change>();
        for (var entry : entries(body)) {
            String[] fromTo = marker(entry);
            if (fromTo != null) {
                changes.add(new Change(instant(entry), fromTo[0], fromTo[1], text(entry)));
            }
        }
        return changes;
    }

    /** {@code [from, to]} of a marked line, else {@code null}. */
    private static String[] marker(String entry) {
        int dash = entry.indexOf(" — ");
        String head = dash < 0 ? entry : entry.substring(0, dash);
        int open = head.lastIndexOf(" [");
        if (!head.endsWith("]") || open < 0) {
            return null;
        }
        String[] fromTo = head.substring(open + 2, head.length() - 1).split(" → ");
        return fromTo.length == 2 ? fromTo : null;
    }

    private static String instant(String entry) {
        int space = entry.indexOf(' ');
        return space < 0 ? entry : entry.substring(0, space);
    }

    private static String text(String entry) {
        int dash = entry.indexOf(" — ");
        return dash < 0 ? entry : entry.substring(dash + 3);
    }

    /** The body without its History, for rendering. */
    public static String description(String body) {
        String text = LinkDefinitions.strip(body);
        int at = headingAt(text);
        return at < 0 ? text : text.substring(0, at).stripTrailing() + (at == 0 ? "" : "\n");
    }

    /** A new description above the History, which is kept verbatim. */
    public static String withDescription(String body, String description) {
        String text = LinkDefinitions.strip(body);
        int at = headingAt(text);
        String history = at < 0 ? "" : text.substring(at);
        String top = description.stripTrailing();
        return history.isEmpty() ? top + "\n" : (top.isEmpty() ? "" : top + "\n\n") + history;
    }

    /** Where the {@code ## History} heading line starts, or -1. */
    private static int headingAt(String text) {
        if (text.startsWith(HEADING + "\n") || text.equals(HEADING)) {
            return 0;
        }
        int at = text.indexOf("\n" + HEADING + "\n");
        if (at < 0 && text.endsWith("\n" + HEADING)) {
            at = text.length() - HEADING.length() - 1;
        }
        return at < 0 ? -1 : at + 1;
    }
}
