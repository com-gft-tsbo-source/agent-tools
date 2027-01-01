package com.gft.tsbo.agenttools.roadmap.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.graph.GraphStyles;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.BodySkeletons;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.Documents;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.common.usecase.OwnerReferences;
import com.gft.tsbo.agenttools.roadmap.usecase.Checks;
import com.gft.tsbo.agenttools.roadmap.usecase.Claims;
import com.gft.tsbo.agenttools.roadmap.usecase.DecisionMarks;
import com.gft.tsbo.agenttools.roadmap.usecase.Imports;
import com.gft.tsbo.agenttools.roadmap.usecase.Maps;
import com.gft.tsbo.agenttools.roadmap.usecase.RoadmapGraph;
import com.gft.tsbo.agenttools.roadmap.usecase.RoadmapPolicy;
import com.gft.tsbo.agenttools.roadmap.usecase.RoadmapScope;
import com.gft.tsbo.agenttools.roadmap.usecase.Scoping;
import com.gft.tsbo.agenttools.roadmap.usecase.Tickets;
import com.gft.tsbo.agenttools.roadmap.usecase.Writes;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;

/**
 * Composition root of the roadmap Tool ({@code at-roadmap}): wires the Workspace's roadmap store, one handler per
 * operation (The roadmap contract; Detailing the roadmap store).
 */
public final class RoadmapModule implements ToolModule {

    /** The roadmap Tool's index: {@code .agent-tools/index/roadmap.json}. */
    public static final String INDEX = "roadmap";

    private static final String LEASE_MINUTES = "lease-minutes";

    private final GsonJsonCodec json = new GsonJsonCodec();
    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());
    private final DecisionMarks marks = new DecisionMarks(new CommonmarkMarkdownParser());

    @Override
    public String name() {
        return "roadmap";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        var h = new LinkedHashMap<String, OperationHandler>();
        h.put("create", (r, context) -> Result.ok(maps(context).create(newMap(r))));
        h.put("update", (r, context) -> Result.ok(maps(context).update(r.string("map").orElseThrow(), r.revision(),
                r.bodyObject())));
        h.put("show", found((context, r) -> maps(context).show(documents(context), r.string("map").orElseThrow())));
        h.put("list", found((context, r) -> {
            var store = store(context);
            // A ticket shows only what it waits for, not its Map or the tickets it amends.
            var rows = new Documents.Rows(type -> RoadmapPolicy.TICKET.equals(type) ? List.of(RoadmapPolicy.DEPENDS_ON)
                    : Documents.Rows.DEFAULT.rels().apply(type),
                    Claims.states(List.copyOf(store.index().entries())));
            return new Documents(store, context.clock(), RoadmapScope.HIDDEN).find(RoadmapScope.SCOPE, filters(r),
                    r.page(), rows);
        }));
        h.put("ticket.create", (r, context) -> Result.ok(tickets(context).create(newTicket(r), run(r, context))));
        h.put("import-batch", (r, context) -> Result.ok(imports(context).importBatch(
                Boolean.TRUE.equals(r.bodyObject().get("dry-run")), documents(r))));
        h.put("ticket.update", (r, context) -> Result.ok(tickets(context).update(r.string("ticket").orElseThrow(),
                r.revision(), r.bodyObject(), run(r, context))));
        h.put("ticket.show", found((context, r) -> tickets(context).show(documents(context),
                r.string("ticket").orElseThrow())));
        h.put("reindex", (r, context) -> Result.ok(documents(context).reindex()));
        h.put("resolve", (r, context) -> Result.ok(Map.of("results", store(context).resolve(r.strings("refs"))
                .stream().map(Resolution::toTree).toList())));
        h.put("lint", (r, context) -> {
            var report = new Checks(store(context), context.clock(), marks).lint(r.strings("refs"));
            return Result.report(report, (long) report.get("errors") > 0);
        });
        h.put("frontier", (r, context) -> {
            var frontier = claims(context).frontier(oneMap(r));
            return frontier.stop() != null ? Result.stopped(frontier.stop(), frontier.data())
                    : Result.ok(frontier.body());
        });
        h.put("next", (r, context) -> {
            var frontier = claims(context).next(oneMap(r), r.flag("claim"), r.string("run").orElse(null));
            if (frontier.stop() != null) {
                return Result.stopped(frontier.stop(), frontier.data());
            }
            var found = tickets(context).show(documents(context), frontier.first());
            return Result.ok(frontier.withSkipped(found.body()), found.objects(), found.listing());
        });
        h.put("claim", (r, context) -> Result.ok(claims(context).claim(r.string("ticket").orElseThrow(),
                r.revision(), run(r, context), atLeast(r))));
        h.put("ticket.resolve", (r, context) -> Result.ok(resolve(claims(context), r, run(r, context))));
        h.put("log", (r, context) -> Result.ok(claims(context).log(r.string("document").orElseThrow(),
                r.string("message").orElse(null), run(r, context))));
        h.put("release", (r, context) -> Result.ok(claims(context).release(r.string("ticket").orElseThrow(),
                r.string("run").orElse(null),
                r.string("outcome").orElseThrow(), r.string("reason").orElse(null))));
        h.put("recover", (r, context) -> Result.ok(claims(context).recover()));
        h.put("rule-out", (r, context) -> Result.ok(scoping(context).ruleOut(r.string("ticket").orElseThrow(),
                r.revision(), r.string("reason").orElse(null), run(r, context))));
        h.put("ticket.withdraw", (r, context) -> Result.ok(scoping(context).withdraw(r.string("ticket")
                .orElseThrow(), r.revision(), r.string("reason").orElse(null))));
        h.put("reach", (r, context) -> Result.ok(scoping(context).reach(r.string("map").orElseThrow(), r.revision(),
                context.actsAsAgent())));
        h.put("graph", (r, context) -> Result.ok(new RoadmapGraph(store(context)).graph(oneMap(r), r.flag("all"),
                r.flag("details"), GraphStyles.of(context.config(), context.graphClasses()))));
        return h;
    }

    /** The roadmap graph's classes: the ticket statuses, {@code frontier} and {@code reached}. */
    @Override
    public Map<String, String> graphClasses() {
        return RoadmapGraph.CLASSES;
    }

    /** {@code roadmap.lease-minutes}: the Lease length per ticket kind (Detailing the roadmap claiming commands). */
    @Override
    public Map<String, Object> configDefaults() {
        return Map.of(name(), Map.of(LEASE_MINUTES, Map.of("grilling", 240L, "prototype", 240L, "research", 120L,
                "errand", 120L, "detail", 240L)));
    }

    /** {@code roadmap-types} and {@code roadmap-filter}: the types at-roadmap reads, and their fields. */
    @Override
    public List<String> values(String name, InvocationContext context) {
        var types = new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace(), context.executables()).types();
        return switch (name) {
            case "roadmap-types" -> Documents.typeNames(RoadmapScope.SCOPE, types);
            case "roadmap-filter" -> Documents.filterHelp(RoadmapScope.SCOPE, types);
            default -> List.of();
        };
    }

    /** A body with the Documents it shows ({@code x-cli-objects}). */
    private static OperationHandler found(BiFunction<InvocationContext, OperationRequest, Documents.Found> call) {
        return (request, context) -> {
            var found = call.apply(context, request);
            return Result.ok(found.body(), found.objects(), found.listing());
        };
    }

    /**
     * The Maps and tickets of the context's Workspace: {@code roadmap/<type>/} of every type at-roadmap owns; refs
     * into other stores resolve through their owners.
     */
    private DocumentStore store(InvocationContext context) {
        var workspace = context.requireWorkspace();
        var types = new LoadTypes(context.files(), json).require(context.environment().installation(),
                context.workspace(), context.executables());
        var directories = types.ownedBy(RoadmapPolicy.EXECUTABLE).stream().map(DocumentType::name)
                .map(name -> roadmap(context).resolve(name)).toList();
        // The policy's rule on an open ticket in a reached Map reads the Map from the store it belongs to.
        var store = new AtomicReference<DocumentStore>();
        store.set(new DocumentStore(workspace, INDEX, directories, RoadmapPolicy.of(types,
                ref -> store.get().index().find(ref).map(Entry::frontmatter)), context.files(), codec, json, types,
                context.clock(), new SecureRandom(),
                own -> new OwnerReferences(types, Set.of(RoadmapPolicy.EXECUTABLE), own, context)));
        return store.get();
    }

    private static Path roadmap(InvocationContext context) {
        return context.requireWorkspace().root().resolve("roadmap");
    }

    private Documents documents(InvocationContext context) {
        return new Documents(store(context), context.clock(), RoadmapScope.HIDDEN);
    }

    private Writes writes(InvocationContext context) {
        return new Writes(store(context), context.clock(), context.author());
    }

    private Maps maps(InvocationContext context) {
        return new Maps(writes(context), roadmap(context).resolve(RoadmapPolicy.MAP), skeletons(context));
    }

    private Tickets tickets(InvocationContext context) {
        return new Tickets(writes(context), roadmap(context).resolve(RoadmapPolicy.TICKET), skeletons(context));
    }

    /** Body skeletons from the Workspace's types, then the built-in ones. */
    private static BodySkeletons skeletons(InvocationContext context) {
        var dirs = new ArrayList<Path>();
        dirs.add(context.requireWorkspace().types());
        context.environment().installation().ifPresent(home -> dirs.add(home.resolve("types")));
        return new BodySkeletons(context.files(), dirs);
    }

    private Imports imports(InvocationContext context) {
        return new Imports(writes(context), context.requireWorkspace().root(),
                context.environment().workingDirectory());
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> documents(OperationRequest r) {
        return (List<Map<String, Object>>) r.bodyObject().get("documents");
    }

    private Scoping scoping(InvocationContext context) {
        return new Scoping(writes(context));
    }

    private Claims claims(InvocationContext context) {
        return new Claims(writes(context), kind -> leaseLength(context, kind), marks);
    }

    /** {@code claim --lease-minutes}, zero without one. */
    private static Duration atLeast(OperationRequest request) {
        long minutes = request.parameter(LEASE_MINUTES).map(m -> ((Number) m).longValue()).orElse(0L);
        if (request.parameter(LEASE_MINUTES).isPresent() && minutes < 1) {
            throw ToolException.usage("--lease-minutes must be at least 1, not " + minutes + ".");
        }
        return Duration.ofMinutes(minutes);
    }

    /** The Lease length of a ticket kind, {@code roadmap.lease-minutes.<kind>}. */
    private Duration leaseLength(InvocationContext context, String kind) {
        var key = name() + "." + LEASE_MINUTES + "." + kind;
        var value = context.config().get(name(), LEASE_MINUTES + "." + kind).orElseThrow(() -> ToolException.usage(
                "Configuration " + key + " is missing; " + name() + "." + LEASE_MINUTES
                        + " gives the Lease length in minutes of every ticket kind."));
        long minutes;
        try {
            minutes = value instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(value).strip());
        } catch (NumberFormatException e) {
            minutes = 0;
        }
        if (minutes <= 0) {
            throw ToolException.usage("Configuration " + key + " must be a positive whole number of minutes, not '"
                    + value + "'.");
        }
        return Duration.ofMinutes(minutes);
    }

    /** The optional positional Map of {@code frontier} and {@code next}. */
    private static String oneMap(OperationRequest r) {
        var maps = r.strings("map");
        if (maps.size() > 1) {
            throw ToolException.usage("Give at most one Map, not " + maps + "; without one, every active Map.");
        }
        return maps.isEmpty() ? null : maps.get(0);
    }

    private static String run(OperationRequest r, InvocationContext context) {
        return context.run(r).orElse(null);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> resolve(Claims claims, OperationRequest r, String run) {
        var body = r.bodyObject();
        var refs = body.get("ref") instanceof List<?> list ? (List<String>) list : List.<String>of();
        return claims.resolve(r.string("ticket").orElseThrow(), r.revision(), (String) body.get("resolution"),
                (String) body.get("gist"), refs, (String) body.get(RoadmapPolicy.SESSION),
                (String) body.get(RoadmapPolicy.DECIDED_BY), run);
    }

    private static Maps.NewMap newMap(OperationRequest r) {
        var body = r.bodyObject();
        return new Maps.NewMap((String) body.get("title"), (String) body.get("destination"),
                (String) body.get("notes"));
    }

    @SuppressWarnings("unchecked")
    private static Tickets.NewTicket newTicket(OperationRequest r) {
        var body = r.bodyObject();
        return new Tickets.NewTicket((String) body.get("map"), (String) body.get("kind"), (String) body.get("title"),
                (String) body.get("question"), (String) body.get("driver"), (List<String>) body.get("blocked-by"),
                (List<String>) body.get("ref"), (List<String>) body.get("tasks"),
                (String) body.get("template"), Boolean.TRUE.equals(body.get(RoadmapPolicy.AMENDS_NONE)));
    }

    /** {@code --map} is {@code --ref-to <Map> --rel part-of}. */
    private static Documents.Filters filters(OperationRequest r) {
        var map = r.string("map").orElse(null);
        return new Documents.Filters(r.strings("type"), r.strings("filter"), r.flag("all"), map,
                map == null ? null : RoadmapPolicy.PART_OF, null, null, null,
                r.string("fields").map(f -> Arrays.stream(f.split(",")).map(String::strip)
                        .filter(s -> !s.isEmpty()).toList()).orElse(List.of()));
    }
}
