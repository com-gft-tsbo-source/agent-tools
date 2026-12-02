package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Decision tickets (The roadmap contract items 3, 4, 7 and 8; Detailing the roadmap store items 6, 7, 9, 10 and
 * 19): {@code ticket create}, {@code ticket update} and {@code ticket show}. A ticket's refs are its Map
 * ({@code part-of}, first), what blocks it ({@code depends-on}), then the others.
 */
public final class Tickets {

    /** What {@code ticket create} takes; {@code blockedBy} and {@code ref} may be {@code null}. */
    public record NewTicket(String map, String kind, String title, String question, String driver,
                            List<String> blockedBy, List<String> ref) {

        public NewTicket {
            blockedBy = blockedBy == null ? List.of() : List.copyOf(blockedBy);
            ref = ref == null ? List.of() : List.copyOf(ref);
        }
    }

    /** The fields {@code ticket update} changes only while the ticket is open. */
    private static final List<String> OPEN_ONLY = List.of("title", "question", "map", "kind", "driver");
    /** The fields it changes while the ticket is open or claimed. */
    private static final List<String> UNTIL_RESOLVED = List.of("blocked-by", "ref");

    private final Writes writes;
    private final Path directory;
    private final BodySkeletons skeletons;

    /** @param directory where tickets go, {@code <ws>/roadmap/ticket} */
    public Tickets(Writes writes, Path directory, BodySkeletons skeletons) {
        this.writes = writes;
        this.directory = directory;
        this.skeletons = skeletons;
    }

    /**
     * An {@code open} ticket with its skeleton and Question, in an active Map.
     *
     * @throws ToolException usage (exit 2) for a malformed or reserved ref; rejected (exit 5) for a reached Map, a
     *                       driver that does not fit the kind, a blocking target that is no ticket or Map or closes
     *                       a cycle, a ref that does not resolve
     */
    public Map<String, Object> create(NewTicket ticket) {
        var map = writes.activeMap(ticket.map());
        TicketKind.driverProblem(ticket.kind(), ticket.driver()).ifPresent(p -> {
            throw new ToolException(Problem.rejected("The new ticket breaks the rules of its type: " + p
                    + ". Nothing was written."));
        });
        var blockers = writes.blockedBy(ticket.blockedBy());
        var others = writes.otherRefs(ticket.ref(), List.of());
        new Blocking(writes.store().index()).requireAcyclic(new Blocking.Node("new ticket", null,
                RoadmapPolicy.TICKET, ids(blockers), map.id().toString()));
        var refs = new ArrayList<Map<String, Object>>();
        refs.add(Writes.ref(map, RoadmapPolicy.PART_OF));
        blockers.forEach(b -> refs.add(Writes.ref(b, RoadmapPolicy.DEPENDS_ON)));
        refs.addAll(others);
        var fields = new LinkedHashMap<String, Object>();
        fields.put("kind", ticket.kind());
        if (ticket.driver() != null) {
            fields.put("driver", ticket.driver());
        }
        var body = skeletons.render(RoadmapPolicy.TICKET, ticket.title());
        body = Sections.replace(body, RoadmapPolicy.QUESTION, ticket.question(), List.of());
        body = History.append(body, writes.now(), 1L, writes.author(), null, Operations.TICKET_CREATE, "created");
        var created = writes.store().create(new NewDocument(RoadmapPolicy.TICKET, ticket.title(), "open",
                writes.author(), null, refs, fields, body, directory));
        return writes.written(created);
    }

    /**
     * Changes what the ticket's status allows.
     *
     * @throws ToolException usage (exit 2) for a Map, status, a field at-roadmap keeps or a malformed ref; rejected
     *                       (exit 5) for a frozen ticket, an open-only field on a claimed one, a reached target Map,
     *                       a driver that does not fit the kind, a blocking target that is no ticket or Map or
     *                       closes a cycle, a ref that does not resolve, hand edits of Tool fields; conflict (exit 4)
     *                       on a stale revision
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> update(String idOrHandle, long revision, Map<String, Object> changes) {
        var changeable = new ArrayList<>(OPEN_ONLY);
        changeable.addAll(UNTIL_RESOLVED);
        Writes.requireChangeable(changes, Set.copyOf(changeable), "ticket update");
        var stored = writes.read(idOrHandle, RoadmapPolicy.TICKET, "ticket update", "update");
        var handle = stored.entry().handle().toString();
        writes.refuseToolFieldEdits(stored);
        var fm = stored.document().frontmatter();
        var status = String.valueOf(fm.get("status"));
        if (RoadmapPolicy.frozen(fm)) {
            throw new ToolException(Problem.rejected(handle + " is " + status + " and stays as it is."));
        }
        var openOnly = OPEN_ONLY.stream().filter(changes::containsKey).toList();
        if (!openOnly.isEmpty() && !"open".equals(status)) {
            throw new ToolException(Problem.rejected(handle + " is " + status + "; " + openOnly
                    + " change only while it is open."));
        }
        var refs = RoadmapPolicy.refs(fm);
        var partOf = changes.get("map") instanceof String target
                ? Writes.ref(writes.activeMap(target), RoadmapPolicy.PART_OF)
                : refs.stream().filter(r -> RoadmapPolicy.PART_OF.equals(r.get("rel"))).findFirst().orElse(null);
        var kind = changes.get("kind") instanceof String k ? k : String.valueOf(fm.get("kind"));
        Object driver = changes.containsKey("driver") ? changes.get("driver")
                : TicketKind.ERRAND.equals(kind) ? fm.get("driver") : null;
        TicketKind.driverProblem(kind, driver).ifPresent(p -> {
            throw new ToolException(Problem.rejected(handle + " would break the rules of its type: " + p
                    + ". Nothing was written."));
        });
        List<Map<String, Object>> dependsOn;
        if (changes.containsKey("blocked-by")) {
            dependsOn = new ArrayList<>();
            for (var target : writes.blockedBy((List<String>) changes.get("blocked-by"))) {
                dependsOn.add(refs.stream().filter(r -> RoadmapPolicy.DEPENDS_ON.equals(r.get("rel"))
                        && target.id().toString().equals(r.get("id"))).findFirst()
                        .orElse(Writes.ref(target, RoadmapPolicy.DEPENDS_ON)));
            }
        } else {
            dependsOn = refs.stream().filter(r -> RoadmapPolicy.DEPENDS_ON.equals(r.get("rel"))).toList();
        }
        var previousOthers = refs.stream().filter(r -> !Set.of(RoadmapPolicy.PART_OF, RoadmapPolicy.DEPENDS_ON)
                .contains(r.get("rel"))).toList();
        var others = changes.containsKey("ref") ? writes.otherRefs((List<String>) changes.get("ref"), previousOthers)
                : previousOthers;
        var newRefs = new ArrayList<Map<String, Object>>();
        if (partOf != null) {
            newRefs.add(partOf);
        }
        newRefs.addAll(dependsOn);
        newRefs.addAll(others);
        var index = writes.store().index();
        new Blocking(index).requireAcyclic(new Blocking.Node(stored.entry().id().toString(), handle,
                RoadmapPolicy.TICKET, dependsOn.stream().map(r -> targetId(index, r)).toList(),
                partOf == null ? null : targetId(index, partOf)));
        var changed = new ArrayList<String>();
        changeable.stream().filter(changes::containsKey).forEach(changed::add);
        var run = fm.get("run") instanceof String r ? r : null;
        var updated = writes.store().update(handle, revision, document -> {
            var next = new LinkedHashMap<>(document.frontmatter());
            var body = document.body();
            if (changes.get("title") instanceof String title) {
                body = Maps.retitled(body, String.valueOf(next.get("title")), title);
                next.put("title", title);
            }
            if (changes.get("question") instanceof String question) {
                body = Sections.replace(body, RoadmapPolicy.QUESTION, question, List.of());
            }
            next.put("kind", kind);
            if (driver == null) {
                next.remove("driver");
            } else {
                next.put("driver", driver);
            }
            next.put("refs", newRefs);
            body = History.append(body, writes.now(), revision + 1, writes.author(), run, null, null,
                    Operations.TICKET_UPDATE, changed, "updated");
            return new Document(next, body);
        });
        return writes.written(updated);
    }

    private static String targetId(DocumentIndex index, Map<String, Object> ref) {
        var id = String.valueOf(ref.get("id"));
        return index.find(id).map(e -> e.id().toString()).orElse(id);
    }

    private static List<String> ids(List<Entry> entries) {
        return entries.stream().map(e -> e.id().toString()).toList();
    }

    /**
     * {@code {handle, path, driver, amended-by, frontmatter, body}}: the ticket with its driver and one
     * {@code > Amended by} line per ticket amending it that the body does not link yet.
     *
     * @throws ToolException not found (exit 3), usage (exit 2) for a Map
     */
    public Documents.Found show(Documents documents, String idOrHandle) {
        var ticket = writes.read(idOrHandle, RoadmapPolicy.TICKET, "ticket show", "show");
        var entry = ticket.entry();
        var found = documents.show(RoadmapScope.SCOPE, entry.id().toString());
        var fm = ticket.document().frontmatter();
        var body = String.valueOf(found.body().get("body"));
        var amending = writes.store().index().entries().stream()
                .filter(e -> RoadmapPolicy.TICKET.equals(e.type()) && amends(e, entry))
                .sorted(Comparator.comparing(Entry::handle)).toList();
        var linked = body.lines().filter(l -> l.startsWith("> Amended by")).toList();
        var lines = new ArrayList<String>();
        for (var other : amending) {
            var link = RoadmapScope.link(entry.path(), other.path());
            var file = Path.of(other.path()).getFileName().toString();
            if (linked.stream().noneMatch(l -> l.contains(file) || l.contains(other.handle().toString()))) {
                lines.add("> Amended by [" + other.frontmatter().get("title") + "](" + link + ")");
            }
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("handle", entry.handle().toString());
        result.put("path", entry.path());
        result.put("driver", TicketKind.driver(String.valueOf(fm.get("kind")), fm.get("driver")).orElse(null));
        result.put("amended-by", amending.stream().map(e -> e.handle().toString()).toList());
        result.put("frontmatter", fm);
        result.put("body", Sections.prepend(body, RoadmapPolicy.RESOLUTION, lines));
        return new Documents.Found(result, found.objects());
    }

    private static boolean amends(Entry other, Entry ticket) {
        var names = Set.of(ticket.id().toString(), ticket.handle().toString());
        return RoadmapPolicy.refs(other.frontmatter()).stream()
                .anyMatch(r -> RoadmapPolicy.AMENDS.equals(r.get("rel")) && names.contains(r.get("id")));
    }
}
