package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.History;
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
 * The Preflight Pin (Enforcing Preflight and ticket waits in at-task items 4, 5 and 7, Detailing P3 item 4,
 * Detailing T-0071): {@code {revision, refs, matches}}, written by the end of a Preflight Run, and what changed since.
 * It pins the Task's revision, the {@code id} inputs (Documents), the Documents and tickets the input globs match,
 * the tickets the Task {@code awaits} and the Detail tickets naming it (A Detail ticket naming a Task as a
 * precondition), all read through the shared ref resolution; plain files and other types a glob matches are ignored.
 * A ticket's change written by one of the Task's own Runs is none (A Task's own writes and its Preflight Pin).
 */
final class PreflightPins {

    /** The executables whose types a Pin holds: Documents and tickets. */
    private static final Set<String> PINNED_OWNERS = Set.of("at-doc", "at-roadmap");
    private static final String AT_DOC = "at-doc";
    private static final String AT_ROADMAP = "at-roadmap";

    private final TaskListContext context;

    PreflightPins(TaskListContext context) {
        this.context = context;
    }

    /** The Pin of a Task whose Preflight ends now; {@code revision} is the one its {@code finish} writes. */
    Map<String, Object> pin(Entry t, long revision) {
        var read = inputs(t);
        var refs = new LinkedHashMap<String, Object>();
        read.refs().forEach((handle, r) -> refs.put(handle, r.revision()));
        // The awaited tickets too, so their resolution makes the Pin stale (Detailing T-0071).
        var awaited = context.tasks().references().resolve(t.awaits());
        for (var ticket : t.awaits()) {
            var r = awaited.get(ticket);
            if (r != null && r.isFound()) {
                refs.putIfAbsent(r.handle(), r.revision());
            }
        }
        var details = context.tickets().details(t.handle().toString());
        var detailing = context.tasks().references().resolve(details);
        for (var ticket : details) {
            var r = detailing.get(ticket);
            if (r != null && r.isFound()) {
                refs.putIfAbsent(r.handle(), r.revision());
            }
        }
        return Entry.ordered("revision", revision, "refs", refs, "matches", read.matches());
    }

    /**
     * The Pin an Execute {@code finish} writes: each pinned ticket whose changes since the Pin all come from the
     * Task's own Runs at its current revision, the rest as pinned; empty when the Task has no Pin or nothing moved.
     */
    Optional<Map<String, Object>> advanced(Entry t) {
        var pin = Entry.map(t.fm().get(Preflight.PIN));
        if (!(pin.get("revision") instanceof Number)) {
            return Optional.empty();
        }
        var pinnedRefs = Entry.map(pin.get("refs"));
        var tickets = pinnedRefs.keySet().stream().filter(h -> AT_ROADMAP.equals(owner(h))).toList();
        var resolved = context.tasks().references().resolve(tickets);
        var own = ownRuns(t);
        var refs = new LinkedHashMap<String, Object>(pinnedRefs);
        boolean moved = false;
        for (var handle : tickets) {
            long pinned = pinnedRefs.get(handle) instanceof Number n ? n.longValue() : 0;
            var r = resolved.get(handle);
            if (r != null && r.isFound() && r.revision() != null && r.revision() > pinned
                    && !changed(handle, r, pinned, own)) {
                refs.put(handle, r.revision());
                moved = true;
            }
        }
        if (!moved) {
            return Optional.empty();
        }
        var advanced = new LinkedHashMap<String, Object>(pin);
        advanced.put("refs", refs);
        return Optional.of(advanced);
    }

    /**
     * What makes the Pin of an open Task with a Preflight stale, each change as one line ({@code T-0071 r5→r7
     * {inputs}}, {@code TICKET-0122 r3→r5}, {@code new match …}, {@code vanished match …}, {@code no Pin});
     * empty for any other Task and while the Pin holds.
     */
    List<String> stale(Entry t) {
        if (t.state() != TaskState.OPEN || !t.hasPreflight()) {
            return List.of();
        }
        var pin = Entry.map(t.fm().get(Preflight.PIN));
        if (!(pin.get("revision") instanceof Number pinnedRevision)) {
            return List.of("no Pin");
        }
        var changes = new ArrayList<String>();
        taskChange(t, pinnedRevision.longValue()).ifPresent(changes::add);

        var now = inputs(t);
        var pinnedMatches = pin.get("matches") instanceof List<?> l ? l.stream().map(String::valueOf).toList()
                : List.<String>of();
        now.matches().stream().filter(m -> !pinnedMatches.contains(m)).forEach(m -> changes.add("new match " + m));
        var vanished = pinnedMatches.stream().filter(m -> !now.matches().contains(m)).toList();
        vanished.forEach(m -> changes.add("vanished match " + m));

        var pinnedRefs = Entry.map(pin.get("refs"));
        context.tickets().details(t.handle().toString()).stream()
                .filter(d -> !pinnedRefs.containsKey(d) && !now.matches().contains(d))
                .forEach(d -> changes.add("new Detail ticket " + d));
        var asked = pinnedRefs.keySet().stream().filter(h -> !vanished.contains(h)).toList();
        var resolved = context.tasks().references().resolve(asked);
        var own = ownRuns(t);
        for (var handle : asked) {
            long pinned = pinnedRefs.get(handle) instanceof Number n ? n.longValue() : 0;
            var r = resolved.get(handle);
            if (r == null || !r.isFound()) {
                changes.add("vanished " + handle);
            } else if (changed(handle, r, pinned, own)) {
                changes.add(handle + " r" + pinned + "→r" + r.revision());
            }
        }
        return changes;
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
     * A Document changed when its content revision passed the pinned revision; a ticket when its revision did and a
     * {@code content} line of its History was written since (an unmarked one counts) by none of {@code own}, the
     * Task's own Runs.
     */
    private boolean changed(String handle, Resolution r, long pinned, Set<String> own) {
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

    /**
     * @param refs    every pinned Document and ticket by Handle, as resolved now
     * @param matches the Handles the input globs match, in glob order
     */
    private record Read(Map<String, Resolution> refs, List<String> matches) {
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
        var named = new ArrayList<String>();
        var candidates = new LinkedHashSet<String>();
        for (var input : inputs) {
            if (input.get("id") instanceof String id) {
                named.add(id);
            } else if (input.get("glob") instanceof String glob) {
                candidates.addAll(context.handlesMatching(glob));
            }
        }
        var asked = new ArrayList<String>(named);
        asked.addAll(candidates);
        var resolved = context.tasks().references().resolve(asked);
        var refs = new LinkedHashMap<String, Resolution>();
        for (var id : named) {
            var r = resolved.get(id);
            if (r != null && r.isFound() && AT_DOC.equals(owner(r.handle()))) {
                refs.put(r.handle(), r);
            }
        }
        var matches = new ArrayList<String>();
        for (var candidate : candidates) {
            var r = resolved.get(candidate);
            if (r != null && r.isFound() && PINNED_OWNERS.contains(owner(r.handle()))) {
                refs.putIfAbsent(r.handle(), r);
                matches.add(r.handle());
            }
        }
        return new Read(refs, matches);
    }

    private String owner(String ref) {
        return context.tasks().types().typeOf(ref).map(DocumentType::owner).orElse("");
    }
}
