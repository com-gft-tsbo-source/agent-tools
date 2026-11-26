package com.gft.tsbo.agenttools.roadmap;

import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Stand-ins for {@code at-doc}, {@code at-task} and {@code at-prompt-runner} in the roadmap Tool's tests, found by the
 * {@code ServiceLoader} like real Tools: the types they own must have an installed owner, and the roadmap Tool
 * depends on none of them. {@code resolve} answers the Documents a test made known; any other ref is missing.
 */
public final class OtherOwnersModule implements ToolModule {

    private static final Map<String, Resolution> KNOWN = new LinkedHashMap<>();

    /** Forgets every Document. */
    public static void reset() {
        KNOWN.clear();
    }

    /**
     * Knows a Document with a lifecycle by its Handle and Document ID, in this status and at this revision, which
     * is also its content revision.
     */
    public static void document(String handle, String id, String type, String status, long revision) {
        var answer = new Resolution(null, id, handle, type, handle, status, revision, revision, false);
        KNOWN.put(handle, answer);
        KNOWN.put(id, answer);
    }

    @Override
    public String name() {
        return "other-owners";
    }

    @Override
    public String contract() {
        try (var in = Objects.requireNonNull(contractLocation()).openStream()) {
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
        return Map.of("resolve", (request, context) -> Result.ok(Map.of("results", request.strings("refs").stream()
                .map(ref -> KNOWN.containsKey(ref) ? answer(ref, KNOWN.get(ref)) : Resolution.missing(ref))
                .map(Resolution::toTree).toList())));
    }

    private static Resolution answer(String ref, Resolution known) {
        return new Resolution(ref, known.id(), known.handle(), known.type(), known.title(), known.status(),
                known.revision(), known.contentRevision(), false);
    }
}
