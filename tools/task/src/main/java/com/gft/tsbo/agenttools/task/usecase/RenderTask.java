package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException;
import com.gft.tsbo.agenttools.common.domain.template.Templates;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts.Vars;
import com.gft.tsbo.agenttools.task.domain.Consult;
import com.gft.tsbo.agenttools.task.domain.Dialogue;
import com.gft.tsbo.agenttools.task.domain.Entry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Renders a Task definition on read (Templated Task definitions), in fixed order:
 * <ol>
 *   <li>{@code vars}: Workspace config → Transformation Brief → Group {@code vars} → Task {@code vars}; each value
 *       sees the lower layers and the values above it in its own layer;</li>
 *   <li>{@code display}, {@code review}, {@code template}, {@code labels}, {@code inputs}, {@code outputs}, the
 *       {@code command} of a Command Task (The command of a Task as a template), and of {@code consult} only the
 *       {@code when} sentences;</li>
 *   <li>the body (without its History), which also sees {@code task.display} and {@code inputs.*}.</li>
 * </ol>
 * Structural fields ({@code title}, {@code group}, {@code role}, {@code status}, …) are never rendered.
 */
public final class RenderTask {

    public static final List<String> RENDERED = List.of("display", "review", "template", "labels", "inputs",
            "outputs", "command");
    public static final List<String> REVIEWS = List.of("none", "agent", "human", "agent+human");

    /** A field failed to render, or rendered to an invalid value; a usage error (exit 2) wherever it escapes. */
    public static final class RenderException extends ToolException {
        private static final long serialVersionUID = 1L;

        RenderException(String message) {
            super(Problem.usage(message));
        }
    }

    /**
     * @param fields  the rendered {@link #RENDERED} fields that are set, the {@code command} of a callable Task as
     *                it is, and {@code consult} with its {@code when} rendered
     * @param sources where each top-level {@code vars} key came from, e.g. {@code group orders}
     */
    public record Rendered(Map<String, Object> fields, String description, Map<String, Object> vars,
                           Map<String, String> sources) {

        public String review() {
            return fields.get("review") instanceof String r ? r : "none";
        }

        /** A rendered list field ({@code inputs}, {@code outputs}) as its mappings; empty if it is not set. */
        public List<Map<String, Object>> maps(String field) {
            return Entry.maps(fields.get(field));
        }
    }

    private final Map<String, Object> configVars;
    private final Supplier<Map<String, Object>> briefVars;

    /** @param briefVars fetched only when a render needs a key no Group, Task or iteration value holds */
    public RenderTask(Map<String, Object> configVars, Supplier<Map<String, Object>> briefVars) {
        this.configVars = configVars;
        this.briefVars = briefVars;
    }

    /** The {@code vars} without a Task: the Workspace config and the Brief above it, with their sources. */
    public Vars workspaceVars() {
        return new Vars(new LayeredVars<>(configVars, briefVars, Map.of()),
                new LayeredVars<>(sources(configVars, "workspace config"), () -> sources(briefVars.get(), "brief"),
                        Map.of()));
    }

    /**
     * @param inputs turns the rendered {@code inputs} into {@code inputs.<name>} data for the body (resolved
     *               input Documents); called only when there is a body to render
     * @throws RenderException naming the field
     */
    public Rendered render(Map<String, Object> task, String body, Entry group,
            Function<List<Map<String, Object>>, Map<String, Object>> inputs) {
        var scope = scope(task, group, Map.of());
        boolean render = scope.render();
        var delims = scope.delims();
        String where = scope.where();
        var data = scope.data();
        var vars = scope.vars();
        var sources = scope.sources();
        @SuppressWarnings("unchecked")
        var structural = (Map<String, Object>) data.get("task");

        var fields = new LinkedHashMap<String, Object>();
        for (var field : RENDERED) {
            if (task.containsKey(field)) {
                // A callable Task's command is rendered in the scope of the Set that runs it, which may have more vars.
                boolean own = !field.equals("command") || !Boolean.TRUE.equals(task.get("callable"));
                fields.put(field, render && own ? renderTree(task.get(field), data, delims, where + " " + field)
                        : task.get(field));
            }
        }
        if (task.get(Consult.FIELD) instanceof Map<?, ?> consult) {
            fields.put(Consult.FIELD, render ? Consult.withWhen(consult, (stage, when) -> renderTree(when, data,
                    delims, where + " consult." + stage + ".when")) : consult);
        }
        if (fields.get("review") instanceof String review && !REVIEWS.contains(review)) {
            throw new RenderException(where + " review rendered to '" + review + "'; it must be one of " + REVIEWS
                    + ".");
        }
        if (fields.get("display") instanceof String display) {
            structural.put("display", display);
        }
        if (fields.get("command") instanceof String command) {
            structural.put("command", command);
        }
        String description = Dialogue.description(body);
        if (!description.isBlank()) {
            data.put("inputs", inputs.apply(Entry.maps(fields.get("inputs"))));
        }
        if (render) {
            description = renderString(description, data, delims, where + " body");
        }
        return new Rendered(fields, description, vars, sources);
    }

    /** The render data of one entry: {@code task.*}, {@code group.*}, the merged {@code vars.*}, iteration values. */
    private record Scope(Map<String, Object> data, Map<String, Object> vars, Map<String, String> sources,
                         boolean render, List<String> delims, String where) {
    }

    private static final List<String> NAMESPACES = List.of("task", "group", "vars", "inputs");

    /**
     * @param extra iteration values not yet frozen into the entry (a Loop being expanded, a Set produced for a
     *              round); the entry's own {@code iteration.vars} come first
     */
    private Scope scope(Map<String, Object> task, Entry group, Map<String, Object> extra) {
        boolean render = !Boolean.FALSE.equals(task.get("render"));
        var delims = task.get("delims") instanceof List<?> d && d.size() == 2
                ? List.of(String.valueOf(d.get(0)), String.valueOf(d.get(1))) : List.of("{{", "}}");
        String where = String.valueOf(task.get("handle"));
        var iteration = new LinkedHashMap<String, Object>(Entry.map(Entry.map(task.get("iteration")).get("vars")));
        iteration.putAll(extra);
        NAMESPACES.forEach(iteration::remove);

        var top = new LinkedHashMap<String, Object>();
        var topSources = new LinkedHashMap<String, String>();
        if (group != null) {
            var groupVars = Entry.map(group.fm().get("vars"));
            layer(top, groupVars, iteration, render, delims, where + " (Group " + group.group() + ") vars");
            groupVars.keySet().forEach(k -> topSources.put(k, "group " + group.group()));
        }
        var taskVars = Entry.map(task.get("vars"));
        layer(top, taskVars, iteration, render, delims, where + " vars");
        taskVars.keySet().forEach(k -> topSources.put(k, "task " + where));
        top.putAll(iteration);
        iteration.keySet().forEach(k -> topSources.put(k, "iteration"));
        var vars = new LayeredVars<>(configVars, briefVars, top);
        var sources = new LayeredVars<>(sources(configVars, "workspace config"),
                () -> sources(briefVars.get(), "brief"), topSources);

        var structural = new LinkedHashMap<String, Object>();
        for (var key : List.of("id", "handle", "type", "title", "status", "group", "role", "command")) {
            if (task.get(key) != null) {
                structural.put(key, task.get(key));
            }
        }
        var data = new LinkedHashMap<String, Object>(iteration);
        data.put("task", structural);
        data.put("group", group == null ? Map.of("key", Entry.DEFAULT_GROUP, "title", "Default")
                : Map.of("key", group.group(), "title", group.title()));
        data.put("vars", vars);
        return new Scope(data, vars, sources, render, delims, where);
    }

    /**
     * Renders one value (a Set generator, a Loop filter or step) in an entry's scope; strings anywhere in lists and
     * maps are templates.
     *
     * @throws RenderException naming {@code what}
     */
    public Object renderValue(Map<String, Object> entry, Entry group, Object value, Map<String, Object> extra,
            String what) {
        var scope = scope(entry, group, extra);
        return scope.render() ? renderTree(value, scope.data(), scope.delims(), scope.where() + " " + what) : value;
    }

    /** Renders one layer's values into {@code top}; each sees the layers below and the values before it. */
    private void layer(Map<String, Object> top, Map<String, Object> layer, Map<String, Object> iteration,
            boolean render, List<String> delims, String where) {
        for (var entry : layer.entrySet()) {
            var data = new LinkedHashMap<String, Object>(iteration);
            data.put("vars", new LayeredVars<>(configVars, briefVars, new LinkedHashMap<>(top)));
            Object value = render ? renderTree(entry.getValue(), data, delims, where + "." + entry.getKey())
                    : entry.getValue();
            top.put(entry.getKey(), value);
        }
    }

    private static Map<String, String> sources(Map<String, Object> vars, String source) {
        var sources = new LinkedHashMap<String, String>();
        vars.keySet().forEach(k -> sources.put(k, source));
        return sources;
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
}
