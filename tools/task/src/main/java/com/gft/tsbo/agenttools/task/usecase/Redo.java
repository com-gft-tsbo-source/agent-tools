package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.History.Operation;
import com.gft.tsbo.agenttools.common.domain.document.Revisions;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Operations;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.domain.TaskStatus;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code redo} (Templated Task definitions, Sets and iteration): reopens done or in-review Tasks (running ones are
 * released as aborted first, an open Dialogue of one awaiting-human is abandoned, Drafts and Consult Levels item 15) and, transitively, everything that depends on them. Redoing a Set or Loop cancels the
 * Loops' instances and opens them again, so they are produced and expanded anew. Approved outputs stay frozen; the
 * next {@code finish} produces superseding Documents.
 */
final class Redo {

    private static final List<String> DEFAULT_STATUSES = List.of("done", "in-review");

    private final TaskListContext context;
    private final Recovery recovery;
    private final ReadModel read;

    Redo(TaskListContext context, Recovery recovery, ReadModel read) {
        this.context = context;
        this.recovery = recovery;
        this.read = read;
    }

    /** What a redo changes, in the order it changes it. */
    private record Plan(Set<Entry> reopen, Set<Entry> release, Set<Entry> cancel, Set<Entry> reset) {
    }

    /**
     * @param to {@code draft} or {@code open} (the default): where the given entry goes (Drafts and Consult Levels
     *           item 5); its dependants always go to {@code open}
     */
    Map<String, Object> redo(String ref, String groupKey, List<String> statuses, String to, boolean dryRun) {
        if ((ref == null) == (groupKey == null)) {
            throw ToolException.usage("Give a Task, Set or Loop, or --group, but not both.");
        }
        boolean toDraft = "draft".equals(to);
        if (toDraft && groupKey != null) {
            throw ToolException.usage("--to draft takes one Task with --entry, not --group.");
        }
        var wanted = statuses.isEmpty() ? DEFAULT_STATUSES : statuses;
        var order = context.order();
        var starts = new ArrayList<Entry>();
        String reason;
        Entry drafted = null;
        if (ref != null) {
            var entry = context.entry(ref);
            if (!entry.isWork()) {
                throw ToolException.usage(ref + " is a Group; redo it with --group " + entry.group() + ".");
            }
            if (toDraft && !entry.isTask()) {
                throw ToolException.usage("--to draft takes a Task; " + entry.handle() + " is a "
                        + (entry.isSet() ? Entry.SET : Entry.LOOP) + ".");
            }
            if (toDraft) {
                drafted = entry;
            }
            starts.add(entry);
            reason = "redo " + entry.handle();
        } else {
            var group = context.group(groupKey);
            order.tasks().stream().filter(t -> t.isTask() && t.group().equals(group.group()))
                    .filter(t -> wanted.contains(t.status()) || t.state() == TaskState.IN_PROGRESS
                            || t.state() == TaskState.AWAITING_HUMAN)
                    .forEach(starts::add);
            reason = "group vars changed (redo --group " + group.group() + ")";
        }
        var plan = plan(starts, order);
        if (!dryRun) {
            apply(plan, reason, drafted, Operations.REDO, "reopened: " + reason);
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("dry-run", dryRun);
        result.put("reopened", handles(plan.reopen()));
        result.put("released", handles(plan.release()));
        result.put("cancelled", handles(plan.cancel()));
        result.put("reset", handles(plan.reset()));
        return result;
    }

    /**
     * The human command {@code preflight}: an {@code open} or {@code done} Task with a Preflight goes to {@code draft}
     * with {@code stage: preflight}; on a done Task it walks as {@code redo --to draft} does, so its dependants wait
     * again (Drafts and Consult Levels item 4, Detailing T-0069 item 3).
     */
    Map<String, Object> preflight(String ref, long revision, String reason, boolean asAgent) {
        if (asAgent) {
            throw new ToolException(Problem.rejected("Only a human runs a Task's Preflight again (preflight)."));
        }
        var t = context.task(ref);
        Revisions.require(t.handle(), t.revision(), revision);
        if (!t.hasPreflight()) {
            throw new ToolException(Problem.rejected(t.handle() + " has no Preflight."));
        }
        Transitions.refusePendingCheck(t);
        if (t.state() != TaskState.OPEN && t.state() != TaskState.DONE) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status()
                    + "; preflight takes an open or done Task."));
        }
        String line = "preflight" + (reason == null ? "" : ": " + reason);
        if (t.state() == TaskState.OPEN) {
            context.change(t, revision, Operations.PREFLIGHT, line, TaskStatus::writeDraft, null, false);
        } else {
            apply(plan(List.of(t), context.order()), "preflight " + t.handle(), t, Operations.PREFLIGHT, line);
        }
        return read.detail(t.id());
    }

    private Plan plan(List<Entry> starts, PlannedOrder order) {
        var plan = new Plan(new LinkedHashSet<>(), new LinkedHashSet<>(), new LinkedHashSet<>(), new LinkedHashSet<>());
        var queue = new ArrayList<>(starts);
        var seen = new LinkedHashSet<String>();
        while (!queue.isEmpty()) {
            var e = queue.remove(0);
            if (!seen.add(e.id())) {
                continue;
            }
            if ((e.isSet() || e.isLoop()) && e.state() == TaskState.CANCELLED) {
                continue;
            }
            if (e.isSet()) {
                if (e.state() != TaskState.OPEN) {
                    plan.reset().add(e);
                }
                order.tasks().stream().filter(Entry::isLoop).filter(l -> refersToSet(l, e)).forEach(queue::add);
            } else if (e.isLoop()) {
                if (e.state() != TaskState.OPEN) {
                    plan.reset().add(e);
                    cancelInstances(e, order, plan);
                }
            } else if (e.state() == TaskState.IN_PROGRESS) {
                plan.release().add(e);
                plan.reopen().add(e);
            } else if (e.state() == TaskState.DONE || e.state() == TaskState.IN_REVIEW
                    || e.state() == TaskState.AWAITING_HUMAN) {
                plan.reopen().add(e);
            } else if (!starts.contains(e)) {
                continue; // an open or cancelled dependant needs nothing, nor do its dependants
            }
            // What depends on e, and, for an instance, what depends on its Loop and any outer Loop.
            var targets = new ArrayList<Entry>(List.of(e));
            targets.addAll(loopsAbove(e, order));
            for (var target : targets) {
                for (var t : order.tasks()) {
                    if (dependsOn(t, target) && !plan.cancel().contains(t)) {
                        queue.add(t);
                    }
                }
            }
        }
        return plan;
    }

    /** The Loops an instance was expanded from, innermost first. */
    private static List<Entry> loopsAbove(Entry e, PlannedOrder order) {
        var loops = new ArrayList<Entry>();
        var current = e;
        while (true) {
            var from = current;
            var parent = order.tasks().stream().filter(Entry::isLoop).filter(from::derivesFrom).findFirst();
            if (parent.isEmpty() || loops.contains(parent.get())) {
                return loops;
            }
            loops.add(parent.get());
            current = parent.get();
        }
    }

    private static boolean refersToSet(Entry loop, Entry set) {
        Object ref = Entry.map(loop.fm().get("for-each")).get("set");
        return set.id().equals(ref) || set.handle().toString().equals(ref);
    }

    private static boolean dependsOn(Entry t, Entry e) {
        if (t.dependsOn().contains(e.id()) || t.dependsOn().contains(e.handle().toString())) {
            return true;
        }
        return Entry.maps(t.fm().get("inputs")).stream()
                .anyMatch(i -> e.id().equals(i.get("from")) || e.handle().toString().equals(i.get("from")));
    }

    private static void cancelInstances(Entry loop, PlannedOrder order, Plan plan) {
        for (var instance : order.instancesOf(loop)) {
            if (instance.isTask() && instance.state() == TaskState.IN_PROGRESS) {
                plan.release().add(instance);
            }
            if (instance.state() != TaskState.CANCELLED) {
                plan.cancel().add(instance);
            }
            if (instance.isLoop()) {
                cancelInstances(instance, order, plan);
            }
        }
    }

    /**
     * @param drafted      the entry {@code --to draft} sends to {@code draft}, or {@code null}
     * @param draftedOp    the operation of the drafted entry's line, {@code redo} or {@code preflight}
     * @param draftedLine  the message of that line
     */
    private void apply(Plan plan, String reason, Entry drafted, Operation draftedOp, String draftedLine) {
        for (var e : plan.release()) {
            recovery.release(Operations.REDO, e.id(), null, "aborted", reason);
        }
        for (var e : plan.cancel()) {
            var current = context.entry(e.id());
            context.change(current, current.revision(), Operations.REDO, "cancelled: " + reason,
                    fm -> TaskListContext.put(current, fm, TaskStatus.cancel()), null, false);
        }
        for (var e : plan.reset()) {
            var current = context.entry(e.id());
            context.change(current, current.revision(), Operations.REDO, "reopened: " + reason, fm -> {
                TaskListContext.put(current, fm, TaskStatus.reopen());
                fm.put("attempts", 0L);
            }, null, false);
        }
        for (var e : plan.reopen()) {
            var current = context.entry(e.id());
            boolean toDraft = drafted != null && drafted.id().equals(e.id());
            context.leaving(current, current.revision(), toDraft ? draftedOp : Operations.REDO,
                    toDraft ? draftedLine : "reopened: " + reason, fm -> {
                if (toDraft) {
                    TaskStatus.writeDraft(fm);
                } else {
                    TaskListContext.put(current, fm, TaskStatus.reopen());
                }
                fm.put("attempts", 0L);
                fm.put("rework", 0L);
                fm.remove("agent-approval");
            });
        }
    }

    private static List<String> handles(Set<Entry> entries) {
        return entries.stream().map(e -> e.handle().toString()).toList();
    }
}
