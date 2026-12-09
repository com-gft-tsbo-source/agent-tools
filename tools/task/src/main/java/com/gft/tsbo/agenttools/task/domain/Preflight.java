package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Preflight block {@code {template, role, approve, always}} of a Task or Loop (Preflight and Quality check item
 * 2, The Preflight in P3 item 2). The file keeps what was set; a field left out is read over the built-in values.
 */
public final class Preflight {

    public static final String FIELD = "preflight";
    /** A human omitted the Preflight. */
    public static final String NONE = "none";
    public static final String TEMPLATE = "preflight-task";
    public static final String HUMAN = "human";
    public static final String STAGE = "preflight";
    public static final String EXECUTE = "execute";
    /**
     * The legacy Preflight Pin {@code {revision, refs, matches}}, which the end of a Preflight Run wrote before the
     * Pin moved into the refs; still a Tool field, read only for its migration.
     */
    public static final String PIN = "preflight-pin";
    /** The Preflight Validation Record {@code {revision, policy, run?}}, the Tool field beside the Pins in refs. */
    public static final String VALIDATION = "preflight-validation";
    /**
     * The Task's own fields that are preconditions (Enforcing Preflight and ticket waits in at-task item 4); its
     * Group's {@code vars} and {@code defaults} count through {@code group update}. {@code awaits} counts, so the
     * Preflight runs once its ticket is decided, whoever set it.
     */
    public static final List<String> PRECONDITIONS = List.of("description", "inputs", "outputs", "depends-on",
            "awaits", "vars");

    private Preflight() {
    }

    /**
     * Whether a History line of the Task written since its Pin changes a precondition: a {@code content} line that
     * names one of {@link #PRECONDITIONS} or no field at all (an unmarked line among them), and every {@code refine}
     * and {@code group update} line.
     */
    public static boolean changesPrecondition(History.Entry entry) {
        if (!entry.isContent()) {
            return false;
        }
        if (Operations.REFINE.name().equals(entry.operation())
                || Operations.GROUP_UPDATE.name().equals(entry.operation())) {
            return true;
        }
        return entry.fields().isEmpty() || entry.fields().stream().anyMatch(PRECONDITIONS::contains);
    }

    /**
     * Whether a change of its preconditions sends the Task back to {@code draft}: it has a Preflight and is
     * {@code open} or {@code awaiting-approval} (Enforcing Preflight and ticket waits in at-task item 7); a pending
     * Quality check stays, since the Pin protects Execute only.
     */
    public static boolean reopens(Map<String, Object> fm) {
        String status = String.valueOf(fm.get("status"));
        return has(fm) && (TaskState.OPEN.text().equals(status) && !TaskStatus.of(fm).isQualityCheck()
                || TaskState.AWAITING_APPROVAL.text().equals(status));
    }

    /**
     * Whether an entry of {@code type} with {@code fm} has a Preflight: a Task with a prompt unless a human omitted it
     * ({@code preflight: none}), by default with the built-in block (Enforcing Preflight and ticket waits in at-task
     * item 1, The Preflight in P3 item 1); any other entry, a Loop, only with a block.
     */
    public static boolean has(String type, Map<String, Object> fm) {
        return fm.get(FIELD) instanceof Map<?, ?> || Entry.hasPrompt(type, fm) && !NONE.equals(fm.get(FIELD));
    }

    /** {@link #has(String, Map)} for a stored entry, whose frontmatter names its {@code type}. */
    public static boolean has(Map<String, Object> fm) {
        return has(String.valueOf(fm.get("type")), fm);
    }

    /**
     * The block's fields over the built-in values: {@code template} preflight-task, {@code role} the Task's own,
     * {@code approve} human, {@code always} false.
     */
    public static Map<String, Object> resolved(Map<String, Object> fm) {
        var block = Entry.map(fm.get(FIELD));
        var out = new LinkedHashMap<String, Object>();
        out.put("template", block.getOrDefault("template", TEMPLATE));
        Object role = block.containsKey("role") ? block.get("role") : fm.get("role");
        if (role != null) {
            out.put("role", role);
        }
        out.put("approve", block.getOrDefault("approve", HUMAN));
        out.put("always", block.getOrDefault("always", false));
        return out;
    }

    /** What {@code show} and JSON print: the resolved block, the default one included, {@code none}, or nothing. */
    public static Object shown(String type, Map<String, Object> fm) {
        return has(type, fm) ? resolved(fm) : fm.get(FIELD);
    }

    /** {@code over}'s fields win over {@code under}'s; either may be absent. */
    public static Map<String, Object> merged(Object under, Object over) {
        var out = new LinkedHashMap<String, Object>(Entry.map(under));
        out.putAll(Entry.map(over));
        return out;
    }

    /**
     * Whether the Task's Preflight runs before every Execute: with {@code always: true} every rework entry into
     * {@code open} goes to {@code draft} instead (Preflight and quality check item 2).
     */
    public static boolean always(Map<String, Object> fm) {
        return has(fm) && Boolean.TRUE.equals(resolved(fm).get("always"));
    }

    /** Whether a Preflight Run ends in {@code awaiting-approval} when it changed the Task. */
    public static boolean humanApproves(Map<String, Object> fm) {
        return HUMAN.equals(resolved(fm).get("approve"));
    }
}
