package com.gft.tsbo.agenttools.common.domain;

/** Why a streaming operation ({@code x-cli-stream: ndjson}) stopped normally. */
public enum StopReason {
    WAITING_FOR_HUMAN(ExitCode.WAITING_FOR_HUMAN),
    DONE(ExitCode.DONE),
    ITERATION_LIMIT(ExitCode.ITERATION_LIMIT),
    BUDGET_LIMIT(ExitCode.BUDGET_LIMIT);

    private final ExitCode exit;

    StopReason(ExitCode exit) {
        this.exit = exit;
    }

    public ExitCode exit() {
        return exit;
    }

    /** The name used in the {@code stopped} event. */
    public String slug() {
        return exit.slug();
    }
}
