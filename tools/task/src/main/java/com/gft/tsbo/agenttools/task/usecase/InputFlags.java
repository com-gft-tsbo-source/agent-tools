package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.task.domain.Entry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One input at a time ({@code --input <name>=<value>}, {@code --remove-input <name>}) for {@code update} and
 * {@code refine} (Adding one input with refine): applied to the inputs of the body, or the Task's own when the body
 * has none. A value with {@code *}, {@code ?} or {@code /} is a glob, any other a Document's Handle or ID, written as
 * given; a ticket is named by its file's glob, since at-task resolves {@code id} inputs through at-doc only.
 *
 * @param put    the inputs to add or replace, by name, in the order given
 * @param remove the names of the inputs to remove
 */
record InputFlags(Map<String, Map<String, Object>> put, List<String> remove) {

    /** Parses the flags; a malformed {@code --input} or a name given to both flags is a usage error. */
    static InputFlags of(List<String> inputs, List<String> removals) {
        var put = new LinkedHashMap<String, Map<String, Object>>();
        for (var input : inputs) {
            int eq = input.indexOf('=');
            if (eq <= 0 || eq == input.length() - 1) {
                throw ToolException.usage("--input takes <name>=<glob|Handle>, not '" + input + "'.");
            }
            String name = input.substring(0, eq);
            String value = input.substring(eq + 1);
            put.put(name, isGlob(value) ? Entry.ordered("name", name, "glob", value)
                    : Entry.ordered("name", name, "id", value));
        }
        var both = removals.stream().filter(put::containsKey).distinct().toList();
        if (!both.isEmpty()) {
            throw ToolException.usage("--input and --remove-input both name " + both + "; give each name once.");
        }
        return new InputFlags(put, List.copyOf(removals));
    }

    private static boolean isGlob(String value) {
        return value.contains("*") || value.contains("?") || value.contains("/");
    }

    boolean isEmpty() {
        return put.isEmpty() && remove.isEmpty();
    }

    /** The {@code id} values, each to name a Document. */
    List<String> ids() {
        return put.values().stream().filter(i -> i.containsKey("id")).map(i -> (String) i.get("id")).toList();
    }

    /**
     * The body with its {@code inputs} changed by the flags; the body unchanged without flags.
     *
     * @param own the Task's stored inputs, used when the body has none
     */
    Map<String, Object> applyTo(Map<String, Object> body, Object own) {
        if (isEmpty()) {
            return body;
        }
        var inputs = new ArrayList<Map<String, Object>>(Entry.maps(body.containsKey("inputs")
                ? body.get("inputs") : own));
        for (var name : remove) {
            if (!inputs.removeIf(i -> name.equals(i.get("name")))) {
                throw new ToolException(Problem.rejected("The Task has no input named '" + name + "' to remove."));
            }
        }
        put.forEach((name, input) -> {
            int at = indexOf(inputs, name);
            if (at < 0) {
                inputs.add(input);
            } else {
                inputs.set(at, input);
            }
        });
        var changed = new LinkedHashMap<>(body);
        changed.put("inputs", inputs);
        return changed;
    }

    private static int indexOf(List<Map<String, Object>> inputs, String name) {
        for (int i = 0; i < inputs.size(); i++) {
            if (name.equals(inputs.get(i).get("name"))) {
                return i;
            }
        }
        return -1;
    }
}
