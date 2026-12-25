package com.gft.tsbo.agenttools.promptrunner.adapter.roadmap;

import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.promptrunner.domain.TicketTarget;
import com.gft.tsbo.agenttools.promptrunner.port.Tickets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;

/** {@link Tickets} on {@code at-roadmap}, called in this JVM. */
public final class AtRoadmapTickets implements Tickets {

    private static final String AT_ROADMAP = "at-roadmap";

    private final InvocationContext context;

    public AtRoadmapTickets(InvocationContext context) {
        this.context = context;
    }

    @Override
    public TicketTarget read(String ticket) {
        var shown = (Map<?, ?>) call("ticket.show", Map.of("ticket", ticket));
        var fields = (Map<?, ?>) shown.get("frontmatter");
        return new TicketTarget(String.valueOf(fields.get("handle")), String.valueOf(fields.get("id")),
                ((Number) fields.get("revision")).longValue(), String.valueOf(fields.get("kind")),
                String.valueOf(shown.get("driver")), History.parsed(String.valueOf(shown.get("body"))));
    }

    @Override
    public void claim(String ticket, long revision, String run, OptionalLong leaseMinutes) {
        var parameters = new LinkedHashMap<String, Object>();
        parameters.put("ticket", ticket);
        parameters.put("revision", revision);
        parameters.put("run", run);
        leaseMinutes.ifPresent(minutes -> parameters.put("lease-minutes", minutes));
        call("claim", parameters);
    }

    @Override
    public void release(String ticket, String run, String outcome, String reason) {
        call("release", Map.of("ticket", ticket, "run", run, "outcome", outcome, "reason", reason));
    }

    private Object call(String operation, Map<String, Object> parameters) {
        return context.call(AT_ROADMAP, operation, parameters, null);
    }
}
