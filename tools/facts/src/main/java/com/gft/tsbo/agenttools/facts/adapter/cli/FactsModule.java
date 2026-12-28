package com.gft.tsbo.agenttools.facts.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.contract.SchemaTrees;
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
import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import com.gft.tsbo.agenttools.facts.usecase.LoadKinds;
import com.gft.tsbo.agenttools.facts.usecase.ScanSources;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;

/** Composition root of the facts Tool, the owner of the Fact Base. */
public final class FactsModule implements ToolModule {

    private final JsonCodec json = new GsonJsonCodec();

    @Override
    public String name() {
        return "facts";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of("scan", this::scan);
    }

    private Result scan(OperationRequest request, InvocationContext context) {
        var workspace = context.requireWorkspace();
        Schema declaration = SchemaTrees.toSchema(resource("extractor.schema.json"));
        var builtIn = Extractor.of(resource("builtin.json"), declaration);
        var kinds = new LoadKinds(context.files(), json, builtIn, declaration).load(workspace);
        var scan = new ScanSources(new NioSourceTree(workspace),
                new JsonlScanStore(workspace, context.files(), json, NioTextFiles.ATOMIC),
                new ScanSources.Catalogues(builtIn, texts("languages.json"), texts("manifests.json"), buildSystems()),
                context.clock(), new SecureRandom());
        return Result.ok(scan.scan(request.strings("root"), FactsConfig.of(context.config()), kinds));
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
