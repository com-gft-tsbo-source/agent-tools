package com.gft.tsbo.agenttools.task.adapter.roadmap;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.port.Tickets;
import java.util.Map;
import java.util.Objects;

/** {@link Tickets} through {@code at-roadmap}'s contract, called in-process (ADR 0008). */
public final class AtRoadmapTickets implements Tickets {

    static final String AT_ROADMAP = "at-roadmap";

    private final InvocationContext context;

    public AtRoadmapTickets(InvocationContext context) {
        this.context = context;
    }

    @Override
    public String body(String ref) {
        var shown = Entry.map(context.call(AT_ROADMAP, "ticket.show", Map.of("ticket", ref), null));
        return Objects.toString(shown.get("body"), "");
    }
}
