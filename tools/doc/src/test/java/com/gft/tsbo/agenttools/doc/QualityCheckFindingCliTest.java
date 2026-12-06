package com.gft.tsbo.agenttools.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The built-in Finding Kind {@code quality-check} (Preflight and Quality check item 5): one item per issue with a
 * {@code severity} of {@code error} or {@code note}, an {@code issue} and an optional {@code location}.
 */
class QualityCheckFindingCliTest {

    @TempDir
    Path dir;

    private CliHarness doc;

    @BeforeEach
    void setUp() throws IOException {
        var ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        FakeTaskModule.reset();
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        doc.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:reviewer");
        ok("create", "--type", "finding", "--title", "Quality check of T-0001", "--field", "kind=quality-check");
    }

    private CliHarness.Run ok(String... args) {
        var run = doc.run("at-doc", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private CliHarness.Run refused(int exit, String... args) {
        var run = doc.run("at-doc", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> items() {
        var frontmatter = (Map<String, Object>) ok("show", "FINDING-0001").jsonObject().get("frontmatter");
        return (List<Map<String, Object>>) frontmatter.get("items");
    }

    @Test
    void anErrorAndANoteAreAccepted() {
        ok("item", "add", "FINDING-0001", "items", "--revision", "1", "--body", """
                {"key": "QC-1", "confidence": "observed", "severity": "error",
                 "issue": "The parser swallows its exceptions; rethrow them.", "location": "src/Parser.java:42"}""");
        ok("item", "add", "FINDING-0001", "items", "--revision", "2", "--body", """
                {"key": "QC-2", "confidence": "inferred", "severity": "note", "issue": "Name the magic number."}""");

        assertEquals(List.of("error", "note"), items().stream().map(i -> i.get("severity")).toList());
        ok("lint", "FINDING-0001");
    }

    /** Items are checked against their Finding Kind by lint, which approve and at-task's finish run. */
    @Test
    void anUnknownSeverityIsRefused() {
        ok("item", "add", "FINDING-0001", "items", "--revision", "1", "--body", """
                {"key": "QC-1", "confidence": "observed", "severity": "fatal", "issue": "Broken."}""");

        var lint = refused(5, "lint", "FINDING-0001");
        assertTrue(lint.stdout().contains("kind-mismatch: frontmatter.items[0].severity must be one of [error, note]"),
                lint.stdout());
        refused(5, "approve", "FINDING-0001", "--revision", "2");
    }

    @Test
    void anIssueIsRequired() {
        ok("item", "add", "FINDING-0001", "items", "--revision", "1", "--body", """
                {"key": "QC-1", "confidence": "observed", "severity": "note"}""");

        var lint = refused(5, "lint", "FINDING-0001");
        assertTrue(lint.stdout().contains("kind-mismatch: frontmatter.items[0].issue is required"), lint.stdout());
    }

    @Test
    void theKindIsListedWithItsItems() {
        var schema = ok("schema", "finding", "--kind", "quality-check").stdout();
        assertTrue(schema.contains("\"severity\""), schema);
        assertTrue(schema.contains("\"location\""), schema);
    }
}
