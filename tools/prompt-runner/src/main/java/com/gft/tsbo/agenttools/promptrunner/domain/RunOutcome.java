package com.gft.tsbo.agenttools.promptrunner.domain;

import java.util.Locale;
import java.util.Objects;

/**
 * How a Run ended (Recovering from aborted Runs; {@code consult}: Drafts and Consult Levels).
 *
 * @param reason why, for a Run that was released; else {@code null}
 */
public record RunOutcome(Status status, String reason) {

    public enum Status {
        FINISHED, BLOCKED, CONSULT, ABORTED, FAILED;

        /** The Run record's {@code status}. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public RunOutcome {
        Objects.requireNonNull(status);
    }

    public static RunOutcome of(Status status) {
        return new RunOutcome(status, null);
    }
}
