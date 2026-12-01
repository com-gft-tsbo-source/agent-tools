package com.gft.tsbo.agenttools.wayfinder.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.wayfinder.adapter.doc.AtDocAdrs;
import com.gft.tsbo.agenttools.wayfinder.adapter.roadmap.AtRoadmapImports;
import com.gft.tsbo.agenttools.wayfinder.usecase.Dialect;
import com.gft.tsbo.agenttools.wayfinder.usecase.ImportChart;
import java.util.Map;

/** Composition root of the wayfinder Tool: {@code import}, writing through at-roadmap and reading ADRs of at-doc. */
public final class WayfinderModule implements ToolModule {

    private final DocumentCodec codec = new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser());

    @Override
    public String name() {
        return "wayfinder";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of("import", this::importChart);
    }

    private Result importChart(OperationRequest r, InvocationContext context) {
        var chart = new ImportChart(context.files(), codec, Dialect.of(r.string("dialect").orElseThrow(), codec),
                new AtRoadmapImports(context), new AtDocAdrs(context), context.requireWorkspace().root(),
                context.environment().workingDirectory(), Timestamps.format(context.clock().instant()));
        return Result.ok(chart.run(r.string("map-file").orElseThrow(), r.string("driver").orElse(null),
                r.string("title").orElse(null), r.flag("dry-run")));
    }
}
