package com.gft.tsbo.agenttools.common.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * An error in RFC 9457 problem-details shape, plus the exit code the CLI ends with.
 * The same shape is the {@code default} error response of every contract.
 *
 * @param extensions additional members, written after the standard ones
 */
public record Problem(String type, String title, int status, String detail, ExitCode exit,
                      Map<String, Object> extensions) {

    public static final String TYPE_PREFIX = "urn:agent-tools:problem:";

    public Problem {
        Objects.requireNonNull(type);
        Objects.requireNonNull(title);
        Objects.requireNonNull(exit);
        extensions = Collections.unmodifiableMap(new LinkedHashMap<>(extensions));
    }

    public static Problem of(ExitCode exit, String detail) {
        return new Problem(TYPE_PREFIX + exit.slug(), exit.title(), exit.httpStatus(), detail, exit, Map.of());
    }

    public static Problem usage(String detail) {
        return of(ExitCode.USAGE, detail);
    }

    public static Problem notFound(String detail) {
        return of(ExitCode.NOT_FOUND, detail);
    }

    public static Problem conflict(String detail) {
        return of(ExitCode.CONFLICT, detail);
    }

    public static Problem rejected(String detail) {
        return of(ExitCode.REJECTED, detail);
    }

    public static Problem internal(String detail) {
        return of(ExitCode.INTERNAL, detail);
    }

    public Problem with(String member, Object value) {
        var copy = new LinkedHashMap<>(extensions);
        copy.put(member, value);
        return new Problem(type, title, status, detail, exit, copy);
    }

    /** The problem as an ordered JSON-ready tree. */
    public Map<String, Object> toTree() {
        var tree = new LinkedHashMap<String, Object>();
        tree.put("type", type);
        tree.put("title", title);
        tree.put("status", status);
        if (detail != null) {
            tree.put("detail", detail);
        }
        tree.put("exit", exit.code());
        tree.putAll(extensions);
        return tree;
    }
}
