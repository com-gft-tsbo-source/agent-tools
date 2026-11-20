package com.gft.tsbo.agenttools.doc.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.graph.GraphStyles;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.doc.adapter.task.AtTaskTasks;
import com.gft.tsbo.agenttools.doc.domain.Scope;
import com.gft.tsbo.agenttools.doc.usecase.Checks;
import com.gft.tsbo.agenttools.doc.usecase.DocumentGraph;
import com.gft.tsbo.agenttools.doc.usecase.Documents;
import com.gft.tsbo.agenttools.doc.usecase.Drafts;
import com.gft.tsbo.agenttools.doc.usecase.Imports;
import com.gft.tsbo.agenttools.doc.usecase.Lifecycle;
import com.gft.tsbo.agenttools.doc.usecase.Reviews;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Composition root of the doc Tool ({@code at-doc}, {@code at-spec}, {@code at-review}): wires the Workspace's
 * Document store, one handler per operation. {@code spec.*} operations work within {@link Scope#SPEC},
 * {@code review.*} within {@link Scope#REVIEW} and reach {@code at-task} through {@link AtTaskTasks}, the others
 * within {@link Scope#DOC}: reading and checking the whole store, writing only at-doc's types.
 */
public final class DocModule implements ToolModule {

    /** The doc Tool's index: {@code .agent-tools/index/documents.json}. */
    public static final String INDEX = "documents";

    private final GsonJsonCodec json = new GsonJsonCodec();
    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());

    @Override
    public String name() {
        return "doc";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        var h = new LinkedHashMap<String, OperationHandler>();
        h.put("find", found((docs, r) -> docs.find(Scope.DOC, filters(r), r.page())));
        h.put("list", found((docs, r) -> docs.find(Scope.DOC, filters(r), r.page())));
        h.put("show", found((docs, r) -> docs.show(Scope.DOC, document(r))));
        h.put("graph", (r, context) -> Result.ok(new DocumentGraph(store(context), context.clock())
                .graph(filters(r), GraphStyles.of(context.config()))));
        h.put("reindex", ok((docs, r) -> docs.reindex()));
        h.put("lint", checked((checks, r) -> checks.lint(Scope.DOC, strings(r, "documents"))));
        h.put("validate", checked((checks, r) -> checks.validate(strings(r, "documents"))));
        h.put("schema", checked((checks, r) -> checks.schema(strings(r, "types"), r.string("kind").orElse(null))));
        h.put("create", (r, context) -> Result.ok(drafts(context).create(Scope.DOC, newDraft(r))));
        h.put("reanchor", (r, context) -> Result.ok(drafts(context).reanchor(Scope.DOC, document(r), revision(r))));
        h.put("import", (r, context) -> Result.ok(imports(context).importFrom(Scope.DOC, source(r))));
        lifecycle(h, "", Scope.DOC);
        h.put("spec.list", found((docs, r) -> docs.find(Scope.SPEC, filters(r), r.page())));
        h.put("spec.show", found((docs, r) -> docs.show(Scope.SPEC, document(r))));
        h.put("spec.lint", checked((checks, r) -> checks.lint(Scope.SPEC, strings(r, "documents"))));
        h.put("spec.create", (r, context) -> Result.ok(drafts(context).create(Scope.SPEC, newDraft(r))));
        lifecycle(h, "spec.", Scope.SPEC);
        h.put("spec.reanchor", (r, context) -> Result.ok(drafts(context)
                .reanchor(Scope.SPEC, document(r), revision(r))));
        h.put("spec.import", (r, context) -> Result.ok(imports(context).importFrom(Scope.SPEC, source(r))));
        h.put("review.list", found((docs, r) -> docs.find(Scope.REVIEW, filters(r), r.page())));
        h.put("review.show", found((docs, r) -> docs.show(Scope.REVIEW, document(r))));
        h.put("review.lint", checked((checks, r) -> checks.lint(Scope.REVIEW, strings(r, "documents"))));
        h.put("review.create", (r, context) -> Result.ok(reviews(context).create(newReview(r))));
        lifecycle(h, "review.", Scope.REVIEW);
        // at-review's submit also links the Review Report to its Task, so it replaces the plain one.
        h.put("review.submit", (r, context) -> Result.ok(reviews(context).submit(document(r), revision(r))));
        h.put("review.reanchor", (r, context) -> Result.ok(drafts(context)
                .reanchor(Scope.REVIEW, document(r), revision(r))));
        return h;
    }

    /** {@code revise}, {@code submit}, {@code approve}, {@code rework}, {@code supersede} within {@code scope}. */
    private void lifecycle(Map<String, OperationHandler> h, String prefix, Scope scope) {
        h.put(prefix + "revise", (r, c) -> Result.ok(lifecycle(c).revise(scope, document(r), revision(r))));
        h.put(prefix + "submit", (r, c) -> Result.ok(lifecycle(c).submit(scope, document(r), revision(r))));
        h.put(prefix + "approve", (r, c) -> Result.ok(lifecycle(c).approve(scope, document(r), revision(r))));
        h.put(prefix + "rework", (r, c) -> Result.ok(lifecycle(c).rework(scope, document(r), revision(r))));
        h.put(prefix + "supersede", (r, c) -> Result.ok(lifecycle(c).supersede(scope, document(r), revision(r))));
    }

    private Lifecycle lifecycle(InvocationContext context) {
        var store = store(context);
        return new Lifecycle(store, new Checks(store, context.files(), codec, context.environment()
                .workingDirectory()), context.requireWorkspace().root().resolve("docs"), author(context),
                context.clock());
    }

    private Reviews reviews(InvocationContext context) {
        return new Reviews(store(context), drafts(context), lifecycle(context), new AtTaskTasks(context));
    }

    private Imports imports(InvocationContext context) {
        return new Imports(store(context), context.files(), codec, context.environment().workingDirectory(),
                context.requireWorkspace().root().resolve("docs"));
    }

    private static String source(OperationRequest r) {
        return r.string("source").orElseThrow();
    }

    private OperationHandler ok(BiFunction<Documents, OperationRequest, Object> call) {
        return (request, context) -> Result.ok(call.apply(new Documents(store(context), context.clock()), request));
    }

    /** A body with the Documents it shows ({@code x-cli-objects}). */
    private OperationHandler found(BiFunction<Documents, OperationRequest, Documents.Found> call) {
        return (request, context) -> {
            var found = call.apply(new Documents(store(context), context.clock()), request);
            return Result.ok(found.body(), found.objects());
        };
    }

    private OperationHandler checked(BiFunction<Checks, OperationRequest, Object> call) {
        return (request, context) -> Result.ok(call.apply(new Checks(store(context), context.files(), codec,
                context.environment().workingDirectory()), request));
    }

    /**
     * {@code doc-types}, {@code doc-filter}, {@code spec-filter} and {@code review-filter}: the built-in types, and
     * those of the Workspace when one is found.
     */
    @Override
    public List<String> values(String name, InvocationContext context) {
        var types = new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace()).types();
        return switch (name) {
            case "doc-types" -> Documents.typeNames(Scope.DOC, types);
            case "spec-types" -> Documents.typeNames(Scope.SPEC, types);
            case "doc-filter" -> Documents.filterHelp(Scope.DOC, types);
            case "spec-filter" -> Documents.filterHelp(Scope.SPEC, types);
            case "review-filter" -> Documents.filterHelp(Scope.REVIEW, types);
            default -> List.of();
        };
    }

    /** The Documents of the context's Workspace: every type's directory {@code docs/<type>/}. */
    private DocumentStore store(InvocationContext context) {
        var workspace = context.requireWorkspace();
        var types = new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace());
        return new DocumentStore(workspace, INDEX, directories(workspace, types.types().stream()
                .map(DocumentType::name).toList()), context.files(), codec, json, types, context.clock(),
                new SecureRandom());
    }

    /** Body skeletons from the Workspace's types, then the built-in ones. */
    private Drafts drafts(InvocationContext context) {
        var workspace = context.requireWorkspace();
        var skeletons = new ArrayList<Path>();
        skeletons.add(workspace.types());
        context.environment().installation().ifPresent(home -> skeletons.add(home.resolve("types")));
        return new Drafts(store(context), context.files(), workspace.root().resolve("docs"), skeletons,
                author(context));
    }

    /** {@code common.author}, else {@code human:<user name>}. */
    private static String author(InvocationContext context) {
        return context.config().getString(Config.COMMON, "author").orElseGet(() -> "human:"
                + context.environment().variable("USERNAME")
                        .or(() -> context.environment().variable("USER")).orElse("unknown"));
    }

    @SuppressWarnings("unchecked")
    private static Drafts.NewDraft newDraft(OperationRequest r) {
        var body = r.bodyObject();
        return new Drafts.NewDraft((String) body.get("type"), (String) body.get("title"),
                (List<String>) body.get("ref"), (List<Map<String, Object>>) body.get("refs"),
                (List<Object>) body.get("evidence"), (Map<String, Object>) body.get("fields"));
    }

    @SuppressWarnings("unchecked")
    private static Reviews.NewReview newReview(OperationRequest r) {
        var body = r.bodyObject();
        return new Reviews.NewReview((String) body.get("task"), (String) body.get("verdict"),
                (String) body.get("title"), (List<String>) body.get("ref"), (List<Map<String, Object>>) body.get("refs"),
                (List<Object>) body.get("evidence"), (Map<String, Object>) body.get("fields"));
    }

    private static List<Path> directories(Workspace workspace, List<String> types) {
        return types.stream().map(name -> workspace.root().resolve("docs").resolve(name)).toList();
    }

    private static Documents.Filters filters(OperationRequest r) {
        return new Documents.Filters(strings(r, "type"), strings(r, "filter"), r.flag("all"),
                r.string("ref-to").orElse(null), r.string("rel").orElse(null),
                r.string("ref-from").orElse(null), r.string("covers").orElse(null), r.string("grep").orElse(null),
                r.string("fields").map(f -> Arrays.stream(f.split(",")).map(String::strip)
                        .filter(s -> !s.isEmpty()).toList()).orElse(List.of()));
    }

    private static String document(OperationRequest r) {
        return r.string("document").orElseThrow();
    }

    private static long revision(OperationRequest r) {
        return ((Number) r.parameter("revision").orElseThrow()).longValue();
    }

    private static List<String> strings(OperationRequest r, String name) {
        return r.parameter(name).map(raw -> raw instanceof List<?> l ? l.stream().map(String::valueOf).toList()
                : List.of(String.valueOf(raw))).orElse(List.of());
    }
}
