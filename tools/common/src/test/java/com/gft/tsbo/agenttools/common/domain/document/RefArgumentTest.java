package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

class RefArgumentTest {

    @Test
    void readsRelTargetAndAnOptionalName() {
        assertEquals(Map.of("id", "T-0013", "rel", "reviews"), RefArgument.parse("reviews=T-0013").toRef());
        assertEquals(Map.of("id", "SPEC-0001", "rel", "derives-from", "name", "parser"),
                RefArgument.parse(" derives-from = SPEC-0001:parser ").toRef());
    }

    @Test
    void needsARelAndATarget() {
        assertThrows(IllegalArgumentException.class, () -> RefArgument.parse("T-0013"));
        assertThrows(IllegalArgumentException.class, () -> RefArgument.parse("=T-0013"));
        assertThrows(IllegalArgumentException.class, () -> RefArgument.parse("reviews="));
        assertThrows(IllegalArgumentException.class, () -> RefArgument.parse("reviews=T-0013:"));
    }
}
