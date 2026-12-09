package com.gft.tsbo.agenttools.migrate.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class GuardTest {

    private static final String LINE = "- 2026-12-09T10:00:00Z r4 human:tester migrate lifecycle — moved";
    private static final String STORED = """
            ---
            id: T-1
            title: Build
            status: done
            stage: execute
            revision: 3
            refs:
              - id: TICKET-1
                rel: awaits
            preflight-pin:
              revision: 2
            ---
            Text.

            ## History

            - 2026-12-09T09:00:00Z r3 human:tester finish lifecycle — finished
            """;

    private static final Map<String, Object> STORED_FM = Map.of("id", "T-1", "title", "Build", "status", "done",
            "stage", "execute", "refs", List.of(Map.of("id", "TICKET-1", "rel", "awaits")));

    private static String written(String title) {
        return """
                ---
                id: T-1
                title: %s
                status: done
                revision: 3
                refs:
                  - id: TICKET-1
                    rel: awaits
                    pins:
                      preflight:
                        revision: 3
                  - id: DOC-1
                    rel: input
                    via:
                      - glob
                    pins:
                      preflight:
                        revision: 1
                preflight-validation:
                  revision: 2
                  policy: v1
                ---
                Text.

                ## History

                - 2026-12-09T09:00:00Z r3 human:tester finish lifecycle — finished
                %s
                """.formatted(title, LINE);
    }

    private static Map<String, Object> writtenFm(String title) {
        return Map.of("id", "T-1", "title", title, "status", "done", "refs", List.of(
                Map.of("id", "TICKET-1", "rel", "awaits", "pins", Map.of("preflight", Map.of("revision", 3))),
                Map.of("id", "DOC-1", "rel", "input", "via", List.of("glob"),
                        "pins", Map.of("preflight", Map.of("revision", 1L)))));
    }

    @Test
    void theMigrationsOwnFieldsAndTheNormalisationPass() {
        var checked = Guard.check(FileText.of(STORED), FileText.of(written("Build")), STORED_FM, writtenFm("Build"));

        assertEquals(List.of(), checked.differences());
        assertEquals(List.of("stage execute removed"), checked.normalisations());
    }

    @Test
    void anyOtherFieldRefusesTheTask() {
        var checked = Guard.check(FileText.of(STORED), FileText.of(written("'Build'")), STORED_FM,
                writtenFm("Build"));

        assertEquals(List.of("field title would change"), checked.differences());
    }

    @Test
    void aManualRefThatChangesRefusesTheTask() {
        var fm = new java.util.LinkedHashMap<>(writtenFm("Build"));
        fm.put("refs", List.of(Map.of("id", "TICKET-2", "rel", "awaits")));

        var checked = Guard.check(FileText.of(STORED), FileText.of(written("Build")), STORED_FM, fm);

        assertEquals(List.of("refs would change beyond the Preflight Pins"), checked.differences());
    }

    @Nested
    class Body {

        @Test
        void keepsTheStoredBodyWithOneMigrateLine() {
            assertTrue(Guard.bodyKept("A\n\n- one\n", "A\n\n- one\n" + LINE + "\n"));
        }

        @Test
        void refusesAnyOtherChange() {
            assertFalse(Guard.bodyKept("A\n\n- one\n", "B\n\n- one\n" + LINE + "\n"));
            assertFalse(Guard.bodyKept("A\n\n- one\n", "A\n\n- one\n- other lifecycle — x\n"));
            assertFalse(Guard.bodyKept("A  \n\n- one\n", "A\n\n- one\n" + LINE));
        }
    }
}
