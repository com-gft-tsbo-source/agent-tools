package com.gft.tsbo.agenttools.wayfinder.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** The few Markdown shapes the wayfinder formats need: lines, fences, sections and inline links. */
final class Markdown {

    private static final Pattern FENCE = Pattern.compile("^ {0,3}(```|~~~)");
    private static final Pattern LINK = Pattern.compile("\\[[^\\]]*\\]\\(([^)\\s]+)[^)]*\\)");

    private Markdown() {
    }

    /** The lines of {@code text}, CRLF taken as LF. */
    static List<String> lines(String text) {
        return List.of(text.replace("\r\n", "\n").split("\n", -1));
    }

    static boolean isFence(String line) {
        return FENCE.matcher(line).find();
    }

    /** The lines joined, without blank lines before the first and after the last. */
    static String strip(List<String> lines) {
        int from = 0;
        int to = lines.size();
        while (from < to && lines.get(from).isBlank()) {
            from++;
        }
        while (to > from && lines.get(to - 1).isBlank()) {
            to--;
        }
        return String.join("\n", lines.subList(from, to));
    }

    /** The destinations of the inline links in {@code text}, in their order. */
    static List<String> links(String text) {
        var out = new ArrayList<String>();
        var m = LINK.matcher(text);
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }
}
