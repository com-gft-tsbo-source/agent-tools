package com.gft.tsbo.agenttools.wayfinder.domain;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/** The body of a wayfinder ticket: its {@code ## Question}, and its {@code ## Resolution} once closed. */
public final class TicketBody {

    private static final String RESOLUTION = "## Resolution";

    private TicketBody() {
    }

    public static boolean hasResolution(String body) {
        return Markdown.lines(body).stream().anyMatch(l -> l.strip().equals(RESOLUTION));
    }

    /** The body with {@code # <title>} in front, unless it starts with an H1 already. */
    public static String withTitle(String body, String title) {
        var text = Markdown.strip(Markdown.lines(body));
        return text.startsWith("# ") ? text + "\n" : "# " + title + "\n\n" + text + "\n";
    }

    /**
     * The tickets amending this one: each linked before the first colon of an {@code Amended by} blockquote line (bold
     * allowed) at the top of the Resolution. A line naming its amendment only in prose names none.
     *
     * @param ticket the key of the chart's ticket a link destination names, if it names one
     */
    public static Set<String> amendedBy(String body, Function<String, Optional<String>> ticket) {
        var out = new LinkedHashSet<String>();
        var lines = Markdown.lines(body);
        int i = 0;
        while (i < lines.size() && !lines.get(i).strip().equals(RESOLUTION)) {
            i++;
        }
        for (i++; i < lines.size(); i++) {
            var line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            if (!line.startsWith(">")) {
                break;
            }
            var text = line.replaceFirst("^>\\s?", "").strip();
            var unbold = text.startsWith("**") ? text.substring(2) : text;
            if (unbold.startsWith("Amended by")) {
                for (var link : Markdown.links(lead(text))) {
                    ticket.apply(link).ifPresent(out::add);
                }
            }
        }
        return out;
    }

    /** The text before the first colon outside a link. */
    private static String lead(String text) {
        int depth = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[' || c == '(') {
                depth++;
            } else if ((c == ']' || c == ')') && depth > 0) {
                depth--;
            } else if (c == ':' && depth == 0) {
                return text.substring(0, i);
            }
        }
        return text;
    }
}
