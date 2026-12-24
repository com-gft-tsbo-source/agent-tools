package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.LinkDefinitions;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The {@code ## Sources} section of a Research Note, generated from its {@code sources} field on every write
 * (Sources after create): one line per source in the field's order, {@code N. <title>, <url>, `<path>`, accessed
 * <date>}. The section runs from its heading to the next {@code ##} heading or the end; a missing one is appended, before
 * the {@code ## History}, which stays last. The citations in the body are never touched.
 */
public final class SourcesSection {

    static final String TYPE = "research-note";
    static final String HEADING = "## Sources";

    private SourcesSection() {
    }

    /** The body as a write stores it: for a Research Note with its {@code ## Sources} generated, else as given. */
    public static String apply(Map<String, Object> frontmatter, String body) {
        if (!TYPE.equals(frontmatter.get("type"))) {
            return body;
        }
        var text = LinkDefinitions.strip(body);
        var lines = new ArrayList<>(List.of(text.split("\n", -1)));
        int heading = lines.indexOf(HEADING);
        var section = section(frontmatter.get("sources"));
        if (heading < 0) {
            // Before the History, which stays the last section (A History for at-doc's Documents).
            int at = lines.indexOf(History.HEADING);
            var out = String.join("\n", at < 0 ? lines : lines.subList(0, at)).stripTrailing();
            var history = at < 0 ? "" : "\n" + String.join("\n", lines.subList(at, lines.size())).stripTrailing() + "\n";
            return (out.isEmpty() ? "" : out + "\n\n") + String.join("\n", section) + "\n" + history;
        }
        int end = heading + 1;
        while (end < lines.size() && !lines.get(end).startsWith("## ")) {
            end++;
        }
        var out = new ArrayList<>(lines.subList(0, heading));
        out.addAll(section);
        if (end < lines.size()) {
            out.add("");
            out.addAll(lines.subList(end, lines.size()));
            return String.join("\n", out);
        }
        return String.join("\n", out) + "\n";
    }

    /** The heading, a blank line and the numbered lines, if any. */
    private static List<String> section(Object sources) {
        var out = new ArrayList<String>();
        out.add(HEADING);
        if (sources instanceof List<?> list && !list.isEmpty()) {
            out.add("");
            for (int i = 0; i < list.size(); i++) {
                out.add((i + 1) + ". " + line(list.get(i)));
            }
        }
        return out;
    }

    private static String line(Object raw) {
        var parts = new ArrayList<String>();
        if (raw instanceof Map<?, ?> source) {
            add(parts, source.get("title"), "%s");
            add(parts, source.get("url"), "%s");
            add(parts, source.get("path"), "`%s`");
            add(parts, source.get("accessed"), "accessed %s");
        }
        return String.join(", ", parts);
    }

    private static void add(List<String> parts, Object value, String format) {
        if (value != null && !String.valueOf(value).isBlank()) {
            parts.add(format.formatted(value));
        }
    }
}
