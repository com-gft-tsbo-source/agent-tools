package com.gft.tsbo.agenttools.task.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Quality-check block {@code {template, role, always}} of a Task or Loop (Preflight and Quality check items 2 and
 * 5). Unlike the Preflight it has no default: a Task has a Quality check only with a block, and the block as merged
 * needs a {@code template}. The file keeps what was set; {@code role} and {@code always} are read over the Task's role
 * and {@code false}.
 */
public final class QualityCheck {

    public static final String FIELD = "quality-check";
    public static final String STAGE = "quality-check";

    private QualityCheck() {
    }

    /** Whether the entry has a Quality check: a block on a Task with a prompt or a Loop. */
    public static boolean has(String type, Map<String, Object> fm) {
        return fm.get(FIELD) instanceof Map<?, ?> && (Entry.LOOP.equals(type) || Entry.hasPrompt(type, fm));
    }

    /** The block's fields over the Task's role and {@code always: false}. */
    public static Map<String, Object> resolved(Map<String, Object> fm) {
        var block = Entry.map(fm.get(FIELD));
        var out = new LinkedHashMap<String, Object>();
        if (block.get("template") != null) {
            out.put("template", block.get("template"));
        }
        Object role = block.containsKey("role") ? block.get("role") : fm.get("role");
        if (role != null) {
            out.put("role", role);
        }
        out.put("always", block.getOrDefault("always", false));
        return out;
    }

    /**
     * Whether the Quality check is due after an Execute {@code finish}: with {@code always: true} after every one,
     * else after the Task's first successful one only.
     *
     * @param finishedBefore whether an earlier {@code finish} of the Task succeeded
     */
    public static boolean due(String type, Map<String, Object> fm, boolean finishedBefore) {
        return has(type, fm) && (!finishedBefore || Boolean.TRUE.equals(resolved(fm).get("always")));
    }

    /** Whether an item of a {@code quality-check} Finding is an error, which sends the Task back to Execute. */
    public static boolean isError(Object item) {
        return "error".equals(Entry.map(item).get("severity"));
    }

    /** What {@code show} and JSON print: the resolved block, or nothing. */
    public static Object shown(String type, Map<String, Object> fm) {
        return has(type, fm) ? resolved(fm) : null;
    }

    /** Whether the block as merged names its Prompt Template; without one it is refused. */
    public static boolean hasTemplate(Object block) {
        return Entry.map(block).get("template") instanceof String t && !t.isBlank();
    }
}
