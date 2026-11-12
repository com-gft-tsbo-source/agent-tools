package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.LinkDefinitions;
import java.util.ArrayList;
import java.util.List;

/**
 * The append-only {@code ## History} section at the end of a Task body: one line per transition, reorder or
 * log entry, {@code - <instant> <author> [run <Run>] — <text>}.
 */
public final class History {

    public static final String HEADING = "## History";

    private History() {
    }

    public static String append(String body, String instant, String author, String run, String text) {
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
        sb.append("- ").append(instant).append(' ').append(author);
        if (run != null) {
            sb.append(" run ").append(run);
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

    /**
     * Whether the Task's last Run failed its output checks: a {@code failed run} entry with no {@code started}
     * after it. Edits in between, such as updates, do not count (Reviewing a done Task).
     */
    public static boolean lastRunFailed(String body) {
        boolean failed = false;
        for (var entry : entries(body)) {
            int dash = entry.indexOf(" — ");
            String text = dash < 0 ? entry : entry.substring(dash + 3);
            if (text.startsWith("failed run:")) {
                failed = true;
            } else if (text.equals("started")) {
                failed = false;
            }
        }
        return failed;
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
