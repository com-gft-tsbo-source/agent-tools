package com.gft.tsbo.agenttools.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The History of {@code at-doc}'s Documents end to end, in a scratch Workspace (A History for at-doc's Documents, A Run
 * on at-doc writes): one line per write, its class following {@code content-revision}, {@code --run} on {@code at-doc}'s
 * writes only, the section last and started anew by a successor.
 */
class HistoryCliTest {

    private static final String NOW = Timestamps.format(CliHarness.NOW);

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
    }

    private Map<String, Object> ok(String executable, String... args) {
        var run = cli.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private String body(String handle) {
        return String.valueOf(ok("at-doc", "show", handle).get("body"));
    }

    private List<History.Entry> history(String handle) {
        return History.parsed(body(handle));
    }

    private Path file(String handle) {
        return ws.resolve((String) ok("at-doc", "show", handle).get("path"));
    }

    private static void line(History.Entry entry, long revision, String run, String operation, History.Kind kind) {
        assertEquals(NOW, entry.instant(), entry.toString());
        assertEquals(revision, entry.revision(), entry.toString());
        assertEquals("agent:coder", entry.author(), entry.toString());
        assertEquals(run, entry.run(), entry.toString());
        assertEquals(operation, entry.operation(), entry.toString());
        assertEquals(kind, entry.kind(), entry.toString());
    }

    @Nested
    class Lines {

        @Test
        void createWritesTheFirstContentLineWithItsRun() {
            ok("at-doc", "create", "--type", "adr", "--title", "Use records", "--run", "RUN-0007");

            var lines = history("ADR-0001");
            assertEquals(1, lines.size(), lines.toString());
            line(lines.get(0), 1, "RUN-0007", "create", History.Kind.CONTENT);
            assertEquals("created", lines.get(0).text());
            assertTrue(body("ADR-0001").stripTrailing().endsWith("RUN-0007 create content — created"),
                    body("ADR-0001"));
        }

        @Test
        void aWriteWithoutARunNamesTheOneOfTheEnvironment() {
            cli.environment().set("AGENT_TOOLS_COMMON_RUN", "RUN-0009");
            ok("at-doc", "create", "--type", "adr", "--title", "Use records");
            ok("at-doc", "submit", "ADR-0001", "--revision", "1", "--run", "RUN-0007");
            ok("at-spec", "rework", "ADR-0001", "--revision", "2");

            var lines = history("ADR-0001");
            line(lines.get(0), 1, "RUN-0009", "create", History.Kind.CONTENT);
            line(lines.get(1), 2, "RUN-0007", "submit", History.Kind.LIFECYCLE);
            line(lines.get(2), 3, null, "rework", History.Kind.LIFECYCLE);
        }

        @Test
        void aHandEditFoldedInByReviseIsContentATransitionLifecycle() throws IOException {
            ok("at-doc", "create", "--type", "adr", "--title", "Use records");
            var path = file("ADR-0001");
            Files.writeString(path, Files.readString(path).replace("## Consequences\n", "## Consequences\n\nFewer bugs.\n"));
            ok("at-doc", "revise", "ADR-0001", "--revision", "1", "--run", "RUN-0001");
            ok("at-doc", "submit", "ADR-0001", "--revision", "2", "--run", "RUN-0001");
            ok("at-doc", "rework", "ADR-0001", "--revision", "3");
            ok("at-doc", "approve", "ADR-0001", "--revision", "4", "--run", "RUN-0002");

            var lines = history("ADR-0001");
            assertEquals(5, lines.size(), lines.toString());
            line(lines.get(0), 1, null, "create", History.Kind.CONTENT);
            line(lines.get(1), 2, "RUN-0001", "revise", History.Kind.CONTENT);
            line(lines.get(2), 3, "RUN-0001", "submit", History.Kind.LIFECYCLE);
            assertEquals("draft", lines.get(2).from());
            assertEquals("review", lines.get(2).to());
            line(lines.get(3), 4, null, "rework", History.Kind.LIFECYCLE);
            line(lines.get(4), 5, "RUN-0002", "approve", History.Kind.LIFECYCLE);
            assertEquals(2L, ((Number) frontmatter("ADR-0001").get("content-revision")).longValue(),
                    "the class follows content-revision");
            assertTrue(body("ADR-0001").contains("## Consequences\n\nFewer bugs.\n\n## History\n"), body("ADR-0001"));
        }

        @Test
        void aTransitionAfterAHandEditIsContent() throws IOException {
            ok("at-doc", "create", "--type", "adr", "--title", "Use records");
            var path = file("ADR-0001");
            Files.writeString(path, Files.readString(path).replace("## Consequences\n", "## Consequences\n\nMore.\n"));
            ok("at-doc", "submit", "ADR-0001", "--revision", "1");

            line(history("ADR-0001").get(1), 2, null, "submit", History.Kind.CONTENT);
        }

        @Test
        void itemAddAndReanchorWriteTheirLines() throws IOException {
            Files.createDirectories(ws.resolve("src"));
            Files.writeString(ws.resolve("src/parser.c"), "int a;\n".repeat(5));
            ok("at-doc", "create", "--type", "adr", "--title", "Use records");
            var path = file("ADR-0001");
            Files.writeString(path, Files.readString(path).replaceFirst("\n---\n",
                    "\nevidence:\n  - path: src/parser.c\n    lines: 1-2\n---\n"));
            ok("at-doc", "reanchor", "ADR-0001", "--revision", "1", "--run", "RUN-0003");

            line(history("ADR-0001").get(1), 2, "RUN-0003", "reanchor", History.Kind.CONTENT);
        }

        @Test
        void aWriteOfADocumentWithoutAHistoryStartsIt() throws IOException {
            ok("at-doc", "create", "--type", "adr", "--title", "Use records");
            var path = file("ADR-0001");
            var text = Files.readString(path);
            Files.writeString(path, text.substring(0, text.indexOf("\n## History\n") + 1));
            ok("at-doc", "revise", "ADR-0001", "--revision", "1");

            var lines = history("ADR-0001");
            assertEquals(1, lines.size(), lines.toString());
            line(lines.get(0), 2, null, "revise", History.Kind.CONTENT);
        }
    }

    @Nested
    class Supersede {

        @Test
        void theSuccessorStartsAnewAndThePredecessorRecordsItsEnd() {
            ok("at-doc", "create", "--type", "adr", "--title", "Use records");
            ok("at-doc", "approve", "ADR-0001", "--revision", "1");
            ok("at-doc", "supersede", "ADR-0001", "--revision", "2", "--run", "RUN-0004");

            var successor = history("ADR-0002");
            assertEquals(1, successor.size(), successor.toString());
            line(successor.get(0), 1, "RUN-0004", "supersede", History.Kind.CONTENT);
            assertEquals("created as the successor of ADR-0001", successor.get(0).text());

            ok("at-doc", "approve", "ADR-0002", "--revision", "1");
            var predecessor = history("ADR-0001");
            assertEquals(3, predecessor.size(), predecessor.toString());
            line(predecessor.get(2), 3, null, "supersede", History.Kind.LIFECYCLE);
            assertEquals("superseded", predecessor.get(2).to());
            assertEquals("superseded by ADR-0002", predecessor.get(2).text());
        }
    }

    @Nested
    class Frontends {

        @Test
        void atSpecWritesItsLinesWithoutARunAndTakesNone() {
            ok("at-spec", "create", "--type", "adr", "--title", "Use records");
            ok("at-spec", "submit", "ADR-0001", "--revision", "1");

            var lines = history("ADR-0001");
            line(lines.get(0), 1, null, "create", History.Kind.CONTENT);
            line(lines.get(1), 2, null, "submit", History.Kind.LIFECYCLE);
            var run = cli.run("at-spec", "approve", "ADR-0001", "--revision", "2", "--run", "RUN-0001");
            assertEquals(2, run.exit(), run.stderr());
        }

        @Test
        void theHelpOfAWriteNamesTheRun() {
            var help = cli.run("at-doc", "submit", "--help");
            assertTrue(help.stdout().contains("--run <string>"), help.stdout());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> frontmatter(String handle) {
        return (Map<String, Object>) ok("at-doc", "show", handle).get("frontmatter");
    }
}
