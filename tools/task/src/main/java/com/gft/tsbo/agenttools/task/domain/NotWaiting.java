package com.gft.tsbo.agenttools.task.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The human's answer that a Task does not wait for an undecided ticket which amends one of its inputs, an item of the
 * Tool field {@code not-waiting} (Open tickets that amend a Task's inputs items 3 and 4). It lapses when what it was
 * given for changes: the ticket's question, the tickets it amends, or the Task's inputs among them.
 *
 * @param ticket   the ticket's Handle
 * @param revision the ticket's revision at the answer
 * @param amends   the tickets it amended then, by Handle
 * @param inputs   those of them the Task had as an input or named in its description
 */
public record NotWaiting(String ticket, long revision, List<String> amends, List<String> inputs, String reason) {

    public static final String FIELD = "not-waiting";

    public NotWaiting {
        amends = List.copyOf(amends);
        inputs = List.copyOf(inputs);
    }

    /** The answers in a Task's frontmatter. */
    public static List<NotWaiting> all(Map<String, Object> fm) {
        return Entry.maps(fm.get(FIELD)).stream().map(item -> new NotWaiting(String.valueOf(item.get("ticket")),
                item.get("revision") instanceof Number n ? n.longValue() : 0, strings(item.get("amends")),
                strings(item.get("inputs")), String.valueOf(item.get("reason")))).toList();
    }

    /** The Task's answer for a ticket, lapsed or not. */
    public static Optional<NotWaiting> of(Map<String, Object> fm, String ticket) {
        return all(fm).stream().filter(a -> a.ticket.equals(ticket)).findFirst();
    }

    /** Writes {@code answer} in place of the Task's answer for {@code ticket}; {@code null} only removes that one. */
    public static void put(Map<String, Object> fm, String ticket, NotWaiting answer) {
        var kept = new ArrayList<Object>();
        all(fm).stream().filter(a -> !a.ticket.equals(ticket)).forEach(a -> kept.add(a.toTree()));
        if (answer != null) {
            kept.add(answer.toTree());
        }
        if (kept.isEmpty()) {
            fm.remove(FIELD);
        } else {
            fm.put(FIELD, kept);
        }
    }

    /** Whether the answer covers what the ticket amends now, and the Task's inputs among them. */
    public boolean covers(List<String> amendsNow, List<String> inputsNow) {
        return amends.size() == amendsNow.size() && amends.containsAll(amendsNow) && inputs.containsAll(inputsNow);
    }

    private Map<String, Object> toTree() {
        return Entry.ordered("ticket", ticket, "revision", revision, "amends", amends, "inputs", inputs, "reason",
                reason);
    }

    private static List<String> strings(Object raw) {
        return raw instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
    }
}
