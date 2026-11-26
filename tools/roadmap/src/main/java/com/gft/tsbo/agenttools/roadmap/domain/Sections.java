package com.gft.tsbo.agenttools.roadmap.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * The {@code ## } sections of a Map or ticket body (Detailing the roadmap store): a section runs from its heading
 * line to the next {@code ## } heading or the end. A body the Tool writes keeps {@code ## History} last; a new
 * section goes in front of it.
 */
public final class Sections {

    public static final String HISTORY = "## History";

    private Sections() {
    }

    /** Whether the body has the heading line, e.g. {@code ## Question}. */
    public static boolean has(String body, String heading) {
        return lines(body).contains(heading);
    }

    /** The section's text below its heading, trimmed; empty when there is none. */
    public static String text(String body, String heading) {
        var lines = lines(body);
        int at = lines.indexOf(heading);
        if (at < 0) {
            return "";
        }
        return String.join("\n", lines.subList(at + 1, end(lines, at))).strip();
    }

    /**
     * The body with the section's text replaced by {@code text}; a missing section is added in front of the first of
     * {@code before} the body has, else in front of the History, else at the end.
     */
    public static String replace(String body, String heading, String text, List<String> before) {
        var lines = lines(body);
        var section = new ArrayList<String>();
        section.add(heading);
        section.add("");
        if (!text.isBlank()) {
            text.strip().lines().forEach(section::add);
            section.add("");
        }
        int at = lines.indexOf(heading);
        if (at >= 0) {
            int end = end(lines, at);
            var out = new ArrayList<>(lines.subList(0, at));
            out.addAll(section);
            out.addAll(lines.subList(end, lines.size()));
            return joined(out);
        }
        return insert(lines, section, before);
    }

    /**
     * The body with a whole section, heading included, put in front of the first of {@code before} the body has,
     * else in front of the History, else at the end.
     */
    public static String insert(String body, String heading, List<String> sectionLines, List<String> before) {
        var section = new ArrayList<String>();
        section.add(heading);
        section.add("");
        section.addAll(sectionLines);
        section.add("");
        return insert(lines(body), section, before);
    }

    /** The body with {@code added} lines at the end of the section's text; a missing section is added. */
    public static String append(String body, String heading, List<String> added, List<String> before) {
        if (added.isEmpty()) {
            return body;
        }
        var lines = lines(body);
        int at = lines.indexOf(heading);
        if (at < 0) {
            return insert(body, heading, added, before);
        }
        int end = end(lines, at);
        int last = end;
        while (last > at + 1 && lines.get(last - 1).isBlank()) {
            last--;
        }
        var out = new ArrayList<>(lines.subList(0, last));
        if (last == at + 1) {
            out.add("");
        } else if (!lines.get(last - 1).startsWith("- ")) {
            out.add("");
        }
        out.addAll(added);
        out.add("");
        out.addAll(lines.subList(end, lines.size()));
        return joined(out);
    }

    /** The body with {@code added} lines right below the heading, or in front of the History when it is missing. */
    public static String prepend(String body, String heading, List<String> added) {
        if (added.isEmpty()) {
            return body;
        }
        var lines = lines(body);
        int at = lines.indexOf(heading);
        var block = new ArrayList<>(added);
        block.add("");
        if (at < 0) {
            int history = lines.indexOf(HISTORY);
            int to = history < 0 ? lines.size() : history;
            var out = new ArrayList<>(lines.subList(0, to));
            if (!out.isEmpty() && !out.get(out.size() - 1).isBlank()) {
                out.add("");
            }
            out.addAll(block);
            out.addAll(lines.subList(to, lines.size()));
            return joined(out);
        }
        var out = new ArrayList<>(lines.subList(0, at + 1));
        out.add("");
        out.addAll(block);
        int rest = at + 1;
        while (rest < lines.size() && lines.get(rest).isBlank()) {
            rest++;
        }
        out.addAll(lines.subList(rest, lines.size()));
        return joined(out);
    }

    private static String insert(List<String> lines, List<String> section, List<String> before) {
        int to = -1;
        for (var heading : before) {
            to = lines.indexOf(heading);
            if (to >= 0) {
                break;
            }
        }
        if (to < 0) {
            to = lines.indexOf(HISTORY);
        }
        if (to < 0) {
            to = lines.size();
            while (to > 0 && lines.get(to - 1).isBlank()) {
                to--;
            }
        }
        var out = new ArrayList<>(lines.subList(0, to));
        if (!out.isEmpty() && !out.get(out.size() - 1).isBlank()) {
            out.add("");
        }
        out.addAll(section);
        out.addAll(lines.subList(to, lines.size()));
        return joined(out);
    }

    /** The index of the line ending the section that starts at {@code at}: the next {@code ## } heading or the end. */
    private static int end(List<String> lines, int at) {
        for (int i = at + 1; i < lines.size(); i++) {
            if (lines.get(i).startsWith("## ")) {
                return i;
            }
        }
        return lines.size();
    }

    private static List<String> lines(String body) {
        return body.isEmpty() ? new ArrayList<>() : new ArrayList<>(body.lines().toList());
    }

    /** The lines as a body: no blank lines at the end, one newline. */
    private static String joined(List<String> lines) {
        int to = lines.size();
        while (to > 0 && lines.get(to - 1).isBlank()) {
            to--;
        }
        return to == 0 ? "" : String.join("\n", lines.subList(0, to)) + "\n";
    }
}
