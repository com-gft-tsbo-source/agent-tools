package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
 * @param fence       the {@code x-cli-fence} language the {@code x-cli-text} output is fenced in with
 *                    {@code --format md}, or {@code null}
 * @param lines       the {@code x-cli-lines} key: {@code --format jsonl} prints the elements of each item's list
 *                    under it, one per line, instead of the items, or {@code null}
 * @param objects     {@code x-cli-objects: true}: returns Tasks, Groups or Documents, so it takes
 *                    {@code --format fields:} and {@code print:}
 * @param agent       {@code x-agent: true}: an Agent Command, the only kind Prompt Templates may use
 * @param leaf        {@code x-leaf: true}: calls no other Tool, so it may be called while its executable is already
 *                    in the chain of calls
 * @param executable  the executable the operation is seen from ({@link #in}), or {@code null} for the contract's view
 */
public record Operation(String id, String method, String path, String summary, String description,
                        List<String> tags, List<Parameter> parameters, Schema body, boolean bodyRequired,
                        Map<String, List<String>> responses, String stream, Schema result, String text,
                        String fence, String lines, boolean objects, boolean agent, boolean leaf,
                        String executable) {

    public static final String STREAM_NDJSON = "ndjson";

    public Operation {
        tags = List.copyOf(tags);
        parameters = List.copyOf(parameters);
        responses = Collections.unmodifiableMap(new LinkedHashMap<>(responses));
    }

    /** The operation as {@code executable} exposes it, which decides its {@link #words()}. */
    public Operation in(String executable) {
        return new Operation(id, method, path, summary, description, tags, parameters, body, bodyRequired, responses,
                stream, result, text, fence, lines, objects, agent, leaf, executable);
    }

    /**
     * The subcommand words: {@code blocker.add} → {@code [blocker, add]}. Seen from an executable, a leading word
     * equal to its name without {@code at-} is dropped: {@code spec.list} is {@code at-spec list}.
     */
    public List<String> words() {
        var words = Arrays.asList(id.split("\\."));
        if (executable != null && words.size() > 1 && executable.equals("at-" + words.get(0))) {
            return words.subList(1, words.size());
        }
        return words;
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

    /** The {@code x-cli-rest} parameter, which takes the positionals after the path parameters, if any. */
    public Optional<Parameter> restParameter() {
        return parameters.stream().filter(Parameter::rest).findFirst();
    }
}
