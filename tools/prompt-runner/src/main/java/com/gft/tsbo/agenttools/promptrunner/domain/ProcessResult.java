package com.gft.tsbo.agenttools.promptrunner.domain;

import java.time.Duration;

/**
 * How a process ended.
 *
 * @param exitCode 127 when it could not be started, the reason then in {@code stderr}
 * @param duration measured by the runner
 */
public record ProcessResult(int exitCode, String stdout, String stderr, Duration duration) {

    /** The exit code of a command that cannot be started, as shells give it. */
    public static final int NOT_STARTED = 127;
}
