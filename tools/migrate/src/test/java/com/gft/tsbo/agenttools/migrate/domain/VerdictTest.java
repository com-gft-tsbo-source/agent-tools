package com.gft.tsbo.agenttools.migrate.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class VerdictTest {

    private static final Verdict VALID = Verdict.checked(List.of());
    private static final Verdict STALE = Verdict.checked(List.of("TICKET-0001 r1→r3", "new match DOC-0001"));
    private static final Verdict DONE = Verdict.notChecked("done");

    @Test
    void readsAsTheReportPrintsIt() {
        assertEquals("valid", VALID.text());
        assertEquals("stale: TICKET-0001 r1→r3; new match DOC-0001", STALE.text());
        assertEquals("not checked (done)", DONE.text());
    }

    @Test
    void differsOnlyBetweenStaleAndValid() {
        assertTrue(VALID.differsFrom(STALE));
        assertTrue(STALE.differsFrom(VALID));
        assertFalse(STALE.differsFrom(Verdict.checked(List.of("no Pin"))));
        assertFalse(DONE.differsFrom(STALE));
        assertFalse(VALID.differsFrom(DONE));
    }
}
