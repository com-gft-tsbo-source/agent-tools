package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Quality-check block (Preflight and Quality check item 2) and {@code always} on both blocks: stored and shown,
 * from a Group's defaults and a Loop, refused where a Task has no prompt, and the column {@code stages}. No Stage
 * logic yet.
 */
class QualityCheckBlockCliTest {

    private static final String QC = "\"quality-check\": {\"template\": \"qc\"}";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    private String refused(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.stderr();
    }

    private String file(String handle) throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return Files.readString(files.filter(p -> p.getFileName().toString().startsWith(handle + "-"))
                    .findFirst().orElseThrow());
        }
    }

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    /** T-0001 with a Quality check, its Execute finished: {@code open · quality-check}. */
    private void pendingQualityCheck() {
        ok("create", "--no-preflight", "--review", "none", "--title", "Build", "--quality-check.template", "qc");
        ok("next", "--claim");
        assertEquals("quality-check", json("finish", "T-0001", "--summary", "built").get("stage"));
    }

    @Nested
    class OnCreate {

        @Test
        void theBlockIsStoredAsSetAndShownResolved() throws IOException {
            var task = json("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", " + QC + "}");
            assertEquals(Map.of("template", "qc", "role", "coder", "always", false), task.get("quality-check"));
            assertTrue(file("T-0001").contains("quality-check:\n  template: qc\n"), file("T-0001"));
            assertFalse(file("T-0001").contains("always"), file("T-0001"));
            assertEquals("draft", task.get("status"), "the block changes nothing about the Preflight");
        }

        @Test
        void itsOwnFieldsWin() {
            var task = json("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", \"quality-check\": "
                    + "{\"template\": \"qc\", \"role\": \"reviewer\", \"always\": true}}");
            assertEquals(Map.of("template", "qc", "role", "reviewer", "always", true), task.get("quality-check"));
        }

        @Test
        void theFlagsSetIt() {
            var task = json("create", "--title", "Build", "--quality-check.template", "qc",
                    "--quality-check.always");
            assertEquals(Map.of("template", "qc", "always", true), task.get("quality-check"));
        }

        @Test
        void aTaskWithoutABlockHasNone() {
            assertFalse(json("create", "--title", "Build").containsKey("quality-check"));
        }

        @Test
        void aBlockWithoutTemplateIsRefused() {
            String stderr = refused(5, "create", "--body",
                    "{\"title\": \"Build\", \"quality-check\": {\"role\": \"reviewer\"}}");
            assertTrue(stderr.contains("needs a template"), stderr);
        }

        @Test
        void anUnknownFieldOfTheBlockIsAUsageError() {
            refused(2, "create", "--body", "{\"title\": \"Build\", \"quality-check\": {\"template\": \"qc\", "
                    + "\"approve\": \"human\"}}");
        }

        @Test
        void theTaskWinsFieldByFieldOverItsGroup() throws IOException {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", "
                    + "\"defaults\": {\"quality-check\": {\"template\": \"qc-code\", \"role\": \"reviewer\"}}}");
            var fromGroup = json("create", "--body", "{\"title\": \"Ship\", \"group\": \"g\", \"role\": \"coder\"}");
            assertEquals(Map.of("template", "qc-code", "role", "reviewer", "always", false),
                    fromGroup.get("quality-check"));
            var own = json("create", "--body", "{\"title\": \"Build\", \"group\": \"g\", \"role\": \"coder\", "
                    + "\"quality-check\": {\"template\": \"qc-doc\", \"always\": true}}");
            assertEquals(Map.of("template", "qc-doc", "role", "reviewer", "always", true), own.get("quality-check"));
            assertTrue(file("T-0002").contains("role: reviewer"), file("T-0002"));
        }

        @Test
        void aGroupDefaultWithoutTemplateNeedsOneFromTheTask() {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", "
                    + "\"defaults\": {\"quality-check\": {\"always\": true}}}");
            refused(5, "create", "--title", "Ship", "--group", "g");
            var task = json("create", "--title", "Build", "--group", "g", "--quality-check.template", "qc");
            assertEquals(Map.of("template", "qc", "always", true), task.get("quality-check"));
        }

        @Test
        void aGroupDefaultIsABlock() {
            refused(5, "group", "create", "--body",
                    "{\"key\": \"g\", \"title\": \"G\", \"defaults\": {\"quality-check\": \"none\"}}");
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\"}");
            refused(5, "group", "update", "g", "--revision", "1", "--body",
                    "{\"defaults\": {\"quality-check\": \"none\"}}");
        }

        @Test
        void commandUpdateAndCallableTasksAndSetsRefuseIt() {
            refused(5, "create", "--body", "{\"title\": \"Run\", \"command\": \"echo hi\", " + QC + "}");
            refused(5, "create", "--body",
                    "{\"title\": \"Run\", \"command\": \"echo hi\", \"callable\": true, " + QC + "}");
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            refused(5, "create", "--body", "{\"title\": \"Refresh\", \"update\": \"S-0001\", " + QC + "}");
            refused(5, "create", "--body", "{\"type\": \"set\", \"title\": \"More\", "
                    + "\"generator\": {\"template\": \"a\"}, " + QC + "}");
        }

        @Test
        void aCommandTaskTakesNoneFromItsGroup() {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", "
                    + "\"defaults\": {\"quality-check\": {\"template\": \"qc\"}}}");
            var task = json("create", "--body", "{\"title\": \"Lint\", \"group\": \"g\", \"command\": \"true\"}");
            assertFalse(task.containsKey("quality-check"));
        }
    }

    @Nested
    class Loops {

        @Test
        void anInstanceTaskTakesItsLoopsBlock() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            var loop = json("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", "
                    + "\"for-each\": {\"set\": \"S-0001\"}, \"quality-check\": {\"template\": \"qc\", "
                    + "\"always\": true}, \"do\": [{\"title\": \"One\", \"role\": \"coder\"}, "
                    + "{\"title\": \"Lint\", \"command\": \"true\"}]}");
            assertEquals(Map.of("template", "qc", "always", true), loop.get("quality-check"));
            ok("next");
            assertEquals(Map.of("template", "qc", "role", "coder", "always", true),
                    json("show", "T-0001").get("quality-check"));
            assertFalse(json("show", "T-0002").containsKey("quality-check"), "a Command step takes none");
        }

        @Test
        void aLoopsBlockNeedsATemplate() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            refused(5, "create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", "
                    + "\"for-each\": {\"set\": \"S-0001\"}, \"quality-check\": {\"always\": true}, "
                    + "\"do\": [{\"title\": \"One\"}]}");
        }

        @Test
        void aLoopStepTakesNoBlockOfItsOwn() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            String stderr = refused(5, "create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", "
                    + "\"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"title\": \"One\", " + QC + "}]}");
            assertTrue(stderr.contains("takes its Loop's quality-check"), stderr);
        }
    }

    @Nested
    class OnUpdate {

        @Test
        void theBlockIsMergedOverTheTasksAndAnOpenTaskStaysOpen() throws IOException {
            ok("create", "--no-preflight", "--body", "{\"title\": \"Build\", \"role\": \"coder\", " + QC + "}");
            var task = json("update", "T-0001", "--revision", "1", "--body",
                    "{\"quality-check\": {\"always\": true}}");
            assertEquals("open", task.get("status"));
            assertEquals(Map.of("template", "qc", "role", "coder", "always", true), task.get("quality-check"));
            assertTrue(file("T-0001").contains("always: true"), file("T-0001"));
        }

        @Test
        void itTurnsTheQualityCheckOnAndNullRemovesIt() throws IOException {
            ok("create", "--no-preflight", "--title", "Build");
            var on = json("update", "T-0001", "--revision", "1", "--body", "{" + QC + "}");
            assertEquals("open", on.get("status"));
            assertEquals(Map.of("template", "qc", "always", false), on.get("quality-check"));
            var off = json("update", "T-0001", "--revision", "2", "--body", "{\"quality-check\": null}");
            assertFalse(off.containsKey("quality-check"));
            assertFalse(file("T-0001").contains("quality-check:"), file("T-0001"));
        }

        @Test
        void aBlockLeftWithoutTemplateIsRefused() {
            ok("create", "--no-preflight", "--title", "Build");
            refused(5, "update", "T-0001", "--revision", "1", "--body", "{\"quality-check\": {\"always\": true}}");
        }

        @Test
        void aBlockThatIsNoObjectIsAUsageError() {
            ok("create", "--no-preflight", "--title", "Build");
            refused(2, "update", "T-0001", "--revision", "1", "--body", "{\"quality-check\": \"none\"}");
        }

        @Test
        void onlyWhileOpenOrADraft() {
            ok("create", "--no-preflight", "--title", "Build");
            ok("start", "T-0001", "--revision", "1");
            refused(5, "update", "T-0001", "--revision", revision("T-0001"), "--body", "{" + QC + "}");
        }

        @Test
        void aPendingQualityCheckKeepsItsBlock() throws IOException {
            pendingQualityCheck();
            String stderr = refused(5, "update", "T-0001", "--revision", revision("T-0001"), "--body",
                    "{\"quality-check\": null}");
            assertTrue(stderr.contains("can be removed once the check has run"), stderr);
            assertTrue(file("T-0001").contains("quality-check:\n  template: qc\n"), file("T-0001"));
            var merged = json("update", "T-0001", "--revision", revision("T-0001"), "--body",
                    "{\"quality-check\": {\"always\": true}}");
            assertEquals("quality-check", merged.get("stage"));
            assertEquals(Map.of("template", "qc", "always", true), merged.get("quality-check"));
        }

        @Test
        void theHelpNamesTheRefusal() {
            String help = ok("update", "--help").stdout();
            assertTrue(help.contains("not while a Quality check is pending"), help);
        }

        @Test
        void aCommandTaskRefusesIt() {
            ok("create", "--body", "{\"title\": \"Lint\", \"command\": \"true\"}");
            refused(5, "update", "T-0001", "--revision", "1", "--body", "{" + QC + "}");
        }

        @Test
        void refineDoesNotChangeIt() {
            ok("create", "--title", "Build", "--role", "coder");
            cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
            ok("start", "T-0001", "--revision", "1");
            refused(2, "refine", "T-0001", "--revision", revision("T-0001"), "--body", "{" + QC + "}");
        }
    }

    @Nested
    class TheAlwaysOfThePreflight {

        @Test
        void itDefaultsToFalseAndIsStoredWhenSet() throws IOException {
            assertEquals(Map.of("template", "preflight-task", "approve", "human", "always", false),
                    json("create", "--title", "Build").get("preflight"));
            var set = json("create", "--body", "{\"title\": \"Ship\", \"preflight\": {\"always\": true}}");
            assertEquals(Map.of("template", "preflight-task", "approve", "human", "always", true),
                    set.get("preflight"));
            assertTrue(file("T-0002").contains("always: true"), file("T-0002"));
        }

        @Test
        void updateSetsIt() {
            ok("create", "--title", "Build");
            var task = json("update", "T-0001", "--revision", "1", "--preflight.always");
            assertEquals(Map.of("template", "preflight-task", "approve", "human", "always", true),
                    task.get("preflight"));
        }

        @Test
        void aGroupsDefaultsSetIt() {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", "
                    + "\"defaults\": {\"preflight\": {\"always\": true}}}");
            var task = json("create", "--title", "Build", "--group", "g");
            assertEquals(Map.of("template", "preflight-task", "approve", "human", "always", true),
                    task.get("preflight"));
        }

        @Test
        void aLoopsBlockSetsItOnItsInstanceTasks() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            ok("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"}, "
                    + "\"preflight\": {\"always\": true}, \"do\": [{\"title\": \"One\"}]}");
            ok("next");
            assertEquals(Map.of("template", "preflight-task", "approve", "human", "always", true),
                    json("show", "T-0001").get("preflight"));
        }
    }

    @Nested
    class Lint {

        @Test
        void aPendingQualityCheckWithoutABlockIsAnErrorThatStays() throws IOException {
            pendingQualityCheck();
            Path path;
            try (var files = Files.list(ws.resolve("tasks"))) {
                path = files.filter(p -> p.getFileName().toString().startsWith("T-0001-")).findFirst().orElseThrow();
            }
            String content = Files.readString(path);
            assertTrue(content.contains("quality-check:\n  template: qc\n"), content);
            Files.writeString(path, content.replace("quality-check:\n  template: qc\n", ""));
            var lint = cli.run("at-task", "lint", "--format", "md");
            assertEquals(5, lint.exit(), lint.stderr() + lint.stdout());
            assertTrue(lint.stdout().contains("stores stage quality-check without a quality-check block"),
                    lint.stdout());
            ok("update", "T-0001", "--revision", revision("T-0001"), "--description", "Build it.");
            assertTrue(file("T-0001").contains("stage: quality-check"), "a write does not repair it");
            assertEquals(5, cli.run("at-task", "lint").exit());
            ok("update", "T-0001", "--revision", revision("T-0001"), "--body", "{" + QC + "}");
            assertEquals(0, cli.run("at-task", "lint").exit(), "a block again is the repair");
            assertEquals("quality-check", json("show", "T-0001").get("stage"));
        }
    }

    @Nested
    class TheStagesColumn {

        @Test
        void listShowsPQAndBoth() {
            ok("create", "--title", "Preflight only");
            ok("create", "--body", "{\"title\": \"Both\", " + QC + "}");
            ok("create", "--no-preflight", "--body", "{\"title\": \"Check only\", " + QC + "}");
            ok("create", "--no-preflight", "--title", "Neither");
            String md = ok("list", "--format", "md").stdout();
            assertTrue(md.contains("| P      | co-work/config | Preflight only"), md);
            assertTrue(md.contains("| PQ     | co-work/config | Both"), md);
            assertTrue(md.contains("| Q      | co-work/config | Check only"), md);
            assertTrue(md.contains("|        | co-work/config | Neither"), md);
        }

        @Test
        void listHelpExplainsTheLetters() {
            String help = ok("list", "--help").stdout();
            assertTrue(help.contains("Q for one with a Quality check"), help);
        }
    }
}
