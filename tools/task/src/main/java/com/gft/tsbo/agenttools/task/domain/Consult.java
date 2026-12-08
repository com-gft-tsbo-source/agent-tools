package com.gft.tsbo.agenttools.task.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.regex.Pattern;

/**
 * The Consult Levels {@code {preflight: {level, when}, execute: {level, when}}} of a Task or Loop (Drafts and Consult
 * Levels item 7): how freely an Agent may start a Dialogue in each Stage. The Quality check has none. The file keeps
 * the block as merged on create and changed by {@code update}; a Stage or field left out is read over the built-in
 * values, {@code tentative} for the Preflight and {@code forbidden} for Execute, with no {@code when}.
 */
public final class Consult {

    public static final String FIELD = "consult";
    public static final List<String> STAGES = List.of("preflight", "execute");
    public static final String FORBIDDEN = "forbidden";
    public static final String TENTATIVE = "tentative";
    public static final String ALLOWED = "allowed";
    public static final String REQUIRED = "required";
    public static final List<String> LEVELS = List.of(FORBIDDEN, TENTATIVE, ALLOWED, REQUIRED);
    public static final String LEVEL = "level";
    public static final String WHEN = "when";
    /** The built-in Prompt of a Dialogue session, rendered for a Task awaiting the human. */
    public static final String TEMPLATE = "dialogue/consult";
    private static final Map<String, String> DEFAULTS = Map.of("preflight", "tentative", "execute", "forbidden");

    private static final Pattern WHEN_CONDITION = Pattern.compile("when:(\\d+)");
    private static final Pattern PROMPT_CONDITION = Pattern.compile("prompt:\"(.*)\"", Pattern.DOTALL);

    private Consult() {
    }

    /**
     * The condition a {@code consult} names (Drafts and Consult Levels item 8): {@code grilling}, {@code when:<n>}
     * with the number of a {@code when} sentence from 1 (0 for none), or {@code prompt:"<quote>"}.
     */
    public record Condition(String text, int when) {

        static final Condition NONE = new Condition(null, 0);
    }

    /**
     * {@code text} read as a condition: none for {@code null}; empty when it is none of the three forms, or a
     * {@code prompt} with a blank quote.
     */
    public static Optional<Condition> condition(String text) {
        if (text == null) {
            return Optional.of(Condition.NONE);
        }
        if ("grilling".equals(text)) {
            return Optional.of(new Condition(text, 0));
        }
        var when = WHEN_CONDITION.matcher(text);
        if (when.matches()) {
            try {
                int n = Integer.parseInt(when.group(1));
                return Optional.of(new Condition(text, n == 0 ? Integer.MAX_VALUE : n));
            } catch (NumberFormatException e) {
                return Optional.of(new Condition(text, Integer.MAX_VALUE));
            }
        }
        var prompt = PROMPT_CONDITION.matcher(text);
        if (prompt.matches() && !prompt.group(1).isBlank()) {
            return Optional.of(new Condition(text, 0));
        }
        return Optional.empty();
    }

    /** The level in effect for {@code stage} of a Task with frontmatter {@code fm}. */
    public static String level(Map<String, Object> fm, String stage) {
        return String.valueOf(Entry.map(resolved(fm.get(FIELD)).get(stage)).get(LEVEL));
    }

    /** The {@code when} sentences of {@code stage}, unrendered; only their number counts. */
    public static List<?> when(Map<String, Object> fm, String stage) {
        return Entry.map(resolved(fm.get(FIELD)).get(stage)).get(WHEN) instanceof List<?> list ? list : List.of();
    }

    /** Whether the entry shows Consult Levels: every Task with a prompt (the built-in ones at least), a Loop with a block. */
    public static boolean has(String type, Map<String, Object> fm) {
        return Entry.hasPrompt(type, fm) || Entry.LOOP.equals(type) && fm.get(FIELD) instanceof Map<?, ?>;
    }

    /** What is wrong with a block, if anything: no block, a Stage other than the two, a field or level unknown. */
    public static Optional<String> problem(Object block) {
        if (!(block instanceof Map<?, ?> stages)) {
            return Optional.of("A consult is a block {preflight: {level, when}, execute: {level, when}}.");
        }
        for (var entry : stages.entrySet()) {
            String stage = String.valueOf(entry.getKey());
            if (!STAGES.contains(stage)) {
                return Optional.of("consult has no Stage '" + stage + "'; only " + STAGES
                        + " have Consult Levels.");
            }
            if (!(entry.getValue() instanceof Map<?, ?> fields)) {
                return Optional.of("consult." + stage + " is a block {level, when}.");
            }
            for (var field : fields.entrySet()) {
                String name = String.valueOf(field.getKey());
                Object value = field.getValue();
                switch (name) {
                    case LEVEL -> {
                        if (!LEVELS.contains(String.valueOf(value))) {
                            return Optional.of("consult." + stage + ".level is '" + value + "'; it must be one of "
                                    + LEVELS + ".");
                        }
                    }
                    case WHEN -> {
                        if (!(value instanceof List<?> list) || !list.stream().allMatch(String.class::isInstance)) {
                            return Optional.of("consult." + stage + ".when is a list of sentences.");
                        }
                    }
                    default -> {
                        return Optional.of("consult." + stage + " has no field '" + name + "'; only level and when.");
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** {@code over} wins over {@code under} Stage by Stage, then field by field; a {@code when} replaces the whole list. */
    public static Map<String, Object> merged(Object under, Object over) {
        var out = new LinkedHashMap<String, Object>();
        for (var stage : STAGES) {
            var fields = new LinkedHashMap<String, Object>(Entry.map(Entry.map(under).get(stage)));
            fields.putAll(Entry.map(Entry.map(over).get(stage)));
            if (!fields.isEmpty()) {
                out.put(stage, fields);
            }
        }
        return out;
    }

    /** Both Stages, each field over the built-in values: the levels in effect. */
    public static Map<String, Object> resolved(Object block) {
        var out = new LinkedHashMap<String, Object>();
        for (var stage : STAGES) {
            var fields = Entry.map(Entry.map(block).get(stage));
            out.put(stage, Entry.ordered(LEVEL, fields.getOrDefault(LEVEL, DEFAULTS.get(stage)),
                    WHEN, fields.getOrDefault(WHEN, List.of())));
        }
        return out;
    }

    /**
     * What {@code show}, JSON and the Prompt data carry: a Task with a prompt the resolved block, a Loop its block as
     * set, anything else nothing.
     *
     * @param block the entry's block, its {@code when} already rendered
     */
    public static Object shown(String type, Map<String, Object> fm, Object block) {
        if (Entry.hasPrompt(type, fm)) {
            return resolved(block);
        }
        return has(type, fm) ? block : null;
    }

    /** The block with each Stage's {@code when} replaced by {@code render(stage, when)}; the rest as it is. */
    public static Map<String, Object> withWhen(Object block, BiFunction<String, Object, Object> render) {
        var out = new LinkedHashMap<String, Object>();
        Entry.map(block).forEach((stage, raw) -> {
            var fields = new LinkedHashMap<String, Object>(Entry.map(raw));
            if (fields.containsKey(WHEN)) {
                fields.put(WHEN, render.apply(stage, fields.get(WHEN)));
            }
            out.put(stage, fields);
        });
        return out;
    }
}
