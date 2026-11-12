package com.gft.tsbo.agenttools.task.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Planned Order (Group definitions and variables): Group order, then dependencies, then Task order. Group
 * order decides only which Ready Task comes first; it is not a barrier.
 */
public final class PlannedOrder {

    private final List<Entry> groups;
    private final List<Entry> tasks;
    private final Map<String, Integer> groupRank = new HashMap<>();

    public PlannedOrder(List<Entry> entries) {
        this.groups = entries.stream().filter(Entry::isGroup)
                .sorted(Comparator.comparingDouble(Entry::order).thenComparing(Entry::handle)).toList();
        for (int i = 0; i < groups.size(); i++) {
            groupRank.put(groups.get(i).group(), i);
        }
        this.tasks = order(entries.stream().filter(Entry::isWork).toList());
    }

    public List<Entry> groups() {
        return groups;
    }

    /** All Tasks, Sets and Loops in Planned Order. */
    public List<Entry> tasks() {
        return tasks;
    }

    /** The Instance Tasks, Sets and Loops a Loop was expanded into (they derive from it). */
    public List<Entry> instancesOf(Entry loop) {
        return tasks.stream().filter(e -> e.derivesFrom(loop)).toList();
    }

    /**
     * Done for depending on it: a Task or Set that is {@code done}; a Loop once expanded with every instance done
     * or cancelled (recursively for nested Loops).
     */
    public boolean isDone(Entry entry) {
        if (!entry.isLoop()) {
            return entry.state() == TaskState.DONE;
        }
        return entry.state() != TaskState.OPEN && instancesOf(entry).stream()
                .allMatch(i -> i.state() == TaskState.CANCELLED || isDone(i));
    }

    /** The state shown for an entry; a Loop's is derived from its instances. */
    public String derivedStatus(Entry entry) {
        if (!entry.isLoop() || entry.state() == TaskState.OPEN) {
            return entry.status();
        }
        return isDone(entry) ? TaskState.DONE.text() : TaskState.IN_PROGRESS.text();
    }

    public Optional<Entry> group(String key) {
        return groups.stream().filter(g -> g.group().equals(key)).findFirst();
    }

    /** The Group's position; unknown Groups sort last. */
    public int rank(String groupKey) {
        return groupRank.getOrDefault(groupKey, Integer.MAX_VALUE);
    }

    private List<Entry> order(List<Entry> unordered) {
        var sorted = new ArrayList<>(unordered);
        sorted.sort(Comparator.comparingInt((Entry e) -> rank(e.group())).thenComparingDouble(Entry::order)
                .thenComparing(Entry::handle));
        var byId = new HashMap<String, Entry>();
        sorted.forEach(e -> {
            byId.put(e.id(), e);
            byId.put(e.handle().toString(), e);
        });
        var placed = new LinkedHashSet<Entry>();
        var remaining = new ArrayList<>(sorted);
        while (!remaining.isEmpty()) {
            Entry next = null;
            for (var candidate : remaining) {
                boolean depsPlaced = candidate.dependsOn().stream().map(byId::get)
                        .allMatch(dep -> dep == null || placed.contains(dep));
                if (depsPlaced) {
                    next = candidate;
                    break;
                }
            }
            if (next == null) {
                next = remaining.get(0); // a cycle (rejected on create); keep going in sort order
            }
            placed.add(next);
            remaining.remove(next);
        }
        return List.copyOf(placed);
    }

    /** Whether {@code from} depends on {@code to}, directly or transitively. */
    public static boolean reaches(Entry from, String to, Map<String, Entry> byIdOrHandle) {
        var seen = new HashSet<String>();
        var stack = new ArrayList<>(from.dependsOn());
        while (!stack.isEmpty()) {
            var id = stack.remove(stack.size() - 1);
            var entry = byIdOrHandle.get(id);
            if (entry == null || !seen.add(entry.id())) {
                continue;
            }
            if (entry.id().equals(to)) {
                return true;
            }
            stack.addAll(entry.dependsOn());
        }
        return false;
    }
}
