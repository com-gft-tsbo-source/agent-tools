package com.gft.tsbo.agenttools.promptrunner.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import java.util.List;

/**
 * A ticket as a Run sees it.
 *
 * @param kind   {@code research}, {@code grilling}, …; the role of its Runs
 * @param driver {@code agent} or {@code human}
 */
public record TicketTarget(String handle, String id, long revision, String kind, String driver,
                           List<History.Entry> history) {

    private static final String AGENT = "agent";
    private static final String DETAIL = "detail";

    public TicketTarget {
        history = List.copyOf(history);
    }

    /** Whether a Run of it needs the human in the session. */
    public boolean humanDriven() {
        return !AGENT.equals(driver);
    }

    /** A Detail ticket records a Detailing and has no Prompt. */
    public boolean detail() {
        return DETAIL.equals(kind);
    }
}
