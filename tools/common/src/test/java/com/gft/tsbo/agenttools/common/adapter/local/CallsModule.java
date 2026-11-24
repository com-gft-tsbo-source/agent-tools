package com.gft.tsbo.agenttools.common.adapter.local;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

/**
 * A Tool over {@code contracts/calls.yaml} for testing calls: it fails on request, calls itself, shows its context,
 * answers as a leaf and tries to call from one.
 */
class CallsModule implements ToolModule {

    @Override
    public String name() {
        return "calls";
    }

    @Override
    public Map<String, Object> configDefaults() {
        return Map.of("calls", Map.of("colour", "grey"));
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
        return getClass().getClassLoader().getResource("contracts/calls.yaml");
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of(
                "fail", (request, context) -> {
                    long exit = (Long) request.parameter("exit").orElseThrow();
                    var code = Arrays.stream(ExitCode.values()).filter(c -> c.code() == exit).findFirst()
                            .orElseThrow(() -> new IllegalStateException("no exit code " + exit));
                    throw new ToolException(Problem.of(code, "Failed as asked.").with("revision", 3L));
                },
                "back", (request, context) -> Result.ok(context.call("at-calls", "back", Map.of(), null)),
                "leaf", (request, context) -> Result.ok(Map.of("leaf", true)),
                "leaf-calling", (request, context) -> Result.ok(context.call("at-sample", "item.list", Map.of(), null)),
                "stdin", (request, context) -> Result.ok(Map.of("stdin", context.stdin())),
                "context", (request, context) -> Result.ok(Map.of(
                        "logger", context.logger().getName(),
                        "colour", context.config().getString("calls", "colour").orElse(""),
                        "workspace", context.requireWorkspace().root().toString())));
    }
}
