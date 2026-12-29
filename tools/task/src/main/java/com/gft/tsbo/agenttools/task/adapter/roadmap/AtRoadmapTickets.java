package com.gft.tsbo.agenttools.task.adapter.roadmap;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.port.Tickets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** {@link Tickets} through {@code at-roadmap}'s contract, called in-process (ADR 0008). */
public final class AtRoadmapTickets implements Tickets {

    static final String AT_ROADMAP = "at-roadmap";
    /** What the Handles and Document IDs of Maps start with. */
    private static final String MAP = "MAP-";
    static final Map<String, Object> DETAILS = Map.of("all", true, "filter", List.of("kind = detail"),
            "fields", "tasks");

    private final InvocationContext context;
    private Map<String, List<String>> byTask;

    public AtRoadmapTickets(InvocationContext context) {
        this.context = context;
    }

    @Override
    public String body(String ref) {
        var shown = Entry.map(ref.startsWith(MAP)
                ? context.call(AT_ROADMAP, "show", Map.of("map", ref), null)
                : context.call(AT_ROADMAP, "ticket.show", Map.of("ticket", ref), null));
        return Objects.toString(shown.get("body"), "");
    }

    /** One {@code list} per invocation, the Detail tickets by the Tasks they name. */
    @Override
    public List<String> details(String task) {
        if (byTask == null) {
            byTask = new HashMap<>();
            var found = Entry.maps(Entry.map(context.call(AT_ROADMAP, "list", DETAILS, null)).get("documents"));
            for (var d : found) {
                if (d.get("tasks") instanceof List<?> tasks) {
                    tasks.forEach(t -> byTask.computeIfAbsent(String.valueOf(t), k -> new ArrayList<>())
                            .add(String.valueOf(d.get("handle"))));
                }
            }
        }
        return byTask.getOrDefault(task, List.of());
    }
}
