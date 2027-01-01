package com.gft.tsbo.agenttools.workspace.adapter.roadmap;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.workspace.adapter.Trees;
import com.gft.tsbo.agenttools.workspace.domain.Created;
import com.gft.tsbo.agenttools.workspace.domain.NewTicket;
import com.gft.tsbo.agenttools.workspace.port.Roadmap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** {@link Roadmap} on {@code at-roadmap}, called in this JVM. */
public final class AtRoadmapRoadmap implements Roadmap {

    private static final String AT_ROADMAP = "at-roadmap";

    private final InvocationContext context;

    public AtRoadmapRoadmap(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Created createMap(String title, String destination) {
        return Trees.created(context.call(AT_ROADMAP, "create", Map.of(),
                Map.of("title", title, "destination", destination)));
    }

    @Override
    public Created createTicket(NewTicket ticket) {
        var body = new LinkedHashMap<String, Object>();
        body.put("map", ticket.map());
        body.put("title", ticket.title());
        body.put("question", ticket.question());
        body.put("kind", ticket.agentDriven() ? "errand" : "grilling");
        if (ticket.agentDriven()) {
            body.put("driver", "agent");
        } else {
            // The first tickets of a Workspace have no decision to amend.
            body.put("amends-none", true);
        }
        body.put("template", ticket.template());
        body.put("ref", List.of("derives-from=" + ticket.brief()));
        if (ticket.blockedBy() != null) {
            body.put("blocked-by", List.of(ticket.blockedBy()));
        }
        return Trees.created(context.call(AT_ROADMAP, "ticket.create", Map.of(), body));
    }

    @Override
    public List<MapState> activeMaps() {
        var frontier = frontier();
        return list(Map.of("type", List.of("map"), "filter", List.of("status = active"))).stream().map(m -> {
            var handle = Trees.text(m, "handle");
            var statuses = list(Map.of("type", List.of("ticket"), "map", handle, "filter",
                    List.of("status = open or status = claimed"))).stream().map(t -> Trees.text(t, "status")).toList();
            int open = (int) statuses.stream().filter("open"::equals).count();
            return new MapState(handle, Trees.text(m, "title"), open, statuses.size() - open,
                    frontier.getOrDefault(handle, 0));
        }).toList();
    }

    /** The number of takeable tickets by Map; none when the frontier stops. */
    private Map<String, Integer> frontier() {
        var sizes = new HashMap<String, Integer>();
        if (context.callOrStop(AT_ROADMAP, "frontier", Map.of(), null) instanceof Result.Ok ok) {
            Trees.maps(((Map<?, ?>) ok.body()).get("maps"))
                    .forEach(m -> sizes.put(Trees.text(m, "handle"), Trees.maps(m.get("tickets")).size()));
        }
        return sizes;
    }

    private List<Map<?, ?>> list(Map<String, Object> parameters) {
        return Trees.maps(((Map<?, ?>) context.call(AT_ROADMAP, "list", parameters, null)).get("documents"));
    }
}
