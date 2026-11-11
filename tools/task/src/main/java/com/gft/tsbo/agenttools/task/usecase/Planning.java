package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.template.PromptTemplate;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.History;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.Rendered;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Creating and changing Tasks and Groups, and their Planned Order; the checks keep the definitions consistent. */
final class Planning {

    /** The fields {@code update} may change; everything else is kept by transitions. */
    private static final List<String> UPDATABLE = List.of("title", "description", "display", "labels", "vars",
            "depends-on", "inputs", "outputs", "group", "role", "template", "review");
    private static final List<String> OPEN_ONLY = List.of("depends-on", "inputs", "outputs", "group", "role",
            "template", "review");

    private final TaskListContext context;
    private final ReadModel read;

    Planning(TaskListContext context, ReadModel read) {
        this.context = context;
        this.read = read;
    }

    /** Creates the Default Group {@code G-0000} on the first write to a Task List. */
    private void ensureDefaultGroup() {
        if (context.order().group(Entry.DEFAULT_GROUP).isPresent()) {
            return;
        }
        var fields = new LinkedHashMap<String, Object>();
        fields.put("key", Entry.DEFAULT_GROUP);
        fields.put("vars", Map.of());
        fields.put("defaults", Map.of());
        context.tasks().create(new NewDocument(Entry.GROUP, "Default", "defined", context.settings().author(), null,
                List.of(), fields, "Tasks created without a group.\n", TaskList.directory(context.workspace())),
                new Handle("G", 0));
    }

    Map<String, Object> create(Map<String, Object> body) {
        ensureDefaultGroup();
        var order = context.order();
        String groupKey = body.get("group") instanceof String g ? g : Entry.DEFAULT_GROUP;
        var group = order.group(groupKey).orElseThrow(() -> new ToolException(Problem.rejected(
                "Group '" + groupKey + "' does not exist; add it with group.add first.")));
        String type = body.get("type") instanceof String t ? t : Entry.TASK;
        var allowed = switch (type) {
            case Entry.TASK -> TASK_FIELDS;
            case Entry.SET -> SET_FIELDS;
            case Entry.LOOP -> LOOP_FIELDS;
            default -> throw ToolException.usage("type must be task, set or loop, not '" + type + "'.");
        };
        var fields = new LinkedHashMap<String, Object>();
        fields.put("group", groupKey);
        var defaults = Entry.TASK.equals(type) ? Entry.map(group.fm().get("defaults")) : Map.<String, Object>of();
        for (var key : allowed) {
            Object value = body.containsKey(key) ? body.get(key) : defaults.get(key);
            if (value != null) {
                fields.put(key, value);
            }
        }
        var foreign = body.keySet().stream().filter(k -> !allowed.contains(k) && !COMMON_FIELDS.contains(k)).toList();
        if (!foreign.isEmpty()) {
            throw ToolException.usage("A " + type + " has no " + foreign + ".");
        }
        if (Entry.TASK.equals(type)) {
            fields.put("rework", 0L);
        }
        fields.put("attempts", 0L);
        fields.put("blockers", List.of());
        checkIteration(type, fields);
        var refs = dependencyRefs(body.get("depends-on"), groupKey, order, null);
        String description = body.get("description") instanceof String s ? s : "";
        var probe = new LinkedHashMap<String, Object>(fields);
        probe.put("handle", "T-NEW");
        probe.put("title", body.get("title"));
        var rendered = context.testRender(probe, description, order);
        if (Entry.TASK.equals(type)) {
            checkTemplateAndOutputs(rendered, groupKey, fields.get("role") instanceof String r ? r : null);
        }
        String author = context.settings().author();
        String text = History.append(description, context.now(), author, null, "created");
        var stored = context.tasks().create(new NewDocument(type, String.valueOf(body.get("title")), "open",
                author, null, refs, fields, text, TaskList.directory(context.workspace())));
        return read.detail(stored.entry().id().toString());
    }

    private static final List<String> COMMON_FIELDS = List.of("type", "title", "description", "group", "depends-on");
    private static final List<String> TASK_FIELDS = List.of("role", "template", "review", "display", "labels",
            "inputs", "outputs", "vars", "render", "delims", "command", "callable", "update");
    private static final List<String> SET_FIELDS = List.of("generator", "format", "separator", "key", "mode",
            "timeout", "vars", "render", "delims");
    private static final List<String> LOOP_FIELDS = List.of("for-each", "do", "vars", "render", "delims");
    private static final List<String> GENERATORS = List.of("command", "task", "template", "list", "outputs-of");

    /** The shape rules of Sets and iteration that a schema cannot express (exit 5). */
    private void checkIteration(String type, Map<String, Object> fields) {
        if (Entry.SET.equals(type)) {
            var generator = Entry.map(fields.get("generator"));
            var kinds = generator.keySet().stream().filter(GENERATORS::contains).toList();
            if (kinds.size() != 1 || generator.size() != 1) {
                throw new ToolException(Problem.rejected("A Set's generator has exactly one of " + GENERATORS
                        + ", not " + generator.keySet() + "."));
            }
        }
        if (Entry.LOOP.equals(type)) {
            var forEach = Entry.map(fields.get("for-each"));
            if (!(forEach.get("set") instanceof String set)) {
                throw new ToolException(Problem.rejected("A Loop needs for-each.set."));
            }
            if (!set.contains("{{") && context.tasks().index().find(set).map(Entry::new).filter(Entry::isSet)
                    .isEmpty()) {
                throw new ToolException(Problem.rejected("for-each.set " + set + " is not a Set."));
            }
            var steps = Entry.maps(fields.get("do"));
            if (steps.isEmpty()) {
                throw new ToolException(Problem.rejected("A Loop needs at least one step under do."));
            }
            for (var step : steps) {
                if (Entry.SET.equals(step.get("type")) && "static".equals(step.get("mode"))) {
                    throw new ToolException(Problem.rejected("A static Set cannot be a step of a Loop."));
                }
            }
        }
        if (fields.get("update") instanceof String ref) {
            var set = context.tasks().index().find(ref).map(Entry::new).filter(Entry::isSet).orElseThrow(() ->
                    new ToolException(Problem.rejected("update names " + ref + ", which is not a Set.")));
            if ("static".equals(set.fm().get("mode"))) {
                throw new ToolException(Problem.rejected("update names the static Set " + set.handle()
                        + ", which is calculated only once."));
            }
        }
        if (Boolean.TRUE.equals(fields.get("callable")) && !(fields.get("command") instanceof String)) {
            throw new ToolException(Problem.rejected("Only Command Tasks can be callable."));
        }
    }

    Map<String, Object> update(String ref, long revision, Map<String, Object> body) {
        if (body.containsKey("status")) {
            throw ToolException.usage("A Task's status changes only through transitions (start, finish, "
                    + "review submit, blocker add, cancel), not through update.");
        }
        var unknown = body.keySet().stream().filter(k -> !UPDATABLE.contains(k)).toList();
        if (!unknown.isEmpty()) {
            throw ToolException.usage("update changes only " + UPDATABLE + "; " + unknown
                    + " are kept by at-task itself.");
        }
        var e = context.task(ref);
        var whileOpen = body.keySet().stream().filter(OPEN_ONLY::contains).toList();
        if (!whileOpen.isEmpty() && e.state() != TaskState.OPEN) {
            throw new ToolException(Problem.rejected(e.handle() + " is " + e.status() + "; " + whileOpen
                    + " change only while it is open."));
        }
        var order = context.order();
        String groupKey = body.get("group") instanceof String g ? g : e.group();
        if (order.group(groupKey).isEmpty()) {
            throw new ToolException(Problem.rejected("Group '" + groupKey + "' does not exist."));
        }
        List<Map<String, Object>> refs = body.containsKey("depends-on")
                ? dependencyRefs(body.get("depends-on"), groupKey, order, e) : null;
        if (body.containsKey("group")) {
            checkDependants(e, groupKey, order);
        }
        var changed = new ArrayList<>(body.keySet());
        return change(e, revision, "updated " + String.join(", ", changed), fm -> {
            body.forEach((key, value) -> {
                if (!key.equals("description") && !key.equals("depends-on")) {
                    fm.put(key, value);
                }
            });
            if (refs != null) {
                var kept = new ArrayList<Object>(Entry.maps(fm.get("refs")).stream()
                        .filter(r -> !"depends-on".equals(r.get("rel"))).toList());
                kept.addAll(refs);
                fm.put("refs", kept);
            }
        }, body.get("description") instanceof String s ? s : null, true);
    }

    Map<String, Object> cancel(String ref, long revision, String reason) {
        var e = context.task(ref);
        if (e.state() == TaskState.DONE) {
            throw new ToolException(Problem.rejected(e.handle() + " is done; it cannot be cancelled."));
        }
        return change(e, revision, "cancelled" + (reason == null ? "" : ": " + reason),
                fm -> fm.put("status", TaskState.CANCELLED.text()), null, false);
    }

    Map<String, Object> addGroup(Map<String, Object> body) {
        ensureDefaultGroup();
        String key = String.valueOf(body.get("key"));
        if (context.order().group(key).isPresent()) {
            throw new ToolException(Problem.rejected("Group '" + key + "' already exists."));
        }
        var fields = new LinkedHashMap<String, Object>();
        fields.put("key", key);
        fields.put("vars", body.getOrDefault("vars", Map.of()));
        fields.put("defaults", body.getOrDefault("defaults", Map.of()));
        String description = body.get("description") instanceof String s ? s : "";
        var stored = context.tasks().create(new NewDocument(Entry.GROUP, String.valueOf(body.get("title")),
                "defined", context.settings().author(), null, List.of(), fields, description,
                TaskList.directory(context.workspace())));
        return read.detail(stored.entry().id().toString());
    }

    Map<String, Object> updateGroup(String ref, long revision, Map<String, Object> body) {
        var g = context.group(ref);
        var stored = context.tasks().update(g.id(), revision, doc -> {
            var fm = new LinkedHashMap<>(doc.frontmatter());
            for (var key : List.of("title", "vars", "defaults")) {
                if (body.containsKey(key)) {
                    fm.put(key, body.get(key));
                }
            }
            String text = body.get("description") instanceof String s ? s : doc.body();
            return new Document(fm, text);
        });
        return read.detail(stored.entry().id().toString());
    }

    Map<String, Object> reorder(String ref, String before, String after) {
        if ((before == null) == (after == null)) {
            throw ToolException.usage("Give exactly one of --before and --after.");
        }
        var moving = context.entry(ref);
        var target = context.entry(before != null ? before : after);
        if (moving.isGroup() != target.isGroup()) {
            throw ToolException.usage("Reorder moves a Task among Tasks or a Group among Groups.");
        }
        if (moving.isWork() && !moving.group().equals(target.group())) {
            throw ToolException.usage("Tasks are ordered within their Group; " + moving.handle() + " is in '"
                    + moving.group() + "', " + target.handle() + " in '" + target.group()
                    + "'. Move the Task with update --group, or reorder the Groups.");
        }
        var order = context.order();
        var siblings = new ArrayList<>(moving.isGroup() ? order.groups() : order.tasks().stream()
                .filter(t -> t.group().equals(moving.group())).toList());
        siblings.removeIf(s -> s.id().equals(moving.id()));
        siblings.sort(Comparator.comparingDouble(Entry::order).thenComparing(Entry::handle));
        int at = indexOf(siblings, target);
        double value;
        if (before != null) {
            double previous = at == 0 ? siblings.get(0).order() - 2 : siblings.get(at - 1).order();
            value = (previous + target.order()) / 2;
        } else {
            double next = at == siblings.size() - 1 ? target.order() + 2 : siblings.get(at + 1).order();
            value = (target.order() + next) / 2;
        }
        if (moving.isGroup()) {
            var ranks = new HashMap<String, Double>();
            order.groups().forEach(g -> ranks.put(g.group(), g.id().equals(moving.id()) ? value : g.order()));
            checkGroupOrder(ranks);
        }
        context.change(moving, moving.revision(), "moved " + (before != null ? "before " : "after ")
                + target.handle(), fm -> fm.put("order", value), null, false);
        var reordered = context.order();
        var list = (moving.isGroup() ? reordered.groups() : reordered.tasks()).stream()
                .map(x -> x.handle().toString()).toList();
        return Map.of("order", list);
    }

    private static int indexOf(List<Entry> list, Entry target) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(target.id())) {
                return i;
            }
        }
        throw ToolException.usage("Cannot place an entry relative to itself.");
    }

    private List<Map<String, Object>> dependencyRefs(Object raw, String groupKey, PlannedOrder order, Entry self) {
        var refs = new ArrayList<Map<String, Object>>();
        if (!(raw instanceof List<?> deps)) {
            return refs;
        }
        var byId = context.byIdOrHandle(context.entries());
        for (var dep : deps) {
            var target = byId.get(String.valueOf(dep));
            if (target == null || !target.isWork()) {
                throw new ToolException(Problem.rejected("depends-on names " + dep
                        + ", which is not a Task, Set or Loop."));
            }
            if (order.rank(target.group()) > order.rank(groupKey)) {
                throw new ToolException(Problem.rejected("depends-on " + target.handle() + " is in the later Group '"
                        + target.group() + "'; a Task may depend only on its own or earlier Groups."));
            }
            if (self != null && (target.id().equals(self.id()) || PlannedOrder.reaches(target, self.id(), byId))) {
                throw new ToolException(Problem.rejected("depends-on " + target.handle() + " would make a cycle."));
            }
            refs.add(Map.of("id", target.id(), "rel", "depends-on"));
        }
        return refs;
    }

    /** Tasks depending on {@code moved} must stay in its new Group or a later one. */
    private static void checkDependants(Entry moved, String newGroup, PlannedOrder order) {
        for (var t : order.tasks()) {
            if (t.dependsOn().contains(moved.id()) && order.rank(t.group()) < order.rank(newGroup)) {
                throw new ToolException(Problem.rejected(t.handle() + " depends on " + moved.handle()
                        + " and is in an earlier Group than '" + newGroup + "'."));
            }
        }
    }

    private void checkGroupOrder(Map<String, Double> ranks) {
        var entries = context.entries();
        var byId = context.byIdOrHandle(entries);
        for (var t : entries.stream().filter(Entry::isTask).toList()) {
            for (var dep : t.dependsOn()) {
                var d = byId.get(dep);
                if (d != null && ranks.getOrDefault(d.group(), 0.0) > ranks.getOrDefault(t.group(), 0.0)) {
                    throw new ToolException(Problem.rejected("The move would put Group '" + d.group() + "' after '"
                            + t.group() + "', but " + t.handle() + " depends on " + d.handle() + "."));
                }
            }
        }
    }

    /** An {@code enrich} output extends an existing draft Document; an approved one is frozen (exit 5). */
    private void checkEnrichTarget(Map<String, Object> output) {
        if (!"enrich".equals(output.get("mode")) || !(output.get("id") instanceof String id)) {
            throw new ToolException(Problem.rejected("Output " + output + ": mode must be 'enrich', with an id."));
        }
        var target = context.documents().index().find(id).orElseThrow(() -> new ToolException(Problem.rejected(
                "The enrich target " + id + " does not exist.")));
        if (!"draft".equals(target.frontmatter().get("status"))) {
            throw new ToolException(Problem.rejected("The enrich target " + target.handle() + " is "
                    + target.frontmatter().get("status") + "; only a draft can be extended."));
        }
    }

    /** Finding Kinds exist; the template resolves and agrees with the Task's role and outputs (exit 5). */
    private void checkTemplateAndOutputs(Rendered rendered, String group, String role) {
        var findingKinds = context.documents().types().findingKinds();
        var outputs = rendered.maps("outputs");
        for (var output : outputs) {
            if (output.get("kind") instanceof String kind && findingKinds.kind(kind).isEmpty()) {
                throw new ToolException(Problem.rejected("Output kind '" + kind + "' is not a Finding Kind "
                        + findingKinds.names() + "."));
            }
            if (output.get("mode") != null) {
                checkEnrichTarget(output);
            }
        }
        if (!(rendered.fields().get("template") instanceof String name)) {
            return;
        }
        var fields = new HashMap<String, String>();
        fields.put("group", group);
        if (role != null) {
            fields.put("role", role);
        }
        var searchPath = context.searchPath();
        var file = searchPath.find(name, fields).found().orElseThrow(() -> new ToolException(Problem.rejected(
                "Template '" + name + "' is not found along the search path " + searchPath.entries() + ".")));
        var template = PromptTemplate.of(context.codec().parse(context.files().read(file).orElse("")));
        if (template.role() != null && role != null && !template.role().equals(role)) {
            throw new ToolException(Problem.rejected("Template '" + name + "' is for the role " + template.role()
                    + ", not " + role + "."));
        }
        if (!template.outputs().isEmpty()) {
            for (var output : outputs) {
                if (output.get("type") instanceof String type && !template.outputTypes().contains(type)) {
                    throw new ToolException(Problem.rejected("Template '" + name + "' produces "
                            + template.outputTypes() + ", not " + type + "."));
                }
            }
        }
    }

    private Map<String, Object> change(Entry e, long revision, String history, Consumer<Map<String, Object>> edit,
            String description, boolean testRender) {
        return read.detail(context.change(e, revision, history, edit, description, testRender));
    }
}
