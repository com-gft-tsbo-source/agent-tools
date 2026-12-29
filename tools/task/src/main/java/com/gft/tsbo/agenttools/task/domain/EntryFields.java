package com.gft.tsbo.agenttools.task.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The fields a caller may give each kind of Task List entry, on {@code create} and as a Loop step, and the shape
 * rules of Sets and iteration that the schemas cannot express. Fields the Tool maintains are not among them.
 */
public final class EntryFields {

    public static final List<String> COMMON = List.of("type", "title", "description", "group", "depends-on");
    public static final List<String> TASK = List.of("role", "template", "review", "display", "labels", "inputs",
            "outputs", "vars", "render", "delims", "command", "callable", "update", "preflight", "quality-check",
            "consult", TaskType.FIELD);
    public static final List<String> SET = List.of("generator", "format", "separator", "key", "mode", "timeout",
            "vars", "render", "delims");
    public static final List<String> LOOP = List.of("for-each", "do", "vars", "render", "delims", "preflight",
            "quality-check", "consult");
    public static final List<String> GENERATORS = List.of("command", "task", "template", "list", "outputs-of");

    private EntryFields() {
    }

    /** @throws IllegalArgumentException for a type other than task, set or loop */
    public static List<String> of(String type) {
        return switch (type) {
            case Entry.TASK -> TASK;
            case Entry.SET -> SET;
            case Entry.LOOP -> LOOP;
            default -> throw new IllegalArgumentException("type must be task, set or loop, not '" + type + "'.");
        };
    }

    /** Everything wrong with an entry's own fields, as one message each; {@code at} names it. */
    public static List<String> check(String type, Map<String, Object> fields, String at) {
        var problems = new ArrayList<String>();
        List<String> allowed;
        try {
            allowed = of(type);
        } catch (IllegalArgumentException e) {
            problems.add(at + ": " + e.getMessage());
            return problems;
        }
        fields.keySet().stream().filter(k -> !allowed.contains(k) && !COMMON.contains(k))
                .forEach(k -> problems.add(at + ": a " + type + " has no field '" + k + "'."));
        if (Entry.SET.equals(type)) {
            var generator = Entry.map(fields.get("generator"));
            if (generator.size() != 1 || !GENERATORS.contains(generator.keySet().iterator().next())) {
                problems.add(at + ": a Set's generator has exactly one of " + GENERATORS + ", not "
                        + generator.keySet() + ".");
            }
        }
        if (Entry.LOOP.equals(type)) {
            if (!(Entry.map(fields.get("for-each")).get("set") instanceof String)) {
                problems.add(at + ": a Loop needs for-each.set.");
            }
            problems.addAll(checkSteps(Entry.maps(fields.get("do")), at));
        }
        if (Boolean.TRUE.equals(fields.get("callable")) && !(fields.get("command") instanceof String)) {
            problems.add(at + ": only Command Tasks can be callable.");
        }
        return problems;
    }

    /** A Loop's steps, recursively: known types, known fields, no static Set. */
    public static List<String> checkSteps(List<Map<String, Object>> steps, String at) {
        var problems = new ArrayList<String>();
        if (steps.isEmpty()) {
            problems.add(at + ": a Loop needs at least one step under do.");
        }
        for (int i = 0; i < steps.size(); i++) {
            var step = steps.get(i);
            String type = step.get("type") instanceof String t ? t : Entry.TASK;
            String where = at + " do[" + i + "]";
            if (Entry.SET.equals(type) && "static".equals(step.get("mode"))) {
                problems.add(where + ": a static Set cannot be a step of a Loop.");
            }
            if (step.containsKey(Preflight.FIELD)) {
                problems.add(where + ": a step takes its Loop's preflight, not one of its own.");
            }
            if (step.containsKey(QualityCheck.FIELD)) {
                problems.add(where + ": a step takes its Loop's quality-check, not one of its own.");
            }
            if (step.containsKey(Consult.FIELD)) {
                problems.add(where + ": a step takes its Loop's consult, not one of its own.");
            }
            if (step.containsKey(TaskType.FIELD)) {
                problems.add(where + ": a step has no " + TaskType.FIELD + "; its Instance Tasks are ordinary ones.");
            }
            if (step.get("description") instanceof String d && TaskBody.readsAsClarifications(d)) {
                problems.add(where + ": the description has a line '" + Decision.SECTION + "' followed by the heading "
                        + "of an entry, which would be read as the Clarifications of its instances.");
            }
            problems.addAll(check(type, step, where));
        }
        return problems;
    }
}
