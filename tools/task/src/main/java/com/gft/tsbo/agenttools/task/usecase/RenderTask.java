package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException;
import com.gft.tsbo.agenttools.common.domain.template.Templates;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.History;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Renders a Task definition on read (Templated Task definitions), in fixed order:
 * <ol>
 *   <li>{@code vars}: Workspace config → Transformation Brief → Group {@code vars} → Task {@code vars}; each value
 *       sees the lower layers and the values above it in its own layer;</li>
 *   <li>{@code display}, {@code review}, {@code template}, {@code labels}, {@code inputs}, {@code outputs};</li>
 *   <li>the body (without its History), which also sees {@code task.display} and {@code inputs.*}.</li>
 * </ol>
 * Structural fields ({@code title}, {@code group}, {@code role}, {@code status}, …) are never rendered.
 */
public final class RenderTask {

    public static final List<String> RENDERED = List.of("display", "review", "template", "labels", "inputs",
            "outputs");
    public static final List<String> REVIEWS = List.of("none", "agent", "human", "agent+human");

    /** A field failed to render, or rendered to an invalid value; a usage error (exit 2) wherever it escapes. */
    public static final class RenderException extends ToolException {
        private static final long serialVersionUID = 1L;

        RenderException(String message) {
            super(Problem.usage(message));
        }
    }

    /**
     * @param fields  the rendered {@link #RENDERED} fields that are set
     * @param sources where each top-level {@code vars} key came from, e.g. {@code group orders}
     */
    public record Rendered(Map<String, Object> fields, String description, Map<String, Object> vars,
                           Map<String, String> sources) {

        public String review() {
            return fields.get("review") instanceof String r ? r : "none";
        }
    }

    private final Map<String, Object> configVars;
    private final Map<String, Object> briefVars;

    public RenderTask(Map<String, Object> configVars, Map<String, Object> briefVars) {
        this.configVars = configVars;
        this.briefVars = briefVars;
    }

    /**
     * @param inputs turns the rendered {@code inputs} into {@code inputs.<name>} data for the body (resolved
     *               input Documents); called only when there is a body to render
     * @throws RenderException naming the field
     */
    public Rendered render(Map<String, Object> task, String body, Entry group,
            Function<List<Map<String, Object>>, Map<String, Object>> inputs) {
        boolean render = !Boolean.FALSE.equals(task.get("render"));
        var delims = task.get("delims") instanceof List<?> d && d.size() == 2
                ? List.of(String.valueOf(d.get(0)), String.valueOf(d.get(1))) : List.of("{{", "}}");
        String where = String.valueOf(task.get("handle"));

        var vars = new LinkedHashMap<String, Object>(configVars);
        var sources = new LinkedHashMap<String, String>();
        configVars.keySet().forEach(k -> sources.put(k, "workspace config"));
        vars.putAll(briefVars);
        briefVars.keySet().forEach(k -> sources.put(k, "brief"));
        if (group != null) {
            var groupVars = map(group.fm().get("vars"));
            layer(vars, groupVars, render, delims, where + " (Group " + group.group() + ") vars");
            groupVars.keySet().forEach(k -> sources.put(k, "group " + group.group()));
        }
        var taskVars = map(task.get("vars"));
        layer(vars, taskVars, render, delims, where + " vars");
        taskVars.keySet().forEach(k -> sources.put(k, "task " + where));

        var structural = new LinkedHashMap<String, Object>();
        for (var key : List.of("id", "handle", "type", "title", "status", "group", "role", "command")) {
            if (task.get(key) != null) {
                structural.put(key, task.get(key));
            }
        }
        var data = new LinkedHashMap<String, Object>();
        data.put("task", structural);
        data.put("group", group == null ? Map.of("key", Entry.DEFAULT_GROUP, "title", "Default")
                : Map.of("key", group.group(), "title", group.title()));
        data.put("vars", vars);

        var fields = new LinkedHashMap<String, Object>();
        for (var field : RENDERED) {
            if (task.containsKey(field)) {
                fields.put(field, render ? renderTree(task.get(field), data, delims, where + " " + field)
                        : task.get(field));
            }
        }
        if (fields.get("review") instanceof String review && !REVIEWS.contains(review)) {
            throw new RenderException(where + " review rendered to '" + review + "'; it must be one of " + REVIEWS
                    + ".");
        }
        if (fields.get("display") instanceof String display) {
            structural.put("display", display);
        }
        String description = History.description(body);
        if (!description.isBlank()) {
            var rendered = fields.get("inputs") instanceof List<?> l ? Entry.maps(l) : List.<Map<String, Object>>of();
            data.put("inputs", inputs.apply(rendered));
        }
        if (render) {
            description = renderString(description, data, delims, where + " body");
        }
        return new Rendered(fields, description, vars, sources);
    }

    private static void layer(Map<String, Object> vars, Map<String, Object> layer, boolean render, List<String> delims,
            String where) {
        for (var entry : layer.entrySet()) {
            Object value = render ? renderTree(entry.getValue(), Map.of("vars", new LinkedHashMap<>(vars)), delims,
                    where + "." + entry.getKey()) : entry.getValue();
            vars.put(entry.getKey(), value);
        }
    }

    private static Object renderTree(Object value, Map<String, Object> data, List<String> delims, String where) {
        return switch (value) {
            case String s -> renderString(s, data, delims, where);
            case List<?> list -> {
                var out = new ArrayList<Object>();
                for (int i = 0; i < list.size(); i++) {
                    out.add(renderTree(list.get(i), data, delims, where + "[" + i + "]"));
                }
                yield out;
            }
            case Map<?, ?> map -> {
                var out = new LinkedHashMap<String, Object>();
                map.forEach((k, v) -> out.put(String.valueOf(k), renderTree(v, data, delims, where + "." + k)));
                yield out;
            }
            case null, default -> value;
        };
    }

    private static String renderString(String text, Map<String, Object> data, List<String> delims, String where) {
        if (!text.contains(delims.get(0))) {
            return text;
        }
        try {
            return Templates.builder().delims(delims.get(0), delims.get(1)).build().parse(where, text)
                    .execute(where, data);
        } catch (TemplateException e) {
            throw new RenderException(e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object raw) {
        return raw instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }
}
