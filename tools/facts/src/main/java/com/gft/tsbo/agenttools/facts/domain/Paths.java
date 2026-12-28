package com.gft.tsbo.agenttools.facts.domain;

import java.util.ArrayDeque;
import java.util.Optional;

/** Paths relative to the Workspace root, written with {@code /}; the root itself is {@code .}. */
public final class Paths {

    public static final String ROOT = ".";

    private Paths() {
    }

    /** The directory {@code path} is in; empty for the root. */
    public static Optional<String> parent(String path) {
        if (path.equals(ROOT)) {
            return Optional.empty();
        }
        int slash = path.lastIndexOf('/');
        return Optional.of(slash < 0 ? ROOT : path.substring(0, slash));
    }

    public static String name(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    /**
     * {@code relative}, as a file in {@code directory} names it, with {@code /} or {@code \}.
     *
     * @return empty when it is absolute or leaves the Workspace
     */
    public static Optional<String> resolve(String directory, String relative) {
        var given = relative.replace('\\', '/');
        if (given.startsWith("/") || given.matches("[A-Za-z]:.*")) {
            return Optional.empty();
        }
        var parts = new ArrayDeque<String>();
        for (var part : (directory + "/" + given).split("/")) {
            if (part.equals("..")) {
                if (parts.pollLast() == null) {
                    return Optional.empty();
                }
            } else if (!part.isEmpty() && !part.equals(".")) {
                parts.add(part);
            }
        }
        return Optional.of(parts.isEmpty() ? ROOT : String.join("/", parts));
    }
}
