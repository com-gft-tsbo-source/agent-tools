package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LintReportTest {

    @Test
    void countsTheIssuesPerSeverityAndKeepsTheirOrder() {
        var report = LintReport.of(3, List.of(DocumentIssue.warning("ADR-0002", "stale handle"),
                DocumentIssue.error("ADR-0001", "missing ref"), DocumentIssue.info("SPEC-0001", "stub"),
                DocumentIssue.error("ADR-0003", "bad pin")));

        assertEquals(List.of("documents", "errors", "warnings", "infos", "issues"), List.copyOf(report.keySet()));
        assertEquals(3L, report.get("documents"));
        assertEquals(2L, report.get("errors"));
        assertEquals(1L, report.get("warnings"));
        assertEquals(1L, report.get("infos"));
        assertEquals(List.of(
                Map.of("severity", "warning", "document", "ADR-0002", "message", "stale handle"),
                Map.of("severity", "error", "document", "ADR-0001", "message", "missing ref"),
                Map.of("severity", "info", "document", "SPEC-0001", "message", "stub"),
                Map.of("severity", "error", "document", "ADR-0003", "message", "bad pin")), report.get("issues"));
        var row = (Map<?, ?>) ((List<?>) report.get("issues")).get(0);
        assertEquals(List.of("severity", "document", "message"), List.copyOf(row.keySet()));
    }

    @Test
    void aCleanReportCountsNothing() {
        assertEquals(Map.of("documents", 2L, "errors", 0L, "warnings", 0L, "infos", 0L, "issues", List.of()),
                LintReport.of(2, List.of()));
    }
}
