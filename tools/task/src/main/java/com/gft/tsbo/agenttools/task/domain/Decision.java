package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A decision about a Task with its Decision Mark (Interaction Modes item 7): a Clarification, an entry of the section
 * {@code ## Clarifications} of the Task body (Clarifications in the Task file). The section is append-only and only
 * written by the Tool. An entry is a heading {@code ### C<n> — <instant> <stage> [<who>, <session>]}, the Stage left
 * out where the Task has none, and under it the paragraphs {@code **Question**}, {@code **Answer**}, {@code **Why**}
 * and {@code **Proposed**}, the last two only when given. The History has a pointer to it.
 *
 * <p>A decision recorded before the section existed is a {@code log} line of the History starting with
 * {@code decision [<who>, <session>]: }; it has no entry and no question. The Decisions of a {@link Dialogue} are
 * none.
 *
 * @param entry     {@code C<n>}, {@code ""} for an old line; every other part it lacks is {@code ""} as well
 * @param decidedBy {@link #USER} or {@link #AGENT}
 * @param session   {@link #GRILLING} or {@link #DETAILING}
 * @param reason    why it was decided so
 * @param proposed  the recommendation the human rejected
 */
public record Decision(String entry, String instant, String stage, String decidedBy, String session, String question,
                       String answer, String reason, String proposed) {

    /** The field of {@code show}, {@code progress} and the Prompt data. */
    public static final String FIELD = "decisions";
    public static final String SECTION = "## Clarifications";

    /** The human chose something other than the proposal. */
    public static final String USER = "user";
    public static final String AGENT = "agent";
    /** The session with the human. */
    public static final String GRILLING = "grilling";
    /** The session without the human, in which only the Agent decides. */
    public static final String DETAILING = "detailing";

    /** Who may have decided, in the order {@code progress} counts them. */
    public static final List<String> MARKS = List.of(USER, AGENT);

    private static final String MARK = "\\[(?:(user|agent), (grilling)|(agent), (detailing))]";
    private static final Pattern PREFIX = Pattern.compile("decision " + MARK + ": ");
    private static final Pattern POINTER = Pattern.compile("decision C\\d+ " + MARK);
    private static final Pattern ENTRY = Pattern.compile("### (C(\\d+)) — (\\S+)(?: ([^\\s\\[]+))? " + MARK);
    private static final Pattern PART = Pattern.compile("\\*\\*(Question|Answer|Why|Proposed)\\*\\*: ?(.*)");
    private static final Pattern LINE_BREAK = Pattern.compile("\\s*\\R\\s*");

    /**
     * A decision about to be recorded, each text one paragraph; {@code null} becomes {@code ""}.
     *
     * @param stage the Stage of the Task, {@code null} without one
     */
    public static Decision of(String instant, String stage, String decidedBy, String session, String question,
            String answer, String reason, String proposed) {
        return new Decision("", instant, stage == null ? "" : stage, decidedBy, session, paragraph(question),
                paragraph(answer), paragraph(reason), paragraph(proposed));
    }

    private static String paragraph(String text) {
        return text == null ? "" : LINE_BREAK.matcher(text.strip()).replaceAll(" ");
    }

    /** Whether the mark fits the session: the human decides nothing in a session without them. */
    public static boolean fits(String decidedBy, String session) {
        return !(USER.equals(decidedBy) && DETAILING.equals(session));
    }

    /** Whether a {@code log} line with this message would read as a decision or as the pointer to one. */
    public static boolean isDecision(String message) {
        String line = message.replace('\n', ' ');
        return PREFIX.matcher(line).lookingAt() || POINTER.matcher(line).lookingAt();
    }

    /** The decisions of a Task, oldest first: the old lines of its History, then the entries of its section. */
    public static List<Decision> all(String body) {
        var decisions = new ArrayList<Decision>();
        History.parsed(body).forEach(line -> ofLine(line).ifPresent(decisions::add));
        decisions.addAll(entries(TaskBody.of(body).clarifications()));
        return decisions;
    }

    /** This decision with the number the next entry of the Task gets. */
    public Decision next(String body) {
        int last = entries(TaskBody.of(body).clarifications()).stream()
                .mapToInt(d -> Integer.parseInt(d.entry.substring(1))).max().orElse(0);
        return new Decision("C" + (last + 1), instant, stage, decidedBy, session, question, answer, reason, proposed);
    }

    /** The body with this decision as the last entry of the section. */
    public String appendedTo(String body) {
        var parts = TaskBody.of(body);
        String section = parts.clarifications().isEmpty() ? SECTION : parts.clarifications();
        return parts.withClarifications(section + "\n\n" + text()).over(body);
    }

    /** The message of the History line that points to the entry. */
    public String pointer() {
        return "decision " + entry + " " + mark();
    }

    private String mark() {
        return "[" + decidedBy + ", " + session + "]";
    }

    private String text() {
        var text = new StringBuilder("### " + entry + " — " + instant + " " + (stage.isEmpty() ? "" : stage + " ")
                + mark());
        part(text, "Question", question);
        part(text, "Answer", answer);
        part(text, "Why", reason);
        part(text, "Proposed", proposed);
        return text.toString();
    }

    private static void part(StringBuilder text, String name, String value) {
        if (!value.isEmpty()) {
            text.append("\n\n**").append(name).append("**: ").append(value);
        }
    }

    private static List<Decision> entries(String section) {
        var decisions = new ArrayList<Decision>();
        Decision current = null;
        for (var line : section.split("\n")) {
            var heading = ENTRY.matcher(line.stripTrailing());
            var part = PART.matcher(line.stripTrailing());
            if (heading.matches()) {
                if (current != null) {
                    decisions.add(current);
                }
                boolean grilled = heading.group(5) != null;
                current = new Decision(heading.group(1), heading.group(3),
                        heading.group(4) == null ? "" : heading.group(4), heading.group(grilled ? 5 : 7),
                        heading.group(grilled ? 6 : 8), "", "", "", "");
            } else if (current != null && part.matches()) {
                current = current.with(part.group(1), part.group(2));
            }
        }
        if (current != null) {
            decisions.add(current);
        }
        return decisions;
    }

    private Decision with(String part, String value) {
        return new Decision(entry, instant, stage, decidedBy, session, "Question".equals(part) ? value : question,
                "Answer".equals(part) ? value : answer, "Why".equals(part) ? value : reason,
                "Proposed".equals(part) ? value : proposed);
    }

    private static Optional<Decision> ofLine(History.Entry line) {
        if (!Operations.LOG.name().equals(line.operation())) {
            return Optional.empty();
        }
        var prefix = PREFIX.matcher(line.text());
        if (!prefix.lookingAt()) {
            return Optional.empty();
        }
        boolean grilled = prefix.group(1) != null;
        return Optional.of(new Decision("", line.instant(), "", prefix.group(grilled ? 1 : 3),
                prefix.group(grilled ? 2 : 4), "", line.text().substring(prefix.end()), "", ""));
    }

    /** As {@code show} and the Prompt data carry it: every key present, so that a template may read each. */
    public Map<String, Object> toMap() {
        return Entry.ordered("entry", entry, "instant", instant, "stage", stage, "decided-by", decidedBy,
                "session", session, "question", question, "answer", answer, "reason", reason, "proposed", proposed);
    }
}
