package com.gft.tsbo.agenttools.promptrunner.domain;

import java.time.Duration;

/**
 * How a process ended.
 *
 * @param exitCode 127 when it could not be started, the reason then in {@code stderr}
 * @param stdout   what it had printed when it was killed, if it was
 * @param duration measured by the runner
 */
public record ProcessResult(int exitCode, String stdout, String stderr, Duration duration, End end) {

    /** The exit code of a command that cannot be started, as shells give it. */
    public static final int NOT_STARTED = 127;

    /** Whether the process ended by itself or the runner killed it. */
    public enum End {
        EXITED, TIMED_OUT, INTERRUPTED
    }

    /** A process that ended by itself, or was never started. */
    public ProcessResult(int exitCode, String stdout, String stderr, Duration duration) {
        this(exitCode, stdout, stderr, duration, End.EXITED);
    }

    public boolean notStarted() {
        return end == End.EXITED && exitCode == NOT_STARTED;
    }
}
