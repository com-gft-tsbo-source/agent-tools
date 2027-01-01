package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * The other tickets that amend the same ones as an undecided ticket (Open tickets that amend a Task's inputs item 13):
 * undecided themselves, or resolved since the ticket was created. They stop nothing.
 */
final class SharedAmendments {

    static final String FIELD = "also-amending";

    private final List<Entry> amending;
    private final Map<String, String> handles = new HashMap<>();

    SharedAmendments(Collection<Entry> entries) {
        entries.forEach(e -> handles.put(e.id().toString(), e.handle().toString()));
        amending = entries.stream().filter(e -> RoadmapPolicy.TICKET.equals(e.type()) && !amended(e).isEmpty())
                .sorted(Comparator.comparing(Entry::handle)).toList();
    }

    /** {@code response} with {@code also-amending} added when there is any for the ticket. */
    void addTo(Map<String, Object> response, Entry ticket) {
        var others = of(ticket);
        if (!others.isEmpty()) {
            response.put(FIELD, others);
        }
    }

    /** {@code [{handle, title, status, amends}]} in Handle order, {@code amends} holding the shared targets. */
    private List<Map<String, Object>> of(Entry ticket) {
        var mine = amended(ticket);
        if (mine.isEmpty() || !undecided(ticket)) {
            return List.of();
        }
        var out = new ArrayList<Map<String, Object>>();
        for (var other : amending) {
            if (other.id().equals(ticket.id()) || !undecided(other) && !decidedSince(other, ticket)) {
                continue;
            }
            var shared = amended(other);
            shared.retainAll(mine);
            if (!shared.isEmpty()) {
                var item = new LinkedHashMap<String, Object>();
                item.put("handle", other.handle().toString());
                item.put("title", other.frontmatter().get("title"));
                item.put("status", other.frontmatter().get("status"));
                item.put("amends", List.copyOf(shared));
                out.add(item);
            }
        }
        return out;
    }

    /** The Handles of the tickets it amends; a ref may hold a Document ID or a Handle. */
    private TreeSet<String> amended(Entry ticket) {
        var targets = new TreeSet<String>();
        RoadmapPolicy.refs(ticket.frontmatter()).stream().filter(r -> RoadmapPolicy.AMENDS.equals(r.get("rel")))
                .map(r -> String.valueOf(r.get("id"))).forEach(id -> targets.add(handles.getOrDefault(id, id)));
        return targets;
    }

    private static boolean undecided(Entry ticket) {
        return !RoadmapPolicy.CLOSED_TICKET.contains(String.valueOf(ticket.frontmatter().get("status")));
    }

    private static boolean decidedSince(Entry other, Entry ticket) {
        return "resolved".equals(other.frontmatter().get("status"))
                && other.frontmatter().get("resolved") instanceof String resolved
                && ticket.frontmatter().get("created") instanceof String created
                && !Instant.parse(resolved).isBefore(Instant.parse(created));
    }
}
