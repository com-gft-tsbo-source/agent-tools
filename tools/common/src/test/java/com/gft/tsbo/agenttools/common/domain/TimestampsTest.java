package com.gft.tsbo.agenttools.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Written timestamps: UTC with exactly nine fractional digits, whatever the precision of the instant. */
class TimestampsTest {

    @Test
    void trailingZerosOfTheFractionAreKept() {
        assertEquals("2026-11-12T12:24:51.489936000Z",
                Timestamps.format(Instant.parse("2026-11-12T12:24:51.489936Z")));
    }

    @Test
    void aFullFractionIsWrittenAsItIs() {
        assertEquals("2026-11-12T11:28:13.398698200Z",
                Timestamps.format(Instant.parse("2026-11-12T11:28:13.3986982Z")));
    }

    @Test
    void aWholeSecondGetsNineZeros() {
        assertEquals("2026-11-10T09:00:00.000000000Z", Timestamps.format(Instant.parse("2026-11-10T09:00:00Z")));
    }

    @Test
    void millisecondsArePaddedToNineDigits() {
        assertEquals("2026-11-10T09:15:02.123000000Z", Timestamps.format(Instant.parse("2026-11-10T09:15:02.123Z")));
    }

    @Test
    void writtenTimestampsAreReadBack() {
        var instant = Instant.parse("2026-11-12T12:24:51.489936Z");
        assertEquals(instant, Instant.parse(Timestamps.format(instant)));
    }
}
