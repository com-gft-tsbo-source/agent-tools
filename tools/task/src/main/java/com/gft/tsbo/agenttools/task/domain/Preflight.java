package com.gft.tsbo.agenttools.task.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Preflight block {@code {template, role, approve}} of a Task or Loop (Preflight and Quality check item 2, The
 * Preflight in P3 item 2, Detailing T-0070 item 1). The file keeps what was set; a field left out is read over the
 * built-in values.
 */
public final class Preflight {

    public static final String FIELD = "preflight";
    /** A human omitted the Preflight. */
    public static final String NONE = "none";
    public static final String TEMPLATE = "preflight-task";
    public static final String HUMAN = "human";
    public static final String STAGE = "preflight";
    public static final String EXECUTE = "execute";

    private Preflight() {
    }

    /** Whether {@code fm} carries a block. */
    public static boolean has(Map<String, Object> fm) {
        return fm.get(FIELD) instanceof Map<?, ?>;
    }

    /** The block's fields over the built-in values: {@code template} preflight-task, {@code role} the Task's own. */
    public static Map<String, Object> resolved(Map<String, Object> fm) {
        var block = Entry.map(fm.get(FIELD));
        var out = new LinkedHashMap<String, Object>();
        out.put("template", block.getOrDefault("template", TEMPLATE));
        Object role = block.containsKey("role") ? block.get("role") : fm.get("role");
        if (role != null) {
            out.put("role", role);
        }
        out.put("approve", block.getOrDefault("approve", HUMAN));
        return out;
    }

    /** What {@code show} and JSON print: the resolved block, {@code none}, or nothing. */
    public static Object shown(Map<String, Object> fm) {
        return has(fm) ? resolved(fm) : fm.get(FIELD);
    }

    /** {@code over}'s fields win over {@code under}'s; either may be absent. */
    public static Map<String, Object> merged(Object under, Object over) {
        var out = new LinkedHashMap<String, Object>(Entry.map(under));
        out.putAll(Entry.map(over));
        return out;
    }

    /** Whether a Preflight Run ends in {@code awaiting-approval} when it changed the Task. */
    public static boolean humanApproves(Map<String, Object> fm) {
        return HUMAN.equals(resolved(fm).get("approve"));
    }
}
