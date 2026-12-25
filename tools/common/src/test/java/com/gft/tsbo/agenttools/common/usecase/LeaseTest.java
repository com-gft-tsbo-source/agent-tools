package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeaseTest {

    private static final Instant NOW = Instant.parse("2026-11-24T10:00:00Z");
    private static final Duration HOUR = Duration.ofHours(1);

    /** Tasks are claimed as in-progress with started, tickets as claimed with claimed. */
    private static final Lease TASK = new Lease(new Lease.Fields("in-progress", "open", "started"));
    private static final Lease TICKET = new Lease(new Lease.Fields("claimed", "open", "claimed"));

    private static Map<String, Object> fm(Object... pairs) {
        var fm = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) {
            fm.put((String) pairs[i], pairs[i + 1]);
        }
        return fm;
    }

    private static Map<String, Object> running(String run, Instant leaseUntil) {
        var fm = fm("status", "in-progress", "started", "2026-11-24T09:00:00.000000000Z",
                "lease-until", leaseUntil.toString());
        if (run != null) {
            fm.put("run", run);
        }
        return fm;
    }

    @Nested
    class Claim {

        @Test
        void setsTheClaimedStatusTheStartTheLeaseAndTheRun() {
            var fm = fm("status", "open", "title", "x");
            TASK.claim(fm, "RUN-0001", NOW, HOUR);
            assertEquals("in-progress", fm.get("status"));
            assertEquals("2026-11-24T10:00:00.000000000Z", fm.get("started"));
            assertEquals("2026-11-24T11:00:00.000000000Z", fm.get("lease-until"));
            assertEquals("RUN-0001", fm.get("run"));
            assertEquals(List.of("status", "title", "started", "lease-until", "run"), List.copyOf(fm.keySet()));
        }

        @Test
        void withoutARunRemovesAnEarlierOne() {
            var fm = fm("status", "open", "run", "RUN-0001");
            TASK.claim(fm, null, NOW, HOUR);
            assertFalse(fm.containsKey("run"));
        }

        @Test
        void usesTheFieldsOfTheType() {
            var fm = fm("status", "open");
            TICKET.claim(fm, "RUN-0001", NOW, Duration.ofMinutes(240));
            assertEquals("claimed", fm.get("status"));
            assertEquals("2026-11-24T10:00:00.000000000Z", fm.get("claimed"));
            assertEquals("2026-11-24T14:00:00.000000000Z", fm.get("lease-until"));
            assertFalse(fm.containsKey("started"));
        }
    }

    @Nested
    class Expiry {

        @Test
        void aLeaseBeforeItsEndIsValid() {
            assertFalse(TASK.expired(running(null, NOW.plusSeconds(1)), NOW));
        }

        @Test
        void aLeaseExpiresExactlyAtItsEnd() {
            assertTrue(TASK.expired(running(null, NOW), NOW));
        }

        @Test
        void aLeaseAfterItsEndHasExpired() {
            assertTrue(TASK.expired(running(null, NOW.minusSeconds(1)), NOW));
        }

        @Test
        void withoutALeaseNothingExpires() {
            assertFalse(TASK.expired(fm("status", "in-progress"), NOW));
        }

        @Test
        void anUnparsableLeaseHasExpired() {
            assertTrue(TASK.expired(fm("status", "in-progress", "lease-until", "soon"), NOW));
        }

        @Test
        void onlyAClaimedNodeExpires() {
            assertFalse(TASK.expired(fm("status", "open", "lease-until", NOW.minusSeconds(1).toString()), NOW));
        }
    }

    @Nested
    class Release {

        @Test
        void abortedCountsNoAttempt() {
            var fm = running("RUN-0001", NOW);
            var released = TASK.release(fm, "aborted", 2);
            assertEquals(new Lease.Released(0, false), released);
            assertEquals(fm("status", "open", "attempts", 0L), fm);
        }

        @Test
        void failedCountsAnAttempt() {
            var fm = running("RUN-0001", NOW);
            fm.put("attempts", 1L);
            assertEquals(new Lease.Released(2, false), TASK.release(fm, "failed", 2));
            assertEquals(2L, fm.get("attempts"));
            assertEquals("open", fm.get("status"));
        }

        @Test
        void failedAboveTheLimitIsOverIt() {
            var fm = running("RUN-0001", NOW);
            fm.put("attempts", 2L);
            assertEquals(new Lease.Released(3, true), TASK.release(fm, "failed", 2));
        }

        @Test
        void abortedIsNeverOverTheLimit() {
            var fm = running(null, NOW);
            fm.put("attempts", 5L);
            assertEquals(new Lease.Released(5, false), TASK.release(fm, "aborted", 2));
        }

        @Test
        void clearsTheStartFieldOfTheType() {
            var fm = fm("status", "claimed", "claimed", "2026-11-24T09:00:00.000000000Z", "lease-until", "x",
                    "run", "RUN-0001");
            TICKET.release(fm, "aborted", 2);
            assertEquals(fm("status", "open", "attempts", 0L), fm);
        }

        @Test
        void theLineNamesOutcomeAndReason() {
            assertEquals("released (aborted): lease expired", Lease.releaseLine("aborted", Lease.EXPIRED));
        }

        @Test
        void anUnknownOutcomeIsAUsageError() {
            var e = assertThrows(ToolException.class, () -> Lease.requireOutcome("gone"));
            assertEquals(ExitCode.USAGE, e.problem().exit());
            assertEquals("--outcome must be one of [aborted, failed], not 'gone'.", e.problem().detail());
        }
    }

    @Nested
    class CheckRelease {

        @Test
        void aNodeNotClaimedIsRejected() {
            var e = assertThrows(ToolException.class, () -> TASK.checkRelease("T-0001", fm("status", "done"), null));
            assertEquals(ExitCode.REJECTED, e.problem().exit());
            assertEquals("T-0001 is done, not in-progress.", e.problem().detail());
        }

        @Test
        void anotherRunIsAConflict() {
            var e = assertThrows(ToolException.class,
                    () -> TASK.checkRelease("T-0001", running("RUN-1", NOW), "RUN-9"));
            assertEquals(ExitCode.CONFLICT, e.problem().exit());
            assertEquals("T-0001 runs in RUN-1, not RUN-9.", e.problem().detail());
        }

        @Test
        void theRecordedRunWithoutARunOrWithoutARecordedOnePasses() {
            TASK.checkRelease("T-0001", running("RUN-1", NOW), "RUN-1");
            TASK.checkRelease("T-0001", running("RUN-1", NOW), null);
            TASK.checkRelease("T-0001", running(null, NOW), "RUN-9");
        }
    }

    @Test
    void endClearsTheRunWithoutCountingAnAttempt() {
        var fm = running("RUN-0001", NOW);
        fm.put("attempts", 1L);
        TASK.end(fm);
        assertEquals(fm("status", "in-progress", "attempts", 1L), fm);
    }

    @Nested
    class Renewal {

        @Test
        void renewsAClaimedNode() {
            var fm = running("RUN-0001", NOW.plusSeconds(60));
            TASK.renew(fm, NOW, HOUR);
            assertEquals("2026-11-24T11:00:00.000000000Z", fm.get("lease-until"));
        }

        @Test
        void renewsAnExpiredLeaseNotYetReleased() {
            var fm = running("RUN-0001", NOW.minus(HOUR));
            TASK.renew(fm, NOW, HOUR);
            assertFalse(TASK.expired(fm, NOW));
        }

        @Test
        void keepsALeaseThatRunsLonger() {
            var fm = running("RUN-0001", NOW.plus(HOUR).plusSeconds(60));
            var until = fm.get("lease-until");
            TASK.renew(fm, NOW, HOUR);
            assertEquals(until, fm.get("lease-until"));
        }

        @Test
        void leavesANodeNotClaimedAlone() {
            var fm = fm("status", "open");
            TASK.renew(fm, NOW, HOUR);
            assertNull(fm.get("lease-until"));
        }
    }
}
