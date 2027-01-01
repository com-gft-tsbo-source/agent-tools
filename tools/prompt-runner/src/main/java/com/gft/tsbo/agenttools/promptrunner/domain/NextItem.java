package com.gft.tsbo.agenttools.promptrunner.domain;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * One item {@code next} shows: what is to be done next, or what waits for the human.
 *
 * @param handle a Group's key, as it has no Handle before it is created
 * @param driver {@code agent} or {@code human}
 * @param more   what only some items have: a Task's {@code stage}, a Blocker's id and ticket, a Dialogue,
 *               the {@code task-status} and the {@code waits-for} of one that waits, a Group's {@code plan}, the
 *               {@code ticket-status}, {@code amends} and {@code triage} (its Tasks) of a ticket to triage
 */
public record NextItem(Kind kind, String handle, String title, String driver, String reason,
                       Map<String, ?> more) {

    public static final String AGENT = "agent";
    public static final String HUMAN = "human";

    public enum Kind { TASK, TICKET, GROUP, PLAN, MAP }

    public NextItem(Kind kind, String handle, String title, String driver, String reason) {
        this(kind, handle, title, driver, reason, Map.of());
    }

    public boolean agentDriven() {
        return AGENT.equals(driver);
    }

    /** {@code {kind, handle, title, driver, reason, …more}}. */
    public Map<String, Object> toTree() {
        var tree = new LinkedHashMap<String, Object>();
        tree.put("kind", kind.name().toLowerCase(Locale.ROOT));
        tree.put("handle", handle);
        tree.put("title", title);
        tree.put("driver", driver);
        tree.put("reason", reason);
        tree.putAll(more);
        return tree;
    }
}
