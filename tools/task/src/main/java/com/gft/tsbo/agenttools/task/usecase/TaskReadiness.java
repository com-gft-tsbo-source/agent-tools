package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.usecase.Readiness;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Overlap;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Whether an open Task is ready: not callable, unblocked, its dependencies done, its inputs satisfied and no ticket
 * that concerns it unresolved ({@link TicketWaits}) or amending an input of it untriaged ({@link Amendments}). The dependencies are checked by {@code common}'s
 * {@link Readiness}; the other rules are the Task List's own.
 */
final class TaskReadiness {

    private static final List<String> STATUS_RANK = List.of("draft", "review", "approved");

    private final TaskListContext context;
    private final TicketWaits waits;
    private final Amendments amendments;

    TaskReadiness(TaskListContext context) {
        this.context = context;
        this.waits = new TicketWaits(context);
        this.amendments = new Amendments(context);
    }

    Amendments amendments() {
        return amendments;
    }

    /** The tickets that concern a Task, kept for the invocation. */
    TicketWaits waits() {
        return waits;
    }

    /**
     * Why an open Task, or a draft with a Preflight, is not ready; empty means ready.
     *
     * @throws RenderException when the Task does not render
     */
    List<String> notReady(Entry task, Map<String, Entry> byId, PlannedOrder order) {
        var reasons = new ArrayList<>(waitingFor(task, byId, order));
        if (task.readyStatus()) {
            amendments.untriaged(task, order).forEach(a -> reasons.add(a.reason()));
        }
        return reasons;
    }

    /**
     * Whether it is the Task's turn: empty while it waits for something itself; otherwise the undecided amending
     * tickets that alone hold it back, none for a ready Task (Open tickets that amend a Task's inputs item 2).
     */
    Optional<List<Amendments.Amendment>> turn(Entry task, Map<String, Entry> byId, PlannedOrder order) {
        try {
            return waitingFor(task, byId, order).isEmpty() ? Optional.of(amendments.untriaged(task, order))
                    : Optional.empty();
        } catch (RenderException e) {
            return Optional.empty();
        }
    }

    /** {@link #notReady} without the tickets to triage. */
    private List<String> waitingFor(Entry task, Map<String, Entry> byId, PlannedOrder order) {
        var reasons = new ArrayList<String>();
        if (!task.readyStatus()) {
            reasons.add(task.handle() + " is " + task.status() + ".");
            return reasons;
        }
        var group = order.group(task.group());
        if (group.isPresent() && group.get().disabled()) {
            reasons.add("Group " + group.get().handle() + " is disabled.");
        }
        if (task.callable()) {
            reasons.add(task.handle() + " is callable and runs only from a Set.");
        }
        if (!task.openBlockers().isEmpty()) {
            reasons.add(task.handle() + " has an open Blocker.");
        }
        for (var dep : dependencies(order).open(task, byId)) {
            reasons.add("depends on " + dep.target().map(e -> e.handle().toString()).orElse(dep.ref())
                    + ", which is not done.");
        }
        if (task.isLoop() && Entry.map(task.fm().get("for-each")).get("set") instanceof String setRef) {
            var set = byId.get(setRef);
            if (set == null || !set.isSet()) {
                reasons.add("for-each names " + setRef + ", which is not a Set.");
            } else if (!"dynamic".equals(set.fm().get("mode")) && set.state() != TaskState.DONE) {
                reasons.add("its Set " + set.handle() + " is not produced yet.");
            }
        }
        if (task.isSet() && Entry.map(task.fm().get("generator")).get("outputs-of") instanceof String loopRef) {
            var loop = byId.get(loopRef);
            if (loop == null || !loop.isLoop() || !order.isDone(loop)) {
                reasons.add("its generator reads the outputs of " + (loop == null ? loopRef : loop.handle())
                        + ", which is not done.");
            }
        }
        var rendered = context.render(task.fm(), "", order);
        var inputs = rendered.maps("inputs");
        for (var input : inputs) {
            unsatisfied(input, byId, order).ifPresent(reasons::add);
        }
        // An unresolved ticket that concerns it makes it wait on its own (Enforcing Preflight and ticket waits item 8).
        waits.of(task, inputs).forEach(w -> reasons.add(w.reason()));
        for (var running : overlapping(task, rendered.maps("outputs"), order)) {
            reasons.add(overlap(running) + ".");
        }
        return reasons;
    }

    /**
     * The other running Tasks whose outputs overlap with those of {@code task}; one under review by a Run counts as
     * running, so nobody changes its outputs meanwhile (The loop of at-prompt-runner item 13).
     */
    List<Entry> overlapping(Entry task, PlannedOrder order) {
        return overlapping(task, outputs(task, order), order);
    }

    private List<Entry> overlapping(Entry task, List<Map<String, Object>> outputs, PlannedOrder order) {
        return order.tasks().stream().filter(t -> t.running() && !t.id().equals(task.id()))
                .filter(t -> Overlap.overlaps(outputs, outputs(t, order))).toList();
    }

    static String overlap(Entry running) {
        return "its outputs overlap with those of the running " + running.handle();
    }

    /**
     * What an entry not yet started waits for outside {@code scope}, by Handle with the reason: its dependencies, the
     * Loops and Sets it reads and the running Tasks its outputs overlap with. A callable Task waits for nothing; a
     * review an Agent does waits only for the running Tasks.
     */
    Map<String, String> outside(Entry e, Map<String, Entry> byId, PlannedOrder order, Predicate<Entry> scope) {
        var outside = new LinkedHashMap<String, String>();
        if (context.agentReviews(e, byId, order)) {
            runningOutside(e, order, scope, outside);
            return outside;
        }
        if (e.callable() || e.state() != TaskState.OPEN && e.state() != TaskState.DRAFT) {
            return outside;
        }
        var awaited = new ArrayList<Entry>();
        dependencies(order).open(e, byId).forEach(dep -> dep.target().ifPresent(awaited::add));
        var inputs = List.<Map<String, Object>>of();
        try {
            inputs = context.render(e.fm(), "", order).maps("inputs");
        } catch (RenderException ex) {
            // One that does not render has its Blocker.
        }
        inputs.forEach(i -> undone(i.get("from"), byId, order).ifPresent(awaited::add));
        if (e.isLoop()) {
            undone(Entry.map(e.fm().get("for-each")).get("set"), byId, order)
                    .filter(set -> !"dynamic".equals(set.fm().get("mode"))).ifPresent(awaited::add);
        }
        if (e.isSet()) {
            undone(Entry.map(e.fm().get("generator")).get("outputs-of"), byId, order).ifPresent(awaited::add);
        }
        awaited.stream().filter(scope.negate()).forEach(a -> outside.putIfAbsent(a.handle().toString(),
                "waits for " + a.handle() + " of Group " + a.group() + ", which is " + order.derivedStatus(a)));
        runningOutside(e, order, scope, outside);
        return outside;
    }

    private void runningOutside(Entry e, PlannedOrder order, Predicate<Entry> scope, Map<String, String> outside) {
        overlapping(e, order).stream().filter(scope.negate()).forEach(running -> outside.putIfAbsent(
                running.handle().toString(), overlap(running) + " of Group " + running.group()));
    }

    private static Optional<Entry> undone(Object ref, Map<String, Entry> byId, PlannedOrder order) {
        return Optional.ofNullable(ref).map(byId::get).filter(e -> !order.isDone(e));
    }

    /** The {@code depends-on} edges among Tasks, Sets and Loops; one counts as closed once done in the order. */
    static Readiness<Entry> dependencies(PlannedOrder order) {
        return new Readiness<>(Entry::id, Entry::dependsOn, order::isDone);
    }

    /** A Task's rendered outputs; none when it does not render. */
    List<Map<String, Object>> outputs(Entry task, PlannedOrder order) {
        try {
            return context.render(task.fm(), "", order).maps("outputs");
        } catch (RenderException e) {
            return List.of();
        }
    }

    /**
     * Whether the Task's Run, active or next, is an Execute Run without declared outputs: the overlap rule cannot see
     * what it writes, so in Parallel Mode it runs alone (The loop of at-prompt-runner item 13). Not so the Run that
     * reviews it.
     */
    boolean runsAlone(Entry task, PlannedOrder order) {
        return task.stage().filter(Preflight.EXECUTE::equals).isPresent() && outputs(task, order).isEmpty();
    }

    /**
     * The active Runs that keep a Task's next Run from {@code ready} because one of the two runs alone, by Handle of
     * their Task with the reason; overlapping outputs are not looked at.
     */
    Map<String, String> heldBack(Entry task, PlannedOrder order) {
        boolean alone = runsAlone(task, order);
        var held = new LinkedHashMap<String, String>();
        for (var running : order.tasks()) {
            if (running.running() && (alone || runsAlone(running, order))) {
                held.put(running.handle().toString(), (alone ? "it declares no outputs and runs alone, not beside "
                        : "it cannot run beside one that declares no outputs, ") + "the running " + running.handle()
                        + " of Group " + running.group());
            }
        }
        return held;
    }

    /** Ready to start; a Task that does not render is not. */
    boolean ready(Entry t, Map<String, Entry> byId, PlannedOrder order) {
        return turn(t, byId, order).filter(List::isEmpty).isPresent();
    }

    private Optional<String> unsatisfied(Map<String, Object> input, Map<String, Entry> byId, PlannedOrder order) {
        var files = context.files();
        var root = context.workspace().root();
        if (input.get("from") instanceof String from) {
            var loop = byId.get(from);
            if (loop == null || !loop.isLoop()) {
                return Optional.of("input from " + from + " is not a Loop.");
            }
            return order.isDone(loop) ? Optional.empty()
                    : Optional.of("input from " + loop.handle() + " waits for all its instances.");
        }
        if (input.get("glob") instanceof String glob) {
            return files.glob(root, glob).isEmpty()
                    ? Optional.of("input " + glob + " matches no file.") : Optional.empty();
        }
        if (input.get("id") instanceof String id) {
            var doc = context.documents().find(id);
            if (doc.isEmpty()) {
                return Optional.of("input " + id + " does not exist.");
            }
            String minimum = input.get("min-status") instanceof String m ? m : "approved";
            String status = String.valueOf(doc.get().status());
            if (STATUS_RANK.indexOf(status) < STATUS_RANK.indexOf(minimum)) {
                return Optional.of("input " + doc.get().handle() + " is " + status + ", not yet " + minimum + ".");
            }
            return Optional.empty();
        }
        return Optional.of("input " + input + " names neither a Document (id), a glob nor a Loop (from).");
    }
}
