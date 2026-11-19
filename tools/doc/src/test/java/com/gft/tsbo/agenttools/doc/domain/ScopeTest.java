package com.gft.tsbo.agenttools.doc.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScopeTest {

    @Test
    void eachTypeIsWrittenByOneExecutable() {
        assertEquals("at-spec", Scope.owner("adr"));
        assertEquals("at-doc", Scope.owner("finding"));
        assertEquals("at-task", Scope.owner("group"));
        assertEquals("at-prompt-runner", Scope.owner("run"));
        assertEquals("at-review", Scope.owner("review-report"));
        assertEquals("at-doc", Scope.owner("workspace-defined"), "a Workspace type belongs to the documentation");
    }

    @Test
    void anExecutableWritesOnlyItsOwnTypesAndReadsItsScope() {
        assertTrue(Scope.SPEC.writes("spec"));
        assertFalse(Scope.SPEC.writes("brief"));
        assertTrue(Scope.DOC.writes("brief"));
        assertFalse(Scope.DOC.writes("adr"));
        assertFalse(Scope.DOC.writes("task"));
        assertTrue(Scope.DOC.includes("adr"));
        assertTrue(Scope.REVIEW.writes("review-report"));
        assertFalse(Scope.DOC.writes("review-report"));
        assertFalse(Scope.REVIEW.writes("finding"));
        assertFalse(Scope.REVIEW.includes("finding"));
        assertTrue(Scope.DOC.includes("review-report"));
    }

    @Test
    void onlyTheDocToolsTypesLiveInItsStore() {
        assertTrue(Scope.stored("spec"));
        assertTrue(Scope.stored("review-report"));
        assertFalse(Scope.stored("task"));
        assertFalse(Scope.stored("run"));
    }
}
