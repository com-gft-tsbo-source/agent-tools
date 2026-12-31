package com.gft.tsbo.agenttools.task.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The steps of a new Loop with what they take from their Group and their Loop (Instance Tasks and their Group's other
 * defaults): a Task step and a nested Loop take the Group's defaults their type has under their own fields, {@code null}
 * declining one; a Set step takes none. {@code vars} are merged variable by variable, the step's over its Loop's, an
 * inner Loop's over an outer one's, over the Group's default ones. Expansion copies the steps as stored.
 */
public final class LoopSteps {

    private static final String VARS = "vars";
    private static final String STEPS = "do";
    /** The Loop's own blocks, which expansion gives its instances; a step has none. */
    private static final List<String> FROM_LOOP = List.of(Preflight.FIELD, QualityCheck.FIELD, Consult.FIELD);

    private LoopSteps() {
    }

    /**
     * @param steps    the Loop's steps, already checked by {@link EntryFields#check}
     * @param defaults the Group's defaults
     * @param loopVars the Loop's own {@code vars}, over those of the Loops around it
     */
    public static List<Map<String, Object>> merged(List<Map<String, Object>> steps, Map<String, Object> defaults,
            Map<String, Object> loopVars) {
        var out = new ArrayList<Map<String, Object>>();
        for (var step : steps) {
            out.add(merged(step, defaults, loopVars));
        }
        return out;
    }

    private static Map<String, Object> merged(Map<String, Object> step, Map<String, Object> defaults,
            Map<String, Object> loopVars) {
        String type = step.get("type") instanceof String t ? t : Entry.TASK;
        var inherited = Entry.SET.equals(type) ? Map.<String, Object>of() : defaults;
        var fields = new LinkedHashMap<String, Object>(step);
        for (var key : EntryFields.of(type)) {
            if (!step.containsKey(key) && inherited.get(key) != null && !FROM_LOOP.contains(key)) {
                fields.put(key, inherited.get(key));
            }
        }
        String delimiter = fields.get("delims") instanceof List<?> d && !d.isEmpty() ? String.valueOf(d.get(0)) : "{{";
        var own = Entry.map(step.get(VARS));
        var vars = over(over(declines(step) ? Map.of() : Entry.map(inherited.get(VARS)), loopVars, delimiter), own,
                delimiter);
        if (vars.isEmpty()) {
            fields.remove(VARS);
        } else {
            fields.put(VARS, vars);
        }
        if (Entry.LOOP.equals(type)) {
            fields.put(STEPS, merged(Entry.maps(step.get(STEPS)), withoutDeclined(step, defaults),
                    over(loopVars, own, delimiter)));
        }
        fields.values().removeIf(v -> v == null);
        return fields;
    }

    /** The Group's defaults for a Loop's steps: without its {@code vars} when the Loop declines them. */
    public static Map<String, Object> withoutDeclined(Map<String, Object> loop, Map<String, Object> defaults) {
        if (!declines(loop)) {
            return defaults;
        }
        var out = new LinkedHashMap<String, Object>(defaults);
        out.remove(VARS);
        return out;
    }

    private static boolean declines(Map<String, Object> fields) {
        return fields.containsKey(VARS) && fields.get(VARS) == null;
    }

    /**
     * Variables render in order, each seeing those before it. So an overriding plain value keeps the place of the one it
     * replaces, for the variables that refer to it; one with a template goes to the end, after all it may refer to.
     */
    private static Map<String, Object> over(Map<String, Object> below, Map<String, Object> above, String delimiter) {
        var out = new LinkedHashMap<String, Object>(below);
        above.forEach((key, value) -> {
            if (String.valueOf(value).contains(delimiter)) {
                out.remove(key);
            }
            out.put(key, value);
        });
        return out;
    }
}
