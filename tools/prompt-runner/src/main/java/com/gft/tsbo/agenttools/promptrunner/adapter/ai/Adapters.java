package com.gft.tsbo.agenttools.promptrunner.adapter.ai;

import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig;
import com.gft.tsbo.agenttools.promptrunner.port.AiCliAdapter;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** The built-in adapters. */
public final class Adapters {

    public static final List<String> NAMES = List.of(ClaudeAdapter.NAME, StubAdapter.NAME);

    private Adapters() {
    }

    /** The adapter the configuration chooses. */
    public static AiCliAdapter chosen(RunnerConfig config, Optional<Path> installation, JsonCodec json) {
        return switch (config.adapter()) {
            case ClaudeAdapter.NAME -> new ClaudeAdapter(config.chosen(), json);
            case StubAdapter.NAME -> new StubAdapter(config.chosen(), installation, json);
            default -> throw new IllegalArgumentException("No adapter " + config.adapter());
        };
    }
}
