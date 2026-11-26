package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.usecase.Readiness;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The blocking edges of the roadmap store (The roadmap contract item 5; Detailing the roadmap store item 4): a
 * ticket is blocked by its {@code depends-on} targets, and for the cycle check a Map by its tickets, so a ticket
 * blocked by its own Map closes a cycle. The check is {@code common}'s {@link Readiness}.
 */
final class Blocking {

    /**
     * A ticket or Map as the cycle check sees it.
     *
     * @param map the Document ID of a ticket's Map, {@code null} for a Map
     */
    record Node(String id, String handle, String type, List<String> dependsOn, String map) {
    }

    private final Map<String, Node> nodes = new HashMap<>();

    /** The Maps and tickets of the index. */
    Blocking(DocumentIndex index) {
        for (var e : index.entries()) {
            var dependsOn = new ArrayList<String>();
            String map = null;
            for (var ref : RoadmapPolicy.refs(e.frontmatter())) {
                if (!(ref.get("id") instanceof String id)) {
                    continue;
                }
                var target = index.find(id).map(t -> t.id().toString()).orElse(id);
                if (RoadmapPolicy.DEPENDS_ON.equals(ref.get("rel"))) {
                    dependsOn.add(target);
                } else if (RoadmapPolicy.PART_OF.equals(ref.get("rel")) && map == null) {
                    map = target;
                }
            }
            put(new Node(e.id().toString(), e.handle().toString(), e.type(), dependsOn, map));
        }
    }

    /**
     * Puts the ticket as a write leaves it, then refuses it when one of its {@code depends-on} edges closes a cycle.
     *
     * @throws ToolException rejected (exit 5) naming the edge
     */
    void requireAcyclic(Node ticket) {
        put(ticket);
        cycle(ticket).ifPresent(cycle -> {
            throw new ToolException(Problem.rejected(cycle + ". Nothing was written."));
        });
    }

    /**
     * Puts a batch of Maps and tickets as an import leaves them, then names, per node, its first {@code depends-on}
     * edge that closes a cycle; a node without one is absent.
     */
    Map<String, String> cycles(List<Node> batch) {
        batch.forEach(this::put);
        var out = new LinkedHashMap<String, String>();
        for (var node : batch) {
            cycle(node).ifPresent(cycle -> out.put(node.id(), cycle));
        }
        return out;
    }

    private Optional<String> cycle(Node ticket) {
        var readiness = new Readiness<Node>(Node::id, this::blockingRefs, node -> false);
        for (var target : ticket.dependsOn()) {
            var node = nodes.get(target);
            if (node != null && readiness.closesCycle(ticket, node, nodes)) {
                return Optional.of("depends-on " + node.handle() + " would close a cycle: " + node.handle()
                        + (node.id().equals(ticket.id()) ? " is " + name(ticket) + " itself" : " already waits for "
                        + name(ticket) + (RoadmapPolicy.MAP.equals(node.type()) ? " (a Map waits for its tickets)"
                        : "")));
            }
        }
        return Optional.empty();
    }

    private static String name(Node ticket) {
        return ticket.handle() == null ? "the new ticket" : ticket.handle();
    }

    /** A ticket's {@code depends-on} targets; a Map's, then its tickets. */
    private List<String> blockingRefs(Node node) {
        var refs = new ArrayList<>(node.dependsOn());
        if (RoadmapPolicy.MAP.equals(node.type())) {
            nodes.values().stream().distinct().filter(n -> node.id().equals(n.map())).map(Node::id)
                    .forEach(refs::add);
        }
        return refs;
    }

    private void put(Node node) {
        var old = nodes.get(node.id());
        if (old != null && old.handle() != null) {
            nodes.remove(old.handle());
        }
        nodes.put(node.id(), node);
        if (node.handle() != null) {
            nodes.put(node.handle(), node);
        }
    }
}
