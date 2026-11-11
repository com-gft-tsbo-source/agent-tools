package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.template.PromptTemplate;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.History;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.Rendered;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * The Task List of one Workspace (Task model, Group definitions and variables): Groups and Tasks in
 * {@code <ws>/tasks/}, their Planned Order and derived readiness, the transitions, Reviews and Blockers.
 * State changes only through the transition methods. Other Documents (inputs, outputs, Review Reports) are read
 * from {@code <ws>/docs/<type>/} until {@code at-doc} owns them (P2).
 */
public final class TaskList {

    /** Limits and identity of the caller, from the configuration. */
    public record Settings(String author, long attemptsLimit, long reworkLimit, Map<String, Object> configVars) {
    }

    private static final List<String> STATUS_RANK = List.of("draft", "review", "approved");
    /** The fields {@code update} may change; everything else is kept by transitions. */
    private static final List<String> UPDATABLE = List.of("title", "description", "display", "labels", "vars",
            "depends-on", "inputs", "outputs", "group", "role", "template", "review");
    private static final List<String> OPEN_ONLY = List.of("depends-on", "inputs", "outputs", "group", "role",
            "template", "review");

    private final Workspace workspace;
    private final DocumentStore tasks;
    private final DocumentStore documents;
    private final TextFiles files;
    private final Clock clock;
    private final Settings settings;
    private final TemplateSearchPath searchPath;
    private final DocumentCodec codec;

    public TaskList(Workspace workspace, DocumentStore tasks, DocumentStore documents, TextFiles files, Clock clock,
            Settings settings, TemplateSearchPath searchPath, DocumentCodec codec) {
        this.workspace = workspace;
        this.tasks = tasks;
        this.documents = documents;
        this.files = files;
        this.clock = clock;
        this.settings = settings;
        this.searchPath = searchPath;
        this.codec = codec;
    }

    public static Path directory(Workspace workspace) {
        return workspace.root().resolve("tasks");
    }

    // --- reading

    private List<Entry> entries() {
        return tasks.index().entries().stream().map(Entry::new).toList();
    }

    private PlannedOrder order() {
        return new PlannedOrder(entries());
    }

    private Map<String, Entry> byIdOrHandle(List<Entry> entries) {
        var map = new HashMap<String, Entry>();
        entries.forEach(e -> {
            map.put(e.id(), e);
            map.put(e.handle().toString(), e);
        });
        return map;
    }

    private Entry entry(String ref) {
        return tasks.index().find(ref).map(Entry::new)
                .orElseThrow(() -> new ToolException(Problem.notFound("No Task or Group " + ref + ".")));
    }

    private Entry task(String ref) {
        var entry = entry(ref);
        if (!entry.isTask()) {
            throw new ToolException(Problem.usage(ref + " is a " + entry.index().type() + ", not a Task."));
        }
        return entry;
    }

    private Entry group(String ref) {
        var byKey = order().group(ref);
        if (byKey.isPresent()) {
            return byKey.get();
        }
        var entry = entry(ref);
        if (!entry.isGroup()) {
            throw new ToolException(Problem.usage(ref + " is a " + entry.index().type() + ", not a Group."));
        }
        return entry;
    }

    private String now() {
        return clock.instant().toString();
    }

    private RenderTask renderer() {
        Map<String, Object> briefVars = documents.index().entries().stream()
                .filter(e -> "brief".equals(e.type()) && "approved".equals(e.frontmatter().get("status")))
                .reduce((a, b) -> b)
                .map(e -> e.frontmatter().get("vars") instanceof Map<?, ?> m ? castMap(m) : Map.<String, Object>of())
                .orElse(Map.of());
        return new RenderTask(settings.configVars(), briefVars);
    }

    private Rendered render(Map<String, Object> fm, String body, PlannedOrder order) {
        var group = order.group(fm.get("group") == null ? Entry.DEFAULT_GROUP : String.valueOf(fm.get("group")));
        return renderer().render(fm, body, group.orElse(null), this::inputData);
    }

    /** {@code inputs.<name>} for the body: the input Document (title, status, path, body) or the matched files. */
    private Map<String, Object> inputData(List<Map<String, Object>> inputs) {
        var data = new LinkedHashMap<String, Object>();
        for (int i = 0; i < inputs.size(); i++) {
            var input = inputs.get(i);
            String name = input.get("name") instanceof String n ? n : "input" + (i + 1);
            var item = new LinkedHashMap<String, Object>();
            if (input.get("glob") instanceof String glob) {
                item.put("glob", glob);
                item.put("files", files.glob(workspace.root(), glob).stream().map(workspace::relativize).toList());
            } else if (input.get("id") instanceof String id) {
                var doc = documents.index().find(id);
                item.put("id", doc.map(e -> e.id().toString()).orElse(id));
                item.put("handle", doc.map(e -> e.handle().toString()).orElse(id));
                item.put("title", doc.map(e -> e.frontmatter().get("title")).orElse(""));
                item.put("status", doc.map(e -> e.frontmatter().get("status")).orElse(""));
                item.put("path", doc.map(DocumentIndex.Entry::path).orElse(""));
                item.put("body", doc.map(e -> documents.read(e.id().toString()).document().body()).orElse(""));
            }
            data.put(name, item);
        }
        return data;
    }

    /** Why an open Task is not ready; empty means ready. */
    private List<String> notReady(Entry task, Map<String, Entry> byId, PlannedOrder order) {
        var reasons = new ArrayList<String>();
        if (task.state() != TaskState.OPEN) {
            reasons.add(task.handle() + " is " + task.status() + ".");
            return reasons;
        }
        if (task.callable()) {
            reasons.add(task.handle() + " is callable and runs only from a Set.");
        }
        if (!task.openBlockers().isEmpty()) {
            reasons.add(task.handle() + " has an open Blocker.");
        }
        for (var dep : task.dependsOn()) {
            var entry = byId.get(dep);
            if (entry == null || entry.state() != TaskState.DONE) {
                reasons.add("depends on " + (entry == null ? dep : entry.handle()) + ", which is not done.");
            }
        }
        var rendered = render(task.fm(), "", order);
        var inputs = rendered.fields().get("inputs") instanceof List<?> l ? Entry.maps(l) : List.<Map<String, Object>>of();
        for (var input : inputs) {
            unsatisfied(input).ifPresent(reasons::add);
        }
        return reasons;
    }

    private Optional<String> unsatisfied(Map<String, Object> input) {
        if (input.get("glob") instanceof String glob) {
            return files.glob(workspace.root(), glob).isEmpty()
                    ? Optional.of("input " + glob + " matches no file.") : Optional.empty();
        }
        if (input.get("id") instanceof String id) {
            var doc = documents.index().find(id);
            if (doc.isEmpty()) {
                return Optional.of("input " + id + " does not exist.");
            }
            String minimum = input.get("min-status") instanceof String m ? m : "approved";
            String status = String.valueOf(doc.get().frontmatter().get("status"));
            if (STATUS_RANK.indexOf(status) < STATUS_RANK.indexOf(minimum)) {
                return Optional.of("input " + doc.get().handle() + " is " + status + ", not yet " + minimum + ".");
            }
            return Optional.empty();
        }
        return Optional.of("input " + input + " is neither a Document nor a glob (Loop inputs arrive in P1b).");
    }

    // --- views

    private Map<String, Object> summary(Entry e, Map<String, Entry> byId, PlannedOrder order) {
        var view = new LinkedHashMap<String, Object>();
        view.put("handle", e.handle().toString());
        view.put("id", e.id());
        view.put("type", e.index().type());
        view.put("title", e.title());
        if (e.isGroup()) {
            view.put("key", e.group());
        } else {
            e.string("display").ifPresent(d -> view.put("display", d));
            view.put("status", e.status());
            view.put("state", derived(e, byId, order));
            view.put("group", e.group());
            e.string("role").ifPresent(r -> view.put("role", r));
            if (!e.labels().isEmpty()) {
                view.put("labels", e.labels());
            }
        }
        view.put("revision", e.revision());
        return view;
    }

    private String derived(Entry e, Map<String, Entry> byId, PlannedOrder order) {
        if (!e.openBlockers().isEmpty()) {
            return "blocked";
        }
        if (e.state() != TaskState.OPEN) {
            return e.status();
        }
        try {
            return notReady(e, byId, order).isEmpty() ? "ready" : "waiting";
        } catch (RenderException ex) {
            return "waiting";
        }
    }

    private Map<String, Object> detail(String ref) {
        var stored = tasks.read(ref);
        var e = new Entry(stored.entry());
        var entries = entries();
        var order = new PlannedOrder(entries);
        var byId = byIdOrHandle(entries);
        var view = summary(e, byId, order);
        var fm = stored.document().frontmatter();
        if (e.isGroup()) {
            view.put("vars", fm.getOrDefault("vars", Map.of()));
            view.put("defaults", fm.getOrDefault("defaults", Map.of()));
            view.put("description", History.description(stored.document().body()));
        } else {
            try {
                var rendered = render(fm, stored.document().body(), order);
                view.putAll(rendered.fields());
                view.put("vars", rendered.vars());
                view.put("description", rendered.description());
            } catch (RenderException ex) {
                view.put("render-error", ex.getMessage());
            }
            view.put("depends-on", e.dependsOn().stream()
                    .map(d -> byId.containsKey(d) ? byId.get(d).handle().toString() : d).toList());
            view.put("blockers", e.blockers());
            for (var field : List.of("rework", "attempts")) {
                view.put(field, e.counter(field));
            }
            e.string("run").ifPresent(r -> view.put("run", r));
            e.string("started").ifPresent(s -> view.put("started", s));
            view.put("history", History.entries(stored.document().body()));
        }
        view.put("path", stored.entry().path());
        return view;
    }

    // --- planning

    /** Creates the Default Group {@code G-0000} on the first write to a Task List. */
    private void ensureDefaultGroup() {
        if (order().group(Entry.DEFAULT_GROUP).isPresent()) {
            return;
        }
        var fields = new LinkedHashMap<String, Object>();
        fields.put("key", Entry.DEFAULT_GROUP);
        fields.put("vars", Map.of());
        fields.put("defaults", Map.of());
        tasks.create(new NewDocument(Entry.GROUP, "Default", "defined", settings.author(), null, List.of(), fields,
                "Tasks created without a group.\n", directory(workspace)), new Handle("G", 0));
    }

    public Map<String, Object> create(Map<String, Object> body) {
        ensureDefaultGroup();
        var order = order();
        String groupKey = body.get("group") instanceof String g ? g : Entry.DEFAULT_GROUP;
        var group = order.group(groupKey).orElseThrow(() -> new ToolException(Problem.rejected(
                "Group '" + groupKey + "' does not exist; add it with group.add first.")));
        var fields = new LinkedHashMap<String, Object>();
        fields.put("group", groupKey);
        var defaults = group.fm().get("defaults") instanceof Map<?, ?> d ? castMap(d) : Map.<String, Object>of();
        for (var key : List.of("role", "template", "review", "display", "labels", "inputs", "outputs", "vars",
                "render", "delims", "command")) {
            Object value = body.containsKey(key) ? body.get(key) : defaults.get(key);
            if (value != null) {
                fields.put(key, value);
            }
        }
        fields.put("rework", 0L);
        fields.put("attempts", 0L);
        fields.put("blockers", List.of());
        var refs = dependencyRefs(body.get("depends-on"), groupKey, order, null);
        String description = body.get("description") instanceof String s ? s : "";
        var probe = new LinkedHashMap<String, Object>(fields);
        probe.put("handle", "T-NEW");
        probe.put("title", body.get("title"));
        testRender(probe, description, order);
        checkTemplateAndOutputs(render(probe, description, order), groupKey,
                fields.get("role") instanceof String r ? r : null);
        String text = History.append(description, now(), settings.author(), null, "created");
        var stored = tasks.create(new NewDocument(Entry.TASK, String.valueOf(body.get("title")), "open",
                settings.author(), null, refs, fields, text, directory(workspace)));
        return detail(stored.entry().id().toString());
    }

    public Map<String, Object> update(String ref, long revision, Map<String, Object> body) {
        if (body.containsKey("status")) {
            throw ToolException.usage("A Task's status changes only through transitions (start, finish, "
                    + "review submit, blocker add, cancel), not through update.");
        }
        var unknown = body.keySet().stream().filter(k -> !UPDATABLE.contains(k)).toList();
        if (!unknown.isEmpty()) {
            throw ToolException.usage("update changes only " + UPDATABLE + "; " + unknown
                    + " are kept by at-task itself.");
        }
        var e = task(ref);
        var whileOpen = body.keySet().stream().filter(OPEN_ONLY::contains).toList();
        if (!whileOpen.isEmpty() && e.state() != TaskState.OPEN) {
            throw new ToolException(Problem.rejected(e.handle() + " is " + e.status() + "; " + whileOpen
                    + " change only while it is open."));
        }
        var order = order();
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

    public Map<String, Object> cancel(String ref, long revision, String reason) {
        var e = task(ref);
        if (e.state() == TaskState.DONE) {
            throw new ToolException(Problem.rejected(e.handle() + " is done; it cannot be cancelled."));
        }
        return change(e, revision, "cancelled" + (reason == null ? "" : ": " + reason),
                fm -> fm.put("status", TaskState.CANCELLED.text()), null, false);
    }

    public Map<String, Object> addGroup(Map<String, Object> body) {
        ensureDefaultGroup();
        String key = String.valueOf(body.get("key"));
        if (order().group(key).isPresent()) {
            throw new ToolException(Problem.rejected("Group '" + key + "' already exists."));
        }
        var fields = new LinkedHashMap<String, Object>();
        fields.put("key", key);
        fields.put("vars", body.getOrDefault("vars", Map.of()));
        fields.put("defaults", body.getOrDefault("defaults", Map.of()));
        String description = body.get("description") instanceof String s ? s : "";
        var stored = tasks.create(new NewDocument(Entry.GROUP, String.valueOf(body.get("title")), "defined",
                settings.author(), null, List.of(), fields, description, directory(workspace)));
        return detail(stored.entry().id().toString());
    }

    public Map<String, Object> updateGroup(String ref, long revision, Map<String, Object> body) {
        var g = group(ref);
        var stored = tasks.update(g.id(), revision, doc -> {
            var fm = new LinkedHashMap<>(doc.frontmatter());
            for (var key : List.of("title", "vars", "defaults")) {
                if (body.containsKey(key)) {
                    fm.put(key, body.get(key));
                }
            }
            String text = body.get("description") instanceof String s ? s : doc.body();
            return new Document(fm, text);
        });
        return detail(stored.entry().id().toString());
    }

    public Map<String, Object> reorder(String ref, String before, String after) {
        if ((before == null) == (after == null)) {
            throw ToolException.usage("Give exactly one of --before and --after.");
        }
        var moving = entry(ref);
        var target = entry(before != null ? before : after);
        if (moving.isGroup() != target.isGroup()) {
            throw ToolException.usage("Reorder moves a Task among Tasks or a Group among Groups.");
        }
        if (moving.isTask() && !moving.group().equals(target.group())) {
            throw ToolException.usage("Tasks are ordered within their Group; " + moving.handle() + " is in '"
                    + moving.group() + "', " + target.handle() + " in '" + target.group()
                    + "'. Move the Task with update --group, or reorder the Groups.");
        }
        var order = order();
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
        change(moving, moving.revision(), "moved " + (before != null ? "before " : "after ") + target.handle(),
                fm -> fm.put("order", value), null, false);
        var reordered = order();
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
        var byId = byIdOrHandle(entries());
        for (var dep : deps) {
            var target = byId.get(String.valueOf(dep));
            if (target == null || !target.isTask()) {
                throw new ToolException(Problem.rejected("depends-on names " + dep + ", which is not a Task."));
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
    private void checkDependants(Entry moved, String newGroup, PlannedOrder order) {
        for (var t : order.tasks()) {
            if (t.dependsOn().contains(moved.id()) && order.rank(t.group()) < order.rank(newGroup)) {
                throw new ToolException(Problem.rejected(t.handle() + " depends on " + moved.handle()
                        + " and is in an earlier Group than '" + newGroup + "'."));
            }
        }
    }

    private void checkGroupOrder(Map<String, Double> ranks) {
        var byId = byIdOrHandle(entries());
        for (var t : entries().stream().filter(Entry::isTask).toList()) {
            for (var dep : t.dependsOn()) {
                var d = byId.get(dep);
                if (d != null && ranks.getOrDefault(d.group(), 0.0) > ranks.getOrDefault(t.group(), 0.0)) {
                    throw new ToolException(Problem.rejected("The move would put Group '" + d.group() + "' after '"
                            + t.group() + "', but " + t.handle() + " depends on " + d.handle() + "."));
                }
            }
        }
    }

    /** Finding Kinds exist; the template resolves and agrees with the Task's role and outputs (exit 5). */
    private void checkTemplateAndOutputs(Rendered rendered, String group, String role) {
        var outputs = rendered.fields().get("outputs") instanceof List<?> l ? Entry.maps(l) : List.<Map<String, Object>>of();
        for (var output : outputs) {
            if (output.get("kind") instanceof String kind && documents.types().findingKinds().kind(kind).isEmpty()) {
                throw new ToolException(Problem.rejected("Output kind '" + kind + "' is not a Finding Kind "
                        + documents.types().findingKinds().names() + "."));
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
        var file = searchPath.find(name, fields).found().orElseThrow(() -> new ToolException(Problem.rejected(
                "Template '" + name + "' is not found along the search path " + searchPath.entries() + ".")));
        var template = PromptTemplate.of(codec.parse(files.read(file).orElse("")));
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

    private void testRender(Map<String, Object> fm, String body, PlannedOrder order) {
        try {
            render(fm, body, order);
        } catch (RenderException e) {
            throw ToolException.usage("The Task does not render: " + e.getMessage());
        }
    }

    /**
     * Changes a Task or Group with a revision check and a History line.
     *
     * @param description a new description (the History is kept), or {@code null}
     * @param testRender  render the result first; a failure is a usage error
     */
    private Map<String, Object> change(Entry e, long revision, String history,
            Consumer<Map<String, Object>> edit, String description, boolean testRender) {
        var stored = tasks.update(e.id(), revision, edited(e, history, edit, description, testRender));
        return detail(stored.entry().id().toString());
    }

    private UnaryOperator<Document> edited(Entry e, String history,
            Consumer<Map<String, Object>> edit, String description, boolean testRender) {
        return doc -> {
            var fm = new LinkedHashMap<>(doc.frontmatter());
            edit.accept(fm);
            String body = doc.body();
            if (description != null) {
                body = History.withDescription(body, description);
            }
            if (testRender && e.isTask()) {
                testRender(fm, body, order());
            }
            String run = fm.get("run") instanceof String r ? r : null;
            return new Document(fm, History.append(body, now(), settings.author(), run, history));
        };
    }

    // --- Agent Commands

    public Result next(boolean claim, String run) {
        blockUnrenderable();
        var stop = stopped(true);
        if (stop.isPresent()) {
            return stop.get();
        }
        var entries = entries();
        var order = new PlannedOrder(entries);
        var byId = byIdOrHandle(entries);
        for (var t : order.tasks()) {
            if (t.state() == TaskState.OPEN && ready(t, byId, order)) {
                return Result.ok(claim ? start(t.id(), t.revision(), run) : detail(t.id()));
            }
        }
        return stopped(false).orElseGet(() -> nothingReady(order));
    }

    public Result ready() {
        blockUnrenderable();
        var stop = stopped(false);
        if (stop.isPresent()) {
            return stop.get();
        }
        var entries = entries();
        var order = new PlannedOrder(entries);
        var byId = byIdOrHandle(entries);
        var ready = new ArrayList<Object>();
        for (var t : order.tasks()) {
            if (t.state() == TaskState.OPEN && ready(t, byId, order)) {
                ready.add(summary(t, byId, order));
            }
        }
        if (!ready.isEmpty()) {
            return Result.ok(ready);
        }
        var running = order.tasks().stream().filter(t -> t.state() == TaskState.IN_PROGRESS).toList();
        if (!running.isEmpty()) {
            return Result.stopped(StopReason.BUSY, Map.of("running", handles(running)));
        }
        return stopped(false).orElseGet(() -> nothingReady(order));
    }

    /**
     * Raises a Blocker on every open Task that no longer renders (Templated Task definitions), before the stop
     * check, so the line stops on it.
     */
    private void blockUnrenderable() {
        var order = order();
        for (var t : order.tasks()) {
            if (t.state() != TaskState.OPEN || !t.openBlockers().isEmpty()) {
                continue;
            }
            try {
                var stored = tasks.read(t.id());
                render(stored.document().frontmatter(), stored.document().body(), order);
            } catch (RenderException e) {
                raiseBlocker(t, "at-task", "The Task no longer renders: " + e.getMessage());
            }
        }
    }

    private boolean ready(Entry t, Map<String, Entry> byId, PlannedOrder order) {
        try {
            return notReady(t, byId, order).isEmpty();
        } catch (RenderException e) {
            return false;
        }
    }

    /** Stop the line: an open Blocker anywhere (exit 10); with {@code busy}, a running Task (exit 14). */
    private Optional<Result> stopped(boolean busy) {
        var all = order().tasks();
        var blockers = new ArrayList<Object>();
        for (var t : all) {
            for (var b : t.openBlockers()) {
                blockers.add(Map.of("task", t.handle().toString(), "blocker", String.valueOf(b.get("id")),
                        "question", String.valueOf(b.get("question"))));
            }
        }
        if (!blockers.isEmpty()) {
            return Optional.of(Result.stopped(StopReason.WAITING_FOR_HUMAN, Map.of("blockers", blockers)));
        }
        var running = all.stream().filter(t -> t.state() == TaskState.IN_PROGRESS).toList();
        if (busy && !running.isEmpty()) {
            return Optional.of(Result.stopped(StopReason.BUSY, Map.of("running", handles(running))));
        }
        return Optional.empty();
    }

    private Result nothingReady(PlannedOrder order) {
        var inReview = order.tasks().stream().filter(t -> t.state() == TaskState.IN_REVIEW).toList();
        var waiting = order.tasks().stream().filter(t -> t.state() == TaskState.OPEN && !t.callable()).toList();
        if (inReview.isEmpty() && waiting.isEmpty()) {
            return Result.stopped(StopReason.DONE, Map.of());
        }
        return Result.stopped(StopReason.WAITING_FOR_HUMAN, Map.of("in-review", handles(inReview),
                "waiting", handles(waiting)));
    }

    private static List<String> handles(List<Entry> entries) {
        return entries.stream().map(e -> e.handle().toString()).toList();
    }

    public Map<String, Object> start(String ref, long revision, String run) {
        var t = task(ref);
        if (t.revision() != revision) {
            throw new ToolException(Problem.conflict(t.handle() + " is at revision " + t.revision() + ", not "
                    + revision + "; read it again.").with("revision", t.revision()));
        }
        var entries = entries();
        var order = new PlannedOrder(entries);
        List<String> reasons;
        try {
            reasons = notReady(t, byIdOrHandle(entries), order);
        } catch (RenderException e) {
            raiseBlocker(t, "at-task", "The Task no longer renders: " + e.getMessage());
            throw new ToolException(Problem.rejected(t.handle() + " does not render; a Blocker was raised."));
        }
        if (!reasons.isEmpty()) {
            throw new ToolException(Problem.rejected(t.handle() + " is not ready.").with("reasons", reasons));
        }
        return change(t, revision, "started", fm -> {
            fm.put("status", TaskState.IN_PROGRESS.text());
            fm.put("started", now());
            if (run != null) {
                fm.put("run", run);
            } else {
                fm.remove("run");
            }
        }, null, false);
    }

    public Map<String, Object> log(String ref, String message) {
        var t = task(ref);
        var stored = tasks.amend(t.id(), doc -> {
            String run = doc.frontmatter().get("run") instanceof String r ? r : null;
            return new Document(doc.frontmatter(), History.append(doc.body(), now(), settings.author(), run, message));
        });
        return detail(stored.entry().id().toString());
    }

    public Map<String, Object> finish(String ref, String summary) {
        var t = task(ref);
        if (t.state() != TaskState.IN_PROGRESS) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + ", not in-progress."));
        }
        var order = order();
        var stored = tasks.read(t.id());
        var rendered = render(stored.document().frontmatter(), stored.document().body(), order);
        var violations = new ArrayList<String>();
        var findings = new ArrayList<DocumentStore.Stored>();
        var outputs = rendered.fields().get("outputs") instanceof List<?> l ? Entry.maps(l) : List.<Map<String, Object>>of();
        Instant started = t.string("started").map(Instant::parse).orElse(Instant.EPOCH);
        for (var output : outputs) {
            checkOutput(t, output, started, violations, findings);
        }
        if (!violations.isEmpty()) {
            failedRun(t, violations);
        }
        boolean review = !"none".equals(rendered.review());
        String history = "finished" + (summary == null ? "" : ": " + summary) + (review ? "; waiting for review" : "");
        var result = change(t, t.revision(), history, fm -> {
            fm.put("status", (review ? TaskState.IN_REVIEW : TaskState.DONE).text());
            fm.remove("started");
        }, null, false);
        for (var finding : findings) {
            documents.update(finding.entry().id().toString(), finding.revision(), doc -> {
                var fm = new LinkedHashMap<>(doc.frontmatter());
                fm.put("status", "approved");
                return new Document(fm, doc.body());
            });
        }
        return result;
    }

    private void checkOutput(Entry t, Map<String, Object> output, Instant started, List<String> violations,
            List<DocumentStore.Stored> findings) {
        if (output.get("mode") != null) {
            violations.add("Output " + output + ": enrich outputs arrive in P1b.");
        } else if (output.get("glob") instanceof String glob) {
            boolean changed = files.glob(workspace.root(), glob).stream()
                    .anyMatch(p -> files.modified(p).map(m -> m.isAfter(started)).orElse(false));
            if (!changed) {
                violations.add("No file matching " + glob + " changed since the Run started.");
            }
        } else if (output.get("type") instanceof String type) {
            var produced = documents.index().entries().stream()
                    .filter(d -> type.equals(d.type()) && derivesFrom(d.frontmatter(), t)).toList();
            if (!"finding".equals(type)) {
                if (produced.isEmpty()) {
                    violations.add("No " + type + " Document has a derives-from reference to " + t.handle() + ".");
                }
                return;
            }
            // Findings are approved on finish: check the drafts written in this Run; earlier approved ones count.
            String kind = output.get("kind") instanceof String k ? k : null;
            var fresh = produced.stream().filter(d -> "draft".equals(d.frontmatter().get("status")))
                    .filter(d -> files.modified(workspace.root().resolve(d.path())).map(m -> m.isAfter(started))
                            .orElse(false))
                    .toList();
            boolean approved = produced.stream().anyMatch(d -> "approved".equals(d.frontmatter().get("status")));
            if (fresh.isEmpty() && !approved) {
                violations.add("No finding Document written in this Run has a derives-from reference to "
                        + t.handle() + ".");
            }
            for (var d : fresh) {
                var stored = documents.read(d.id().toString());
                documents.types().findingKinds().check(stored.document().frontmatter(), kind)
                        .forEach(v -> violations.add(d.handle() + ": " + v));
                findings.add(stored);
            }
        } else {
            violations.add("Output " + output + " names neither a type nor a glob.");
        }
    }

    private static boolean derivesFrom(Map<String, Object> fm, Entry t) {
        return Entry.maps(fm.get("refs")).stream().anyMatch(r -> "derives-from".equals(r.get("rel"))
                && (t.id().equals(r.get("id")) || t.handle().toString().equals(r.get("id"))));
    }

    /** A Failed Run: attempts raised, back to open, the violations in the History; a Blocker above the limit. */
    private void failedRun(Entry t, List<String> violations) {
        long attempts = t.counter("attempts") + 1;
        tasks.update(t.id(), t.revision(), edited(t, "failed run: " + String.join(" ", violations), fm -> {
            fm.put("status", TaskState.OPEN.text());
            fm.put("attempts", attempts);
            fm.remove("started");
            if (attempts > settings.attemptsLimit()) {
                fm.put("blockers", withBlocker(Entry.maps(fm.get("blockers")), "at-task",
                        "Failed " + attempts + " times; last: " + String.join(" ", violations)));
            }
        }, null, false));
        var problem = Problem.rejected("The outputs of " + t.handle() + " fail their checks; this Run failed.")
                .with("violations", violations).with("attempts", attempts);
        throw new ToolException(attempts > settings.attemptsLimit() ? problem.with("blocked", true) : problem);
    }

    private List<Map<String, Object>> withBlocker(List<Map<String, Object>> blockers, String raisedBy,
            String question) {
        var list = new ArrayList<>(blockers);
        var blocker = new LinkedHashMap<String, Object>();
        blocker.put("id", "B" + (list.size() + 1));
        blocker.put("question", question);
        blocker.put("raised-by", raisedBy);
        blocker.put("raised", now());
        list.add(blocker);
        return list;
    }

    private void raiseBlocker(Entry t, String raisedBy, String question) {
        tasks.update(t.id(), t.revision(), edited(t, "blocker raised: " + question, fm -> {
            fm.put("blockers", withBlocker(Entry.maps(fm.get("blockers")), raisedBy, question));
            if (TaskState.IN_PROGRESS.text().equals(fm.get("status"))) {
                fm.put("status", TaskState.OPEN.text());
                fm.remove("started");
            }
        }, null, false));
    }

    public Map<String, Object> addBlocker(String ref, String question) {
        var t = task(ref);
        if (t.state().isFinal()) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + "."));
        }
        raiseBlocker(t, settings.author(), question);
        return detail(t.id());
    }

    public Map<String, Object> resolveBlocker(String ref, String blockerId, String answer) {
        var t = task(ref);
        var blocker = t.blockers().stream().filter(b -> blockerId.equals(b.get("id"))).findFirst()
                .orElseThrow(() -> new ToolException(Problem.notFound(t.handle() + " has no Blocker " + blockerId
                        + ".")));
        if (blocker.get("resolved") != null) {
            throw new ToolException(Problem.rejected(blockerId + " of " + t.handle() + " is already resolved."));
        }
        return change(t, t.revision(), "blocker " + blockerId + " resolved: " + answer, fm -> {
            var list = new ArrayList<Map<String, Object>>();
            for (var b : Entry.maps(fm.get("blockers"))) {
                var copy = new LinkedHashMap<>(b);
                if (blockerId.equals(b.get("id"))) {
                    copy.put("answer", answer);
                    copy.put("resolved-by", settings.author());
                    copy.put("resolved", now());
                }
                list.add(copy);
            }
            fm.put("blockers", list);
        }, null, false);
    }

    public Map<String, Object> submitReview(String ref, String reportRef) {
        var t = task(ref);
        if (t.state() != TaskState.IN_REVIEW) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + ", not in-review."));
        }
        var report = documents.index().find(reportRef).orElseThrow(() -> new ToolException(
                Problem.notFound("No Review Report " + reportRef + ".")));
        var fm = report.frontmatter();
        if (!"review-report".equals(report.type())) {
            throw new ToolException(Problem.rejected(report.handle() + " is a " + report.type()
                    + ", not a review-report."));
        }
        boolean reviewsTask = Entry.maps(fm.get("refs")).stream().anyMatch(r -> "reviews".equals(r.get("rel"))
                && (t.id().equals(r.get("id")) || t.handle().toString().equals(r.get("id"))));
        if (!reviewsTask) {
            throw new ToolException(Problem.rejected(report.handle() + " has no 'reviews' reference to "
                    + t.handle() + "."));
        }
        String verdict = String.valueOf(fm.get("verdict"));
        boolean byHuman = String.valueOf(fm.get("author")).startsWith("human:");
        String review = render(tasks.read(t.id()).document().frontmatter(), "", order()).review();
        String reportId = report.id().toString();
        if ("approved".equals(verdict)) {
            boolean bothNeeded = review.equals("agent+human");
            if (!byHuman && (bothNeeded || review.equals("human"))) {
                if (!bothNeeded) {
                    throw new ToolException(Problem.rejected(t.handle() + " needs a human's review; "
                            + report.handle() + " is by " + fm.get("author") + "."));
                }
                return change(t, t.revision(), "approved by an Agent in " + report.handle()
                        + "; waiting for the human", f -> f.put("agent-approval", reportId), null, false);
            }
            if (bothNeeded && t.string("agent-approval").isEmpty()) {
                throw new ToolException(Problem.rejected(t.handle() + " is reviewed by an Agent, then by the human; "
                        + "no Agent has approved it yet."));
            }
            return change(t, t.revision(), "approved in " + report.handle(),
                    f -> f.put("status", TaskState.DONE.text()), null, false);
        }
        if (!"changes-requested".equals(verdict)) {
            throw new ToolException(Problem.rejected(report.handle() + " has the verdict '" + verdict
                    + "', not approved or changes-requested."));
        }
        long rework = t.counter("rework") + 1;
        return change(t, t.revision(), "changes requested in " + report.handle(), f -> {
            f.put("status", TaskState.OPEN.text());
            f.put("rework", rework);
            f.remove("agent-approval");
            var inputs = new ArrayList<Object>(Entry.maps(f.get("inputs")).stream()
                    .filter(i -> !"review".equals(i.get("name"))).toList());
            inputs.add(Map.of("id", reportId, "name", "review", "min-status", "draft"));
            f.put("inputs", inputs);
            if (rework > settings.reworkLimit()) {
                f.put("blockers", withBlocker(Entry.maps(f.get("blockers")), "at-task",
                        "Changes were requested " + rework + " times; decide how to go on."));
            }
        }, null, false);
    }

    /**
     * What {@code at-template render --task} needs: the rendered Task as {@code task.*}, {@code group.*},
     * {@code vars.*}, {@code inputs.*}, with the source of each variable.
     *
     * @param template the rendered {@code template} field, or {@code null}
     */
    public record PromptData(Map<String, Object> data, Map<String, String> sources, String template, String group,
                             String role) {
    }

    public PromptData promptData(String ref) {
        var t = task(ref);
        var stored = tasks.read(t.id());
        var order = order();
        Rendered rendered;
        try {
            rendered = render(stored.document().frontmatter(), stored.document().body(), order);
        } catch (RenderException e) {
            throw ToolException.usage("The Task does not render: " + e.getMessage());
        }
        var task = new LinkedHashMap<String, Object>();
        var fm = stored.document().frontmatter();
        for (var key : List.of("id", "handle", "type", "title", "status", "group", "role", "command")) {
            if (fm.get(key) != null) {
                task.put(key, fm.get(key));
            }
        }
        task.putAll(rendered.fields());
        task.put("description", rendered.description());
        task.put("blockers", t.blockers());
        task.put("rework", t.counter("rework"));
        task.put("attempts", t.counter("attempts"));
        var group = order.group(t.group());
        var data = new LinkedHashMap<String, Object>();
        data.put("task", task);
        data.put("group", group.<Map<String, Object>>map(g -> Map.of("key", g.group(), "title", g.title()))
                .orElse(Map.of("key", t.group(), "title", t.group())));
        data.put("vars", rendered.vars());
        var inputs = rendered.fields().get("inputs") instanceof List<?> l ? Entry.maps(l) : List.<Map<String, Object>>of();
        data.put("inputs", inputData(inputs));
        String template = rendered.fields().get("template") instanceof String s ? s : null;
        return new PromptData(data, rendered.sources(), template, t.group(), t.string("role").orElse(null));
    }

    // --- human views

    public Map<String, Object> show(String ref) {
        return detail(entry(ref).id());
    }

    public List<Object> list(List<String> states, String group, String label) {
        var entries = entries();
        var order = new PlannedOrder(entries);
        var byId = byIdOrHandle(entries);
        var out = new ArrayList<Object>();
        for (var t : order.tasks()) {
            var view = summary(t, byId, order);
            boolean matches = (states.isEmpty() || states.contains(t.status()) || states.contains(view.get("state")))
                    && (group == null || group.equals(t.group()))
                    && (label == null || t.labels().contains(label));
            if (matches) {
                out.add(view);
            }
        }
        return out;
    }

    public Map<String, Object> progress() {
        var entries = entries();
        var order = new PlannedOrder(entries);
        var byId = byIdOrHandle(entries);
        var states = new LinkedHashMap<String, Long>();
        var groups = new LinkedHashMap<String, Map<String, Long>>();
        var labels = new LinkedHashMap<String, Map<String, Long>>();
        var blockers = new ArrayList<Map<String, Object>>();
        var inReview = new ArrayList<Object>();
        var log = new ArrayList<String>();
        order.groups().forEach(g -> groups.put(g.group(), new LinkedHashMap<>()));
        for (var t : order.tasks()) {
            String state = derived(t, byId, order);
            states.merge(state, 1L, Long::sum);
            groups.computeIfAbsent(t.group(), k -> new LinkedHashMap<>()).merge(state, 1L, Long::sum);
            t.labels().forEach(l -> labels.computeIfAbsent(l, k -> new LinkedHashMap<>()).merge(state, 1L, Long::sum));
            for (var b : t.openBlockers()) {
                var view = new LinkedHashMap<String, Object>();
                view.put("task", t.handle().toString());
                view.putAll(b);
                blockers.add(view);
            }
            if (t.state() == TaskState.IN_REVIEW) {
                inReview.add(Map.of("task", t.handle().toString(), "title", t.label()));
            }
            History.entries(tasks.read(t.id()).document().body())
                    .forEach(line -> log.add(t.handle() + " " + line));
        }
        blockers.sort(Comparator.comparing(b -> String.valueOf(b.get("raised"))));
        log.sort(Comparator.comparing((String line) -> line.substring(line.indexOf(' ') + 1)).reversed());
        var report = new LinkedHashMap<String, Object>();
        report.put("states", states);
        report.put("groups", groups);
        report.put("labels", labels);
        report.put("open-blockers", blockers);
        report.put("in-review", inReview);
        report.put("latest", log.subList(0, Math.min(10, log.size())));
        return report;
    }

    public Map<String, Object> reindex() {
        var result = tasks.reindex();
        return Map.of("entries", (long) result.index().entries().size(), "skipped", result.skipped());
    }

    /** All issues; errors make the operation fail with exit 5. */
    public List<Object> lint() {
        var issues = new ArrayList<DocumentIssue>();
        var entries = entries();
        var order = new PlannedOrder(entries);
        var byId = byIdOrHandle(entries);
        for (var e : entries) {
            Stored stored;
            try {
                stored = tasks.read(e.id());
            } catch (ToolException ex) {
                issues.add(DocumentIssue.error(e.handle().toString(), ex.problem().detail()));
                continue;
            }
            issues.addAll(tasks.lint(stored));
            if (!e.isTask()) {
                continue;
            }
            String h = e.handle().toString();
            if (order.group(e.group()).isEmpty()) {
                issues.add(DocumentIssue.error(h, "group '" + e.group() + "' does not exist."));
            }
            for (var dep : e.dependsOn()) {
                var d = byId.get(dep);
                if (d == null) {
                    issues.add(DocumentIssue.error(h, "depends-on " + dep + " is not a Task."));
                } else if (order.rank(d.group()) > order.rank(e.group())) {
                    issues.add(DocumentIssue.error(h, "depends-on " + d.handle() + " is in a later Group."));
                }
            }
            if (e.state() == TaskState.OPEN) {
                try {
                    render(stored.document().frontmatter(), stored.document().body(), order);
                } catch (RenderException ex) {
                    issues.add(DocumentIssue.error(h, ex.getMessage()));
                }
            }
        }
        var views = new ArrayList<Object>();
        issues.forEach(i -> views.add(Map.of("severity", i.severity().name().toLowerCase(Locale.ROOT),
                "handle", i.handle(), "message", i.message())));
        if (issues.stream().anyMatch(i -> i.severity() == DocumentIssue.Severity.ERROR)) {
            throw new ToolException(Problem.rejected("The Task List has errors.").with("issues", views));
        }
        return views;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }
}
