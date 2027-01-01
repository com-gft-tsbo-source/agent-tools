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
import java.util.TreeSet;

/**
 * Decision tickets (The roadmap contract items 3, 4, 7 and 8; Detailing the roadmap store items 6, 7, 9, 10 and
 * 19): {@code ticket create}, {@code ticket update} and {@code ticket show}. A ticket's refs are its Map
 * ({@code part-of}, first), what blocks it ({@code depends-on}), then the others. A Detail ticket names its Tasks
 * in {@code tasks} (An uninterrupted Task List items 4 and 5).
 */
public final class Tickets {

    /**
     * What {@code ticket create} takes; {@code blockedBy}, {@code ref} and {@code tasks} may be {@code null},
     * {@code template} {@code null} or empty for none.
     */
    public record NewTicket(String map, String kind, String title, String question, String driver,
                            List<String> blockedBy, List<String> ref, List<String> tasks, String template,
                            boolean amendsNone) {

        public NewTicket {
            blockedBy = blockedBy == null ? List.of() : List.copyOf(blockedBy);
            ref = ref == null ? List.of() : List.copyOf(ref);
            tasks = tasks == null ? List.of() : List.copyOf(tasks);
            template = template == null || template.isEmpty() ? null : template;
        }
    }

    /** The fields {@code ticket update} changes only while the ticket is open. */
    private static final List<String> OPEN_ONLY = List.of("title", "question", "map", "kind", "driver",
            RoadmapPolicy.TEMPLATE);
    /** The fields it changes while the ticket is open or claimed. */
    private static final List<String> UNTIL_RESOLVED = List.of("blocked-by", "ref", RoadmapPolicy.TASKS,
            RoadmapPolicy.AMENDS_NONE);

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
     * @param run the Run writing it, named in its History line only (A Task's own writes and its Preflight Pin)
     * @throws ToolException usage (exit 2) for a malformed or reserved ref, or an amends ref beside amends-none;
     *                       rejected (exit 5) for a reached Map, a driver that does not fit the kind, a blocking
     *                       target that is no ticket or Map or closes a cycle, a ref that does not resolve, a Task
     *                       that does not, a Detail rule broken, no declaration of what a grilling or prototype
     *                       ticket amends, or amends-none on another kind
     */
    public Map<String, Object> create(NewTicket ticket, String run) {
        var map = writes.activeMap(ticket.map());
        TicketKind.driverProblem(ticket.kind(), ticket.driver()).ifPresent(p -> {
            throw new ToolException(Problem.rejected("The new ticket breaks the rules of its type: " + p
                    + ". Nothing was written."));
        });
        var blockers = writes.blockedBy(ticket.blockedBy());
        var others = writes.otherRefs(ticket.ref(), List.of());
        var proposed = new LinkedHashMap<String, Object>();
        proposed.put("kind", ticket.kind());
        if (!ticket.tasks().isEmpty()) {
            proposed.put(RoadmapPolicy.TASKS, ticket.tasks());
        }
        if (ticket.template() != null) {
            proposed.put(RoadmapPolicy.TEMPLATE, ticket.template());
        }
        proposed.put("refs", others);
        writes.refuseDetailProblems("The new ticket", proposed);
        if (ticket.amendsNone()) {
            Declarations.checkNone(ticket.kind(), others);
        } else if (Declarations.missing(ticket.kind(), false, others)) {
            throw Declarations.undeclared("The new ticket", ticket.kind());
        }
        var tasks = ticket.tasks().isEmpty() ? List.<String>of() : writes.tasks(ticket.tasks());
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
        if (!tasks.isEmpty()) {
            fields.put(RoadmapPolicy.TASKS, tasks);
        }
        if (ticket.template() != null) {
            fields.put(RoadmapPolicy.TEMPLATE, ticket.template());
        }
        if (ticket.amendsNone()) {
            fields.put(RoadmapPolicy.AMENDS_NONE, true);
        }
        var body = skeletons.render(RoadmapPolicy.TICKET, ticket.title());
        body = Sections.replace(body, RoadmapPolicy.QUESTION, ticket.question(), List.of());
        body = History.append(body, writes.now(), 1L, writes.author(), run, Operations.TICKET_CREATE, "created");
        var created = writes.store().create(new NewDocument(RoadmapPolicy.TICKET, ticket.title(), "open",
                writes.author(), null, refs, fields, body, directory));
        return writes.written(created);
    }

    /**
     * Changes what the ticket's status allows.
     *
     * @param run the Run writing the change, named in its History line without a claim (A Task's own writes and its
     *            Preflight Pin); without it the line names the claim's Run
     * @throws ToolException usage (exit 2) for a Map, status, a field at-roadmap keeps or a malformed ref; rejected
     *                       (exit 5) for a frozen ticket, an open-only field on a claimed one, a reached target Map,
     *                       a driver that does not fit the kind, a blocking target that is no ticket or Map or
     *                       closes a cycle, a ref or Task that does not resolve, a Detail rule broken, a Detail
     *                       ticket's kind changed, a migration to detail of another than a resolved grilling ticket
     *                       or with another change beside it, a change that leaves
     *                       a declared ticket without its declaration, hand edits of Tool fields; conflict
     *                       (exit 4) on a stale revision
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> update(String idOrHandle, long revision, Map<String, Object> changes, String run) {
        var changeable = new ArrayList<>(OPEN_ONLY);
        changeable.addAll(UNTIL_RESOLVED);
        Writes.requireChangeable(changes, Set.copyOf(changeable), "ticket update");
        var stored = writes.read(idOrHandle, RoadmapPolicy.TICKET, "ticket update", "update");
        var handle = stored.entry().handle().toString();
        writes.refuseToolFieldEdits(stored);
        var fm = stored.document().frontmatter();
        var status = String.valueOf(fm.get("status"));
        var migrating = TicketKind.DETAIL.equals(changes.get("kind"));
        if (migrating) {
            requireMigration(handle, fm, changes);
        } else if (RoadmapPolicy.frozen(fm)) {
            throw new ToolException(Problem.rejected(handle + " is " + status + " and stays as it is."));
        }
        var openOnly = OPEN_ONLY.stream().filter(changes::containsKey).toList();
        if (!migrating && !openOnly.isEmpty() && !"open".equals(status)) {
            throw new ToolException(Problem.rejected(handle + " is " + status + "; " + openOnly
                    + " change only while it is open."));
        }
        var refs = RoadmapPolicy.refs(fm);
        var partOf = changes.get("map") instanceof String target
                ? Writes.ref(writes.activeMap(target), RoadmapPolicy.PART_OF)
                : refs.stream().filter(r -> RoadmapPolicy.PART_OF.equals(r.get("rel"))).findFirst().orElse(null);
        var kind = changes.get("kind") instanceof String k ? k : String.valueOf(fm.get("kind"));
        if (TicketKind.DETAIL.equals(fm.get("kind")) && !TicketKind.DETAIL.equals(kind)) {
            throw new ToolException(Problem.rejected(handle + " stays a Detail ticket; ticket update changes no "
                    + "Detail ticket's kind. Nothing was written."));
        }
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
        var amendsNone = Boolean.TRUE.equals(changes.get(RoadmapPolicy.AMENDS_NONE));
        if (amendsNone) {
            Declarations.checkNone(kind, changes.containsKey("ref") ? others : List.of());
            // The new answer replaces the old one.
            others = others.stream().filter(r -> !RoadmapPolicy.AMENDS.equals(r.get("rel"))).toList();
        } else {
            amendsNone = Declarations.none(fm) && TicketKind.declares(kind) && !Declarations.amends(others);
        }
        // A ticket that never had a declaration stays changeable; lint warns about it.
        if (Declarations.missing(kind, amendsNone, others) && (!kind.equals(fm.get("kind"))
                || !Declarations.missing(kind, Declarations.none(fm), previousOthers))) {
            throw Declarations.undeclared(handle, kind);
        }
        var declaredNone = amendsNone;
        var newRefs = new ArrayList<Map<String, Object>>();
        if (partOf != null) {
            newRefs.add(partOf);
        }
        newRefs.addAll(dependsOn);
        newRefs.addAll(others);
        var givenTasks = changes.get(RoadmapPolicy.TASKS) instanceof List<?> list ? (List<String>) list : null;
        var proposed = new LinkedHashMap<String, Object>();
        proposed.put("kind", kind);
        if (givenTasks != null ? !givenTasks.isEmpty() : fm.containsKey(RoadmapPolicy.TASKS)) {
            proposed.put(RoadmapPolicy.TASKS, givenTasks != null ? givenTasks : fm.get(RoadmapPolicy.TASKS));
        }
        if (fm.containsKey(RoadmapPolicy.DECIDED_BY)) {
            proposed.put(RoadmapPolicy.DECIDED_BY, fm.get(RoadmapPolicy.DECIDED_BY));
        }
        var template = changes.containsKey(RoadmapPolicy.TEMPLATE) ? changes.get(RoadmapPolicy.TEMPLATE)
                : fm.get(RoadmapPolicy.TEMPLATE);
        if (template instanceof String name && !name.isEmpty()) {
            proposed.put(RoadmapPolicy.TEMPLATE, name);
        }
        proposed.put("refs", newRefs);
        writes.refuseDetailProblems(handle, proposed);
        var tasks = givenTasks == null ? null : writes.tasks(givenTasks);
        var index = writes.store().index();
        new Blocking(index).requireAcyclic(new Blocking.Node(stored.entry().id().toString(), handle,
                RoadmapPolicy.TICKET, dependsOn.stream().map(r -> targetId(index, r)).toList(),
                partOf == null ? null : targetId(index, partOf)));
        var changed = new ArrayList<String>();
        changeable.stream().filter(changes::containsKey).forEach(changed::add);
        var written = run != null ? run : fm.get("run") instanceof String r ? r : null;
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
            if (changes.containsKey(RoadmapPolicy.TEMPLATE)) {
                if (proposed.get(RoadmapPolicy.TEMPLATE) instanceof String name) {
                    next.put(RoadmapPolicy.TEMPLATE, name);
                } else {
                    next.remove(RoadmapPolicy.TEMPLATE);
                }
            }
            next.put("refs", newRefs);
            if (declaredNone) {
                next.put(RoadmapPolicy.AMENDS_NONE, true);
            } else {
                next.remove(RoadmapPolicy.AMENDS_NONE);
            }
            if (tasks != null && tasks.isEmpty()) {
                next.remove(RoadmapPolicy.TASKS);
            } else if (tasks != null) {
                next.put(RoadmapPolicy.TASKS, tasks);
            }
            body = History.append(body, writes.now(), revision + 1, writes.author(), written, null, null,
                    Operations.TICKET_UPDATE, changed, "updated");
            return new Document(next, body);
        });
        return writes.written(updated);
    }

    /**
     * The one change of a decided ticket (An uninterrupted Task List item 11): a resolved
     * {@code grilling} ticket becomes a Detail ticket, with its Tasks and refs only.
     *
     * @throws ToolException rejected (exit 5) for another ticket or another change beside it
     */
    private static void requireMigration(String handle, Map<String, Object> fm, Map<String, Object> changes) {
        if (!"resolved".equals(fm.get("status")) || !"grilling".equals(fm.get("kind"))) {
            var status = String.valueOf(fm.get("status"));
            throw new ToolException(Problem.rejected(handle + " is " + (status.matches("[aeiou].*") ? "an " : "a ")
                    + status + " " + fm.get("kind")
                    + " ticket; only a resolved grilling ticket becomes a Detail ticket through ticket update, a new "
                    + "one is created with ticket create. Nothing was written."));
        }
        var others = new TreeSet<>(changes.keySet());
        others.removeAll(Set.of("kind", RoadmapPolicy.TASKS, "ref"));
        if (!others.isEmpty()) {
            throw new ToolException(Problem.rejected(handle + " becomes a Detail ticket with only --tasks and --ref, "
                    + "not " + others + ". Nothing was written."));
        }
    }

    private static String targetId(DocumentIndex index, Map<String, Object> ref) {
        var id = String.valueOf(ref.get("id"));
        return index.find(id).map(e -> e.id().toString()).orElse(id);
    }

    private static List<String> ids(List<Entry> entries) {
        return entries.stream().map(e -> e.id().toString()).toList();
    }

    /**
     * {@code {handle, path, driver, session, decided-by, amended-by, detailed-by, also-amending, frontmatter,
     * body}}: the ticket with
     * its driver, {@code session} and {@code decided-by} only when it has them, one {@code > Amended by} line
     * per ticket amending it and one {@code > Detailed by} line per Detail ticket detailing it, each unless the body
     * links it in such a line already.
     *
     * @throws ToolException not found (exit 3), usage (exit 2) for a Map
     */
    public Documents.Found show(Documents documents, String idOrHandle) {
        var ticket = writes.read(idOrHandle, RoadmapPolicy.TICKET, "ticket show", "show");
        var entry = ticket.entry();
        var found = documents.show(RoadmapScope.SCOPE, entry.id().toString());
        var fm = ticket.document().frontmatter();
        var body = String.valueOf(found.body().get("body"));
        var amending = pointingAt(entry, RoadmapPolicy.AMENDS);
        var detailing = pointingAt(entry, RoadmapPolicy.DETAILS);
        var lines = new ArrayList<>(leads(body, entry, "> Amended by", amending));
        lines.addAll(leads(body, entry, "> Detailed by", detailing));
        var result = new LinkedHashMap<String, Object>();
        result.put("handle", entry.handle().toString());
        result.put("path", entry.path());
        result.put("driver", TicketKind.driver(String.valueOf(fm.get("kind")), fm.get("driver")).orElse(null));
        for (var field : List.of(RoadmapPolicy.SESSION, RoadmapPolicy.DECIDED_BY)) {
            if (fm.get(field) != null) {
                result.put(field, fm.get(field));
            }
        }
        result.put("amended-by", amending.stream().map(e -> e.handle().toString()).toList());
        result.put("detailed-by", detailing.stream().map(e -> e.handle().toString()).toList());
        new SharedAmendments(writes.store().index().entries()).addTo(result, entry);
        result.put("frontmatter", fm);
        result.put("body", Sections.prepend(body, RoadmapPolicy.RESOLUTION, lines));
        return new Documents.Found(result, found.objects());
    }

    /** The tickets with a {@code rel} ref to the ticket, in Handle order. */
    private List<Entry> pointingAt(Entry ticket, String rel) {
        var names = Set.of(ticket.id().toString(), ticket.handle().toString());
        return writes.store().index().entries().stream().filter(e -> RoadmapPolicy.TICKET.equals(e.type()))
                .filter(e -> RoadmapPolicy.refs(e.frontmatter()).stream()
                        .anyMatch(r -> rel.equals(r.get("rel")) && names.contains(r.get("id"))))
                .sorted(Comparator.comparing(Entry::handle)).toList();
    }

    /** One {@code <lead> [title](link)} line per ticket that no such line of the body links yet. */
    private static List<String> leads(String body, Entry ticket, String lead, List<Entry> others) {
        var linked = body.lines().filter(l -> l.startsWith(lead)).toList();
        var lines = new ArrayList<String>();
        for (var other : others) {
            var file = Path.of(other.path()).getFileName().toString();
            if (linked.stream().noneMatch(l -> l.contains(file) || l.contains(other.handle().toString()))) {
                lines.add(lead + " [" + other.frontmatter().get("title") + "]("
                        + RoadmapScope.link(ticket.path(), other.path()) + ")");
            }
        }
        return lines;
    }
}
