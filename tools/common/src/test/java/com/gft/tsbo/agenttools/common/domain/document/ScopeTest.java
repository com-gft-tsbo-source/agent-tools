package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScopeTest {

    /** The owners the built-in schemas name ({@code x-owner}); a Workspace type is at-doc's. */
    private static final Map<String, String> OWNERS = Map.of("task", "at-task", "group", "at-task",
            "run", "at-prompt-runner");

    private static String owner(String type) {
        return OWNERS.getOrDefault(type, "at-doc");
    }

    private static boolean covers(Scope scope, String type) {
        return scope.covers(type, owner(type));
    }

    @Test
    void atDocCoversTheWholeStoreAndEachFrontendItsSubset() {
        for (var type : List.of("spec", "adr", "review-report", "finding", "workspace-defined")) {
            assertTrue(covers(Scope.DOC, type), type);
        }
        assertFalse(covers(Scope.DOC, "task"));
        assertFalse(covers(Scope.DOC, "run"));
        assertTrue(covers(Scope.SPEC, "spec"));
        assertTrue(covers(Scope.SPEC, "adr"));
        assertFalse(covers(Scope.SPEC, "brief"));
        assertFalse(covers(Scope.SPEC, "review-report"));
        assertTrue(covers(Scope.REVIEW, "review-report"));
        assertFalse(covers(Scope.REVIEW, "finding"));
        assertFalse(covers(Scope.REVIEW, "task"));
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
        assertEquals(List.of("at-spec", "at-doc"), Scope.writers("adr", owner("adr")));
        assertEquals(List.of("at-review", "at-doc"), Scope.writers("review-report", owner("review-report")));
        assertEquals(List.of("at-doc"), Scope.writers("finding", owner("finding")));
        assertEquals(List.of("at-doc"), Scope.writers("workspace-defined", owner("workspace-defined")),
                "a Workspace type is at-doc's");
        assertEquals(List.of("at-task"), Scope.writers("group", owner("group")));
        assertEquals(List.of("at-prompt-runner"), Scope.writers("run", owner("run")));
    }

    @Test
    void aRefusalNamesTheCoveringFrontendAndAtDoc() {
        assertEquals("SPEC-0001 is a spec, which at-review does not cover. Use at-spec submit SPEC-0001, or at-doc "
                + "submit SPEC-0001.", Scope.REVIEW.refusal("SPEC-0001", "spec", "at-doc", "submit"));
        assertEquals("ANALYSIS-0001 is an analysis, which at-spec does not cover. Use at-doc show ANALYSIS-0001.",
                Scope.SPEC.refusal("ANALYSIS-0001", "analysis", "at-doc", "show"));
        assertEquals("T-0003 is a task, which at-spec does not cover. at-task writes it.",
                Scope.SPEC.refusal("T-0003", "task", "at-task", "submit"));
        assertEquals("T-0003 is a task, which at-doc does not cover. at-task writes it.",
                Scope.DOC.refusal("T-0003", "task", "at-task", "revise"));
    }

    @Test
    void aRefusalWithoutADocumentNamesTheCommandsWithTheType() {
        assertEquals("at-review does not cover spec. Use at-spec create, or at-doc create --type spec.",
                Scope.REVIEW.refusal("spec", "at-doc", "create"));
        assertEquals("at-spec does not cover analysis. Use at-doc list --type analysis.",
                Scope.SPEC.refusal("analysis", "at-doc", "list"));
        assertEquals("at-doc does not cover task. at-task writes it.", Scope.DOC.refusal("task", "at-task", "create"));
    }

    @Test
    void anImportRefusalNamesEveryWriter() {
        assertEquals("docs/a.md (adr): use at-spec import or at-doc import",
                Scope.REVIEW.importRefusal("docs/a.md", "adr", "at-doc"));
        assertEquals("docs/b.md (analysis): use at-doc import",
                Scope.SPEC.importRefusal("docs/b.md", "analysis", "at-doc"));
        assertEquals("docs/t.md (task): at-task writes it", Scope.DOC.importRefusal("docs/t.md", "task", "at-task"));
    }

    @Test
    void theOwnerComesFromTheRegistryAndATypeItDoesNotKnowIsAtDocs() {
        var document = Map.<String, Object>of("type", "object", "properties", Map.of(
                "id", Map.of("type", "string"), "type", Map.of("type", "string"), "title", Map.of("type", "string")),
                "required", List.of("id", "type", "title"));
        var registry = TypeRegistry.build(List.of(
                new TypeRegistry.SchemaFile("document.schema.json", true, document),
                new TypeRegistry.SchemaFile("defs.schema.json", true, Map.of("$defs", Map.of())),
                new TypeRegistry.SchemaFile("task.schema.json", true, Map.of("x-prefix", "T", "x-owner", "at-task"))),
                Set.of("at-doc", "at-task"));
        assertEquals("at-task", Scope.owner(registry, "task"));
        assertEquals("at-doc", Scope.owner(registry, "unknown"));
    }

    @Test
    void onlyTheTypesAtDocOwnsLiveInTheStore() {
        assertTrue(Scope.stored("at-doc"));
        assertFalse(Scope.stored("at-task"));
        assertFalse(Scope.stored("at-prompt-runner"));
    }
}
