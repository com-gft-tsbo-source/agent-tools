package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import org.junit.jupiter.api.Test;

class RevisionsTest {

    private static final Handle HANDLE = Handle.parse("NOTE-0001").orElseThrow();

    @Test
    void theRevisionLastReadPasses() {
        assertDoesNotThrow(() -> Revisions.require(HANDLE, 3, 3));
    }

    @Test
    void anotherRevisionIsAConflictNamingTheStoredOne() {
        var e = assertThrows(ToolException.class, () -> Revisions.require(HANDLE, 3, 2));

        assertEquals(ExitCode.CONFLICT, e.problem().exit());
        assertEquals("NOTE-0001 is at revision 3, not 2; read it again.", e.problem().detail());
        assertEquals(3L, e.problem().extensions().get("revision"));
    }
}
