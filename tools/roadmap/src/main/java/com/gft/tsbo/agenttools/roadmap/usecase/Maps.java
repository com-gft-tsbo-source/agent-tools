package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.usecase.BodySkeletons;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.common.usecase.Documents;
import com.gft.tsbo.agenttools.roadmap.domain.Operations;
import com.gft.tsbo.agenttools.roadmap.domain.Sections;
import com.gft.tsbo.agenttools.roadmap.domain.TicketKind;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Maps (The roadmap contract item 6; Detailing the roadmap store items 8, 11 and 12): {@code create} and
 * {@code update} keep the hand-kept sections, {@code show} adds what the tickets decided, without storing it, and the
 * Detail tickets per Task (An uninterrupted Task List item 4).
 */
public final class Maps {

    /** What {@code create} takes. */
    public record NewMap(String title, String destination, String notes) {
    }

    /** The fields {@code update} changes, each with its section; {@code title} has none. */
    private static final Map<String, String> SECTIONS = sections();

    private final Writes writes;
    private final Path directory;
    private final BodySkeletons skeletons;

    /** @param directory where Maps go, {@code <ws>/roadmap/map} */
    public Maps(Writes writes, Path directory, BodySkeletons skeletons) {
        this.writes = writes;
        this.directory = directory;
        this.skeletons = skeletons;
    }

    private static Map<String, String> sections() {
        var sections = new LinkedHashMap<String, String>();
        sections.put("destination", RoadmapPolicy.DESTINATION);
        sections.put("notes", RoadmapPolicy.NOTES);
        sections.put("not-yet-specified", RoadmapPolicy.NOT_YET_SPECIFIED);
        sections.put("out-of-scope", RoadmapPolicy.OUT_OF_SCOPE);
        return sections;
    }

    /**
     * An {@code active} Map with its skeleton, Destination and Notes filled in.
     *
     * @throws ToolException usage (exit 2) for an empty Destination
     */
    public Map<String, Object> create(NewMap map) {
        if (map.destination() == null || map.destination().isBlank()) {
            throw ToolException.usage("A Map has a Destination: give --destination.");
        }
        var body = skeletons.render(RoadmapPolicy.MAP, map.title());
        body = section(body, RoadmapPolicy.DESTINATION, map.destination());
        if (map.notes() != null) {
            body = section(body, RoadmapPolicy.NOTES, map.notes());
        }
        body = History.append(body, writes.now(), 1L, writes.author(), null, Operations.CREATE, "created");
        var created = writes.store().create(new NewDocument(RoadmapPolicy.MAP, map.title(), "active",
                writes.author(), null, List.of(), Map.of(), body, directory));
        return writes.written(created);
    }

    /**
     * Replaces the title and the sections given, keeping the others and the History.
     *
     * @throws ToolException usage (exit 2) for a ticket or a field update does not change, rejected (exit 5) for a
     *                       reached Map or hand edits of Tool fields, conflict (exit 4) on a stale revision
     */
    public Map<String, Object> update(String idOrHandle, long revision, Map<String, Object> changes) {
        var changeable = new HashSet<>(SECTIONS.keySet());
        changeable.add("title");
        Writes.requireChangeable(changes, changeable, "update");
        var stored = writes.read(idOrHandle, RoadmapPolicy.MAP, "update", "ticket update");
        writes.refuseToolFieldEdits(stored);
        if (RoadmapPolicy.frozen(stored.document().frontmatter())) {
            throw new ToolException(Problem.rejected(stored.entry().handle() + " is reached and stays as it is; "
                    + "open fog in a new Map."));
        }
        var changed = new ArrayList<String>();
        if (changes.containsKey("title")) {
            changed.add("title");
        }
        SECTIONS.keySet().stream().filter(changes::containsKey).forEach(changed::add);
        var run = stored.document().frontmatter().get("run") instanceof String r ? r : null;
        var updated = writes.store().update(stored.entry().handle().toString(), revision, document -> {
            var fm = new LinkedHashMap<>(document.frontmatter());
            var body = document.body();
            if (changes.get("title") instanceof String title) {
                body = retitled(body, String.valueOf(fm.get("title")), title);
                fm.put("title", title);
            }
            for (var field : SECTIONS.keySet()) {
                if (changes.get(field) instanceof String text) {
                    body = section(body, SECTIONS.get(field), text);
                }
            }
            body = History.append(body, writes.now(), revision + 1, writes.author(), run, null, null,
                    Operations.UPDATE, changed, "updated");
            return new Document(fm, body);
        });
        return writes.written(updated);
    }

    /**
     * The Map with {@code ## Decisions so far} before Not yet specified, {@code ## Details} after it when the Map has
     * Detail tickets, and the out-of-scope tickets appended to Out of scope. A Detail ticket appears only under
     * Details, once per Task it names, whatever its status.
     *
     * @throws ToolException not found (exit 3), usage (exit 2) for a ticket
     */
    public Documents.Found show(Documents documents, String idOrHandle) {
        var map = writes.read(idOrHandle, RoadmapPolicy.MAP, "show", "ticket show").entry();
        var found = documents.show(RoadmapScope.SCOPE, map.id().toString());
        var tickets = writes.store().index().entries().stream()
                .filter(e -> RoadmapPolicy.TICKET.equals(e.type()) && partOf(e, map))
                .sorted(Comparator.comparing(Entry::handle)).toList();
        var decisions = new ArrayList<String>();
        var ruledOut = new ArrayList<String>();
        var details = new TreeMap<String, List<String>>();
        for (var ticket : tickets) {
            var fm = ticket.frontmatter();
            var title = "[" + fm.get("title") + "](" + RoadmapScope.link(map.path(), ticket.path()) + ")";
            var link = "- " + title;
            if (TicketKind.DETAIL.equals(fm.get("kind"))) {
                var line = "  - " + ticket.handle() + " " + title + ": " + fm.get("status");
                if (fm.get(RoadmapPolicy.TASKS) instanceof List<?> tasks) {
                    tasks.forEach(task -> details.computeIfAbsent(String.valueOf(task), k -> new ArrayList<>())
                            .add(line));
                }
            } else if ("resolved".equals(fm.get("status"))) {
                decisions.add(link
                        + ("agent".equals(fm.get(RoadmapPolicy.DECIDED_BY)) ? " (decided by the Agent)" : "")
                        + (fm.get("gist") instanceof String gist ? ": " + gist : ""));
            } else if ("out-of-scope".equals(fm.get("status"))) {
                var why = fm.get("gist") instanceof String gist ? gist : fm.get("reason");
                ruledOut.add(link + (why == null ? "" : ": " + why));
            }
        }
        var body = String.valueOf(found.body().get("body"));
        body = Sections.insert(body, RoadmapPolicy.DECISIONS, decisions, List.of(RoadmapPolicy.NOT_YET_SPECIFIED,
                RoadmapPolicy.OUT_OF_SCOPE));
        var detailLines = new ArrayList<String>();
        details.forEach((task, lines) -> {
            detailLines.add("- " + task);
            detailLines.addAll(lines);
        });
        body = Sections.append(body, RoadmapPolicy.DETAILS_SECTION, detailLines,
                List.of(RoadmapPolicy.NOT_YET_SPECIFIED, RoadmapPolicy.OUT_OF_SCOPE));
        body = Sections.append(body, RoadmapPolicy.OUT_OF_SCOPE, ruledOut, List.of());
        var result = new LinkedHashMap<>(found.body());
        result.put("body", body);
        return new Documents.Found(result, found.objects());
    }

    private static boolean partOf(Entry ticket, Entry map) {
        var refs = RoadmapPolicy.refs(ticket.frontmatter());
        return !refs.isEmpty() && RoadmapPolicy.PART_OF.equals(refs.get(0).get("rel"))
                && Set.of(map.id().toString(), map.handle().toString()).contains(refs.get(0).get("id"));
    }

    /** The body with the section's text replaced; a missing one goes in front of the sections after it. */
    private static String section(String body, String heading, String text) {
        var order = RoadmapPolicy.MAP_SECTIONS;
        int at = order.indexOf(heading);
        return Sections.replace(body, heading, text, order.subList(at + 1, order.size()));
    }

    /** The body with its first line {@code # <old>} renamed; any other body as it is. */
    static String retitled(String body, String old, String title) {
        var heading = "# " + old;
        if (body.equals(heading) || body.startsWith(heading + "\n")) {
            return "# " + title + body.substring(heading.length());
        }
        return body;
    }
}
