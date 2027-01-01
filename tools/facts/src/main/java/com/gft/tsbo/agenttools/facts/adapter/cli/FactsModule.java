package com.gft.tsbo.agenttools.facts.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.contract.SchemaTrees;
import com.gft.tsbo.agenttools.common.domain.filter.FilterHelp;
import com.gft.tsbo.agenttools.common.domain.filter.FilterType;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.facts.adapter.manifest.Cargo;
import com.gft.tsbo.agenttools.facts.adapter.manifest.DeclaredOnly;
import com.gft.tsbo.agenttools.facts.adapter.manifest.Dotnet;
import com.gft.tsbo.agenttools.facts.adapter.manifest.GoModules;
import com.gft.tsbo.agenttools.facts.adapter.manifest.Maven;
import com.gft.tsbo.agenttools.facts.adapter.manifest.Npm;
import com.gft.tsbo.agenttools.facts.adapter.system.JsonlScanStore;
import com.gft.tsbo.agenttools.facts.adapter.system.NioSourceTree;
import com.gft.tsbo.agenttools.facts.domain.Extractor;
import com.gft.tsbo.agenttools.facts.domain.FactsConfig;
import com.gft.tsbo.agenttools.facts.domain.KindRegistry;
import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import com.gft.tsbo.agenttools.facts.usecase.DetectDrift;
import com.gft.tsbo.agenttools.facts.usecase.FindEntities;
import com.gft.tsbo.agenttools.facts.usecase.IngestFacts;
import com.gft.tsbo.agenttools.facts.usecase.ListKinds;
import com.gft.tsbo.agenttools.facts.usecase.LoadKinds;
import com.gft.tsbo.agenttools.facts.usecase.PruneScans;
import com.gft.tsbo.agenttools.facts.usecase.ScanSources;
import com.gft.tsbo.agenttools.facts.usecase.SummariseScan;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** Composition root of the facts Tool, the owner of the Fact Base. */
public final class FactsModule implements ToolModule {

    /** The declarations of the Extractors the Tool ships, {@code facts/<name>.json} in the jar. */
    private static final List<String> SHIPPED = List.of("symbols", "java", "python", "javascript", "c");

    private final JsonCodec json = new GsonJsonCodec();
    private final List<Object> shipped;

    public FactsModule() {
        shipped = SHIPPED.stream().map(name -> resource(name + ".json")).toList();
    }

    /** @param shipped the declarations of other Extractors to ship, as JSON */
    public FactsModule(List<String> shipped) {
        this.shipped = shipped.stream().map(json::parse).toList();
    }

    @Override
    public String name() {
        return "facts";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of("scan", this::scan, "ingest", this::ingest, "status", this::status, "summary", this::summary,
                "prune", this::prune, "find", this::find, "kinds", (request, context) -> Result.ok(ListKinds.list(
                        kinds(context, Optional.of(context.requireWorkspace())))));
    }

    /** {@code entity-kinds} and {@code fact-filter}: the built-in kinds, and the Workspace's when one is found. */
    @Override
    public List<String> values(String name, InvocationContext context) {
        var types = FindEntities.types(kinds(context, context.workspace()));
        return switch (name) {
            case "entity-kinds" -> List.of(String.join(", ", types.stream().map(FilterType::name).toList()));
            case "fact-filter" -> FilterHelp.lines(types);
            default -> List.of();
        };
    }

    private Result scan(OperationRequest request, InvocationContext context) {
        var workspace = context.requireWorkspace();
        var kinds = kinds(context, Optional.of(workspace));
        var scan = new ScanSources(new NioSourceTree(workspace), store(context),
                new ScanSources.Catalogues(kinds.extractors().getFirst(), texts("languages.json"),
                        texts("manifests.json"), buildSystems()), context.clock(), new SecureRandom());
        return Result.ok(scan.scan(request.strings("root"), FactsConfig.of(context.config()), kinds));
    }

    private Result ingest(OperationRequest request, InvocationContext context) {
        var workspace = context.requireWorkspace();
        var kinds = kinds(context, Optional.of(workspace));
        var ingest = new IngestFacts(new NioSourceTree(workspace), store(context), json, context.clock(),
                new SecureRandom());
        return Result.ok(ingest.ingest(request.string("extractor").orElseThrow(),
                input(request.string("file").orElseThrow(), context), kinds));
    }

    /** The text of {@code file}, relative to the working directory, or of stdin for {@code -}. */
    private static String input(String file, InvocationContext context) {
        if (file.equals("-")) {
            return context.stdin();
        }
        var bytes = context.files().bytes(context.environment().workingDirectory().resolve(file))
                .orElseThrow(() -> ToolException.usage("--file " + file + " does not exist."));
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw ToolException.usage("--file " + file + " is not UTF-8.");
        }
    }

    private Result status(OperationRequest request, InvocationContext context) {
        checkKinds(context);
        return Result.ok(new DetectDrift(new NioSourceTree(context.requireWorkspace()), store(context)).status());
    }

    private Result summary(OperationRequest request, InvocationContext context) {
        checkKinds(context);
        return Result.ok(new SummariseScan(store(context)).summary());
    }

    private Result prune(OperationRequest request, InvocationContext context) {
        checkKinds(context);
        return Result.ok(new PruneScans(store(context)).prune(((Number) request.parameter("keep").orElseThrow())
                .longValue()));
    }

    private Result find(OperationRequest request, InvocationContext context) {
        var kinds = kinds(context, Optional.of(context.requireWorkspace()));
        var found = new FindEntities(store(context), context.clock()).find(kinds, request.strings("kind"),
                request.string("path").orElse(null), request.strings("filter"), request.page());
        return Result.ok(found.body(), found.objects(), found::listing);
    }

    private JsonlScanStore store(InvocationContext context) {
        return new JsonlScanStore(context.requireWorkspace(), context.files(), json, NioTextFiles.ATOMIC);
    }

    /** Every call refuses a wrong declaration, one that needs no kinds too. */
    private void checkKinds(InvocationContext context) {
        kinds(context, Optional.of(context.requireWorkspace()));
    }

    /** The built-in kinds and, in a Workspace, those its Extractors declare. */
    private KindRegistry kinds(InvocationContext context, Optional<Workspace> workspace) {
        Schema declaration = SchemaTrees.toSchema(resource("extractor.schema.json"));
        var tools = Stream.concat(Stream.of(resource("builtin.json")), shipped.stream())
                .map(tree -> Extractor.of(tree, declaration)).toList();
        return new LoadKinds(context.files(), json, tools, declaration).load(workspace,
                FactsConfig.disabledExtractors(context.config()));
    }

    /** A reader for every build system the built-in catalogue names. */
    private Map<String, BuildSystem> buildSystems() {
        var others = new DeclaredOnly();
        return Map.of("maven", new Maven(), "npm", new Npm(json), "cargo", new Cargo(), "go", new GoModules(),
                "dotnet", new Dotnet(), "gradle", others, "python", others, "make", others, "cmake", others);
    }

    private Map<String, String> texts(String name) {
        var texts = new LinkedHashMap<String, String>();
        ((Map<?, ?>) resource(name)).forEach((k, v) -> texts.put(String.valueOf(k), String.valueOf(v)));
        return texts;
    }

    /** A built-in data file, {@code facts/<name>} in the jar. */
    private Object resource(String name) {
        try (var in = FactsModule.class.getResourceAsStream("/facts/" + name)) {
            return json.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read facts/" + name, e);
        }
    }
}
