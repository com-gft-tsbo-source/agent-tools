package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** A Tool over {@code contracts/sample.yaml} whose handlers echo what they received. */
public class SampleModule implements ToolModule {

    private final String resource;

    public SampleModule() {
        this("contracts/sample.yaml");
    }

    SampleModule(String resource) {
        this.resource = resource;
    }

    @Override
    public String name() {
        return "sample";
    }

    @Override
    public Map<String, Object> configDefaults() {
        return Map.of("sample", Map.of("colour", "blue"));
    }

    @Override
    public String contract() {
        try (var in = contractLocation().openStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public URL contractLocation() {
        return getClass().getClassLoader().getResource(resource);
    }

    /** {@code shades}: one line per shade; with a Workspace also the Workspace's own. */
    @Override
    public List<String> values(String name, InvocationContext context) {
        if (!name.equals("shades")) {
            return List.of();
        }
        return context.workspace().isPresent() ? List.of("red", "blue", "workspace green") : List.of("red", "blue");
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of(
                "item.add", SampleModule::echo,
                "item.list", SampleModule::echo,
                "item.check", SampleModule::echo,
                "verify", SampleModule::echo,
                "purge", (request, context) -> Result.ok(Map.of(
                        "colour", context.config().getString("sample", "colour").orElse(""),
                        "workspace", context.requireWorkspace().root().toString())),
                "run", SampleModule::run,
                "note", (request, context) -> request.flag("busy")
                        ? Result.stopped(StopReason.BUSY, Map.of("running", "T-0001"))
                        : Result.ok(Map.of("text", "Line one.\nLine two.", "words", 4L)));
    }

    private static Result echo(OperationRequest request, InvocationContext context) {
        var echo = new LinkedHashMap<String, Object>();
        echo.put("operation", request.operation().id());
        echo.put("parameters", request.parameters());
        echo.put("body", request.body());
        return Result.ok(echo);
    }

    private static Result run(OperationRequest request, InvocationContext context) {
        context.emit("started", Map.of("step", 1));
        var until = request.string("until").orElseThrow();
        return switch (until) {
            case "conflict" -> throw new ToolException(Problem.conflict("Someone else is running."));
            case "crash" -> throw new IllegalStateException("boom");
            default -> Result.stopped(StopReason.valueOf(until.toUpperCase(Locale.ROOT).replace('-', '_')), null);
        };
    }
}
