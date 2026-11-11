package com.gft.tsbo.agenttools.common.port;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

/** The process environment a Tool runs in. */
public interface Environment {

    Optional<String> variable(String name);

    Map<String, String> variables();

    /** The absolute, normalised working directory. */
    Path workingDirectory();

    Path userHome();

    /**
     * The installation the Tool runs from ({@code dist/}, holding {@code types/} and {@code prompts/}), as
     * passed by the launcher; empty when unknown.
     */
    Optional<Path> installation();
}
