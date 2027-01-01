package com.gft.tsbo.agenttools.task.adapter.roadmap;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.port.Tickets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** {@link Tickets} through {@code at-roadmap}'s contract, called in-process (ADR 0008). */
public final class AtRoadmapTickets implements Tickets {

    static final String AT_ROADMAP = "at-roadmap";
    /** What the Handles and Document IDs of Maps start with. */
    private static final String MAP = "MAP-";
    private static final String HANDLE = "handle";
    /** Every ticket with what the Task List reads of it, from the index alone. */
    static final Map<String, Object> TICKETS = Map.of("all", true, "type", List.of("ticket"),
            "fields", "refs,revision,resolved,tasks,kind");

    private final InvocationContext context;
    private List<Map<String, Object>> listed;
    private Map<String, List<String>> byTask;
    private List<Amending> amending;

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

    @Override
    public List<String> details(String task) {
        if (byTask == null) {
            byTask = new HashMap<>();
            for (var d : listed()) {
                if ("detail".equals(d.get("kind")) && d.get("tasks") instanceof List<?> tasks) {
                    tasks.forEach(t -> byTask.computeIfAbsent(String.valueOf(t), k -> new ArrayList<>())
                            .add(text(d, HANDLE)));
                }
            }
        }
        return byTask.getOrDefault(task, List.of());
    }

    @Override
    public List<Amending> amending() {
        if (amending == null) {
            var handles = new HashMap<String, String>();
            listed().forEach(t -> handles.put(text(t, "id"), text(t, HANDLE)));
            amending = listed().stream().map(t -> amending(t, handles)).filter(t -> !t.amends().isEmpty()).toList();
        }
        return amending;
    }

    private static Amending amending(Map<String, Object> ticket, Map<String, String> handles) {
        var amends = Entry.maps(ticket.get("refs")).stream().filter(r -> "amends".equals(r.get("rel")))
                .map(r -> text(r, "id")).map(id -> handles.getOrDefault(id, id)).distinct().toList();
        return new Amending(text(ticket, "id"), text(ticket, HANDLE), text(ticket, "title"), text(ticket, "path"),
                text(ticket, "status"), ticket.get("revision") instanceof Number n ? n.longValue() : 0,
                ticket.get("resolved") == null ? null : text(ticket, "resolved"), amends);
    }

    @Override
    public Optional<String> path(String ticket) {
        return listed().stream().filter(t -> ticket.equals(t.get(HANDLE))).findFirst().map(t -> text(t, "path"));
    }

    /** One {@code list} per invocation. */
    private List<Map<String, Object>> listed() {
        if (listed == null) {
            listed = Entry.maps(Entry.map(context.call(AT_ROADMAP, "list", TICKETS, null)).get("documents"));
        }
        return listed;
    }

    private static String text(Map<String, Object> tree, String key) {
        return String.valueOf(tree.get(key));
    }
}
