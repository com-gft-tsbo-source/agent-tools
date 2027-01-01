package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins in refs on a Task (Reference-native Preflight Pins items 6 to 9 and 11): the tool-owned rels {@code input}
 * and {@code detailed-by}, one ref per {@code (rel, id)}, and {@code pins} and {@code via} kept by
 * {@code at-task}'s writes; with a real doc store and roadmap store.
 */
class PinsInRefsCliTest {

    private static final String TASK = "{\"title\": \"Build\", \"role\": \"coder\"}";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private CliHarness doc;
    private CliHarness roadmap;
    private String analysis;
    private String ticket;

    @BeforeEach
    void setUp() {
        try {
            ws = Files.createDirectories(dir.resolve("ws"));
            Files.createDirectories(ws.resolve(".agent-tools"));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        roadmap = new CliHarness(new RoadmapModule(), ws, dir.resolve("home"));
        for (var h : List.of(cli, doc, roadmap)) {
            h.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        }
        analysis = (String) ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Parser").get("handle");
        ok(roadmap, "at-roadmap", "create", "--title", "Roadmap", "--destination", "Done");
        ticket = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind",
                "grilling", "--title", "Which parser", "--question", "Which one?", "--amends-none").get("handle");
        task("create", "--body", TASK);
    }

    private Map<String, Object> ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> task(String... args) {
        return ok(cli, "at-task", args);
    }

    private CliHarness.Run refused(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Path file() {
        return ws.resolve(String.valueOf(task("show", "T-0001").get("path")));
    }

    /** Replaces T-0001's empty refs by hand. */
    private void handRefs(String refs) throws IOException {
        var text = Files.readString(file());
        assertTrue(text.contains("refs: []\n"), text);
        Files.writeString(file(), text.replace("refs: []\n", "refs:\n" + refs));
    }

    private String inputRef(long pinned) {
        return """
                  - id: %s
                    rel: input
                    via:
                      - id
                      - glob
                    pins:
                      preflight:
                        revision: %d
                """.formatted(analysis, pinned);
    }

    private String awaitsRef() {
        return """
                  - id: %s
                    rel: awaits
                    pins:
                      preflight:
                        revision: 1
                """.formatted(ticket);
    }

    @Nested
    class Keeping {

        @Test
        void updateAndLogKeepPinsAndViaOnInputAndAwaitsRefs() throws IOException {
            handRefs(inputRef(1) + awaitsRef());
            // a reindex forgets the written state, so the hand edit counts as the Tool's
            task("reindex");

            task("update", "T-0001", "--revision", "1", "--body", "{\"title\": \"Build more\"}");
            task("log", "T-0001", "--message", "Kept.");

            var text = Files.readString(file());
            assertTrue(text.contains("    rel: input\n    handle: " + analysis + "\n    via:\n"), text);
            assertTrue(text.contains("      - glob\n    pins:\n      preflight:\n        revision: 1\n"),
                    text);
            assertTrue(text.contains("    rel: awaits\n    handle: " + ticket + "\n    pins:\n      preflight:\n"
                    + "        revision: 1\n"), text);
            assertTrue(text.contains("revision: 2\n"), text);
        }
    }

    @Nested
    class ToolOwnedRels {

        @Test
        void aHandEditedInputRefRefusesTheNextWriteAndLintReportsIt() throws IOException {
            handRefs(inputRef(1));

            var update = refused(5, "update", "T-0001", "--revision", "1", "--body", "{\"title\": \"X\"}");
            assertTrue(String.valueOf(update.problem().get("detail")).contains("has refs of tool-owned rels changed "
                    + "by hand: input=" + analysis + ". Only at-task writes them; restore them in the file."),
                    update.stderr());
            refused(5, "log", "T-0001", "--message", "No.");
            var lint = refused(5, "lint", "T-0001");
            assertTrue(lint.stdout().contains("refs of tool-owned rels were changed by hand: input=" + analysis),
                    lint.stdout());
            var md = refused(5, "lint", "T-0001", "--format", "md");
            assertTrue(md.stdout().contains("changed by hand"), md.stdout());

            Files.writeString(file(), Files.readString(file()).replace("refs:\n" + inputRef(1), "refs: []\n"));
            task("update", "T-0001", "--revision", "1", "--body", "{\"title\": \"X\"}");
        }

        @Test
        void anInputRefRemovedByHandAfterThePreflightIsALintErrorThatNextAndStartRefuse() throws IOException {
            task("update", "T-0001", "--revision", "1", "--body",
                    "{\"inputs\": [{\"name\": \"analyses\", \"glob\": \"docs/analysis/*.md\"}]}");
            task("start", "T-0001", "--revision", "2");
            task("finish", "T-0001");
            var text = Files.readString(file());
            var ref = Pattern.compile("(?m)^  - id: (\\S+)\\n    rel: input\\n(?:    .*\\n)*").matcher(text);
            assertTrue(ref.find(), text);
            Files.writeString(file(), text.replace(ref.group(), "").replace("refs:\n", "refs: []\n"));

            var lint = refused(5, "lint", "T-0001");
            assertTrue(lint.stdout().contains("refs of tool-owned rels were changed by hand: input=" + ref.group(1)),
                    lint.stdout());
            refused(5, "next");
            refused(5, "start", "T-0001", "--revision", "4");
        }

        @Test
        void createTakesNoRefsAndNoValidationRecord() {
            var create = refused(2, "create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", "
                    + "\"refs\": [{\"id\": \"" + analysis + "\", \"rel\": \"input\"}]}");
            assertTrue(create.stderr().contains("A task has no [refs]."), create.stderr());
            var record = refused(2, "create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", "
                    + "\"preflight-validation\": {\"revision\": 1, \"policy\": \"v1\"}}");
            assertTrue(record.stderr().contains("A task has no [preflight-validation]."), record.stderr());
        }

        @Test
        void aRefToATaskByInputOrADocumentByDetailedByBreaksTheSchema() throws IOException {
            task("create", "--body", TASK);
            handRefs("""
                      - id: T-0002
                        rel: input
                      - id: %s
                        rel: detailed-by
                    """.formatted(analysis));
            task("reindex");

            var lint = refused(5, "lint", "T-0001");
            assertTrue(lint.stdout().contains("rel 'input' may only point to a type of [at-doc, at-roadmap], not "
                    + "to 'task' (at-task)"), lint.stdout());
            assertTrue(lint.stdout().contains("rel 'detailed-by' may only point to [ticket], not to 'analysis'"),
                    lint.stdout());
        }

        @Test
        void updateAndRefineTakeNoRefsAndNoValidationRecord() {
            var refs = "{\"refs\": [{\"id\": \"" + analysis + "\", \"rel\": \"input\"}]}";
            refused(2, "update", "T-0001", "--revision", "1", "--body", refs);
            refused(2, "update", "T-0001", "--revision", "1", "--body",
                    "{\"preflight-validation\": {\"revision\": 1, \"policy\": \"v1\"}}");
            task("start", "T-0001", "--revision", "1");
            refused(2, "refine", "T-0001", "--revision", "2", "--body", refs);
        }
    }

    @Nested
    class OneRefPerRelAndTarget {

        @Test
        void aTargetNamedTwiceByOneRelIsALintErrorAndRefusesTheWrite() throws IOException {
            String id = String.valueOf(((Map<?, ?>) ok(roadmap, "at-roadmap", "ticket", "show", ticket)
                    .get("frontmatter")).get("id"));
            handRefs("""
                      - id: %s
                        rel: awaits
                      - id: %s
                        rel: awaits
                    """.formatted(ticket, id));

            var lint = refused(5, "lint", "T-0001");
            assertTrue(lint.stdout().contains("refs names " + id + " as awaits again, already named as " + ticket
                    + "; a task has at most one ref per rel and target."), lint.stdout());
            var update = refused(5, "update", "T-0001", "--revision", "1", "--body", "{\"title\": \"X\"}");
            assertTrue(String.valueOf(update.problem()).contains("repeats the ref awaits=" + id), update.stderr());
        }

        @Test
        void validateComparesTheIdsAsWrittenAndAnotherRelToTheSameTargetIsFine() throws IOException {
            handRefs("""
                      - id: %s
                        rel: awaits
                      - id: %s
                        rel: awaits
                      - id: %s
                        rel: depends-on
                    """.formatted(ticket, ticket, ticket));

            var run = doc.run("at-doc", "validate", file().toString());

            assertEquals(5, run.exit(), run.stdout());
            assertTrue(run.stdout().contains("frontmatter.refs[1] repeats the ref awaits=" + ticket + " of refs[0]"),
                    run.stdout());
            assertTrue(!run.stdout().contains("refs[2] repeats"), run.stdout());
        }
    }
}
