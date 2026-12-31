package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A Task List entry (Group or Task) as the index holds it: identity plus raw, unrendered frontmatter.
 * Structural fields are never rendered, so readiness and Planned Order can be computed from the index alone.
 */
public record Entry(DocumentIndex.Entry index) {

    public static final String GROUP = "group";
    public static final String TASK = "task";
    public static final String SET = "set";
    public static final String LOOP = "loop";
    public static final String DEFAULT_GROUP = "default";
    /** The rel of a Task's ref to a ticket it waits on (Enforcing Preflight and ticket waits in at-task item 8). */
    public static final String AWAITS = "awaits";

    public Map<String, Object> fm() {
        return index.frontmatter();
    }

    public Handle handle() {
        return index.handle();
    }

    public String id() {
        return index.id().toString();
    }

    public boolean isGroup() {
        return GROUP.equals(index.type());
    }

    public boolean isTask() {
        return TASK.equals(index.type());
    }

    public boolean isSet() {
        return SET.equals(index.type());
    }

    public boolean isLoop() {
        return LOOP.equals(index.type());
    }

    /** A Task, Set or Loop: an entry with a place in Planned Order (Groups have none). */
    public boolean isWork() {
        return isTask() || isSet() || isLoop();
    }

    /** A Group switched off by {@code group disable}: its Tasks are skipped until it is enabled. */
    public boolean disabled() {
        return isGroup() && "disabled".equals(fm().get("status"));
    }

    public String status() {
        return String.valueOf(fm().get("status"));
    }

    public TaskState state() {
        return TaskState.of(status());
    }

    /** A Task's status and Stage as one value (see {@link TaskStatus}). */
    public TaskStatus taskStatus() {
        return TaskStatus.of(fm());
    }

    /** A Task's Stage as {@link TaskStatus} derives it; none where its status has none, and for any other entry. */
    public Optional<String> stage() {
        return isTask() ? Optional.ofNullable(taskStatus().stage()) : Optional.empty();
    }

    public String title() {
        return String.valueOf(fm().get("title"));
    }

    /** {@code display} if set (unrendered), else the title. */
    public String label() {
        return fm().get("display") instanceof String d ? d : title();
    }

    /** A Task's Group key; a Group's own key. */
    public String group() {
        Object key = isGroup() ? fm().get("key") : fm().get("group");
        return key == null ? DEFAULT_GROUP : String.valueOf(key);
    }

    /** The position in its kind's order: {@code order} if set, else the Handle number. */
    public double order() {
        return fm().get("order") instanceof Number n ? n.doubleValue() : handle().number();
    }

    /** 0 for a hand-written entry without one; lint reports it. */
    public long revision() {
        return fm().get("revision") instanceof Number n ? n.longValue() : 0;
    }

    public boolean callable() {
        return Boolean.TRUE.equals(fm().get("callable"));
    }

    /** Whether the entry has a Preflight (see {@link Preflight#has(String, Map)}). */
    public boolean hasPreflight() {
        return Preflight.has(index.type(), fm());
    }

    /** Whether the entry is a Task with a prompt: no Command, callable or Update Task (see {@link #hasPrompt}). */
    public boolean hasPrompt() {
        return hasPrompt(index.type(), fm());
    }

    /**
     * Whether an entry of {@code type} with the fields {@code fm} is a Task with a prompt: a Task that runs no
     * {@code command} (a callable Task is a Command Task) and is no Update Task.
     */
    public static boolean hasPrompt(String type, Map<String, Object> fm) {
        return TASK.equals(type) && !fm.containsKey("command") && !fm.containsKey("update");
    }

    /**
     * The statuses a Task is Ready from: {@code open}, and {@code draft} with a Preflight, which is handed out for its
     * Preflight Run under the rules of an open Task (Drafts and Consult Levels item 2, Detailing T-0069 item 1), and
     * {@code in-review} or {@code done} with a manual Quality check pending (Stages and Dialogues in the one value
     * item 4).
     */
    public boolean readyStatus() {
        return state() == TaskState.OPEN || state() == TaskState.DRAFT && hasPreflight() || pendingManualCheck();
    }

    /** Whether a Quality check a human asked for waits on an {@code in-review} or {@code done} Task. */
    public boolean pendingManualCheck() {
        return isTask() && (state() == TaskState.IN_REVIEW || state() == TaskState.DONE)
                && taskStatus().isQualityCheck();
    }

    /** Whether a Run holds the review of the Task ({@code review claim}), under a Lease while the status stays. */
    public boolean reviewClaimed() {
        return isTask() && state() == TaskState.IN_REVIEW && string("run").isPresent();
    }

    /** Whether a Run works on the Task: one of its Stages, or one that holds its review. */
    public boolean running() {
        return isTask() && state() == TaskState.IN_PROGRESS || reviewClaimed();
    }

    /** Document IDs (or hand-written Handles) of the Tasks this one depends on. */
    public List<String> dependsOn() {
        var ids = new ArrayList<String>();
        for (var ref : maps(fm().get("refs"))) {
            if ("depends-on".equals(ref.get("rel")) && ref.get("id") != null) {
                ids.add(String.valueOf(ref.get("id")));
            }
        }
        return ids;
    }

    /** The Handles (or IDs, where no Handle was written) of the tickets this Task {@code awaits}. */
    public List<String> awaits() {
        var tickets = new ArrayList<String>();
        for (var ref : maps(fm().get("refs"))) {
            if (AWAITS.equals(ref.get("rel")) && ref.get("id") != null) {
                tickets.add(String.valueOf(ref.get("handle") != null ? ref.get("handle") : ref.get("id")));
            }
        }
        return tickets;
    }

    /** Whether this entry has a {@code derives-from} reference to {@code other} (an Instance of a Loop). */
    public boolean derivesFrom(Entry other) {
        return maps(fm().get("refs")).stream().anyMatch(r -> "derives-from".equals(r.get("rel"))
                && (other.id().equals(r.get("id")) || other.handle().toString().equals(r.get("id"))));
    }

    public List<Map<String, Object>> blockers() {
        return maps(fm().get("blockers"));
    }

    public List<Map<String, Object>> openBlockers() {
        return blockers().stream().filter(b -> b.get("resolved") == null).toList();
    }

    public long counter(String field) {
        return fm().get(field) instanceof Number n ? n.longValue() : 0;
    }

    public List<String> labels() {
        return fm().get("labels") instanceof List<?> l ? l.stream().map(String::valueOf).toList() : List.of();
    }

    public Optional<String> string(String field) {
        return fm().get(field) instanceof String s ? Optional.of(s) : Optional.empty();
    }

    /** {@code raw} as a mapping; empty if it is none. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> map(Object raw) {
        return raw instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    /**
     * A mapping of alternating keys and values that keeps their order, for maps written into a file
     * ({@code Map.of} iterates in no fixed order).
     */
    public static Map<String, Object> ordered(Object... keysAndValues) {
        var out = new LinkedHashMap<String, Object>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            out.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return out;
    }

    /** The mappings in {@code raw}; empty if it is no list. */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> maps(Object raw) {
        var out = new ArrayList<Map<String, Object>>();
        if (raw instanceof List<?> list) {
            list.forEach(item -> {
                if (item instanceof Map<?, ?> m) {
                    out.add((Map<String, Object>) m);
                }
            });
        }
        return out;
    }
}
