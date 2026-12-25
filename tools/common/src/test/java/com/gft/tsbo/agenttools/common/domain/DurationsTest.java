package com.gft.tsbo.agenttools.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DurationsTest {

    @Test
    void readsSecondsAndUnits() {
        assertEquals(Optional.of(Duration.ofSeconds(90)), Durations.parse(90L));
        assertEquals(Optional.of(Duration.ofSeconds(30)), Durations.parse("30s"));
        assertEquals(Optional.of(Duration.ofMinutes(10)), Durations.parse(" 10 m "));
        assertEquals(Optional.of(Duration.ofHours(1)), Durations.parse("1h"));
    }

    @Test
    void anythingElseIsNone() {
        for (var value : List.of("soon", "-1", "1d", "", "99999999999999999999")) {
            assertEquals(Optional.empty(), Durations.parse(value), value);
        }
    }
}
