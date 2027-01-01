package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.common.usecase.StorePolicy;
import com.gft.tsbo.agenttools.roadmap.domain.Sections;
import com.gft.tsbo.agenttools.roadmap.domain.TicketKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The roadmap store's {@link StorePolicy} (The roadmap contract item 9; Detailing the roadmap store item 18): the
 * fields at-roadmap keeps, when a Map or ticket is frozen, and its own {@code lint} rules.
 */
public final class RoadmapPolicy {

    public static final String EXECUTABLE = "at-roadmap";
    public static final String MAP = "map";
    public static final String TICKET = "ticket";
    public static final String PART_OF = "part-of";
    public static final String DEPENDS_ON = "depends-on";
    public static final String AMENDS = "amends";
    public static final String DETAILS = "details";
    /** {@code true} on a ticket that amends nothing (Open tickets that amend a Task's inputs item 12). */
    public static final String AMENDS_NONE = "amends-none";
    public static final String TASKS = "tasks";
    /** The kind of session a Detail ticket was settled in (Interaction Modes in the Tools item 9). */
    public static final String SESSION = "session";
    /** {@code agent} on a decision ticket the Agent decided without the human. */
    public static final String DECIDED_BY = "decided-by";
    /** The Prompt Template a ticket names for its Prompt (Re-scoping P3 and P5 to the Roadmap item 7). */
    public static final String TEMPLATE = "template";

    /** The fields only at-roadmap changes: those the store writes, the Lease's and the Resolution's. */
    public static final List<String> TOOL_FIELDS = Stream.concat(StorePolicy.STORE_FIELDS.stream(),
            Stream.of("run", "lease-until", "attempts", "claimed", "resolved", "gist", "reason", SESSION,
                    DECIDED_BY)).toList();

    /** The statuses in which a ticket is frozen. */
    public static final Set<String> CLOSED_TICKET = Set.of("resolved", "out-of-scope", "withdrawn");

    /** The statuses whose stale pins {@code lint} warns about: a ticket still deciding, an active Map. */
    public static final Set<String> OPEN = Set.of("open", "claimed", "active");

    public static final String DESTINATION = "## Destination";
    public static final String NOTES = "## Notes";
    public static final String NOT_YET_SPECIFIED = "## Not yet specified";
    public static final String OUT_OF_SCOPE = "## Out of scope";
    public static final String DECISIONS = "## Decisions so far";
    public static final String DETAILS_SECTION = "## Details";
    public static final String QUESTION = "## Question";
    public static final String RESOLUTION = "## Resolution";

    /** The hand-kept sections of a Map body, in their order. */
    public static final List<String> MAP_SECTIONS = List.of(DESTINATION, NOTES, NOT_YET_SPECIFIED, OUT_OF_SCOPE);

    private RoadmapPolicy() {
    }

    /** Whether a Map or ticket, given its frontmatter, is frozen: a reached Map, a ticket that is decided. */
    public static boolean frozen(Map<String, Object> fm) {
        var status = String.valueOf(fm.get("status"));
        return MAP.equals(fm.get("type")) ? "reached".equals(status) : CLOSED_TICKET.contains(status);
    }

    /**
     * @param frontmatter the frontmatter of a Map or ticket of the store by Handle or Document ID, for the rule on
     *                    an open ticket in a reached Map
     */
    public static StorePolicy of(TypeRegistry types, Function<String, Optional<Map<String, Object>>> frontmatter) {
        return new StorePolicy(TOOL_FIELDS, RoadmapPolicy::frozen,
                (stored, frozen) -> issues(types, frontmatter, stored), Set.of(EXECUTABLE), OPEN);
    }

    private static List<DocumentIssue> issues(TypeRegistry types,
            Function<String, Optional<Map<String, Object>>> frontmatter, Stored stored) {
        return issues(types, frontmatter, stored.entry().handle().toString(), stored.entry().type(),
                stored.document().frontmatter(), stored.document().body());
    }

    /** The rules of {@code lint} on a Map or ticket that need not be stored yet, as {@code import-batch} checks it. */
    static List<DocumentIssue> issues(TypeRegistry types, Function<String, Optional<Map<String, Object>>> frontmatter,
            String handle, String type, Map<String, Object> fm, String body) {
        var issues = new ArrayList<DocumentIssue>();
        if (MAP.equals(type)) {
            for (var section : MAP_SECTIONS) {
                if (!Sections.has(body, section)) {
                    issues.add(DocumentIssue.warning(handle, "The body has no " + section + "; update writes it."));
                }
            }
            if (Sections.has(body, DECISIONS)) {
                issues.add(DocumentIssue.warning(handle, "The body stores " + DECISIONS + ", which show generates "
                        + "from the resolved tickets; remove it from the file."));
            }
            return issues;
        }
        var status = String.valueOf(fm.get("status"));
        if ("resolved".equals(status) && blank(fm.get("gist"))) {
            issues.add(DocumentIssue.error(handle, "A resolved ticket has a gist."));
        }
        if (Set.of("out-of-scope", "withdrawn").contains(status) && blank(fm.get("reason"))) {
            issues.add(DocumentIssue.error(handle, "A ticket that is " + status + " has a reason."));
        }
        TicketKind.driverProblem(fm.get("kind"), fm.get("driver"))
                .ifPresent(p -> issues.add(DocumentIssue.error(handle, "driver: " + p + ".")));
        detailProblems(fm, frontmatter).forEach(p -> issues.add(DocumentIssue.error(handle, p + ".")));
        Declarations.problem(fm).ifPresent(p -> issues.add(DocumentIssue.error(handle, p + ".")));
        var refs = refs(fm);
        long partOf = refs.stream().filter(r -> PART_OF.equals(r.get("rel"))).count();
        if (refs.isEmpty() || !PART_OF.equals(refs.get(0).get("rel")) || partOf != 1) {
            issues.add(DocumentIssue.error(handle, "A ticket's first ref is its only part-of ref, naming its Map; "
                    + (partOf == 1 ? "its part-of ref is not first." : "it has " + partOf + " part-of refs.")));
        }
        for (var ref : refs) {
            if (DEPENDS_ON.equals(ref.get("rel")) && ref.get("id") instanceof String id) {
                var target = types.typeOf(id).map(DocumentType::name);
                if (target.isPresent() && !Set.of(MAP, TICKET).contains(target.get())) {
                    issues.add(DocumentIssue.error(handle, "depends-on " + id + " points at a " + target.get()
                            + "; a ticket is blocked only by tickets and Maps, reference it with derives-from or "
                            + "implements."));
                }
            }
        }
        if (!Sections.has(body, QUESTION)) {
            issues.add(DocumentIssue.warning(handle, "The body has no " + QUESTION + "."));
        }
        if ("open".equals(status) && !refs.isEmpty() && PART_OF.equals(refs.get(0).get("rel"))
                && refs.get(0).get("id") instanceof String map
                && frontmatter.apply(map).map(m -> "reached".equals(m.get("status"))).orElse(false)) {
            var name = refs.get(0).get("handle") instanceof String h ? h : map;
            issues.add(DocumentIssue.warning(handle, "The ticket is open in the reached Map " + name
                    + "; move it to an active Map or withdraw it."));
        }
        return issues;
    }

    /**
     * What breaks the rules of Detail tickets (An uninterrupted Task List items 4 and 5): a Detail ticket names its
     * Tasks and never amends; only a Detail ticket names Tasks or details a ticket, and never another Detail ticket.
     * A Detail ticket names no template, since it has no Prompt (Re-scoping P3 and P5 to the Roadmap item 7). Only it
     * has a session, and never decided-by, since its items carry the marks (Interaction Modes in the Tools item 9).
     *
     * @param frontmatter the frontmatter of a ticket of the store by Handle or Document ID, for a details target
     */
    static List<String> detailProblems(Map<String, Object> fm,
            Function<String, Optional<Map<String, Object>>> frontmatter) {
        var problems = new ArrayList<String>();
        boolean detail = TicketKind.DETAIL.equals(fm.get("kind"));
        boolean tasks = fm.get(TASKS) instanceof List<?> list && !list.isEmpty();
        if (detail && !tasks) {
            problems.add("a Detail ticket names the Tasks it details (tasks)");
        }
        if (detail && fm.containsKey(TEMPLATE)) {
            problems.add("a Detail ticket has no template; it is never rendered as a Prompt");
        }
        if (!detail && fm.containsKey(TASKS)) {
            problems.add("only a Detail ticket names Tasks; a " + fm.get("kind") + " ticket has no tasks");
        }
        if (!detail && fm.containsKey(SESSION)) {
            problems.add("only a Detail ticket has a session; a " + fm.get("kind") + " ticket has none");
        }
        if (detail && fm.containsKey(DECIDED_BY)) {
            problems.add("a Detail ticket has no decided-by; the items of its Resolution carry the marks");
        }
        for (var ref : refs(fm)) {
            if (detail && AMENDS.equals(ref.get("rel"))) {
                problems.add("a Detail ticket never amends a decision (amends " + name(ref) + "); point at it "
                        + "with details");
            }
            if (DETAILS.equals(ref.get("rel"))) {
                if (!detail) {
                    problems.add("only a Detail ticket details a ticket (details " + name(ref) + ")");
                } else if (ref.get("id") instanceof String id && frontmatter.apply(id)
                        .map(t -> TicketKind.DETAIL.equals(t.get("kind"))).orElse(false)) {
                    problems.add("details " + name(ref) + ", a Detail ticket; details points at a decision ticket");
                }
            }
        }
        return problems;
    }

    /** A ref's target as a violation names it: its Handle when the ref has one, else its {@code id}. */
    private static Object name(Map<String, Object> ref) {
        return ref.get("handle") instanceof String h ? h : ref.get("id");
    }

    private static boolean blank(Object value) {
        return !(value instanceof String s) || s.isBlank();
    }

    /** The refs of a frontmatter, those that are maps. */
    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> refs(Map<String, Object> fm) {
        var out = new ArrayList<Map<String, Object>>();
        if (fm.get("refs") instanceof List<?> list) {
            list.forEach(item -> {
                if (item instanceof Map<?, ?> m) {
                    out.add((Map<String, Object>) m);
                }
            });
        }
        return out;
    }
}
