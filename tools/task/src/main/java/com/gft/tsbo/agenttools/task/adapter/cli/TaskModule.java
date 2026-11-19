package com.gft.tsbo.agenttools.task.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.task.adapter.doc.AtDocDocuments;
import com.gft.tsbo.agenttools.task.adapter.system.ProcessShell;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.usecase.TaskList;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Composition root of {@code at-task}: wires the Task List to the Workspace's files, one handler per operation.
 * Also provides {@link TaskPrompts} for {@code at-template render --task}.
 */
public final class TaskModule implements ToolModule, TaskPrompts {

    private final GsonJsonCodec json = new GsonJsonCodec();
    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());

    @Override
    public String name() {
        return "task";
    }

    @Override
    public Map<String, Object> configDefaults() {
        return Map.of("task", Map.of("attempts-limit", 2L, "rework-limit", 2L, "lease-minutes", 120L,
                "shell", "bash"));
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        var h = new LinkedHashMap<String, OperationHandler>();
        h.put("create", ok((list, r) -> list.create(r.bodyObject())));
        h.put("list", (r, c) -> taskList(c).list(strings(r.parameter("filter").orElse(List.of())), r.page()));
        h.put("show", (r, c) -> taskList(c).show(task(r)));
        h.put("update", ok((list, r) -> list.update(task(r), revision(r), r.bodyObject())));
        h.put("cancel", ok((list, r) -> list.cancel(task(r), revision(r), r.string("reason").orElse(null))));
        h.put("reorder", ok((list, r) -> list.reorder(task(r), r.string("before").orElse(null),
                r.string("after").orElse(null))));
        h.put("start", ok((list, r) -> list.start(task(r), revision(r), r.string("run").orElse(null))));
        h.put("log", ok((list, r) -> list.log(task(r), r.string("message").orElseThrow())));
        h.put("finish", ok((list, r) -> list.finish(task(r), r.string("summary").orElse(null))));
        h.put("blocker.add", ok((list, r) -> list.addBlocker(task(r), r.string("question").orElseThrow())));
        h.put("blocker.resolve", ok((list, r) -> list.resolveBlocker(task(r), r.string("blocker").orElseThrow(),
                r.string("answer").orElseThrow())));
        h.put("review.request", ok((list, r) -> list.requestReview(task(r), revision(r),
                r.string("review").orElseThrow(), r.string("reason").orElse(null))));
        h.put("review.submit", ok((list, r) -> list.submitReview(task(r), r.string("report").orElseThrow())));
        h.put("next", (r, c) -> taskList(c).next(r.flag("claim"), r.string("run").orElse(null)));
        h.put("ready", (r, c) -> taskList(c).ready());
        h.put("group.create", ok((list, r) -> list.createGroup(r.bodyObject())));
        h.put("group.list", (r, c) -> taskList(c).groups(strings(r.parameter("filter").orElse(List.of())),
                r.page()));
        h.put("group.show", (r, c) -> taskList(c).showGroup(group(r)));
        h.put("group.update", ok((list, r) -> list.updateGroup(group(r), revision(r), r.bodyObject())));
        h.put("group.disable", ok((list, r) -> list.disableGroup(group(r), revision(r),
                r.string("reason").orElse(null))));
        h.put("group.enable", ok((list, r) -> list.enableGroup(group(r), revision(r))));
        h.put("group.delete", ok((list, r) -> list.deleteGroup(group(r), r.flag("cleanup"), r.flag("dry-run"))));
        h.put("graph", (r, c) -> Result.ok(taskList(c).graph(strings(r.parameter("filter").orElse(List.of())),
                r.flag("inputs"), r.flag("outputs"), c.config())));
        h.put("progress", ok((list, r) -> list.progress()));
        h.put("reindex", ok((list, r) -> list.reindex()));
        h.put("lint", ok((list, r) -> list.lint()));
        h.put("release", ok((list, r) -> list.release(task(r), r.string("run").orElse(null),
                r.string("outcome").orElseThrow(), r.string("reason").orElse(null))));
        h.put("recover", ok((list, r) -> list.recover()));
        h.put("redo", ok((list, r) -> list.redo(r.string("entry").orElse(null), r.string("group").orElse(null),
                strings(r.parameter("status").orElse(List.of())), r.flag("dry-run"))));
        return h;
    }

    private OperationHandler ok(BiFunction<TaskList, OperationRequest, Object> call) {
        return (request, context) -> Result.ok(call.apply(taskList(context), request));
    }

    @Override
    public PromptData promptData(InvocationContext context, String task) {
        return taskList(context).promptData(task);
    }

    @Override
    public Vars workspaceVars(InvocationContext context) {
        return taskList(context).workspaceVars();
    }

    /** {@code task-filter} and {@code group-filter}: the built-in types, and those of the Workspace when found. */
    @Override
    public List<String> values(String name, InvocationContext context) {
        return switch (name) {
            case "task-filter" -> TaskList.filterHelp(loadTypes(context), false);
            case "group-filter" -> TaskList.filterHelp(loadTypes(context), true);
            default -> List.of();
        };
    }

    /** The Task List of the context's Workspace. */
    private TaskList taskList(InvocationContext context) {
        var workspace = context.requireWorkspace();
        var files = context.files();
        var random = new SecureRandom();
        var types = loadTypes(context);
        var taskStore = new DocumentStore(workspace, "tasks", List.of(TaskList.directory(workspace)), files, codec,
                json, types, context.clock(), random);
        var documents = new AtDocDocuments(context);
        var searchPath = new TemplateSearchPath(files, workspace.root(), context.environment().installation(),
                TemplateSearchPath.configured(context.config()), List.of());
        return new TaskList(workspace, taskStore, documents, files, context.clock(), settings(context),
                searchPath, codec, json, new ProcessShell());
    }

    private TypeRegistry loadTypes(InvocationContext context) {
        return new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace());
    }

    private static TaskList.Settings settings(InvocationContext context) {
        Config config = context.config();
        String author = config.getString(Config.COMMON, "author").orElseGet(() -> "human:"
                + context.environment().variable("USERNAME")
                        .or(() -> context.environment().variable("USER")).orElse("unknown"));
        Map<String, Object> vars = config.get(Config.COMMON, "vars").map(Entry::map).orElse(Map.of());
        return new TaskList.Settings(author, number(config, "attempts-limit", 2), number(config, "rework-limit", 2),
                number(config, "lease-minutes", 120), config.getString("task", "shell").orElse("bash"), vars);
    }

    /** A {@code task.<key>} number; environment variables arrive as text. */
    private static long number(Config config, String key, long fallback) {
        return config.get("task", key).map(v -> {
            try {
                return v instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(v).strip());
            } catch (NumberFormatException e) {
                throw ToolException.usage("Configuration task." + key + " must be a whole number, not '" + v + "'.");
            }
        }).orElse(fallback);
    }

    private static String task(OperationRequest request) {
        return request.string("task").orElseThrow();
    }

    private static String group(OperationRequest request) {
        return request.string("group").orElseThrow();
    }

    private static long revision(OperationRequest request) {
        return ((Number) request.parameter("revision").orElseThrow()).longValue();
    }

    private static List<String> strings(Object raw) {
        return raw instanceof List<?> l ? l.stream().map(String::valueOf).toList() : List.of(String.valueOf(raw));
    }
}
