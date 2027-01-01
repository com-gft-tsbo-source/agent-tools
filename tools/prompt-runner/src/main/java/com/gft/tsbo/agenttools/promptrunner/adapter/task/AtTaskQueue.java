package com.gft.tsbo.agenttools.promptrunner.adapter.task;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.promptrunner.port.TaskQueue;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** {@link TaskQueue} on {@code at-task}, called in this JVM. */
public final class AtTaskQueue implements TaskQueue {

    private static final String AT_TASK = "at-task";
    /** The tickets a Task awaits are read with {@link #waits()}, those of the Tasks still waiting included. */
    private static final String AWAITS = "awaits";
    private static final String WAITS_FOR = "waits-for";

    private final InvocationContext context;
    private final Optional<String> group;
    private final boolean parallel;

    /** @param group the key of the Group to be limited to (Interaction Modes in the Tools item 10); empty for all */
    public AtTaskQueue(InvocationContext context, Optional<String> group) {
        this(context, group, false);
    }

    /**
     * @param parallel whether {@link #next} gives what can run beside the running Tasks, the first of
     *                 {@code at-task ready} (The loop of at-prompt-runner item 11), not of {@code at-task next}
     */
    public AtTaskQueue(InvocationContext context, Optional<String> group, boolean parallel) {
        this.context = context;
        this.group = group;
        this.parallel = parallel;
    }

    /** The key of the Group given by key, Handle or Document ID; fails as {@code at-task} does for an unknown one. */
    public static String groupKey(InvocationContext context, String ref) {
        return text((Map<?, ?>) context.call(AT_TASK, "group.show", Map.of("group", ref), null), "key");
    }

    @Override
    public Answer next() {
        var limited = group.<Map<String, Object>>map(g -> Map.of("group", g)).orElse(Map.of());
        return switch (context.callOrStop(AT_TASK, parallel ? "ready" : "next", limited, null)) {
            case Result.Ok ok -> {
                var task = parallel ? maps(ok.body()).getFirst() : (Map<?, ?>) ok.body();
                yield new Ready(text(task, "handle"), text(task, "title"), text(task, "stage"),
                        text(task, "action"), strings(task.get("stale")));
            }
            case Result.Stopped stopped -> stopped(stopped);
            case Result.Report report -> throw new IllegalStateException("at-task reports nothing here.");
        };
    }

    private static Answer stopped(Result.Stopped stopped) {
        var data = stopped.data() instanceof Map<?, ?> m ? m : Map.of();
        return switch (stopped.reason()) {
            case DONE -> new Empty();
            case BUSY -> new Running(strings(data.get("running")));
            case WAITING_FOR_HUMAN -> waiting(data);
            default -> throw new IllegalStateException("at-task stopped with " + stopped.reason().slug() + ".");
        };
    }

    private static Answer waiting(Map<?, ?> data) {
        var entries = maps(data.get("waiting-for-human"));
        var triage = entries.stream().filter(e -> "triage".equals(e.get("kind"))).map(AtTaskQueue::triage).toList();
        return !triage.isEmpty() ? new Untriaged(triage) : new Waiting(entries.stream()
                .filter(e -> !AWAITS.equals(e.get("kind"))).map(AtTaskQueue::entry).toList(),
                strings(data.get("disabled-groups")));
    }

    private static Triage triage(Map<?, ?> given) {
        return new Triage(text(given, "ticket"), text(given, "title"), text(given, "ticket-status"),
                strings(given.get("amends")), strings(given.get("tasks")), text(given, "reason"));
    }

    private static Entry entry(Map<?, ?> given) {
        var more = new LinkedHashMap<String, Object>();
        for (var key : List.of("ticket", "stage", "dialogue")) {
            if (given.get(key) != null) {
                more.put(key, text(given, key));
            }
        }
        // The kind of an entry is what the Task waits as: with a Blocker, for one outside the Group, else its status.
        if (given.get(WAITS_FOR) != null) {
            more.put(WAITS_FOR, strings(given.get(WAITS_FOR)));
        } else if (given.get("blocker") == null) {
            more.put("task-status", text(given, "kind"));
        }
        return new Entry(text(given, "task"), text(given, "reason"), text(given, "blocker"), more);
    }

    @Override
    public List<Wait> waits() {
        var waits = new ArrayList<Wait>();
        var list = (Map<?, ?>) context.call(AT_TASK, "list", Map.of(), null);
        for (var listedGroup : maps(list.get("groups"))) {
            boolean within = group.isEmpty() || group.get().equals(text(listedGroup, "key"));
            for (var listed : maps(listedGroup.get("tasks"))) {
                String handle = text(listed, "handle");
                var task = (Map<?, ?>) context.call(AT_TASK, "show", Map.of("task", handle), null);
                for (var w : maps(task.get("waits-on"))) {
                    var via = Via.valueOf(text(w, "via").toUpperCase(Locale.ROOT));
                    if (within || via == Via.BLOCKER) {
                        waits.add(new Wait(handle, text(w, "ticket"), via, text(w, "source")));
                    }
                }
            }
        }
        return waits;
    }

    @Override
    public Map<String, String> titles(Collection<String> handles) {
        var titles = new LinkedHashMap<String, String>();
        var resolved = (Map<?, ?>) context.call(AT_TASK, "resolve", Map.of("refs", List.copyOf(handles)), null);
        for (var result : maps(resolved.get("results"))) {
            titles.put(text(result, "ref"), text(result, "title"));
        }
        return titles;
    }

    @Override
    public Set<String> groups() {
        var keys = new LinkedHashSet<String>();
        maps(context.call(AT_TASK, "group.list", Map.of(), null)).forEach(g -> keys.add(text(g, "key")));
        return keys;
    }

    private static List<Map<?, ?>> maps(Object value) {
        var maps = new ArrayList<Map<?, ?>>();
        if (value instanceof List<?> list) {
            list.forEach(item -> maps.add((Map<?, ?>) item));
        }
        return maps;
    }

    private static List<String> strings(Object value) {
        return value instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
    }

    private static String text(Map<?, ?> tree, String key) {
        return tree.get(key) == null ? null : String.valueOf(tree.get(key));
    }
}
