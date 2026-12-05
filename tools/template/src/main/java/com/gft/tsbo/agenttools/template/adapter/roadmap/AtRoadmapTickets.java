package com.gft.tsbo.agenttools.template.adapter.roadmap;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.template.port.Tickets;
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
    public Ticket ticket(String ref) {
        var shown = map(context.call(AT_ROADMAP, "ticket.show", Map.of("ticket", ref), null));
        var driver = shown.get("driver") instanceof String d ? d : null;
        return new Ticket(map(shown.get("frontmatter")), driver, Objects.toString(shown.get("body"), ""));
    }

    @Override
    public RoadmapMap map(String ref) {
        var frontmatter = map(map(context.call(AT_ROADMAP, "show", Map.of("map", ref), null)).get("frontmatter"));
        return new RoadmapMap(Objects.toString(frontmatter.get("handle"), ref),
                Objects.toString(frontmatter.get("title"), ""));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object raw) {
        return raw instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }
}
