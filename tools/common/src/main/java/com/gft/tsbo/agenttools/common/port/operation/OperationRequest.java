package com.gft.tsbo.agenttools.common.port.operation;

import com.gft.tsbo.agenttools.common.domain.Page;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A validated call of one operation, independent of how it arrived (CLI today, HTTP and MCP later).
 *
 * @param parameters path, query and header values by their contract name, already converted to
 *                   their schema type ({@code Long}, {@code Double}, {@code Boolean}, {@code String},
 *                   or a {@code List} of those); their schema defaults are filled in
 * @param body       the request body as a JSON tree, validated against the body schema (types, enums,
 *                   required properties at any depth), or {@code null} when none was given
 */
public record OperationRequest(Operation operation, Map<String, Object> parameters, Object body) {

    public OperationRequest {
        parameters = Collections.unmodifiableMap(new LinkedHashMap<>(parameters));
    }

    public Optional<Object> parameter(String name) {
        return Optional.ofNullable(parameters.get(name));
    }

    public Optional<String> string(String name) {
        return parameter(name).map(String::valueOf);
    }

    public boolean flag(String name) {
        return Boolean.TRUE.equals(parameters.get(name));
    }

    /** The {@code revision} parameter of a write: the revision the caller last read. */
    public long revision() {
        return ((Number) parameter("revision").orElseThrow()).longValue();
    }

    /** A parameter as a list of texts: empty when absent, one element for a single value. */
    public List<String> strings(String name) {
        return parameter(name).map(raw -> raw instanceof List<?> l ? l.stream().map(String::valueOf).toList()
                : List.of(String.valueOf(raw))).orElse(List.<String>of());
    }

    /**
     * The {@code limit} and {@code offset} parameters of a command returning a list (Limiting list output).
     *
     * @throws com.gft.tsbo.agenttools.common.domain.ToolException usage (exit 2) for an offset without a limit
     */
    public Page page() {
        return Page.of(parameter("limit").map(v -> ((Number) v).longValue()).orElse(null),
                parameter("offset").map(v -> ((Number) v).longValue()).orElse(null));
    }

    /** The body as an object; empty when none was given. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> bodyObject() {
        return body instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }
}
