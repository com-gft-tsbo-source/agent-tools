package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The parts of a Task body above its History: the description, the {@link Decision#SECTION Clarifications} and the
 * {@link Dialogue} section, in this order. Only the description is the Task's own text; the sections are append-only
 * and kept when it changes (Clarifications in the Task file item 1).
 *
 * @param description    ends in a newline unless empty
 * @param clarifications from its heading, or empty
 * @param dialogue       from its heading, or empty
 */
public record TaskBody(String description, String clarifications, String dialogue) {

    private static final Pattern CLARIFICATION = Pattern.compile("### C\\d+ — .*");

    public static TaskBody of(String body) {
        String top = History.description(body);
        int at = dialogueAt(top);
        String above = at < 0 ? top : closed(top.substring(0, at));
        int from = clarificationsAt(above);
        return new TaskBody(from < 0 ? above : closed(above.substring(0, from)),
                from < 0 ? "" : above.substring(from).stripTrailing(),
                at < 0 ? "" : top.substring(at).stripTrailing());
    }

    /** What renders as the Task's description. */
    public static String description(String body) {
        return of(body).description();
    }

    /** A new description above the sections and the History, which are kept verbatim. */
    public static String withDescription(String body, String description) {
        var parts = of(body);
        return new TaskBody(description, parts.clarifications, parts.dialogue).over(body);
    }

    /** Whether a description would be read as holding the Clarifications: their heading, then one of an entry. */
    public static boolean readsAsClarifications(String description) {
        return clarificationsAt(description) >= 0;
    }

    TaskBody withClarifications(String section) {
        return new TaskBody(description, section, dialogue);
    }

    TaskBody withDialogue(String section) {
        return new TaskBody(description, clarifications, section);
    }

    /** These parts above the History of {@code body}. */
    String over(String body) {
        var sections = Stream.of(clarifications, dialogue).filter(s -> !s.isEmpty()).toList();
        if (sections.isEmpty()) {
            return History.withDescription(body, description);
        }
        var parts = description.isBlank() ? sections
                : Stream.concat(Stream.of(description.stripTrailing()), sections.stream()).toList();
        return History.withDescription(body, String.join("\n\n", parts));
    }

    private static String closed(String description) {
        String text = description.stripTrailing();
        return text.isEmpty() ? "" : text + "\n";
    }

    private static int dialogueAt(String top) {
        String heading = Dialogue.HEADING;
        if (top.startsWith(heading + "\n") || top.strip().equals(heading)) {
            return 0;
        }
        int at = top.lastIndexOf("\n" + heading + "\n");
        if (at < 0 && top.stripTrailing().endsWith("\n" + heading)) {
            at = top.stripTrailing().length() - heading.length() - 1;
        }
        return at < 0 ? -1 : at + 1;
    }

    /**
     * Where the last heading of the Clarifications starts that the heading of an entry follows, blank lines aside, or
     * -1; any other such line belongs to the description.
     */
    private static int clarificationsAt(String text) {
        int found = -1;
        int heading = -1;
        int at = 0;
        for (var line : List.of(text.split("\n", -1))) {
            String l = line.stripTrailing();
            if (l.equals(Decision.SECTION)) {
                heading = at;
            } else if (!l.isEmpty()) {
                if (heading >= 0 && CLARIFICATION.matcher(l).matches()) {
                    found = heading;
                }
                heading = -1;
            }
            at += line.length() + 1;
        }
        return found;
    }
}
