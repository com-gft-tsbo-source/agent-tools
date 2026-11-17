package com.gft.tsbo.agenttools.common.domain;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Every timestamp a Tool writes: UTC with exactly nine fractional digits ({@code 2026-11-12T12:24:51.489936000Z}),
 * so that written timestamps have one width and sort as text in time order. Reading accepts any ISO-8601 instant
 * ({@link Instant#parse}); see Fixed-width timestamps.
 */
public final class Timestamps {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSSSSSSSS'Z'").withZone(ZoneOffset.UTC);

    private Timestamps() {
    }

    public static String format(Instant instant) {
        return FORMAT.format(instant);
    }
}
