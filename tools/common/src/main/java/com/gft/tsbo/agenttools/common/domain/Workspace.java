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
}
