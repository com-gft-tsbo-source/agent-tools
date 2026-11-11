package com.gft.tsbo.agenttools.hello.adapter.cli;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.hello.domain.Greeting;
import com.gft.tsbo.agenttools.hello.usecase.CountDown;
import com.gft.tsbo.agenttools.hello.usecase.Greet;

import java.util.Map;

/** Composition root of the demo Tool: one handler per contract operation. */
public final class HelloModule implements ToolModule {

    @Override
    public String name() {
        return "hello";
    }

    @Override
    public Map<String, Object> configDefaults() {
        return Map.of("hello", Map.of("default-language", "en"));
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of(
                "greet", this::greet,
                "countdown", this::countdown);
    }

    private Result greet(OperationRequest request, InvocationContext context) {
        var language = request.string("language").map(Greeting.Language::of).orElse(null);
        var greeting = new Greet(defaultLanguage(context))
                .greet(request.string("name").orElseThrow(), language, request.flag("shout"));
        return Result.ok(greeting);
    }

    private Result countdown(OperationRequest request, InvocationContext context) {
        var body = request.bodyObject();
        new CountDown(remaining -> context.emit("tick", Map.of("remaining", remaining))).run((Long) body.get("from"));
        var label = body.get("label") instanceof Map<?, ?> l && l.get("text") instanceof String text ? text : "Liftoff";
        return Result.stopped(StopReason.DONE, Map.of("label", label));
    }

    private static Greeting.Language defaultLanguage(InvocationContext context) {
        var configured = context.config().getString("hello", "default-language").orElse("en");
        try {
            return Greeting.Language.of(configured);
        } catch (IllegalArgumentException e) {
            throw ToolException.usage("Configuration hello.default-language must be en or de, not '" + configured + "'.");
        }
    }
}
