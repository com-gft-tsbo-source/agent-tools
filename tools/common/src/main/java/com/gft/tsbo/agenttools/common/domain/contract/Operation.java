package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One contract operation.
 *
 * @param id          dot-separated kebab words, e.g. {@code blocker.add}
 * @param tags        the executables that expose the operation
 * @param body        the JSON request body schema, or {@code null} when the operation takes none
 * @param responses   media types per response status key ({@code 200}, {@code default}, …)
 * @param stream      the {@code x-cli-stream} value, or {@code null}
 * @param result      the JSON schema of the {@code 200} response, or {@code null}
 * @param text        the {@code x-cli-text} property printed raw with {@code --format text|md}, or {@code null}
 * @param agent       {@code x-agent: true}: an Agent Command, the only kind Prompt Templates may use
 */
public record Operation(String id, String method, String path, String summary, String description,
                        List<String> tags, List<Parameter> parameters, Schema body, boolean bodyRequired,
                        Map<String, List<String>> responses, String stream, Schema result, String text,
                        boolean agent) {

    public static final String STREAM_NDJSON = "ndjson";

    public Operation {
        tags = List.copyOf(tags);
        parameters = List.copyOf(parameters);
        responses = Collections.unmodifiableMap(new LinkedHashMap<>(responses));
    }

    /** The subcommand words: {@code blocker.add} → {@code [blocker, add]}. */
    public List<String> words() {
        return Arrays.asList(id.split("\\."));
    }

    public boolean isStreaming() {
        return stream != null;
    }

    /** Path parameters in the order they appear in the path. */
    public List<Parameter> pathParameters() {
        return parameters.stream()
                .filter(p -> p.in() == Parameter.Location.PATH)
                .sorted((a, b) -> Integer.compare(path.indexOf("{" + a.name() + "}"), path.indexOf("{" + b.name() + "}")))
                .toList();
    }
}
