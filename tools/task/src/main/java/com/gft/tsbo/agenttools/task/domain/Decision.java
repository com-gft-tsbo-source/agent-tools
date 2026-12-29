package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A decision recorded in a Task with its Decision Mark: a {@code log} line of the History whose message starts with
 * the prefix {@code decision [<who>, <session>]: } (Interaction Modes item 7, Interaction Modes in the Tools item 8).
 * The Decisions of a {@link Dialogue} are none.
 *
 * @param decidedBy {@link #USER} or {@link #AGENT}
 * @param session   {@link #GRILLING} or {@link #DETAILING}
 * @param text      the decision, without the prefix
 */
public record Decision(String decidedBy, String session, String text, String instant) {

    /** The field of {@code show}, {@code progress} and the Prompt data. */
    public static final String FIELD = "decisions";

    /** The human chose something other than the proposal. */
    public static final String USER = "user";
    public static final String AGENT = "agent";
    /** The session with the human. */
    public static final String GRILLING = "grilling";
    /** The session without the human, in which only the Agent decides. */
    public static final String DETAILING = "detailing";

    /** Who may have decided, in the order {@code progress} counts them. */
    public static final List<String> MARKS = List.of(USER, AGENT);

    private static final Pattern PREFIX = Pattern.compile(
            "decision \\[(?:(user|agent), (grilling)|(agent), (detailing))]: ");

    /** Whether the mark fits the session: the human decides nothing in a session without them. */
    public static boolean fits(String decidedBy, String session) {
        return !(USER.equals(decidedBy) && DETAILING.equals(session));
    }

    /** The message of the History line that records the decision. */
    public static String message(String decidedBy, String session, String text) {
        return "decision [" + decidedBy + ", " + session + "]: " + text;
    }

    /** Whether a {@code log} line with this message would read as a decision. */
    public static boolean isDecision(String message) {
        return PREFIX.matcher(message.replace('\n', ' ')).lookingAt();
    }

    /** The decisions of a Task, oldest first, over its whole History. */
    public static List<Decision> of(String body) {
        return History.parsed(body).stream().map(Decision::of).flatMap(Optional::stream).toList();
    }

    private static Optional<Decision> of(History.Entry line) {
        if (!Operations.LOG.name().equals(line.operation())) {
            return Optional.empty();
        }
        var prefix = PREFIX.matcher(line.text());
        if (!prefix.lookingAt()) {
            return Optional.empty();
        }
        boolean grilled = prefix.group(1) != null;
        return Optional.of(new Decision(prefix.group(grilled ? 1 : 3), prefix.group(grilled ? 2 : 4),
                line.text().substring(prefix.end()), line.instant()));
    }

    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("decided-by", decidedBy);
        map.put("session", session);
        map.put("text", text);
        map.put("instant", instant);
        return map;
    }
}
