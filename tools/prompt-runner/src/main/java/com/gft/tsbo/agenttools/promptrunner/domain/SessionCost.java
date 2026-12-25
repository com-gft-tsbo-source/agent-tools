package com.gft.tsbo.agenttools.promptrunner.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * The cost of one Run (prompt-runner and source-inventory in P6 item 4). A CLI reports a resumed session's cost
 * cumulatively, so the Run cost what is above the earlier Runs of the session.
 *
 * @param usd     empty when the CLI reported none or it cannot be told
 * @param warning why it cannot be told
 */
public record SessionCost(Optional<BigDecimal> usd, Optional<String> warning) {

    /** The cost of a Run that started its session. */
    public static SessionCost ofNew(Optional<BigDecimal> reported) {
        return new SessionCost(reported, Optional.empty());
    }

    /**
     * The cost of a Run that resumed {@code session}.
     *
     * @param earlier the recorded cost of each earlier Run of the session, empty for one without
     */
    public static SessionCost ofResumed(String session, Optional<BigDecimal> reported,
            List<Optional<BigDecimal>> earlier) {
        if (reported.isEmpty()) {
            return new SessionCost(reported, Optional.empty());
        }
        if (earlier.isEmpty()) {
            return unknown(session, "no Run record names the session");
        }
        if (earlier.stream().anyMatch(Optional::isEmpty)) {
            return unknown(session, "an earlier Run of the session has no recorded cost");
        }
        var before = earlier.stream().map(Optional::get).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (reported.get().compareTo(before) < 0) {
            return unknown(session, "the reported total is below the cost of its earlier Runs");
        }
        return new SessionCost(Optional.of(reported.get().subtract(before)), Optional.empty());
    }

    private static SessionCost unknown(String session, String why) {
        return new SessionCost(Optional.empty(),
                Optional.of("The cost of this Run in the resumed session " + session + " is unknown: " + why + "."));
    }
}
