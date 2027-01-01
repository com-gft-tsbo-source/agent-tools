package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.History.Operation;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.common.usecase.Lease;
import com.gft.tsbo.agenttools.common.usecase.Readiness;
import com.gft.tsbo.agenttools.roadmap.domain.Operations;
import com.gft.tsbo.agenttools.roadmap.domain.Sections;
import com.gft.tsbo.agenttools.roadmap.domain.TicketKind;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Working through a Map (The roadmap contract items 7, 10, 11, 13 and 14; Detailing the roadmap claiming
 * commands): the frontier and its stops, claiming a ticket for a Run under a Lease of its kind's length, resolving
 * it, logging on tickets and Maps (renewing the Lease), releasing and recovering. The Lease is {@code common}'s.
 */
public final class Claims {

    /** A ticket's Lease: claimed in {@code claimed}, released to {@code open}, counted from {@code claimed}. */
    static final Lease LEASE = new Lease(new Lease.Fields("claimed", "open", "claimed"));

    private static final String RESEARCH = "research";

    /**
     * What {@code frontier} found: the takeable tickets grouped per Map, or the stop with its data; each with the
     * {@code skipped} tickets of the release of expired Leases when there are any.
     *
     * @param first   the first takeable ticket, {@code null} when stopped
     * @param skipped the tickets whose expired Lease stayed over a hand edit of Tool fields, {@code [{handle, reason}]}
     */
    public record Frontier(Map<String, Object> body, StopReason stop, Map<String, Object> data, String first,
            List<Map<String, Object>> skipped) {

        Frontier(Map<String, Object> body, StopReason stop, Map<String, Object> data, String first) {
            this(body, stop, data, first, List.of());
        }

        /** The response with {@code skipped} added when there are any. */
        public Map<String, Object> withSkipped(Map<String, Object> response) {
            return Claims.withSkipped(response, skipped);
        }
    }

    /** What a release of expired Leases did: the tickets released and those skipped over a hand edit. */
    private record Expired(List<String> released, List<Map<String, Object>> skipped) {
    }

    private final Writes writes;
    private final Function<String, Duration> leaseLength;
    private final DecisionMarks marks;

    /**
     * @param leaseLength the Lease length of a ticket kind, from {@code roadmap.lease-minutes}
     * @param marks       checks the Resolution of a Detail ticket resolved with a session
     */
    public Claims(Writes writes, Function<String, Duration> leaseLength, DecisionMarks marks) {
        this.writes = writes;
        this.leaseLength = leaseLength;
        this.marks = marks;
    }

    /**
     * The takeable tickets of the Map, or of every active Map without one, after releasing expired Leases:
     * {@code {maps: [{handle, title, tickets: [{handle, title, kind, driver, map, blocked-by, also-amending}]}],
     * skipped}}. With none, the stop: done (the Map reached, or no active Map), busy (a ticket claimed, or an open
     * one waiting for a claimed one), else waiting for the human; its data carries {@code skipped} too.
     *
     * @param map a Map's Handle or Document ID, or {@code null} for all active Maps
     * @throws ToolException not found (exit 3), usage (exit 2) for a ticket
     */
    public Frontier frontier(String map) {
        var skipped = releaseExpired(Operations.EXPIRE).skipped();
        var found = takeable(map);
        return new Frontier(withSkipped(found.body(), skipped), found.stop(), withSkipped(found.data(), skipped),
                found.first(), skipped);
    }

    private Frontier takeable(String map) {
        var graph = new Graph(List.copyOf(writes.store().index().entries()));
        List<Entry> maps;
        if (map != null) {
            var given = writes.read(map, RoadmapPolicy.MAP, "frontier", "ticket show").entry();
            if (reached(given)) {
                return new Frontier(null, StopReason.DONE, Map.of("map", given.handle().toString()), null);
            }
            maps = List.of(given);
        } else {
            maps = graph.entries.stream().filter(e -> RoadmapPolicy.MAP.equals(e.type()) && !reached(e))
                    .sorted(Comparator.comparing(Entry::handle)).toList();
            if (maps.isEmpty()) {
                return new Frontier(null, StopReason.DONE, Map.of(), null);
            }
        }
        var groups = new ArrayList<Map<String, Object>>();
        var inScope = new ArrayList<Entry>();
        String first = null;
        for (var m : maps) {
            // A Detail ticket never stops the work: it is neither takeable nor waited for.
            var tickets = graph.ticketsOf(m).stream().filter(t -> !detail(t)).toList();
            inScope.addAll(tickets);
            var takeable = tickets.stream().filter(graph::takeable).toList();
            if (takeable.isEmpty()) {
                continue;
            }
            if (first == null) {
                first = takeable.get(0).handle().toString();
            }
            var group = new LinkedHashMap<String, Object>();
            group.put("handle", m.handle().toString());
            group.put("title", m.frontmatter().get("title"));
            group.put("tickets", takeable.stream().map(t -> graph.item(t, m)).toList());
            groups.add(group);
        }
        if (!groups.isEmpty()) {
            return new Frontier(Map.of("maps", groups), null, null, first);
        }
        var claimed = new LinkedHashSet<String>();
        for (var t : inScope) {
            if (LEASE.claimed(t.frontmatter())) {
                claimed.add(t.handle().toString());
            } else if (open(t)) {
                graph.claimedBlockers(t, new HashSet<>(), claimed);
            }
        }
        if (!claimed.isEmpty()) {
            return new Frontier(null, StopReason.BUSY, Map.of("claimed", List.copyOf(claimed)), null);
        }
        var blocked = new ArrayList<Map<String, Object>>();
        for (var t : inScope) {
            if (open(t)) {
                var entry = new LinkedHashMap<String, Object>();
                entry.put("handle", t.handle().toString());
                entry.put("open-blockers", graph.openBlockers(t));
                blocked.add(entry);
            }
        }
        return new Frontier(null, StopReason.WAITING_FOR_HUMAN, Map.of("blocked", blocked), null);
    }

    /**
     * The frontier, its first ticket claimed for the Run with {@code claim}; it stops as {@link #frontier} does.
     *
     * Its claim releases no expired Leases again, so a skipped ticket is reported once.
     *
     * @throws ToolException as {@link #frontier} and {@link #claim}
     */
    public Frontier next(String map, boolean claim, String run) {
        var frontier = frontier(map);
        if (claim && frontier.first() != null) {
            claimNow(frontier.first(), writes.store().read(frontier.first()).revision(), run, Duration.ZERO);
        }
        return frontier;
    }

    /**
     * Claims a takeable ticket for the Run, until now plus its kind's Lease length, after releasing expired
     * Leases; the response carries {@code skipped} when that release skipped any.
     *
     * @param run     the Run, or {@code null}; given, it may hold only this one ticket besides research tickets
     * @param atLeast how long the Lease lasts at least, when that is above its kind's length
     * @throws ToolException rejected (exit 5) with the reasons for a ticket off the frontier; conflict (exit 4) for
     *                       a second claim in the Run or a stale revision; usage (exit 2) for a Map
     */
    public Map<String, Object> claim(String ticket, long revision, String run, Duration atLeast) {
        var skipped = releaseExpired(Operations.EXPIRE).skipped();
        return withSkipped(claimNow(ticket, revision, run, atLeast), skipped);
    }

    private Map<String, Object> claimNow(String ticket, long revision, String run, Duration atLeast) {
        var stored = writes.read(ticket, RoadmapPolicy.TICKET, "claim", "show");
        var handle = stored.entry().handle().toString();
        writes.refuseToolFieldEdits(stored);
        var graph = new Graph(List.copyOf(writes.store().index().entries()));
        var entry = graph.node(handle);
        var reasons = graph.reasons(entry);
        if (!reasons.isEmpty()) {
            throw new ToolException(Problem.rejected(handle + " is not takeable: " + String.join("; ", reasons)
                    + ". Nothing was written.").with("reasons", reasons));
        }
        var kind = String.valueOf(entry.frontmatter().get("kind"));
        if (run != null && !RESEARCH.equals(kind)) {
            graph.entries.stream().filter(e -> RoadmapPolicy.TICKET.equals(e.type()) && !e.id().equals(entry.id())
                    && LEASE.claimed(e.frontmatter()) && run.equals(e.frontmatter().get(Lease.RUN))
                    && !RESEARCH.equals(e.frontmatter().get("kind"))).findFirst().ifPresent(held -> {
                        throw new ToolException(Problem.conflict(run + " holds " + held.handle() + " already; a "
                                + "Run claims one ticket at a time, research tickets excepted. Nothing was written.")
                                .with("held", held.handle().toString()));
                    });
        }
        var ofKind = leaseLength.apply(kind);
        var length = atLeast.compareTo(ofKind) > 0 ? atLeast : ofKind;
        var updated = writes.store().update(handle, revision, document -> {
            var fm = new LinkedHashMap<>(document.frontmatter());
            LEASE.claim(fm, run, writes.instant(), length);
            return new Document(fm, History.append(document.body(), writes.now(), revision + 1, writes.author(), run,
                    "open", "claimed", Operations.CLAIM, List.of(), "claimed"));
        });
        var written = writes.written(updated);
        new SharedAmendments(writes.store().index().entries()).addTo(written, updated.entry());
        return written;
    }

    /**
     * Resolves a claimed ticket: its {@code ## Resolution} in front of the History, its {@code gist}, the refs
     * added; the Lease ends and the ticket is frozen.
     *
     * @param session   the kind of session that settled a Detail ticket, or {@code null}; with it the Resolution keeps
     *                  the rules of {@link DecisionMarks}
     * @param decidedBy {@code agent} for a decision ticket the Agent decided without the human, or {@code null}
     * @throws ToolException usage (exit 2) for an empty Resolution or gist, a malformed or reserved ref, or a Map;
     *                       rejected (exit 5) for a ticket that is not claimed, a ref that does not resolve, a
     *                       session or decidedBy the kind does not take or a Resolution that breaks the mark rules;
     *                       conflict (exit 4) for another Run or a stale revision
     */
    public Map<String, Object> resolve(String ticket, long revision, String resolution, String gist,
            List<String> refs, String session, String decidedBy, String run) {
        if (resolution == null || resolution.isBlank()) {
            throw ToolException.usage("--resolution must not be empty: it is the ticket's decision.");
        }
        if (gist == null || gist.isBlank()) {
            throw ToolException.usage("--gist must not be empty: it is the decision's line in the Map.");
        }
        var stored = writes.read(ticket, RoadmapPolicy.TICKET, "ticket resolve", "show");
        var handle = stored.entry().handle().toString();
        writes.refuseToolFieldEdits(stored);
        var fm = stored.document().frontmatter();
        LEASE.checkRelease(handle, fm, run);
        var current = RoadmapPolicy.refs(fm);
        var others = current.stream().filter(r -> !Set.of(RoadmapPolicy.PART_OF, RoadmapPolicy.DEPENDS_ON)
                .contains(r.get("rel"))).toList();
        var merged = new ArrayList<>(current);
        for (var ref : writes.otherRefs(refs, others)) {
            if (merged.stream().noneMatch(r -> Objects.equals(r.get("rel"), ref.get("rel"))
                    && Objects.equals(r.get("id"), ref.get("id")))) {
                merged.add(ref);
            }
        }
        var proposed = new LinkedHashMap<>(fm);
        proposed.put("refs", merged);
        if (session != null) {
            proposed.put(RoadmapPolicy.SESSION, session);
        }
        if (decidedBy != null) {
            proposed.put(RoadmapPolicy.DECIDED_BY, decidedBy);
        }
        writes.refuseDetailProblems(handle, proposed);
        var resolved = Sections.replace(stored.document().body(), RoadmapPolicy.RESOLUTION, resolution, List.of());
        var unmarked = marks.problems(proposed, resolved);
        if (!unmarked.isEmpty()) {
            throw new ToolException(Problem.rejected(handle + " cannot be resolved with a session: "
                    + String.join("; ", unmarked) + ". Nothing was written.").with("violations", unmarked));
        }
        var recorded = fm.get(Lease.RUN) instanceof String r ? r : run;
        var updated = writes.store().update(handle, revision, document -> {
            var next = new LinkedHashMap<>(document.frontmatter());
            LEASE.end(next);
            next.put("status", "resolved");
            next.put("gist", gist.strip());
            next.put("resolved", writes.now());
            next.put("refs", merged);
            if (Declarations.amends(merged)) {
                next.remove(RoadmapPolicy.AMENDS_NONE);
            }
            if (session != null) {
                next.put(RoadmapPolicy.SESSION, session);
            }
            if (decidedBy != null) {
                next.put(RoadmapPolicy.DECIDED_BY, decidedBy);
            }
            var body = Sections.replace(document.body(), RoadmapPolicy.RESOLUTION, resolution, List.of());
            return new Document(next, History.append(body, writes.now(), revision + 1, writes.author(), recorded,
                    "claimed", "resolved", Operations.TICKET_RESOLVE, List.of(), "resolved"));
        });
        return writes.written(updated);
    }

    /**
     * Appends a log entry to a ticket's or Map's History without a revision bump; a claimed ticket's Lease is
     * renewed to now plus its kind's length, expired or not, unless it runs longer already.
     *
     * @throws ToolException usage (exit 2) for an empty message; rejected (exit 5) for a frozen ticket or Map, or
     *                       one with hand edits of Tool fields
     */
    public Map<String, Object> log(String ref, String message, String run) {
        if (message == null || message.isBlank()) {
            throw ToolException.usage("--message must not be empty.");
        }
        var stored = writes.store().read(ref);
        var handle = stored.entry().handle().toString();
        writes.refuseToolFieldEdits(stored);
        var fm = stored.document().frontmatter();
        if (RoadmapPolicy.frozen(fm)) {
            throw new ToolException(Problem.rejected(handle + " is " + fm.get("status")
                    + " and takes no more log entries."));
        }
        var length = LEASE.claimed(fm) ? leaseLength.apply(String.valueOf(fm.get("kind"))) : null;
        var recorded = run != null ? run : fm.get(Lease.RUN) instanceof String r ? r : null;
        var amended = writes.store().amend(handle, document -> {
            var next = new LinkedHashMap<>(document.frontmatter());
            if (length != null) {
                LEASE.renew(next, writes.instant(), length);
            }
            return new Document(next, History.append(document.body(), writes.now(), null, writes.author(), recorded,
                    Operations.LOG, message));
        });
        return writes.written(amended);
    }

    /**
     * Returns a claimed ticket to {@code open}: {@code aborted} costs no attempt, {@code failed} counts one, without
     * a limit.
     *
     * @throws ToolException usage (exit 2) for another outcome or a Map; rejected (exit 5) for a ticket that is not
     *                       claimed or has hand edits of Tool fields; conflict (exit 4) for another Run
     */
    public Map<String, Object> release(String ticket, String run, String outcome, String reason) {
        Lease.requireOutcome(outcome);
        var stored = writes.read(ticket, RoadmapPolicy.TICKET, "release", "show");
        writes.refuseToolFieldEdits(stored);
        LEASE.checkRelease(stored.entry().handle().toString(), stored.document().frontmatter(), run);
        return writes.written(releaseNow(stored, Operations.RELEASE, outcome,
                reason == null ? "no reason given" : reason));
    }

    /**
     * {@code {released: [Handles], skipped: [{handle, reason}]}}: every ticket whose Lease has expired, released as
     * aborted, except those with hand edits of Tool fields.
     */
    public Map<String, Object> recover() {
        var expired = releaseExpired(Operations.RECOVER);
        var result = new LinkedHashMap<String, Object>();
        result.put("released", expired.released());
        result.put("skipped", expired.skipped());
        return result;
    }

    /**
     * Releases every expired Lease as aborted, but skips a ticket with hand edits of Tool fields and leaves its Lease
     * (Releasing an expired Lease over a hand edit): only an explicit {@link #release} frees it, after the restore.
     */
    private Expired releaseExpired(Operation operation) {
        var released = new ArrayList<String>();
        var skipped = new ArrayList<Map<String, Object>>();
        var now = writes.instant();
        for (var e : List.copyOf(writes.store().index().entries())) {
            if (RoadmapPolicy.TICKET.equals(e.type()) && LEASE.expired(e.frontmatter(), now)) {
                var stored = writes.store().read(e.id().toString());
                var edits = writes.toolFieldEdits(stored);
                if (edits.isPresent()) {
                    var skip = new LinkedHashMap<String, Object>();
                    skip.put("handle", e.handle().toString());
                    skip.put("reason", edits.get());
                    skipped.add(skip);
                } else {
                    releaseNow(stored, operation, "aborted", Lease.EXPIRED);
                    released.add(e.handle().toString());
                }
            }
        }
        return new Expired(released, skipped);
    }

    /** The response with {@code skipped} added when there are any; {@code null} stays {@code null}. */
    private static Map<String, Object> withSkipped(Map<String, Object> response, List<Map<String, Object>> skipped) {
        if (response == null || skipped.isEmpty()) {
            return response;
        }
        var result = new LinkedHashMap<>(response);
        result.put("skipped", skipped);
        return result;
    }

    private Stored releaseNow(Stored stored, Operation operation, String outcome, String reason) {
        long revision = stored.revision();
        var run = stored.document().frontmatter().get(Lease.RUN) instanceof String r ? r : null;
        return writes.store().update(stored.entry().handle().toString(), revision, document -> {
            var fm = new LinkedHashMap<>(document.frontmatter());
            LEASE.release(fm, outcome, Long.MAX_VALUE);
            return new Document(fm, History.append(document.body(), writes.now(), revision + 1, writes.author(), run,
                    "claimed", "open", operation, List.of(), Lease.releaseLine(outcome, reason)));
        });
    }

    /**
     * The state {@code list} shows next to an open ticket's status: {@code frontier} when it is takeable,
     * {@code blocked} otherwise; {@code null} for a Map, a Detail ticket and a ticket that is not open.
     */
    public static Function<Entry, String> states(List<Entry> entries) {
        var graph = new Graph(entries);
        return e -> RoadmapPolicy.TICKET.equals(e.type()) && open(e) && !detail(e)
                ? graph.takeable(e) ? "frontier" : "blocked" : null;
    }

    /** Whether the ticket is a Detail ticket, which stays off the frontier (An uninterrupted Task List item 4). */
    static boolean detail(Entry ticket) {
        return TicketKind.DETAIL.equals(ticket.frontmatter().get("kind"));
    }

    private static boolean reached(Entry map) {
        return "reached".equals(map.frontmatter().get("status"));
    }

    private static boolean open(Entry ticket) {
        return "open".equals(ticket.frontmatter().get("status"));
    }

    /**
     * The Maps and tickets of the index with their blocking edges: a ticket is blocked by its {@code depends-on}
     * targets until each is closed, a ticket once decided, a Map once reached; a target not found stays open.
     * {@link RoadmapGraph} draws its frontier from it.
     */
    static final class Graph {

        private final List<Entry> entries;
        private final Map<String, Entry> nodes = new HashMap<>();
        private final Readiness<Entry> readiness;
        private final SharedAmendments shared;

        Graph(List<Entry> entries) {
            this.entries = entries;
            for (var e : entries) {
                nodes.put(e.id().toString(), e);
                nodes.put(e.handle().toString(), e);
            }
            shared = new SharedAmendments(entries);
            readiness = new Readiness<>(e -> e.id().toString(), Graph::dependsOn, Graph::closed);
        }

        Entry node(String handle) {
            return nodes.get(handle);
        }

        private static boolean closed(Entry e) {
            return RoadmapPolicy.MAP.equals(e.type()) ? reached(e) : RoadmapPolicy.CLOSED_TICKET
                    .contains(String.valueOf(e.frontmatter().get("status")));
        }

        private static List<String> dependsOn(Entry e) {
            return RoadmapPolicy.refs(e.frontmatter()).stream()
                    .filter(r -> RoadmapPolicy.DEPENDS_ON.equals(r.get("rel")) && r.get("id") instanceof String)
                    .map(r -> (String) r.get("id")).toList();
        }

        /** The ticket's Map, by its first {@code part-of} ref. */
        Entry mapOf(Entry ticket) {
            return RoadmapPolicy.refs(ticket.frontmatter()).stream()
                    .filter(r -> RoadmapPolicy.PART_OF.equals(r.get("rel"))).findFirst()
                    .map(r -> nodes.get(String.valueOf(r.get("id")))).orElse(null);
        }

        /** The Map's tickets in creation order. */
        List<Entry> ticketsOf(Entry map) {
            return entries.stream().filter(e -> RoadmapPolicy.TICKET.equals(e.type()))
                    .filter(e -> mapOf(e) != null && mapOf(e).id().equals(map.id()))
                    .sorted(Comparator.comparing(Entry::handle)).toList();
        }

        boolean takeable(Entry ticket) {
            return reasons(ticket).isEmpty();
        }

        /** Why the ticket is not takeable; empty when it is. */
        List<String> reasons(Entry ticket) {
            var reasons = new ArrayList<String>();
            if (!open(ticket)) {
                reasons.add("it is " + ticket.frontmatter().get("status"));
            }
            var map = mapOf(ticket);
            if (map != null && reached(map)) {
                reasons.add("its Map " + map.handle() + " is reached");
            }
            var blockers = openBlockers(ticket);
            if (!blockers.isEmpty()) {
                reasons.add("blocked by " + String.join(", ", blockers));
            }
            return reasons;
        }

        /** The ticket's blocking targets that are not closed, by Handle (as the ref records it when not found). */
        List<String> openBlockers(Entry ticket) {
            return readiness.open(ticket, nodes).stream().map(o -> o.target().map(t -> t.handle().toString())
                    .orElseGet(() -> recordedHandle(ticket, o.ref()))).toList();
        }

        private static String recordedHandle(Entry ticket, String id) {
            return RoadmapPolicy.refs(ticket.frontmatter()).stream()
                    .filter(r -> id.equals(r.get("id")) && r.get("handle") instanceof String).findFirst()
                    .map(r -> (String) r.get("handle")).orElse(id);
        }

        /** Adds the claimed tickets an open ticket waits for, directly or through open tickets. */
        void claimedBlockers(Entry ticket, Set<String> seen, Set<String> claimed) {
            if (!seen.add(ticket.id().toString())) {
                return;
            }
            for (var target : readiness.open(ticket, nodes)) {
                target.target().filter(t -> RoadmapPolicy.TICKET.equals(t.type())).ifPresent(t -> {
                    if (LEASE.claimed(t.frontmatter())) {
                        claimed.add(t.handle().toString());
                    } else if (open(t)) {
                        claimedBlockers(t, seen, claimed);
                    }
                });
            }
        }

        /** Its entry: {@code {handle, title, kind, driver, map, blocked-by: [{handle, gist}], also-amending}}. */
        Map<String, Object> item(Entry ticket, Entry map) {
            var fm = ticket.frontmatter();
            var item = new LinkedHashMap<String, Object>();
            item.put("handle", ticket.handle().toString());
            item.put("title", fm.get("title"));
            item.put("kind", fm.get("kind"));
            item.put("driver", TicketKind.driver(String.valueOf(fm.get("kind")), fm.get("driver")).orElse(null));
            item.put("map", map.handle().toString());
            var resolved = new ArrayList<Map<String, Object>>();
            for (var id : dependsOn(ticket)) {
                var target = nodes.get(id);
                if (target != null && "resolved".equals(target.frontmatter().get("status"))) {
                    var blocker = new LinkedHashMap<String, Object>();
                    blocker.put("handle", target.handle().toString());
                    blocker.put("gist", target.frontmatter().get("gist"));
                    resolved.add(blocker);
                }
            }
            item.put("blocked-by", resolved);
            shared.addTo(item, ticket);
            return item;
        }
    }
}
