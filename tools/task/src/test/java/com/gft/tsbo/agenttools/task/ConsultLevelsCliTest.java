package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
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
 * The Consult Levels (Drafts and Consult Levels item 7): the field {@code consult} with its built-in values, from a
 * Group's defaults and a Loop, refused where decided, changed by {@code update} and never by {@code refine}, and
 * shown resolved with {@code when} rendered. No {@code consult} command yet.
 */
class ConsultLevelsCliTest {

    private static final Map<String, Object> BUILT_IN = Map.of(
            "preflight", Map.of("level", "tentative", "when", List.of()),
            "execute", Map.of("level", "forbidden", "when", List.of()));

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

    private static Map<String, Object> levels(String preflight, List<String> preflightWhen, String execute,
            List<String> executeWhen) {
        return Map.of("preflight", Map.of("level", preflight, "when", preflightWhen),
                "execute", Map.of("level", execute, "when", executeWhen));
    }

    @Nested
    class OnCreate {

        @Test
        void aTaskWithAPromptHasTheBuiltInLevelsWithoutStoringThem() throws IOException {
            assertEquals(BUILT_IN, json("create", "--title", "Build").get("consult"));
            assertEquals(BUILT_IN, json("create", "--no-preflight", "--title", "Ship").get("consult"),
                    "with or without a Preflight block");
            assertFalse(file("T-0001").contains("consult"), file("T-0001"));
        }

        @Test
        void aCommandTaskHasNone() {
            assertFalse(json("create", "--body", "{\"title\": \"Lint\", \"command\": \"true\"}")
                    .containsKey("consult"));
        }

        @Test
        void itsOwnBlockIsStoredAndShownOverTheBuiltInValues() throws IOException {
            var task = json("create", "--body", "{\"title\": \"Build\", \"consult\": {\"execute\": "
                    + "{\"level\": \"allowed\", \"when\": [\"the schema changes\"]}}}");
            assertEquals(levels("tentative", List.of(), "allowed", List.of("the schema changes")),
                    task.get("consult"));
            assertTrue(file("T-0001").contains("consult:\n  execute:\n    level: allowed\n"), file("T-0001"));
            assertFalse(file("T-0001").contains("preflight:\n    level"), file("T-0001"));
        }

        @Test
        void theFlagsSetIt() {
            var task = json("create", "--title", "Build", "--consult.preflight.level", "required");
            assertEquals(levels("required", List.of(), "forbidden", List.of()), task.get("consult"));
        }

        @Test
        void theTaskWinsStageByStageAndFieldByFieldOverItsGroup() throws IOException {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", \"defaults\": {\"consult\": "
                    + "{\"preflight\": {\"level\": \"allowed\", \"when\": [\"a\"]}, "
                    + "\"execute\": {\"level\": \"required\"}}}}");
            assertEquals(levels("allowed", List.of("a"), "required", List.of()),
                    json("create", "--title", "Plain", "--group", "g").get("consult"));
            var own = json("create", "--body", "{\"title\": \"Own\", \"group\": \"g\", \"consult\": "
                    + "{\"preflight\": {\"level\": \"tentative\"}, \"execute\": {\"when\": [\"b\"]}}}");
            assertEquals(levels("tentative", List.of("a"), "required", List.of("b")), own.get("consult"));
            var replaced = json("create", "--body", "{\"title\": \"Replaced\", \"group\": \"g\", \"consult\": "
                    + "{\"preflight\": {\"when\": [\"c\"]}}}");
            assertEquals(levels("allowed", List.of("c"), "required", List.of()), replaced.get("consult"),
                    "a when replaces the Group's list");
            assertTrue(file("T-0002").contains("level: required"), "the merged block is stored");
        }

        @Test
        void aCommandOrUpdateTaskTakesNoneFromItsGroup() throws IOException {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", "
                    + "\"defaults\": {\"consult\": {\"execute\": {\"level\": \"allowed\"}}}}");
            assertFalse(json("create", "--body", "{\"title\": \"Lint\", \"group\": \"g\", \"command\": \"true\"}")
                    .containsKey("consult"));
            assertFalse(file("T-0001").contains("consult"), file("T-0001"));
        }

        @Test
        void anUnknownLevelStageOrFieldIsRefused() {
            assertTrue(refused(5, "create", "--body", "{\"title\": \"Build\", \"consult\": "
                    + "{\"execute\": {\"level\": \"sometimes\"}}}").contains("must be one of"));
            assertTrue(refused(5, "create", "--body", "{\"title\": \"Build\", \"consult\": "
                    + "{\"quality-check\": {\"level\": \"allowed\"}}}").contains("no Stage 'quality-check'"));
            assertTrue(refused(5, "create", "--body", "{\"title\": \"Build\", \"consult\": "
                    + "{\"execute\": {\"limit\": 3}}}").contains("no field 'limit'"));
            assertTrue(refused(5, "create", "--title", "Build", "--consult.execute.level", "often")
                    .contains("must be one of"));
        }

        @Test
        void setsCommandUpdateAndCallableTasksRefuseIt() {
            String consult = "\"consult\": {\"execute\": {\"level\": \"allowed\"}}";
            refused(5, "create", "--body", "{\"title\": \"Run\", \"command\": \"echo hi\", " + consult + "}");
            refused(5, "create", "--body",
                    "{\"title\": \"Run\", \"command\": \"echo hi\", \"callable\": true, " + consult + "}");
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            refused(5, "create", "--body", "{\"title\": \"Refresh\", \"update\": \"S-0001\", " + consult + "}");
            refused(5, "create", "--body", "{\"type\": \"set\", \"title\": \"More\", "
                    + "\"generator\": {\"template\": \"a\"}, " + consult + "}");
        }

        @Test
        void aGroupDefaultIsAValidBlock() {
            refused(5, "group", "create", "--body",
                    "{\"key\": \"g\", \"title\": \"G\", \"defaults\": {\"consult\": \"allowed\"}}");
            refused(5, "group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", "
                    + "\"defaults\": {\"consult\": {\"execute\": {\"level\": \"never\"}}}}");
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\"}");
            refused(5, "group", "update", "g", "--revision", "1", "--body",
                    "{\"defaults\": {\"consult\": {\"quality-check\": {}}}}");
        }
    }

    @Nested
    class Rendering {

        @Test
        void theWhenSentencesAreRenderedAndStoredAsWritten() throws IOException {
            var task = json("create", "--body", "{\"title\": \"Build\", \"vars\": {\"area\": \"schema\"}, "
                    + "\"consult\": {\"execute\": {\"level\": \"tentative\", "
                    + "\"when\": [\"the {{ .vars.area }} changes\"]}}}");
            assertEquals(levels("tentative", List.of(), "tentative", List.of("the schema changes")),
                    task.get("consult"));
            assertTrue(file("T-0001").contains("the {{ .vars.area }} changes"), file("T-0001"));
        }

        @Test
        void renderFalseLeavesThemAsWritten() {
            var task = json("create", "--body", "{\"title\": \"Build\", \"render\": false, "
                    + "\"consult\": {\"execute\": {\"when\": [\"the {{ .vars.area }} changes\"]}}}");
            assertEquals(levels("tentative", List.of(), "forbidden", List.of("the {{ .vars.area }} changes")),
                    task.get("consult"));
        }

        @Test
        void showInMarkdownListsTheLevels() {
            ok("create", "--body", "{\"title\": \"Build\", \"consult\": {\"execute\": {\"level\": \"allowed\", "
                    + "\"when\": [\"the schema changes\"]}}}");
            String md = ok("show", "T-0001", "--format", "md").stdout();
            assertTrue(md.contains("consult"), md);
            assertTrue(md.contains("allowed"), md);
            assertTrue(md.contains("the schema changes"), md);
        }
    }

    @Nested
    class Loops {

        @Test
        void anInstanceTaskTakesItsLoopsBlockAndTheLoopShowsItAsSet() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            json("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", "
                    + "\"for-each\": {\"set\": \"S-0001\"}, \"consult\": {\"execute\": {\"level\": \"required\"}}, "
                    + "\"do\": [{\"title\": \"One\", \"role\": \"coder\"}, {\"title\": \"Lint\", \"command\": \"true\"}]}");
            assertEquals(Map.of("execute", Map.of("level", "required")), json("show", "L-0001").get("consult"));
            ok("next");
            assertEquals(levels("tentative", List.of(), "required", List.of()),
                    json("show", "T-0001").get("consult"));
            assertFalse(json("show", "T-0002").containsKey("consult"), "a Command step takes none");
        }

        @Test
        void aLoopsBlockIsChecked() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            refused(5, "create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", "
                    + "\"for-each\": {\"set\": \"S-0001\"}, \"consult\": {\"execute\": {\"level\": \"maybe\"}}, "
                    + "\"do\": [{\"title\": \"One\"}]}");
        }

        @Test
        void aLoopStepTakesNoBlockOfItsOwn() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            String stderr = refused(5, "create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", "
                    + "\"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"title\": \"One\", "
                    + "\"consult\": {\"execute\": {\"level\": \"allowed\"}}}]}");
            assertTrue(stderr.contains("takes its Loop's consult"), stderr);
        }
    }

    @Nested
    class OnUpdate {

        @Test
        void theBlockIsMergedOverTheTasksAndAnOpenTaskStaysOpen() throws IOException {
            ok("create", "--no-preflight", "--body", "{\"title\": \"Build\", \"consult\": "
                    + "{\"execute\": {\"level\": \"allowed\", \"when\": [\"a\"]}}}");
            var task = json("update", "T-0001", "--revision", "1", "--body",
                    "{\"consult\": {\"execute\": {\"level\": \"tentative\"}, \"preflight\": {\"level\": \"forbidden\"}}}");
            assertEquals("open", task.get("status"));
            assertEquals(levels("forbidden", List.of(), "tentative", List.of("a")), task.get("consult"));
            assertTrue(file("T-0001").contains("level: tentative"), file("T-0001"));
        }

        @Test
        void nullRemovesTheTasksOwn() throws IOException {
            ok("create", "--no-preflight", "--body", "{\"title\": \"Build\", \"consult\": "
                    + "{\"execute\": {\"level\": \"allowed\"}}}");
            var task = json("update", "T-0001", "--revision", "1", "--body", "{\"consult\": null}");
            assertEquals(BUILT_IN, task.get("consult"));
            assertFalse(file("T-0001").contains("consult:"), file("T-0001"));
        }

        @Test
        void aDraftStaysADraft() {
            ok("create", "--title", "Build");
            var task = json("update", "T-0001", "--revision", "1", "--body",
                    "{\"consult\": {\"execute\": {\"level\": \"allowed\"}}}");
            assertEquals("draft", task.get("status"));
            assertEquals(levels("tentative", List.of(), "allowed", List.of()), task.get("consult"));
        }

        @Test
        void anUnknownLevelIsRefused() {
            ok("create", "--no-preflight", "--title", "Build");
            refused(5, "update", "T-0001", "--revision", "1", "--body",
                    "{\"consult\": {\"execute\": {\"level\": \"always\"}}}");
        }

        @Test
        void onlyWhileOpenOrADraft() {
            ok("create", "--no-preflight", "--title", "Build");
            ok("start", "T-0001", "--revision", "1");
            refused(5, "update", "T-0001", "--revision", revision("T-0001"), "--body",
                    "{\"consult\": {\"execute\": {\"level\": \"allowed\"}}}");
        }

        @Test
        void aCommandTaskRefusesIt() {
            ok("create", "--body", "{\"title\": \"Lint\", \"command\": \"true\"}");
            refused(5, "update", "T-0001", "--revision", "1", "--body",
                    "{\"consult\": {\"execute\": {\"level\": \"allowed\"}}}");
        }

        @Test
        void refineCannotChangeIt() {
            ok("create", "--title", "Build", "--role", "coder");
            cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
            ok("start", "T-0001", "--revision", "1");
            String stderr = refused(5, "refine", "T-0001", "--revision", revision("T-0001"), "--body",
                    "{\"consult\": {\"execute\": {\"level\": \"allowed\"}}}");
            assertTrue(stderr.contains("Consult Levels"), stderr);
        }
    }
}
