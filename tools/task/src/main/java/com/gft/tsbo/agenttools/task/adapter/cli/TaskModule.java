package com.gft.tsbo.agenttools.task.adapter.cli;

import java.util.Set;
import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;
import com.gft.tsbo.agenttools.common.usecase.OwnerReferences;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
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
import com.gft.tsbo.agenttools.common.usecase.StorePolicy;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.task.adapter.doc.AtDocDocuments;
import com.gft.tsbo.agenttools.task.adapter.roadmap.AtRoadmapTickets;
import com.gft.tsbo.agenttools.task.adapter.system.ProcessShell;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.InteractionMode;
import com.gft.tsbo.agenttools.task.domain.NotWaiting;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.TaskType;
import com.gft.tsbo.agenttools.task.usecase.PinMigration;
import com.gft.tsbo.agenttools.task.usecase.TaskList;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;

/**
 * Composition root of {@code at-task}: wires the Task List to the Workspace's files, one handler per operation.
 * Also provides {@link TaskPrompts} for {@code at-template render --task}.
 */
public final class TaskModule implements ToolModule, TaskPrompts {

    /** The task Tool's executable, the owner of {@code task}, {@code group}, {@code set} and {@code loop}. */
    private static final String EXECUTABLE = "at-task";

    /**
     * The Task List's {@link StorePolicy} (Detailing the neutral store): the fields the store writes and the
     * Preflight Pin with its Validation Record, the answers of triage, and every Task frozen in {@code lint}, since a Task never is a
     * draft; it keeps the types {@code at-task} owns.
     */
    private static final StorePolicy POLICY = new StorePolicy(
            Stream.concat(StorePolicy.STORE_FIELDS.stream(), Stream.of(Preflight.PIN, Preflight.VALIDATION,
                    NotWaiting.FIELD)).toList(), fm -> true,
            (stored, frozen) -> List.of(), Set.of(EXECUTABLE));

    private final GsonJsonCodec json = new GsonJsonCodec();
    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());

    @Override
    public Map<String, String> graphClasses() {
        return TaskList.graphClasses();
    }

    @Override
    public String name() {
        return "task";
    }

    @Override
    public Map<String, Object> configDefaults() {
        return Map.of("task", Map.of("attempts-limit", 2L, "rework-limit", 2L, "consult-limit", 3L,
                "lease-minutes", 120L, "shell", "bash", InteractionMode.FIELD, InteractionMode.CO_WORK.text()));
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        var h = new LinkedHashMap<String, OperationHandler>();
        h.put("create", (r, c) -> Result.ok(taskList(c).create(r.bodyObject(), r.flag("draft"),
                Boolean.FALSE.equals(r.parameter("preflight").orElse(null)), c.actsAsAgent())));
        h.put("list", (r, c) -> taskList(c).list(r.strings("filter"), r.flag("all"), r.page()));
        h.put("show", (r, c) -> taskList(c).show(task(r)));
        h.put("update", (r, c) -> Result.ok(taskList(c).update(task(r), r.revision(), withTaskType(r),
                r.strings("input"), r.strings("remove-input"), r.string("preflight").isPresent(), c.actsAsAgent())));
        h.put("refine", ok((list, r) -> list.refine(task(r), r.revision(), r.bodyObject(), r.strings("input"),
                r.strings("remove-input"))));
        h.put("preflight", (r, c) -> Result.ok(taskList(c).preflight(task(r), r.revision(),
                r.string("reason").orElse(null), c.actsAsAgent())));
        h.put("quality-check", (r, c) -> Result.ok(taskList(c).qualityCheck(task(r), r.revision(),
                r.string("reason").orElse(null), c.actsAsAgent())));
        h.put("cancel", ok((list, r) -> list.cancel(task(r), r.revision(), r.string("reason").orElse(null))));
        h.put("workmode", (r, c) -> Result.ok(taskList(c).workmode(r.string("entry").orElseThrow(), r.revision(),
                mode(r), r.string("reason").orElse(null), c.actsAsAgent())));
        h.put("reorder", ok((list, r) -> list.reorder(task(r), r.string("before").orElse(null),
                r.string("after").orElse(null))));
        h.put("start", ok((list, r) -> list.start(task(r), r.revision(), r.string("run").orElse(null),
                leaseMinutes(r))));
        h.put("log", ok((list, r) -> list.log(task(r), r.string("message").orElseThrow(),
                r.string("decided-by").orElse(null), r.string("session").orElse(null),
                r.string("question").orElse(null), r.string("reason").orElse(null),
                r.string("proposed").orElse(null))));
        h.put("finish", ok((list, r) -> list.finish(task(r), r.string("summary").orElse(null))));
        h.put("consult", (r, c) -> Result.ok(taskList(c).consult(task(r), c.run(r).orElse(null),
                text(r, c, "questions"), text(r, c, "progress"), r.string("condition").orElse(null))));
        h.put("dialogue", (r, c) -> Result.ok(taskList(c).dialogue(task(r), text(r, c, "entry"),
                r.flag("decisions"))));
        h.put("resume", (r, c) -> Result.ok(taskList(c).resume(task(r), r.revision(), r.string("reason").orElse(null),
                c.actsAsAgent())));
        h.put("blocker.add", ok((list, r) -> list.addBlocker(task(r), r.string("question").orElseThrow())));
        h.put("blocker.resolve", ok((list, r) -> list.resolveBlocker(task(r), r.string("blocker").orElseThrow(),
                r.string("answer").orElse(null))));
        h.put("review.request", ok((list, r) -> list.requestReview(task(r), r.revision(),
                r.string("review").orElseThrow(), r.string("reason").orElse(null))));
        h.put("review.list", ok((list, r) -> list.reviews(task(r))));
        h.put("review.claim", ok((list, r) -> list.claimReview(task(r), r.revision(), r.string("run").orElseThrow(),
                leaseMinutes(r))));
        h.put("review.submit", (r, c) -> Result.ok(taskList(c).submitReview(task(r), c.run(r).orElse(null),
                r.string("report").orElseThrow(), r.revision(), r.string("reopen-to").orElse(null))));
        h.put("approve", (r, c) -> Result.ok(taskList(c).approve(task(r), r.revision(), c.actsAsAgent())));
        h.put("next", (r, c) -> taskList(c).next(r.flag("claim"), r.string("run").orElse(null),
                r.string("group").orElse(null)));
        h.put("ready", (r, c) -> taskList(c).ready(r.string("group").orElse(null)));
        h.put("group.create", ok((list, r) -> list.createGroup(r.bodyObject())));
        h.put("group.list", (r, c) -> taskList(c).groups(r.strings("filter"),
                r.page()));
        h.put("group.show", (r, c) -> taskList(c).showGroup(group(r)));
        h.put("group.update", ok((list, r) -> list.updateGroup(group(r), r.revision(), r.bodyObject())));
        h.put("group.disable", ok((list, r) -> list.disableGroup(group(r), r.revision(),
                r.string("reason").orElse(null))));
        h.put("group.enable", ok((list, r) -> list.enableGroup(group(r), r.revision())));
        h.put("group.delete", ok((list, r) -> list.deleteGroup(group(r), r.flag("cleanup"), r.flag("dry-run"))));
        h.put("graph", (r, c) -> Result.ok(taskList(c).graph(r.strings("filter"),
                r.flag("inputs"), r.flag("outputs"), c.config(), c.graphClasses())));
        h.put("progress", ok((list, r) -> list.progress()));
        h.put("reindex", ok((list, r) -> list.reindex()));
        h.put("resolve", ok((list, r) -> Map.of("results", list.resolve(r.strings("refs")).stream()
                .map(Resolution::toTree).toList())));
        h.put("lint", (r, context) -> {
            var report = taskList(context).lint(r.strings("entries"));
            return Result.report(report, (long) report.get("errors") > 0);
        });
        h.put("release", ok((list, r) -> list.release(task(r), r.string("run").orElse(null),
                r.string("outcome").orElseThrow(), r.string("reason").orElse(null))));
        h.put("triage", (r, c) -> Result.ok(taskList(c).triage(ticket(r), r.strings("waits"),
                r.strings("not-waiting"), r.string("reason").orElse(null), c.actsAsAgent())));
        h.put("affected", ok((list, r) -> list.affected(ticket(r))));
        h.put("recover", ok((list, r) -> list.recover()));
        h.put("redo", ok((list, r) -> list.redo(r.string("entry").orElse(null), r.string("group").orElse(null),
                r.strings("status"), r.string("to").orElse(null), r.flag("dry-run"))));
        return h;
    }

    private OperationHandler ok(BiFunction<TaskList, OperationRequest, Object> call) {
        return (request, context) -> Result.ok(call.apply(taskList(context), request));
    }

    @Override
    public PromptData promptData(InvocationContext context, String task, String stage) {
        return taskList(context).promptData(task, stage);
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

    /**
     * The Task List's part for {@code at-migrate preflight-pins}, wired as {@code at-task}'s own commands are, with
     * the caller's context (Reference-native Preflight Pins item 13).
     */
    public PinMigration pinMigration(InvocationContext context) {
        return taskList(context).pinMigration();
    }

    /** The Task List of the context's Workspace. */
    private TaskList taskList(InvocationContext context) {
        var workspace = context.requireWorkspace();
        var files = context.files();
        var random = new SecureRandom();
        var types = loadTypes(context);
        var taskStore = new DocumentStore(workspace, "tasks", List.of(TaskList.directory(workspace)), POLICY, files,
                codec, json, types, context.clock(), random,
                own -> new OwnerReferences(types, Set.of(EXECUTABLE), own, context));
        var documents = new AtDocDocuments(context);
        var searchPath = new TemplateSearchPath(files, workspace.root(), context.environment().installation(),
                TemplateSearchPath.configured(context.config()), List.of());
        return new TaskList(workspace, taskStore, documents, new AtRoadmapTickets(context), files, context.clock(),
                settings(context),
                searchPath, codec, json, new ProcessShell(ShellFinder.system()));
    }

    private TypeRegistry loadTypes(InvocationContext context) {
        return new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace(), context.executables());
    }

    private static TaskList.Settings settings(InvocationContext context) {
        Config config = context.config();
        Map<String, Object> vars = config.get(Config.COMMON, "vars").map(Entry::map).orElse(Map.of());
        return new TaskList.Settings(context.author(), number(config, "attempts-limit", 2),
                number(config, "rework-limit", 2), number(config, "consult-limit", 3),
                number(config, "lease-minutes", 120),
                config.getString("task", "shell").orElse("bash"), interactionMode(config), vars);
    }

    /** {@code task.interaction-mode}, {@code co-work} when absent. */
    private static InteractionMode interactionMode(Config config) {
        return config.get("task", InteractionMode.FIELD).map(v -> InteractionMode.of(v).orElseThrow(() ->
                ToolException.usage("Configuration task." + InteractionMode.FIELD + " must be one of "
                        + InteractionMode.texts() + ", not '" + v + "'."))).orElse(InteractionMode.CO_WORK);
    }

    /** The body of {@code update} with {@code --task-type} over its field, which {@code null} removes. */
    private static Map<String, Object> withTaskType(OperationRequest request) {
        var body = new LinkedHashMap<>(request.bodyObject());
        request.string(TaskType.FIELD).ifPresent(type -> body.put(TaskType.FIELD, type));
        return body;
    }

    /** The one mode {@code workmode} is given, {@code null} for {@code --clear}. */
    private static InteractionMode mode(OperationRequest request) {
        var modes = request.strings("mode");
        if (modes.size() != (request.flag("clear") ? 0 : 1)) {
            throw ToolException.usage("Give exactly one mode of " + InteractionMode.texts() + ", or --clear.");
        }
        return modes.isEmpty() ? null : InteractionMode.of(modes.get(0)).orElseThrow();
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

    /**
     * The text of the file a parameter names, relative to the working directory, or stdin for {@code -}; a missing or
     * blank file is a usage error.
     */
    private static String text(OperationRequest request, InvocationContext context, String name) {
        String path = request.string(name).orElseThrow();
        String text = "-".equals(path) ? context.stdin()
                : context.files().read(context.environment().workingDirectory().resolve(path).normalize())
                        .orElseThrow(() -> ToolException.usage("--" + name + ": no file " + path + "."));
        if (text.isBlank()) {
            throw ToolException.usage("--" + name + ": " + path + " is empty.");
        }
        return text;
    }

    /** {@code --lease-minutes}, {@code null} without one. */
    private static Long leaseMinutes(OperationRequest request) {
        Long minutes = request.parameter("lease-minutes").map(m -> ((Number) m).longValue()).orElse(null);
        if (minutes != null && minutes < 1) {
            throw ToolException.usage("--lease-minutes must be at least 1, not " + minutes + ".");
        }
        return minutes;
    }

    private static String task(OperationRequest request) {
        return request.string("task").orElseThrow();
    }

    private static String ticket(OperationRequest request) {
        return request.string("ticket").orElseThrow();
    }

    private static String group(OperationRequest request) {
        return request.string("group").orElseThrow();
    }

}
