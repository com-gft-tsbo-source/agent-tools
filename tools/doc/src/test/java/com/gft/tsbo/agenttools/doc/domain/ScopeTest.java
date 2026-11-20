package com.gft.tsbo.agenttools.doc.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ScopeTest {

    @Test
    void atDocCoversTheWholeStoreAndEachFrontendItsSubset() {
        for (var type : List.of("spec", "adr", "review-report", "finding", "workspace-defined")) {
            assertTrue(Scope.DOC.covers(type), type);
        }
        assertFalse(Scope.DOC.covers("task"));
        assertFalse(Scope.DOC.covers("run"));
        assertTrue(Scope.SPEC.covers("spec"));
        assertTrue(Scope.SPEC.covers("adr"));
        assertFalse(Scope.SPEC.covers("brief"));
        assertFalse(Scope.SPEC.covers("review-report"));
        assertTrue(Scope.REVIEW.covers("review-report"));
        assertFalse(Scope.REVIEW.covers("finding"));
        assertFalse(Scope.REVIEW.covers("task"));
    }

    @Test
    void atDocReadsEverythingAndAFrontendOnlyItsSubset() {
        assertTrue(Scope.DOC.includes("adr"));
        assertTrue(Scope.DOC.includes("review-report"));
        assertTrue(Scope.SPEC.includes("adr"));
        assertFalse(Scope.REVIEW.includes("finding"));
    }

    @Test
    void theWritersOfATypeAreItsFrontendAndAtDocOrTheToolThatOwnsIt() {
        assertEquals(List.of("at-spec", "at-doc"), Scope.writers("adr"));
        assertEquals(List.of("at-review", "at-doc"), Scope.writers("review-report"));
        assertEquals(List.of("at-doc"), Scope.writers("finding"));
        assertEquals(List.of("at-doc"), Scope.writers("workspace-defined"), "a Workspace type is at-doc's");
        assertEquals(List.of("at-task"), Scope.writers("group"));
        assertEquals(List.of("at-prompt-runner"), Scope.writers("run"));
    }

    @Test
    void aRefusalNamesTheCoveringFrontendAndAtDoc() {
        assertEquals("SPEC-0001 is a spec, which at-review does not cover. Use at-spec submit SPEC-0001, or at-doc "
                + "submit SPEC-0001.", Scope.REVIEW.refusal("SPEC-0001", "spec", "submit"));
        assertEquals("ANALYSIS-0001 is an analysis, which at-spec does not cover. Use at-doc show ANALYSIS-0001.",
                Scope.SPEC.refusal("ANALYSIS-0001", "analysis", "show"));
        assertEquals("T-0003 is a task, which at-spec does not cover. at-task writes it.",
                Scope.SPEC.refusal("T-0003", "task", "submit"));
        assertEquals("T-0003 is a task, which at-doc does not cover. at-task writes it.",
                Scope.DOC.refusal("T-0003", "task", "revise"));
    }

    @Test
    void aRefusalWithoutADocumentNamesTheCommandsWithTheType() {
        assertEquals("at-review does not cover spec. Use at-spec create, or at-doc create --type spec.",
                Scope.REVIEW.refusal("spec", "create"));
        assertEquals("at-spec does not cover analysis. Use at-doc list --type analysis.",
                Scope.SPEC.refusal("analysis", "list"));
        assertEquals("at-doc does not cover task. at-task writes it.", Scope.DOC.refusal("task", "create"));
    }

    @Test
    void anImportRefusalNamesEveryWriter() {
        assertEquals("docs/a.md (adr): use at-spec import or at-doc import",
                Scope.REVIEW.importRefusal("docs/a.md", "adr"));
        assertEquals("docs/b.md (analysis): use at-doc import", Scope.SPEC.importRefusal("docs/b.md", "analysis"));
        assertEquals("docs/t.md (task): at-task writes it", Scope.DOC.importRefusal("docs/t.md", "task"));
    }

    @Test
    void onlyTheDocToolsTypesLiveInItsStore() {
        assertTrue(Scope.stored("spec"));
        assertTrue(Scope.stored("review-report"));
        assertFalse(Scope.stored("task"));
        assertFalse(Scope.stored("run"));
    }
}
