package com.gft.tsbo.agenttools.task.domain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Whether a Group has its review and its closing, and whether they come in order (The review and the closing of a
 * Group as special Tasks items 7 and 9). A cancelled entry counts nowhere, not even as a link between two others.
 *
 * @param entries the entries of the Task List in Planned Order
 * @param byId    the entries by ID and Handle
 */
public record ReviewAndClose(List<Entry> entries, Map<String, Entry> byId) {

    /** The Group's field that opts out of both Tasks; {@link #NONE} is its only value. */
    public static final String FIELD = "review-and-close";
    public static final String NONE = "none";

    /** The review and the closing {@code group} lacks although its own detailing is done, one message each. */
    public List<String> missing(Entry group) {
        if (NONE.equals(group.fm().get(FIELD))) {
            return List.of();
        }
        return special(group.group(), TaskType.GROUP_DETAIL).filter(t -> t.state() == TaskState.DONE).findFirst()
                .map(detail -> Stream.of(TaskType.GROUP_REVIEW, TaskType.GROUP_CLOSE)
                        .filter(type -> special(group.group(), type).findAny().isEmpty())
                        .map(type -> "has no " + type.text() + " Task, though " + detail.handle() + " has detailed it; "
                                + "create one, or opt out with " + FIELD + " " + NONE + ".").toList())
                .orElse(List.of());
    }

    /**
     * What is wrong with the place of {@code task}, a Group's review or closing: every other entry of the Group is
     * before the review or after it, and before the closing. Empty once the closing is done.
     */
    public Optional<String> disorder(Entry task) {
        var type = TaskType.of(task);
        boolean review = type.filter(TaskType.GROUP_REVIEW::equals).isPresent();
        if (!review && type.filter(TaskType.GROUP_CLOSE::equals).isEmpty() || !counts(task)
                || special(task.group(), TaskType.GROUP_CLOSE).anyMatch(t -> t.state() == TaskState.DONE)) {
            return Optional.empty();
        }
        var before = before(task);
        var loops = entries.stream().filter(Entry::isLoop).toList();
        String wrong = entries.stream().filter(e -> e.group().equals(task.group()) && counts(e))
                .filter(e -> !TaskType.of(e).equals(type)) // a second one of the type has its own warning
                .filter(e -> !review || !TaskType.of(e).equals(Optional.of(TaskType.GROUP_CLOSE)))
                .filter(e -> loops.stream().noneMatch(e::derivesFrom)) // covered by its Loop
                .filter(e -> !before.contains(e.id()) && !(review && before(e).contains(task.id())))
                .map(e -> e.handle().toString()).collect(Collectors.joining(", "));
        if (wrong.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(review
                ? "is the Group's group-review, but neither depends on nor comes before " + wrong
                        + "; every other Task is before the review or depends on it."
                : "is the Group's group-close, but does not depend on " + wrong
                        + "; the closing depends on every other Task.");
    }

    private Stream<Entry> special(String group, TaskType type) {
        return entries.stream().filter(e -> e.group().equals(group) && counts(e)
                && TaskType.of(e).filter(type::equals).isPresent());
    }

    /** Whether an entry takes part: not a cancelled one, a callable, or a Task that details another Group. */
    private boolean counts(Entry e) {
        return e.isWork() && !cancelled(e) && !e.callable() && !TaskType.detailsAnotherGroup(e, byId);
    }

    private static boolean cancelled(Entry e) {
        return e.isTask() && e.state() == TaskState.CANCELLED;
    }

    /** What {@code entry} waits for: its dependencies, the Sets a Loop iterates and the Loop a Set reads. */
    private static List<String> awaited(Entry entry) {
        var refs = new ArrayList<>(entry.dependsOn());
        addSets(entry.fm(), refs);
        if (Entry.map(entry.fm().get("generator")).get("outputs-of") instanceof String loop) {
            refs.add(loop);
        }
        return refs;
    }

    /** Adds the Set of the Loop with these fields and those of the Loops nested in its steps. */
    private static void addSets(Map<String, Object> loop, List<String> refs) {
        if (Entry.map(loop.get("for-each")).get("set") instanceof String set) {
            refs.add(set);
        }
        Entry.maps(loop.get("do")).forEach(step -> addSets(step, refs));
    }

    /** The IDs of everything {@code entry} waits for, directly or not. */
    private Set<String> before(Entry entry) {
        var found = new HashSet<String>();
        var open = new ArrayDeque<>(awaited(entry));
        while (!open.isEmpty()) {
            var next = byId.get(open.remove());
            if (next != null && !cancelled(next) && found.add(next.id())) {
                open.addAll(awaited(next));
            }
        }
        return found;
    }
}
