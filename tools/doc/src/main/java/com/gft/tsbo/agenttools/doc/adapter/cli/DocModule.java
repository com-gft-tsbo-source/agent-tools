package com.gft.tsbo.agenttools.doc.adapter.cli;

import com.gft.tsbo.agenttools.common.domain.document.Scope;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import java.util.Set;
import com.gft.tsbo.agenttools.common.usecase.Documents;
import com.gft.tsbo.agenttools.common.usecase.OwnerReferences;
import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.graph.GraphStyles;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.BodySkeletons;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.doc.adapter.task.AtTaskTasks;
import com.gft.tsbo.agenttools.doc.usecase.Checks;
import com.gft.tsbo.agenttools.doc.usecase.DocumentGraph;
import com.gft.tsbo.agenttools.doc.usecase.DocumentPolicy;
import com.gft.tsbo.agenttools.doc.usecase.Drafts;
import com.gft.tsbo.agenttools.doc.usecase.Imports;
import com.gft.tsbo.agenttools.doc.usecase.Items;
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
    /** The statuses {@code find}, {@code list} and {@code graph} leave out without {@code --all}. */
    public static final Set<String> HIDDEN = Set.of("superseded");
    /** The Markdown rows of a list: a Review Report shows the Task it reviews. */
    private static final Documents.Rows ROWS = new Documents.Rows(type -> type.equals("review-report")
            ? List.of("reviews") : Documents.Rows.DEFAULT.rels().apply(type), e -> null);
    /** The doc Tool's executables: refs to the types they own resolve from its own index. */
    private static final Set<String> EXECUTABLES = Set.of(Scope.DOC.executable(), Scope.SPEC.executable(),
            Scope.REVIEW.executable());

    private final GsonJsonCodec json = new GsonJsonCodec();
    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());

    @Override
    public Map<String, String> graphClasses() {
        return DocumentGraph.CLASSES;
    }

    @Override
    public String name() {
        return "doc";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        var h = new LinkedHashMap<String, OperationHandler>();
        h.put("find", found((docs, r) -> docs.find(Scope.DOC, filters(r), r.page(), ROWS)));
        h.put("list", found((docs, r) -> docs.find(Scope.DOC, filters(r), r.page(), ROWS)));
        h.put("show", found((docs, r) -> docs.show(Scope.DOC, document(r))));
        h.put("graph", (r, context) -> Result.ok(new DocumentGraph(store(context), context.clock(), HIDDEN)
                .graph(filters(r), GraphStyles.of(context.config(), context.graphClasses()))));
        h.put("reindex", ok((docs, r) -> docs.reindex()));
        h.put("resolve", (r, context) -> Result.ok(Map.of("results", store(context).resolve(r.strings("refs"))
                .stream().map(Resolution::toTree).toList())));
        h.put("lint", reported((checks, r) -> checks.lint(Scope.DOC, r.strings("documents"))));
        h.put("validate", reported((checks, r) -> checks.validate(r.strings("documents"))));
        h.put("schema", checked((checks, r) -> checks.schema(r.strings("types"), r.string("kind").orElse(null))));
        h.put("create", (r, context) -> Result.ok(drafts(context, run(r, context)).create(Scope.DOC, newDraft(r))));
        h.put("reanchor", (r, context) -> Result.ok(drafts(context, run(r, context)).reanchor(Scope.DOC, document(r),
                r.revision())));
        h.put("import", (r, context) -> Result.ok(imports(context, run(r, context)).importFrom(Scope.DOC, source(r))));
        lifecycle(h, "", Scope.DOC);
        h.put("item.add", (r, c) -> Result.ok(new Items(store(c), c.author(), run(r, c)).add(Scope.DOC, document(r),
                r.string("field").orElseThrow(), r.revision(), r.body())));
        h.put("item.replace", (r, c) -> Result.ok(new Items(store(c), c.author(), run(r, c)).replace(Scope.DOC, document(r),
                r.string("field").orElseThrow(), ((Number) r.parameter("number").orElseThrow()).longValue(),
                r.revision(), r.body())));
        h.put("spec.list", found((docs, r) -> docs.find(Scope.SPEC, filters(r), r.page(), ROWS)));
        h.put("spec.show", found((docs, r) -> docs.show(Scope.SPEC, document(r))));
        h.put("spec.lint", reported((checks, r) -> checks.lint(Scope.SPEC, r.strings("documents"))));
        h.put("spec.create", (r, context) -> Result.ok(drafts(context, null).create(Scope.SPEC, newDraft(r))));
        lifecycle(h, "spec.", Scope.SPEC);
        h.put("spec.reanchor", (r, context) -> Result.ok(drafts(context, null)
                .reanchor(Scope.SPEC, document(r), r.revision())));
        h.put("spec.import", (r, context) -> Result.ok(imports(context, null).importFrom(Scope.SPEC, source(r))));
        h.put("review.list", found((docs, r) -> docs.find(Scope.REVIEW, filters(r), r.page(), ROWS)));
        h.put("review.show", found((docs, r) -> docs.show(Scope.REVIEW, document(r))));
        h.put("review.lint", reported((checks, r) -> checks.lint(Scope.REVIEW, r.strings("documents"))));
        h.put("review.create", (r, context) -> Result.ok(reviews(context).create(newReview(r))));
        lifecycle(h, "review.", Scope.REVIEW);
        // at-review's submit also links the Review Report to its Task, so it replaces the plain one.
        h.put("review.submit", (r, context) -> Result.ok(reviews(context).submit(document(r), r.revision())));
        h.put("review.reanchor", (r, context) -> Result.ok(drafts(context, null)
                .reanchor(Scope.REVIEW, document(r), r.revision())));
        return h;
    }

    /** {@code revise}, {@code submit}, {@code approve}, {@code rework}, {@code supersede} within {@code scope}. */
    private void lifecycle(Map<String, OperationHandler> h, String prefix, Scope scope) {
        h.put(prefix + "revise", (r, c) -> Result.ok(lifecycle(c, run(r, c)).revise(scope, document(r), r.revision())));
        h.put(prefix + "submit", (r, c) -> Result.ok(lifecycle(c, run(r, c)).submit(scope, document(r), r.revision())));
        h.put(prefix + "approve", (r, c) -> Result.ok(lifecycle(c, run(r, c)).approve(scope, document(r),
                r.revision())));
        h.put(prefix + "rework", (r, c) -> Result.ok(lifecycle(c, run(r, c)).rework(scope, document(r), r.revision())));
        h.put(prefix + "supersede", (r, c) -> Result.ok(lifecycle(c, run(r, c)).supersede(scope, document(r),
                r.revision())));
    }

    /** The Run an at-doc write names in its History line; at-spec and at-review take none. */
    private static String run(OperationRequest r, InvocationContext context) {
        return context.run(r).orElse(null);
    }

    private Lifecycle lifecycle(InvocationContext context, String run) {
        var store = store(context);
        return new Lifecycle(store, new Checks(store, context.files(), codec, context.environment()
                .workingDirectory(), new AtTaskTasks(context)), context.requireWorkspace().root().resolve("docs"),
                context.author(), run, context.clock());
    }

    private Reviews reviews(InvocationContext context) {
        return new Reviews(store(context), drafts(context, null), lifecycle(context, null), new AtTaskTasks(context));
    }

    private Imports imports(InvocationContext context, String run) {
        return new Imports(store(context), context.files(), codec, context.environment().workingDirectory(),
                context.requireWorkspace().root().resolve("docs"), context.author(), run, context.clock());
    }

    private static String source(OperationRequest r) {
        return r.string("source").orElseThrow();
    }

    private OperationHandler ok(BiFunction<Documents, OperationRequest, Object> call) {
        return (request, context) -> Result.ok(call.apply(new Documents(store(context), context.clock(), HIDDEN),
                request));
    }

    /** A body with the Documents it shows ({@code x-cli-objects}). */
    private OperationHandler found(BiFunction<Documents, OperationRequest, Documents.Found> call) {
        return (request, context) -> {
            var found = call.apply(new Documents(store(context), context.clock(), HIDDEN), request);
            return Result.ok(found.body(), found.objects(), found.listing());
        };
    }

    private OperationHandler checked(BiFunction<Checks, OperationRequest, Object> call) {
        return (request, context) -> Result.ok(call.apply(checks(context), request));
    }

    /** A {@code lint} or {@code validate}: the report, with exit 5 when it has errors. */
    private OperationHandler reported(BiFunction<Checks, OperationRequest, Map<String, Object>> call) {
        return (request, context) -> {
            var report = call.apply(checks(context), request);
            return Result.report(report, (long) report.get("errors") > 0);
        };
    }

    private Checks checks(InvocationContext context) {
        return new Checks(store(context), context.files(), codec, context.environment().workingDirectory(),
                new AtTaskTasks(context));
    }

    /**
     * {@code doc-types}, {@code doc-filter}, {@code spec-filter} and {@code review-filter}: the built-in types, and
     * those of the Workspace when one is found.
     */
    @Override
    public List<String> values(String name, InvocationContext context) {
        var types = new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace(), context.executables()).types();
        return switch (name) {
            case "doc-types" -> Documents.typeNames(Scope.DOC, types);
            case "spec-types" -> Documents.typeNames(Scope.SPEC, types);
            case "doc-filter" -> Documents.filterHelp(Scope.DOC, types);
            case "spec-filter" -> Documents.filterHelp(Scope.SPEC, types);
            case "review-filter" -> Documents.filterHelp(Scope.REVIEW, types);
            default -> List.of();
        };
    }

    /**
     * The Documents of the context's Workspace: the directory {@code docs/<type>/} of every type {@code at-doc} owns;
     * refs into other stores resolve through their owners.
     */
    private DocumentStore store(InvocationContext context) {
        var workspace = context.requireWorkspace();
        var types = new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace(), context.executables());
        return new DocumentStore(workspace, INDEX, directories(workspace, types.ownedBy(Scope.DOC.executable())
                .stream().map(DocumentType::name).toList()), DocumentPolicy.of(types), context.files(), codec, json,
                types, context.clock(), new SecureRandom(),
                own -> new OwnerReferences(types, EXECUTABLES, own, context));
    }

    /** Body skeletons from the Workspace's types, then the built-in ones. */
    private Drafts drafts(InvocationContext context, String run) {
        var workspace = context.requireWorkspace();
        var skeletons = new ArrayList<Path>();
        skeletons.add(workspace.types());
        context.environment().installation().ifPresent(home -> skeletons.add(home.resolve("types")));
        return new Drafts(store(context), workspace.root().resolve("docs"),
                new BodySkeletons(context.files(), skeletons), context.author(), run, context.clock());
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
                (List<Object>) body.get("evidence"), (Map<String, Object>) body.get("fields"),
                (String) body.get("reopen-to"));
    }

    private static List<Path> directories(Workspace workspace, List<String> types) {
        return types.stream().map(name -> workspace.root().resolve("docs").resolve(name)).toList();
    }

    private static Documents.Filters filters(OperationRequest r) {
        return new Documents.Filters(r.strings("type"), r.strings("filter"), r.flag("all"),
                r.string("ref-to").orElse(null), r.string("rel").orElse(null),
                r.string("ref-from").orElse(null), r.string("covers").orElse(null), r.string("grep").orElse(null),
                r.string("fields").map(f -> Arrays.stream(f.split(",")).map(String::strip)
                        .filter(s -> !s.isEmpty()).toList()).orElse(List.of()));
    }

    private static String document(OperationRequest r) {
        return r.string("document").orElseThrow();
    }
}
