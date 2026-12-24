package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.util.ArrayList;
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
 * Document's too (A Run on at-doc writes, A History for at-doc's Documents).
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

    /**
     * What the end of a Preflight Run writes in one write of the Task.
     *
     * @param refs       the Task's refs: the manual ones as they are, a Pin on each {@code awaits} ref, the
     *                   Materialized References of the last Preflight replaced by the ones of this one
     * @param validation the Preflight Validation Record
     */
    record Written(List<Object> refs, Map<String, Object> validation) {
    }

    /** The Pin of a Task whose Preflight ends now; {@code revision} is the one its {@code finish} writes. */
    Written pin(Entry t, long revision) {
        var read = inputs(t);
        var refs = new ArrayList<Object>();
        // The awaited tickets too, so their resolution makes the Pin stale.
        var awaited = context.tasks().references().resolve(t.awaits());
        for (var ref : Entry.maps(t.fm().get("refs"))) {
            String rel = String.valueOf(ref.get("rel"));
            if (INPUT.equals(rel) || DETAILED_BY.equals(rel)) {
                continue;
            }
            var kept = new LinkedHashMap<String, Object>(ref);
            var r = Entry.AWAITS.equals(rel) ? awaited.get(target(ref)) : null;
            if (r != null && r.isFound() && r.revision() != null) {
                kept.put(Pins.CONTEXTS, Map.of(CONTEXT, Map.of("revision", r.revision())));
            }
            refs.add(kept);
        }
        var selected = new LinkedHashMap<String, List<String>>();
        read.named().forEach(h -> selected.computeIfAbsent(h, k -> new ArrayList<>()).add(VIA_ID));
        read.matches().forEach(h -> selected.computeIfAbsent(h, k -> new ArrayList<>()).add(VIA_GLOB));
        selected.forEach((handle, via) -> {
            var r = read.refs().get(handle);
            refs.add(materialized(r, INPUT, via));
        });
        var details = context.tickets().details(t.handle().toString());
        var detailing = context.tasks().references().resolve(details);
        for (var ticket : details) {
            var r = detailing.get(ticket);
            if (r != null && r.isFound() && r.revision() != null) {
                refs.add(materialized(r, DETAILED_BY, null));
            }
        }
        var validation = Entry.ordered("revision", revision, "policy", POLICY);
        t.string("run").ifPresent(run -> validation.put("run", run));
        return new Written(refs, validation);
    }

    private static Map<String, Object> materialized(Resolution r, String rel, List<String> via) {
        var ref = Entry.ordered("id", r.id(), "rel", rel, "handle", r.handle());
        if (via != null) {
            ref.put("via", via);
        }
        ref.put(Pins.CONTEXTS, Map.of(CONTEXT, Map.of("revision", r.revision())));
        return ref;
    }

    /**
     * The refs an Execute {@code finish} writes: the Pin of each pinned ticket whose changes since the Pin all come
     * from the Task's own Runs moved to its current revision, the rest as pinned; empty when the Task has no Pin or
     * nothing moved.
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
        var resolved = context.tasks().references().resolve(List.copyOf(targets));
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
        return moved ? Optional.of(out) : Optional.empty();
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
     * union of the glob matches is the set of {@code input} refs with {@code glob} in {@code via}.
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

        var now = inputs(t);
        var pinnedRefs = new LinkedHashMap<String, Long>();
        var pinnedMatches = new ArrayList<String>();
        for (var ref : Entry.maps(t.fm().get("refs"))) {
            var pin = pinned(ref);
            if (pin.isEmpty()) {
                continue;
            }
            String handle = target(ref);
            pinnedRefs.merge(handle, pin.get(), Math::min);
            if (INPUT.equals(ref.get("rel")) && ref.get("via") instanceof List<?> via && via.contains(VIA_GLOB)
                    && !pinnedMatches.contains(handle)) {
                pinnedMatches.add(handle);
            }
        }
        now.matches().stream().filter(m -> !pinnedMatches.contains(m)).forEach(m -> changes.add("new match " + m));
        var vanished = pinnedMatches.stream().filter(m -> !now.matches().contains(m)).toList();
        vanished.forEach(m -> changes.add("vanished match " + m));

        context.tickets().details(t.handle().toString()).stream()
                .filter(d -> !pinnedRefs.containsKey(d) && !now.matches().contains(d))
                .forEach(d -> changes.add("new Detail ticket " + d));
        var asked = pinnedRefs.keySet().stream().filter(h -> !vanished.contains(h)).toList();
        var resolved = context.tasks().references().resolve(asked);
        var own = ownRuns(t);
        boolean v1 = V1.equals(policy(t));
        for (var handle : asked) {
            long pinned = pinnedRefs.get(handle);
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

    /** The Runs named in the Task's History: its own Runs, Preflight and Execute. */
    private Set<String> ownRuns(Entry t) {
        var runs = new LinkedHashSet<String>();
        History.parsed(context.tasks().read(t.id()).document().body()).stream().map(History.Entry::run)
                .filter(Objects::nonNull).forEach(runs::add);
        return runs;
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
     * @param refs    every Document and ticket an input selects by Handle, as resolved now
     * @param named   the Handles the {@code id} inputs name, in input order
     * @param matches the Handles the input globs match, in glob order
     */
    private record Read(Map<String, Resolution> refs, List<String> named, List<String> matches) {
    }

    /** The Task's rendered inputs (its stored ones when it no longer renders), resolved. */
    private Read inputs(Entry t) {
        var stored = context.tasks().read(t.id()).document();
        List<Map<String, Object>> inputs;
        try {
            inputs = context.render(stored.frontmatter(), stored.body(), context.order()).maps("inputs");
        } catch (RenderException e) {
            inputs = Entry.maps(stored.frontmatter().get("inputs"));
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
        var asked = new ArrayList<String>(ids);
        asked.addAll(candidates);
        var resolved = context.tasks().references().resolve(asked);
        var refs = new LinkedHashMap<String, Resolution>();
        var named = new ArrayList<String>();
        for (var id : ids) {
            var r = resolved.get(id);
            if (r != null && r.isFound() && r.revision() != null && AT_DOC.equals(owner(r.handle()))
                    && !named.contains(r.handle())) {
                refs.put(r.handle(), r);
                named.add(r.handle());
            }
        }
        var matches = new ArrayList<String>();
        for (var candidate : candidates) {
            var r = resolved.get(candidate);
            if (r != null && r.isFound() && r.revision() != null && PINNED_OWNERS.contains(owner(r.handle()))) {
                refs.putIfAbsent(r.handle(), r);
                matches.add(r.handle());
            }
        }
        return new Read(refs, named, matches);
    }

    private String owner(String ref) {
        return context.tasks().types().typeOf(ref).map(DocumentType::owner).orElse("");
    }
}
