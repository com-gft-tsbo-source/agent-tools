package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.filter.FieldData;
import com.gft.tsbo.agenttools.common.domain.filter.FieldKind;
import com.gft.tsbo.agenttools.common.domain.filter.FieldObjects;
import com.gft.tsbo.agenttools.common.domain.filter.FilterType;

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

    public SampleModule(String resource) {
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
                "verify", SampleModule::verify,
                "purge", (request, context) -> Result.ok(Map.of(
                        "colour", context.config().getString("sample", "colour").orElse(""),
                        "workspace", context.requireWorkspace().root().toString())),
                "run", SampleModule::run,
                "note", (request, context) -> request.flag("busy")
                        ? Result.stopped(StopReason.BUSY, Map.of("running", "T-0001"))
                        : Result.ok(Map.of("text", "Line one.\nLine two.", "words", 4L)),
                "sketch", (request, context) -> Result.ok(Map.of("diagram", "flowchart LR\n  a --> b")),
                "item.find", (request, context) -> request.flag("none")
                        ? Result.stopped(StopReason.BUSY, Map.of("running", "T-0001"))
                        : Result.ok(Map.of("items", List.of(Map.of("handle", "I-1"), Map.of("handle", "I-2"))), ITEMS));
    }

    private static Schema object(Map<String, Schema> properties) {
        return new Schema("object", null, properties, List.of(), null, List.of(), null, null, false);
    }

    /** Two items of type {@code item}, with the Virtual Field {@code path}. */
    static final FieldObjects ITEMS = items();

    private static FieldObjects items() {
        var schema = object(Map.of(
                "handle", Schema.ofType("string"),
                "title", Schema.ofType("string"),
                "notes", Schema.ofType("string"),
                "lease-until", Schema.ofType("string"),
                "labels", new Schema("array", null, Map.of(), List.of(), Schema.ofType("string"), List.of(), null,
                        null, false),
                "owner", object(Map.of("name", Schema.ofType("string")))));
        var type = new FilterType("item", schema, Map.of(FieldData.PATH, FieldKind.TEXT));
        var first = new LinkedHashMap<String, Object>();
        first.put("handle", "I-1");
        first.put("title", "First");
        first.put("labels", List.of("a", "b"));
        first.put("notes", "Line one.\nLine two.");
        first.put("lease-until", "2026-11-10T10:00:00Z");
        first.put("owner", Map.of("name", "Ada"));
        var second = Map.<String, Object>of("handle", "I-2", "title", "Second");
        return new FieldObjects(List.of(type), List.of(
                new FieldData("item", first, Map.of(FieldData.PATH, () -> "items/I-1.md")),
                new FieldData("item", second, Map.of(FieldData.PATH, () -> "items/I-2.md"))));
    }

    private static Result echo(OperationRequest request, InvocationContext context) {
        var echo = new LinkedHashMap<String, Object>();
        echo.put("operation", request.operation().id());
        echo.put("parameters", request.parameters());
        echo.put("body", request.body());
        return Result.ok(echo);
    }

    /** A report naming the files starting with {@code bad} as errors. */
    private static Result verify(OperationRequest request, InvocationContext context) {
        var errors = request.strings("files").stream().filter(f -> f.startsWith("bad")).toList();
        var report = new LinkedHashMap<String, Object>();
        report.put("errors", (long) errors.size());
        report.put("issues", errors.stream().map(f -> Map.of("file", f)).toList());
        return Result.report(report, !errors.isEmpty());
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
