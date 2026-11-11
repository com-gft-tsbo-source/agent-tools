package com.gft.tsbo.agenttools.common.domain;

import java.nio.file.Path;

/** The directory of one Transformation, marked by a {@code .agent-tools/} directory at its root. */
public record Workspace(Path root) {

    public static final String MARKER = ".agent-tools";

    public Path marker() {
        return root.resolve(MARKER);
    }

    public Path config() {
        return marker().resolve("config.yaml");
    }

    public Path logs() {
        return marker().resolve("logs");
    }

    /** A Tool's rebuildable index, e.g. {@code index/tasks.json}. */
    public Path index(String name) {
        return marker().resolve("index").resolve(name + ".json");
    }

    /** Workspace types and Type Extensions. */
    public Path types() {
        return marker().resolve("types");
    }

    /** {@code path} relative to the root, with {@code /} separators. */
    public String relativize(Path path) {
        return root.relativize(path.toAbsolutePath().normalize()).toString().replace('\\', '/');
    }
}
