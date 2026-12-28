package com.gft.tsbo.agenttools.promptrunner.adapter.roadmap;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.promptrunner.port.Roadmap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** {@link Roadmap} on {@code at-roadmap}, called in this JVM. */
public final class AtRoadmapRoadmap implements Roadmap {

    private static final String AT_ROADMAP = "at-roadmap";
    private static final String MAP = "map";

    private final InvocationContext context;

    public AtRoadmapRoadmap(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Frontier frontier(String map) {
        Map<String, Object> parameters = map == null ? Map.of() : Map.of(MAP, List.of(map));
        return switch (context.callOrStop(AT_ROADMAP, "frontier", parameters, null)) {
            case Result.Ok ok -> {
                var body = (Map<?, ?>) ok.body();
                var tickets = new ArrayList<Takeable>();
                for (var group : maps(body.get("maps"))) {
                    for (var t : maps(group.get("tickets"))) {
                        tickets.add(new Takeable(text(t, "handle"), text(t, "title"), text(t, "driver"),
                                text(t, MAP)));
                    }
                }
                yield new Frontier(tickets, List.of(), List.of(), false, list(body.get("skipped")));
            }
            case Result.Stopped stopped -> stopped(stopped);
            case Result.Report report -> throw new IllegalStateException("at-roadmap frontier reports nothing.");
        };
    }

    private static Frontier stopped(Result.Stopped stopped) {
        var data = stopped.data() instanceof Map<?, ?> m ? m : Map.of();
        var skipped = list(data.get("skipped"));
        return switch (stopped.reason()) {
            case DONE -> new Frontier(List.of(), List.of(), List.of(), true, skipped);
            case BUSY -> new Frontier(List.of(), list(data.get("claimed")).stream().map(String::valueOf).toList(),
                    List.of(), false, skipped);
            case WAITING_FOR_HUMAN -> new Frontier(List.of(), List.of(), list(data.get("blocked")), false, skipped);
            default -> throw new IllegalStateException("at-roadmap frontier stopped with " + stopped.reason().slug()
                    + ".");
        };
    }

    @Override
    public Optional<Node> find(String handle) {
        var resolved = maps(((Map<?, ?>) call("resolve", Map.of("refs", List.of(handle)))).get("results")).get(0);
        if (resolved.get("missing") != null) {
            return Optional.empty();
        }
        boolean map = MAP.equals(resolved.get("type"));
        var state = switch (text(resolved, "status")) {
            case "open", "active" -> State.OPEN;
            case "claimed" -> State.CLAIMED;
            default -> State.CLOSED;
        };
        return Optional.of(new Node(text(resolved, "handle"), text(resolved, "title"), map, state,
                map || state != State.OPEN ? List.of() : dependsOn(handle)));
    }

    private List<String> dependsOn(String ticket) {
        var fields = (Map<?, ?>) ((Map<?, ?>) call("ticket.show", Map.of("ticket", ticket))).get("frontmatter");
        return maps(fields.get("refs")).stream().filter(r -> "depends-on".equals(r.get("rel")))
                .map(r -> r.get("handle") == null ? text(r, "id") : text(r, "handle")).toList();
    }

    @Override
    public List<Node> activeMaps() {
        var listed = (Map<?, ?>) call("list", Map.of("type", List.of(MAP), "filter", List.of("status = active")));
        return maps(listed.get("documents")).stream()
                .map(m -> new Node(text(m, "handle"), text(m, "title"), true, State.OPEN, List.of())).toList();
    }

    private Object call(String operation, Map<String, Object> parameters) {
        return context.call(AT_ROADMAP, operation, parameters, null);
    }

    private static List<Map<?, ?>> maps(Object value) {
        var maps = new ArrayList<Map<?, ?>>();
        list(value).forEach(item -> maps.add((Map<?, ?>) item));
        return maps;
    }

    private static List<Object> list(Object value) {
        return value instanceof List<?> list ? new ArrayList<>(list) : List.of();
    }

    private static String text(Map<?, ?> tree, String key) {
        return tree.get(key) == null ? null : String.valueOf(tree.get(key));
    }
}
