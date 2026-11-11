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
        boolean hasHeading = base.equals(HEADING) || base.startsWith(HEADING + "\n")
                || base.contains("\n" + HEADING + "\n") || base.endsWith("\n" + HEADING);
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
        int at = text.indexOf(HEADING + "\n");
        if (at < 0) {
            return lines;
        }
        for (var line : text.substring(at + HEADING.length() + 1).split("\n")) {
            if (line.startsWith("- ")) {
                lines.add(line.substring(2));
            }
        }
        return lines;
    }

    /** The body without its History, for rendering. */
    public static String description(String body) {
        String text = LinkDefinitions.strip(body);
        int at = text.startsWith(HEADING + "\n") ? 0 : text.indexOf("\n" + HEADING + "\n");
        return at < 0 ? text : text.substring(0, at).stripTrailing() + "\n";
    }
}
