package com.gft.tsbo.agenttools.common.domain;

/**
 * Why an operation stopped normally (exit 10–19): a streaming operation ({@code x-cli-stream: ndjson}) always
 * ends with one; other operations, such as {@code at-task next}, end with one instead of a response body.
 */
public enum StopReason {
    WAITING_FOR_HUMAN(ExitCode.WAITING_FOR_HUMAN),
    DONE(ExitCode.DONE),
    ITERATION_LIMIT(ExitCode.ITERATION_LIMIT),
    BUDGET_LIMIT(ExitCode.BUDGET_LIMIT),
    BUSY(ExitCode.BUSY);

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
