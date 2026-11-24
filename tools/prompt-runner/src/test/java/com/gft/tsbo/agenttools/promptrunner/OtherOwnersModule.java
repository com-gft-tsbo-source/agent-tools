package com.gft.tsbo.agenttools.promptrunner;

import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Stand-ins for {@code at-doc} and {@code at-task} in the prompt runner's tests, found by the {@code ServiceLoader}
 * like real Tools: the types they own must have an installed owner, and both Tools depend on the prompt runner in
 * their own tests, so it cannot depend on them.
 */
public final class OtherOwnersModule implements ToolModule {

    @Override
    public String name() {
        return "other-owners";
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
        return getClass().getClassLoader().getResource("other-owners.yaml");
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of("resolve", (request, context) -> Result.ok(Map.of("results",
                request.strings("refs").stream().map(r -> Resolution.missing(r).toTree()).toList())));
    }
}
