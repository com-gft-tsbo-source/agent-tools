package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.ObservedInputs;
import com.gft.tsbo.agenttools.task.domain.Operations;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The Preflight Pin (Enforcing Preflight and ticket waits in at-task items 4, 5 and 7), kept in the Task's refs
 * (Reference-native Preflight Pins items 6 to 10): written by the end of a Preflight Run as Pins of the Pin Context
 * {@code preflight} on the refs and the Preflight Validation Record {@code preflight-validation}, and what changed
 * since. It pins the {@code id} inputs (Documents) and the Documents and tickets the input globs match on the
 * Materialized References {@code input}, the Detail tickets naming the Task on {@code detailed-by} (A Detail ticket
 * naming a Task as a precondition) and the tickets the Task {@code awaits} on their {@code awaits} refs, all read
 * through the shared ref resolution; plain files and other types a glob matches are ignored. A ticket's change written
 * by one of the Task's own Runs is none (A Task's own writes and its Preflight Pin), and under the policy {@code v2} a
 * Document's too (A Run on at-doc writes, A History for at-doc's Documents). What a Preflight pins is what its
 * {@code start} observed ({@link ObservedInputs}; An input that changes during its Task's Preflight), not what its end
 * finds, and the end of an Execute Run names what changed since. A new match one of the Task's own Runs created is no
 * change either and joins the Pin (A new glob match created by a Task's own Run).
 */
final class PreflightPins {

    /** The Materialized Reference of a target an {@code id} input or an input glob selects. */
    static final String INPUT = "input";
    /** The Materialized Reference of a Detail ticket naming the Task. */
    static final String DETAILED_BY = "detailed-by";
    /** The Pin Context of the Preflight. */
    static final String CONTEXT = "preflight";
    /**
     * The comparison rules the Pins are written for: {@code v2} reads a Document's History as a ticket's (A History for
     * at-doc's Documents); a {@code v1} record keeps comparing a Document by its content revision.
     */
    static final String POLICY = "v2";
    static final String V1 = "v1";
    /** The selections in {@code via}, in this order. */
    private static final String VIA_ID = "id";
    private static final String VIA_GLOB = "glob";

    /** The executables whose types a Pin holds: Documents and tickets. */
    private static final Set<String> PINNED_OWNERS = Set.of("at-doc", "at-roadmap");
    private static final String AT_DOC = "at-doc";
    private static final String AT_ROADMAP = "at-roadmap";

    private final TaskListContext context;

    PreflightPins(TaskListContext context) {
        this.context = context;
    }

    /** What {@code start} records of the Task's inputs as they are now. */
    ObservedInputs observe(Entry t) {
        return observed(selection(t.handle().toString(), t.fm()));
    }

    private static ObservedInputs observed(Selection now) {
        var revisions = new LinkedHashMap<String, Long>();
        now.refs().forEach((handle, r) -> revisions.put(handle, r.revision()));
        return new ObservedInputs(revisions, now.matches(), now.details());
    }

    /**
     * The record of the running Preflight after a {@code refine} (Inputs a Preflight adds, creates or loses item 1):
     * what the changed inputs and {@code awaits} newly select is observed now, and what they no longer select is
     * dropped. Empty when the Run has no record.
     *
     * @param before the Task's frontmatter before the change
     * @param after  the one after it
     */
    Optional<ObservedInputs> refined(Entry t, Map<String, Object> before, Map<String, Object> after) {
        var record = ObservedInputs.of(before).orElse(null);
        if (record == null) {
            return Optional.empty();
        }
        var old = selection(t.handle().toString(), before);
        var now = selection(t.handle().toString(), after);
        var revisions = new LinkedHashMap<String, Long>(record.revisions());
        old.selected().stream().filter(h -> !now.selected().contains(h) && !record.details().contains(h))
                .forEach(revisions::remove);
        now.selected().stream().filter(h -> !old.selected().contains(h) && now.refs().containsKey(h))
                .forEach(h -> revisions.putIfAbsent(h, now.refs().get(h).revision()));
        var matches = new LinkedHashSet<String>(record.matches());
        old.matches().stream().filter(h -> !now.matches().contains(h)).forEach(matches::remove);
        now.matches().stream().filter(h -> !old.matches().contains(h)).forEach(matches::add);
        return Optional.of(new ObservedInputs(revisions, List.copyOf(matches), record.details()));
    }

    /**
     * What the end of a Preflight Run writes in one write of the Task.
     *
     * @param refs       the Task's refs: the manual ones as they are, a Pin on each {@code awaits} ref, the
     *                   Materialized References of the last Preflight replaced by the ones of this one
     * @param validation the Preflight Validation Record, {@code null} when a target is gone
     * @param gone       the observed targets that no longer exist or have an older revision now, which no Pin can hold
     *                   (Inputs a Preflight adds, creates or loses item 2)
     */
    record Written(List<Object> refs, Map<String, Object> validation, List<String> gone) {
    }

    /**
     * The Pin of a Task whose Preflight ends now, at the revisions its {@code start} observed, moved over the changes
     * of the Task's own Runs; a Run without a record, started before there was one, pins what it finds.
     *
     * @param revision the one its {@code finish} writes
     */
    Written pin(Entry t, long revision) {
        var now = selection(t.handle().toString(), t.fm());
        var start = ObservedInputs.of(t.fm()).orElseGet(() -> observed(now));
        var own = ownRuns(t);
        var asked = new LinkedHashSet<String>(start.revisions().keySet());
        asked.addAll(now.refs().keySet());
        var resolved = resolve(asked);
        var gone = start.revisions().entrySet().stream().filter(e -> {
            var r = resolved.get(e.getKey());
            return !found(r) || r.revision() < e.getValue();
        }).map(Map.Entry::getKey).toList();
        // The revision to pin a target at, by Handle.
        var pinned = new LinkedHashMap<String, Long>();
        for (var handle : asked) {
            var r = resolved.get(handle);
            if (gone.contains(handle) || !found(r)) {
                continue;
            }
            Long observed = start.revisions().get(handle);
            long base = observed != null ? observed : createdBy(handle, own) ? 1 : r.revision();
            pinned.put(handle, settled(handle, r, base, own, false));
        }

        var refs = new ArrayList<Object>();
        for (var ref : Entry.maps(t.fm().get("refs"))) {
            String rel = String.valueOf(ref.get("rel"));
            if (INPUT.equals(rel) || DETAILED_BY.equals(rel)) {
                continue;
            }
            var kept = new LinkedHashMap<String, Object>(ref);
            if (Entry.AWAITS.equals(rel)) {
                // The awaited tickets too, so their resolution makes the Pin stale.
                if (gone.contains(target(ref))) {
                    kept.remove(Pins.CONTEXTS);
                } else if (pinned.containsKey(target(ref))) {
                    kept.put(Pins.CONTEXTS, Map.of(CONTEXT, Map.of("revision", pinned.get(target(ref)))));
                }
            }
            refs.add(kept);
        }
        var selected = new LinkedHashMap<String, List<String>>();
        now.named().forEach(h -> selected.computeIfAbsent(h, k -> new ArrayList<>()).add(VIA_ID));
        // A match or Detail ticket that is new and not the Task's own work gets no ref, so the next start finds it.
        var matches = new LinkedHashSet<String>(start.matches());
        now.matches().stream().filter(h -> createdBy(h, own)).forEach(matches::add);
        matches.forEach(h -> selected.computeIfAbsent(h, k -> new ArrayList<>()).add(VIA_GLOB));
        selected.forEach((handle, via) -> {
            if (pinned.containsKey(handle)) {
                refs.add(materialized(resolved.get(handle), INPUT, via, pinned.get(handle)));
            }
        });
        var details = new LinkedHashSet<String>(start.details());
        now.details().stream().filter(h -> start.revisions().containsKey(h) || createdBy(h, own))
                .forEach(details::add);
        details.stream().filter(pinned::containsKey)
                .forEach(h -> refs.add(materialized(resolved.get(h), DETAILED_BY, null, pinned.get(h))));
        if (!gone.isEmpty()) {
            return new Written(refs, null, gone);
        }
        var validation = Entry.ordered("revision", revision, "policy", POLICY);
        t.string("run").ifPresent(run -> validation.put("run", run));
        return new Written(refs, validation, gone);
    }

    /** {@code base}, or the target's current revision when every content change since is the Task's own. */
    private long settled(String handle, Resolution r, long base, Set<String> own, boolean v1) {
        return r.revision() > base && !changed(handle, r, base, own, v1) ? r.revision() : base;
    }

    private static Map<String, Object> materialized(Resolution r, String rel, List<String> via, long revision) {
        var ref = Entry.ordered("id", r.id(), "rel", rel, "handle", r.handle());
        if (via != null) {
            ref.put("via", via);
        }
        ref.put(Pins.CONTEXTS, Map.of(CONTEXT, Map.of("revision", revision)));
        return ref;
    }

    /**
     * The refs an Execute {@code finish} writes: the Pin of each pinned ticket whose changes since the Pin all come
     * from the Task's own Runs moved to its current revision, the rest as pinned, and each new glob match one of them
     * created added (A new glob match created by a Task's own Run item 1); empty when the Task has no Pin or nothing
     * moved.
     */
    Optional<List<Object>> advanced(Entry t) {
        if (!(Entry.map(t.fm().get(Preflight.VALIDATION)).get("revision") instanceof Number)) {
            return Optional.empty();
        }
        var refs = Entry.maps(t.fm().get("refs"));
        boolean v1 = V1.equals(policy(t));
        var targets = new LinkedHashSet<String>();
        for (var ref : refs) {
            var owner = owner(target(ref));
            if (pinned(ref).isPresent() && (AT_ROADMAP.equals(owner) || !v1 && AT_DOC.equals(owner))) {
                targets.add(target(ref));
            }
        }
        var resolved = resolve(targets);
        var own = ownRuns(t);
        var out = new ArrayList<Object>();
        boolean moved = false;
        for (var ref : refs) {
            var pinned = pinned(ref);
            var r = targets.contains(target(ref)) ? resolved.get(target(ref)) : null;
            if (pinned.isPresent() && r != null && r.isFound() && r.revision() != null && r.revision() > pinned.get()
                    && !changed(target(ref), r, pinned.get(), own, v1)) {
                var advanced = new LinkedHashMap<String, Object>(ref);
                advanced.put(Pins.CONTEXTS, withPin(ref, r.revision()));
                out.add(advanced);
                moved = true;
            } else {
                out.add(ref);
            }
        }
        return joinOwnMatches(t, out, own, v1) || moved ? Optional.of(out) : Optional.empty();
    }

    /** Adds the new glob matches the Task's own Runs created to {@code refs}; whether there was one. */
    private boolean joinOwnMatches(Entry t, List<Object> refs, Set<String> own, boolean v1) {
        var pinned = pinnedMatches(Entry.maps(refs));
        var now = selection(t.handle().toString(), t.fm());
        boolean joined = false;
        for (var handle : now.matches()) {
            if (pinned.contains(handle) || !createdBy(handle, own)) {
                continue;
            }
            joined = true;
            var r = now.refs().get(handle);
            int at = 0;
            while (at < refs.size() && !(INPUT.equals(Entry.map(refs.get(at)).get("rel"))
                    && r.id().equals(Entry.map(refs.get(at)).get("id")))) {
                at++;
            }
            if (at < refs.size()) {
                // An id input selects it already, with its Pin.
                var ref = new LinkedHashMap<String, Object>(Entry.map(refs.get(at)));
                ref.put("via", List.of(VIA_ID, VIA_GLOB));
                refs.set(at, ref);
            } else {
                refs.add(materialized(r, INPUT, List.of(VIA_GLOB), settled(handle, r, 1, own, v1)));
            }
        }
        return joined;
    }

    /** The Handles of the {@code input} refs a glob selected. */
    private static List<String> pinnedMatches(List<Map<String, Object>> refs) {
        return refs.stream().filter(ref -> pinned(ref).isPresent() && INPUT.equals(ref.get("rel"))
                && ref.get("via") instanceof List<?> via && via.contains(VIA_GLOB))
                .map(PreflightPins::target).distinct().toList();
    }

    /** The ref's Pins with the Preflight's moved to {@code revision}, the other contexts kept. */
    private static Map<String, Object> withPin(Map<String, Object> ref, long revision) {
        var pins = new LinkedHashMap<String, Object>(Entry.map(ref.get(Pins.CONTEXTS)));
        pins.put(CONTEXT, Map.of("revision", revision));
        return pins;
    }

    /**
     * What makes the Pin of an open Task with a Preflight stale, each change as one line ({@code T-0071 r5→r7
     * {inputs}}, {@code TICKET-0122 r3→r5}, {@code new match …}, {@code vanished match …}, {@code no Pin});
     * empty for any other Task and while the Pin holds. A Task without a Preflight Validation Record has no Pin; the
     * union of the glob matches is the set of {@code input} refs with {@code glob} in {@code via}. A new match one of
     * the Task's own Runs created counts only once somebody else changed it.
     */
    List<String> stale(Entry t) {
        if (t.state() != TaskState.OPEN || !t.hasPreflight()) {
            return List.of();
        }
        if (!(Entry.map(t.fm().get(Preflight.VALIDATION)).get("revision") instanceof Number pinnedRevision)) {
            return List.of("no Pin");
        }
        var changes = new ArrayList<String>();
        taskChange(t, pinnedRevision.longValue()).ifPresent(changes::add);

        var refs = Entry.maps(t.fm().get("refs"));
        var pinnedRefs = new LinkedHashMap<String, Long>();
        refs.forEach(ref -> pinned(ref).ifPresent(pin -> pinnedRefs.merge(target(ref), pin, Math::min)));
        changes.addAll(changes(t, pinnedRefs, pinnedMatches(refs), V1.equals(policy(t))));
        return changes;
    }

    /**
     * What changed in the Task's inputs since its running Run started, in the words of {@link #stale}, the changes of
     * the Task's own Runs left out (An input that changes during its Task's Preflight item 3); empty for a Run without
     * a record.
     */
    List<String> changedSinceStart(Entry t) {
        return ObservedInputs.of(t.fm()).map(start -> changes(t, start.revisions(), start.matches(), false))
                .orElse(List.of());
    }

    /** What the Task's inputs differ in from {@code revisions} and {@code matches}, its own Runs' changes left out. */
    private List<String> changes(Entry t, Map<String, Long> revisions, List<String> matches, boolean v1) {
        var changes = new ArrayList<String>();
        var now = selection(t.handle().toString(), t.fm());
        var own = ownRuns(t);
        for (var match : now.matches()) {
            if (matches.contains(match)) {
                continue;
            }
            if (!createdBy(match, own)) {
                changes.add("new match " + match);
            } else if (!revisions.containsKey(match) && changed(match, now.refs().get(match), 1, own, v1)) {
                changes.add(match + " r1→r" + now.refs().get(match).revision());
            }
        }
        var vanished = matches.stream().filter(m -> !now.matches().contains(m)).toList();
        vanished.forEach(m -> changes.add("vanished match " + m));

        now.details().stream().filter(d -> !revisions.containsKey(d) && !now.matches().contains(d))
                .forEach(d -> changes.add("new Detail ticket " + d));
        var asked = revisions.keySet().stream().filter(h -> !vanished.contains(h)).toList();
        var resolved = resolve(asked);
        for (var handle : asked) {
            long pinned = revisions.get(handle);
            var r = resolved.get(handle);
            if (r == null || !r.isFound()) {
                changes.add("vanished " + handle);
            } else if (changed(handle, r, pinned, own, v1)) {
                changes.add(handle + " r" + pinned + "→r" + r.revision());
            }
        }
        return changes;
    }

    /** The policy of the Task's Preflight Validation Record; a record without one is {@code v1}. */
    private static String policy(Entry t) {
        return String.valueOf(Objects.requireNonNullElse(Entry.map(t.fm().get(Preflight.VALIDATION)).get("policy"), V1));
    }

    /** The ref's Preflight Pin, empty when it has none. */
    private static Optional<Long> pinned(Map<String, Object> ref) {
        return Entry.map(Entry.map(ref.get(Pins.CONTEXTS)).get(CONTEXT)).get("revision") instanceof Number n
                ? Optional.of(n.longValue()) : Optional.empty();
    }

    /** The ref's target by Handle, by ID where no Handle was written. */
    private static String target(Map<String, Object> ref) {
        return String.valueOf(ref.get("handle") != null ? ref.get("handle") : ref.get("id"));
    }

    /** The Runs named in the Task's History: its own Runs, Preflight and Execute; not those that held its review. */
    private Set<String> ownRuns(Entry t) {
        var runs = new LinkedHashSet<String>();
        var reviews = new HashSet<String>();
        for (var line : History.parsed(context.tasks().read(t.id()).document().body())) {
            if (line.run() != null) {
                (Operations.REVIEW_CLAIM.name().equals(line.operation()) ? reviews : runs).add(line.run());
            }
        }
        runs.removeAll(reviews);
        return runs;
    }

    /**
     * Whether one of the Runs {@code own} created the Document or ticket: its first History line is the one of revision
     * 1 and carries that Run. The first line of a Document from before the History is not its creation (Inputs a
     * Preflight adds, creates or loses item 3).
     */
    private boolean createdBy(String handle, Set<String> own) {
        if (own.isEmpty()) {
            return false;
        }
        var body = AT_DOC.equals(owner(handle)) ? context.documents().read(handle).body()
                : context.tickets().body(handle);
        return History.parsed(body).stream().findFirst()
                .filter(e -> Long.valueOf(1).equals(e.revision()) && own.contains(e.run())).isPresent();
    }

    /** The Task's own change since the Pin: its precondition lines, their fields named. */
    private Optional<String> taskChange(Entry t, long pinned) {
        var body = context.tasks().read(t.id()).document().body();
        var counted = History.since(body, pinned).stream().map(History::parse)
                .filter(Preflight::changesPrecondition).toList();
        if (counted.isEmpty()) {
            return Optional.empty();
        }
        var fields = new LinkedHashSet<String>();
        counted.forEach(e -> fields.addAll(e.fields()));
        return Optional.of(t.handle() + " r" + pinned + "→r" + t.revision()
                + (fields.isEmpty() ? "" : " {" + String.join(", ", fields) + "}"));
    }

    /**
     * A ticket changed when its revision passed the pinned revision and a {@code content} line of its History was
     * written since (an unmarked one counts) by none of {@code own}, the Task's own Runs. A Document under {@code v2}
     * likewise, and also when a revision since has no History line of its own, as a write before the Document had a
     * History; under {@code v1} when its content revision passed the pinned revision.
     */
    private boolean changed(String handle, Resolution r, long pinned, Set<String> own, boolean v1) {
        if (!v1 && AT_DOC.equals(owner(handle))) {
            return documentChanged(handle, r, pinned, own);
        }
        if (r.contentRevision() != null) {
            return r.contentRevision() > pinned;
        }
        if (r.revision() == null || r.revision() <= pinned) {
            return false;
        }
        if (!AT_ROADMAP.equals(owner(handle))) {
            return true;
        }
        return History.since(context.tickets().body(handle), pinned).stream().map(History::parse)
                .anyMatch(e -> e.isContent() && !own.contains(e.run()));
    }

    /** A Document's change since the Pin under {@code v2}: read from its History only when its content moved. */
    private boolean documentChanged(String handle, Resolution r, long pinned, Set<String> own) {
        if (r.revision() == null || r.revision() <= pinned
                || r.contentRevision() != null && r.contentRevision() <= pinned) {
            return false;
        }
        var lines = History.since(context.documents().read(handle).body(), pinned).stream().map(History::parse)
                .toList();
        var recorded = new LinkedHashSet<Long>();
        lines.stream().map(History.Entry::revision).filter(Objects::nonNull).forEach(recorded::add);
        for (long revision = pinned + 1; revision <= r.revision(); revision++) {
            if (!recorded.contains(revision)) {
                return true;
            }
        }
        return lines.stream().anyMatch(e -> e.isContent() && !own.contains(e.run()));
    }

    /**
     * What the Pin covers, as it is now.
     *
     * @param refs    every Document and ticket found, by Handle
     * @param named   the Handles the {@code id} inputs name, in input order
     * @param matches the Handles the input globs match, in glob order
     * @param awaited the tickets the Task {@code awaits}, by the Handle on their ref
     * @param details the Detail tickets naming the Task
     */
    private record Selection(Map<String, Resolution> refs, List<String> named, List<String> matches,
            List<String> awaited, List<String> details) {

        /** What the Task's own fields select. */
        Set<String> selected() {
            var all = new LinkedHashSet<String>(named);
            all.addAll(matches);
            all.addAll(awaited);
            return all;
        }
    }

    /** What the Task {@code task} with {@code fm} selects: its rendered inputs, the stored ones when none render. */
    private Selection selection(String task, Map<String, Object> fm) {
        List<Map<String, Object>> inputs;
        try {
            inputs = context.render(fm, "", context.order()).maps("inputs");
        } catch (RenderException e) {
            inputs = Entry.maps(fm.get("inputs"));
        }
        var ids = new ArrayList<String>();
        var candidates = new LinkedHashSet<String>();
        for (var input : inputs) {
            if (input.get("id") instanceof String id) {
                ids.add(id);
            } else if (input.get("glob") instanceof String glob) {
                candidates.addAll(context.handlesMatching(glob));
            }
        }
        var awaited = Entry.maps(fm.get("refs")).stream()
                .filter(ref -> Entry.AWAITS.equals(ref.get("rel")) && ref.get("id") != null)
                .map(PreflightPins::target).toList();
        var details = context.tickets().details(task);
        var asked = new LinkedHashSet<String>(ids);
        asked.addAll(candidates);
        asked.addAll(awaited);
        asked.addAll(details);
        var resolved = resolve(asked);
        var refs = new LinkedHashMap<String, Resolution>();
        var named = new ArrayList<String>();
        for (var id : ids) {
            var r = resolved.get(id);
            if (found(r) && AT_DOC.equals(owner(r.handle())) && !named.contains(r.handle())) {
                refs.put(r.handle(), r);
                named.add(r.handle());
            }
        }
        var matches = new ArrayList<String>();
        for (var candidate : candidates) {
            var r = resolved.get(candidate);
            if (found(r) && PINNED_OWNERS.contains(owner(r.handle()))) {
                refs.putIfAbsent(r.handle(), r);
                matches.add(r.handle());
            }
        }
        for (var tickets : List.of(awaited, details)) {
            tickets.stream().filter(h -> found(resolved.get(h))).forEach(h -> refs.putIfAbsent(h, resolved.get(h)));
        }
        return new Selection(refs, named, matches, awaited, details);
    }

    private static boolean found(Resolution r) {
        return r != null && r.isFound() && r.revision() != null;
    }

    private Map<String, Resolution> resolve(Collection<String> refs) {
        return context.tasks().references().resolve(List.copyOf(refs));
    }

    private String owner(String ref) {
        return context.tasks().types().typeOf(ref).map(DocumentType::owner).orElse("");
    }
}
