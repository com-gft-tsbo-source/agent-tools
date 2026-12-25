package com.gft.tsbo.agenttools.promptrunner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SessionCostTest {

    private static Optional<BigDecimal> usd(String amount) {
        return Optional.of(new BigDecimal(amount));
    }

    @Test
    void ofANewSessionIsWhatTheCliReports() {
        assertEquals(new SessionCost(usd("0.5"), Optional.empty()), SessionCost.ofNew(usd("0.5")));
        assertEquals(new SessionCost(Optional.empty(), Optional.empty()), SessionCost.ofNew(Optional.empty()));
    }

    @Test
    void ofAResumedOneIsAboveTheSumOfItsEarlierRuns() {
        assertEquals(new SessionCost(usd("0.4"), Optional.empty()),
                SessionCost.ofResumed("s", usd("0.7"), List.of(usd("0.1"), usd("0.2"))));
    }

    @Test
    void isUnknownWithAWarningWhenAnEarlierCostIsMissing() {
        for (var earlier : List.of(List.<Optional<BigDecimal>>of(), List.of(usd("0.1"), Optional.<BigDecimal>empty()),
                List.of(usd("0.9")))) {
            var cost = SessionCost.ofResumed("s", usd("0.7"), earlier);

            assertEquals(Optional.empty(), cost.usd());
            assertTrue(cost.warning().orElseThrow().contains("session s is unknown"), cost.toString());
        }
    }

    @Test
    void isLeftOutSilentlyWhenTheCliReportsNone() {
        assertEquals(new SessionCost(Optional.empty(), Optional.empty()),
                SessionCost.ofResumed("s", Optional.empty(), List.of()));
    }
}
