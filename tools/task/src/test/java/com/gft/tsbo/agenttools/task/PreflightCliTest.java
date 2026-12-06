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
 * The Preflight block and its Run (Enforcing Preflight and ticket waits in at-task items 1 to 3, 7 and 10, Preflight
 * and Quality check items 2 to 4, 6 and 9, The Preflight in P3): the block and how it resolves,
 * the human's omission, handing a draft out for its Preflight, {@code refine}, the end of a Preflight Run, the
 * command {@code preflight} and the Stage in {@code list}.
 */
class PreflightCliTest {

    private static final String BLOCK = "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}}";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        asHuman();
    }

    private void asHuman() {
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
    }

    private void asAgent() {
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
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

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    private String lastHistory(String handle) {
        var history = (List<?>) json("show", handle).get("history");
        return String.valueOf(history.get(history.size() - 1));
    }

    private String file(String handle) throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return Files.readString(files.filter(p -> p.getFileName().toString().startsWith(handle + "-"))
                    .findFirst().orElseThrow());
        }
    }

    /** Creates T-0001 with a Preflight block, starts its Preflight Run and returns its revision. */
    private String inPreflight(String body) {
        ok("create", "--body", body);
        ok("start", "T-0001", "--revision", "1");
        return revision("T-0001");
    }

    @Nested
    class TheBlock {

        @Test
        void aTaskWithABlockIsADraftWithStagePreflightAndTheResolvedBlock() throws IOException {
            var task = json("create", "--body", BLOCK);
            assertEquals("draft", task.get("status"));
            assertEquals("preflight", task.get("stage"));
            assertEquals("ready", task.get("state"));
            assertEquals(Map.of("template", "preflight-task", "role", "coder", "approve", "human", "always", false),
                    task.get("preflight"));
            assertTrue(file("T-0001").contains("preflight: {}"), file("T-0001"));
        }

        @Test
        void aTaskWithoutABlockHasTheDefaultPreflight() throws IOException {
            var task = json("create", "--title", "Build");
            assertEquals("draft", task.get("status"));
            assertEquals("preflight", task.get("stage"));
            assertEquals(Map.of("template", "preflight-task", "approve", "human", "always", false), task.get("preflight"));
            assertFalse(file("T-0001").contains("preflight:"), file("T-0001"));
        }

        @Test
        void aCommandTaskHasNoDefaultPreflight() {
            var task = json("create", "--body", "{\"title\": \"Lint\", \"command\": \"true\"}");
            assertEquals("open", task.get("status"));
            assertFalse(task.containsKey("preflight"));
            assertEquals("execute", task.get("stage"));
        }

        @Test
        void theTaskWinsFieldByFieldOverItsGroupThenTheBuiltInValues() throws IOException {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", "
                    + "\"defaults\": {\"preflight\": {\"approve\": \"agent\", \"role\": \"meta\"}}}");
            var task = json("create", "--body", "{\"title\": \"Build\", \"group\": \"g\", \"role\": \"coder\", "
                    + "\"preflight\": {\"role\": \"analyst\"}}");
            assertEquals("draft", task.get("status"));
            assertEquals(Map.of("template", "preflight-task", "role", "analyst", "approve", "agent", "always", false),
                    task.get("preflight"));
            var fromGroup = json("create", "--body", "{\"title\": \"Ship\", \"group\": \"g\", \"role\": \"coder\"}");
            assertEquals("draft", fromGroup.get("status"));
            assertEquals(Map.of("template", "preflight-task", "role", "meta", "approve", "agent", "always", false),
                    fromGroup.get("preflight"));
            assertTrue(file("T-0002").contains("approve: agent"), file("T-0002"));
        }

        @Test
        void aGroupNeverOmitsIt() {
            refused(5, "group", "create", "--body",
                    "{\"key\": \"g\", \"title\": \"G\", \"defaults\": {\"preflight\": \"none\"}}");
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\"}");
            refused(5, "group", "update", "g", "--revision", "1", "--body",
                    "{\"defaults\": {\"preflight\": \"none\"}}");
        }

        @Test
        void commandUpdateAndCallableTasksAndSetsRefuseIt() {
            refused(5, "create", "--body", "{\"title\": \"Run\", \"command\": \"echo hi\", \"preflight\": {}}");
            refused(5, "create", "--body",
                    "{\"title\": \"Run\", \"command\": \"echo hi\", \"callable\": true, \"preflight\": {}}");
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            refused(5, "create", "--body", "{\"title\": \"Refresh\", \"update\": \"S-0001\", \"preflight\": {}}");
            refused(5, "create", "--body", "{\"type\": \"set\", \"title\": \"More\", "
                    + "\"generator\": {\"template\": \"a\"}, \"preflight\": {}}");
        }

        @Test
        void anUnknownFieldOfTheBlockIsAUsageError() {
            refused(2, "create", "--body", "{\"title\": \"Build\", \"preflight\": {\"bogus\": true}}");
        }

        @Test
        void anInstanceTaskTakesItsLoopsBlock() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            ok("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"}, "
                    + "\"preflight\": {\"approve\": \"agent\"}, \"do\": [{\"title\": \"One\", \"role\": \"coder\"}]}");
            var next = json("next");
            assertEquals("T-0001", next.get("handle"));
            var instance = json("show", "T-0001");
            assertEquals("draft", instance.get("status"));
            assertEquals("preflight", instance.get("stage"));
            assertEquals(Map.of("template", "preflight-task", "role", "coder", "approve", "agent", "always", false),
                    instance.get("preflight"));
        }

        @Test
        void aLoopStepTakesNoBlockOfItsOwn() {
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            refused(5, "create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", "
                    + "\"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"title\": \"One\", \"preflight\": {}}]}");
        }
    }

    @Nested
    class Omitting {

        @Test
        void noPreflightWinsOverTheTasksAndTheGroupsBlock() throws IOException {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", \"defaults\": {\"preflight\": {}}}");
            var own = json("create", "--no-preflight", "--body", BLOCK);
            assertEquals("open", own.get("status"));
            assertEquals("none", own.get("preflight"));
            var group = json("create", "--no-preflight", "--title", "Ship", "--group", "g");
            assertEquals("open", group.get("status"));
            assertEquals("none", group.get("preflight"));
            assertTrue(file("T-0002").contains("preflight: none"), file("T-0002"));
        }

        @Test
        void withDraftItIsADraftWithoutAPreflightThatApproveReleases() {
            var task = json("create", "--no-preflight", "--draft", "--title", "Build");
            assertEquals("draft", task.get("status"));
            assertEquals("draft", task.get("state"));
            assertEquals("open", json("approve", "T-0001", "--revision", "1").get("status"));
        }

        @Test
        void onlyTheHumanOmitsIt() {
            asAgent();
            refused(5, "create", "--no-preflight", "--title", "Build");
            asHuman();
            ok("create", "--title", "Build");
            asAgent();
            refused(5, "update", "T-0001", "--revision", "1", "--preflight", "none");
            assertEquals(Map.of("template", "preflight-task", "approve", "human", "always", false),
                    json("show", "T-0001").get("preflight"));
        }

        @Test
        void updateTurnsTheBlockOnAndAnOpenTaskBecomesADraft() {
            ok("create", "--title", "Build");
            var task = json("update", "T-0001", "--revision", "1", "--body", "{\"preflight\": {\"approve\": \"agent\"}}");
            assertEquals("draft", task.get("status"));
            assertEquals("preflight", task.get("stage"));
            assertEquals("ready", task.get("state"));
            assertEquals("agent", ((Map<?, ?>) task.get("preflight")).get("approve"));
        }

        @Test
        void updateMergesTheBlockFieldByField() {
            ok("create", "--body", "{\"title\": \"Build\", \"preflight\": {\"approve\": \"agent\"}}");
            var task = json("update", "T-0001", "--revision", "1", "--body", "{\"preflight\": {\"role\": \"meta\"}}");
            assertEquals(Map.of("template", "preflight-task", "role", "meta", "approve", "agent", "always", false),
                    task.get("preflight"));
        }

        @Test
        void updateTurnsItOffAndADraftStaysForTheHuman() {
            ok("create", "--body", BLOCK);
            var task = json("update", "T-0001", "--revision", "1", "--preflight", "none");
            assertEquals("draft", task.get("status"));
            assertEquals("draft", task.get("state"));
            assertEquals("none", task.get("preflight"));
            assertTrue(lastHistory("T-0001").contains("update content {preflight}"), lastHistory("T-0001"));
            var turnedOn = json("update", "T-0001", "--revision", "2", "--body", "{\"preflight\": {}}");
            assertEquals("ready", turnedOn.get("state"));
        }

        @Test
        void theBlockChangesOnlyWhileOpenOrADraft() {
            inPreflight(BLOCK);
            refused(5, "update", "T-0001", "--revision", revision("T-0001"), "--preflight", "none");
            refused(5, "update", "T-0001", "--revision", revision("T-0001"), "--body", "{\"preflight\": {}}");
        }
    }

    @Nested
    class HandingOut {

        @Test
        void nextHandsOutADraftWithAPreflightAndStartStartsThePreflightRun() {
            ok("create", "--body", BLOCK);
            assertEquals("T-0001", json("next").get("handle"));
            var task = json("next", "--claim");
            assertEquals("in-progress", task.get("status"));
            assertEquals("preflight", task.get("stage"));
            assertTrue(lastHistory("T-0001").contains("[draft → in-progress] start lifecycle"),
                    lastHistory("T-0001"));
        }

        @Test
        void aDraftWithAPreflightWaitsLikeAnOpenTaskAndIsNotListedForTheHuman() {
            ok("create", "--draft", "--no-preflight", "--title", "Build");
            ok("create", "--body", "{\"title\": \"Ship\", \"preflight\": {}, \"depends-on\": [\"T-0001\"]}");
            assertEquals("waiting", json("show", "T-0002").get("state"));
            var run = cli.run("at-task", "next");
            assertEquals(10, run.exit(), run.stderr());
            var data = (Map<?, ?>) run.events().get(0).get("data");
            assertEquals(List.of(Map.of("task", "T-0001", "kind", "draft", "reason",
                    "a draft without a Preflight: detail it, then release it with approve")),
                    data.get("waiting-for-human"));
        }

        @Test
        void approveRefusesADraftThatHasAPreflight() {
            ok("create", "--body", BLOCK);
            var problem = refused(5, "approve", "T-0001", "--revision", "1");
            assertTrue(problem.contains("Preflight"), problem);
        }

        @Test
        void approveIsTheHumansOnly() {
            ok("create", "--draft", "--title", "Build");
            asAgent();
            refused(5, "approve", "T-0001", "--revision", "1");
        }
    }

    @Nested
    class Refine {

        @Test
        void refineChangesTheFourFieldsDuringThePreflightRun() {
            String rev = inPreflight(BLOCK);
            asAgent();
            var task = json("refine", "T-0001", "--revision", rev, "--body", "{\"description\": \"Build it well.\", "
                    + "\"outputs\": [{\"path\": \"out.txt\"}], \"vars\": {\"lang\": \"java\"}, "
                    + "\"inputs\": [{\"glob\": \"*.md\", \"name\": \"docs\"}]}");
            assertEquals("Build it well.", String.valueOf(task.get("description")).strip());
            assertEquals(List.of(Map.of("path", "out.txt")), task.get("outputs"));
            assertEquals("in-progress", task.get("status"));
            assertTrue(lastHistory("T-0001").contains(
                    "agent:coder refine content {description, outputs, vars, inputs} — refined"),
                    lastHistory("T-0001"));
        }

        @Test
        void refineIsRefusedOutsideAPreflightRun() {
            ok("create", "--body", BLOCK);
            refused(5, "refine", "T-0001", "--revision", "1", "--description", "x");
            ok("create", "--no-preflight", "--title", "Ship");
            ok("start", "T-0002", "--revision", "1");
            refused(5, "refine", "T-0002", "--revision", revision("T-0002"), "--description", "x");
        }

        @Test
        void refineTakesNoOtherField() {
            String rev = inPreflight(BLOCK);
            refused(2, "refine", "T-0001", "--revision", rev, "--body", "{\"title\": \"Other\"}");
            refused(2, "refine", "T-0001", "--revision", rev, "--body", "{\"preflight\": \"none\"}");
        }

        @Test
        void aRefineThatChangesNothingWritesNothing() {
            String rev = inPreflight("{\"title\": \"Build\", \"description\": \"Same.\", \"preflight\": {}}");
            var task = json("refine", "T-0001", "--revision", rev, "--description", "Same.");
            assertEquals(Long.parseLong(rev), task.get("revision"));
            ok("finish", "T-0001");
            assertEquals("open", json("show", "T-0001").get("status"));
        }

        @Test
        void refineIsAnAgentCommand() {
            var help = ok("refine", "--help").stdout();
            assertTrue(help.contains("--revision") && help.contains("--description"), help);
        }
    }

    @Nested
    class TheEnd {

        @Test
        void aPreflightThatChangedNothingGoesToOpenWithStageExecuteWithoutCheckingOutputs() {
            inPreflight("{\"title\": \"Build\", \"preflight\": {}, \"outputs\": [{\"path\": \"out.txt\"}]}");
            var task = json("finish", "T-0001", "--summary", "nothing to refine");
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
            assertEquals("ready", task.get("state"));
            assertTrue(lastHistory("T-0001").contains("[in-progress → open] finish lifecycle"),
                    lastHistory("T-0001"));
            assertEquals("T-0001", json("next").get("handle"));
        }

        @Test
        void aRefinedTaskUnderApproveHumanAwaitsApprovalThenRunsItsExecute() throws IOException {
            String rev = inPreflight(BLOCK);
            ok("refine", "T-0001", "--revision", rev, "--description", "Sharper.");
            var task = json("finish", "T-0001");
            assertEquals("awaiting-approval", task.get("status"));
            var run = cli.run("at-task", "next");
            assertEquals(10, run.exit(), run.stderr());
            var approved = json("approve", "T-0001", "--revision", revision("T-0001"));
            assertEquals("open", approved.get("status"));
            assertEquals("execute", approved.get("stage"));
            ok("next", "--claim");
            Files.writeString(ws.resolve("out.txt"), "x");
            assertEquals("done", json("finish", "T-0001").get("status"));
        }

        @Test
        void aRefinedTaskUnderApproveAgentGoesStraightToOpen() {
            String rev = inPreflight("{\"title\": \"Build\", \"preflight\": {\"approve\": \"agent\"}}");
            ok("refine", "T-0001", "--revision", rev, "--description", "Sharper.");
            assertEquals("open", json("finish", "T-0001").get("status"));
        }

        @Test
        void aBlockerOrAReleaseDuringThePreflightReturnsTheTaskToDraft() {
            inPreflight(BLOCK);
            ok("blocker", "add", "T-0001", "--question", "Which tickets?");
            var blocked = json("show", "T-0001");
            assertEquals("draft", blocked.get("status"));
            assertEquals("preflight", blocked.get("stage"));
            ok("blocker", "resolve", "T-0001", "B1", "--answer", "None.");
            ok("start", "T-0001", "--revision", revision("T-0001"));
            ok("release", "T-0001", "--outcome", "failed");
            var released = json("show", "T-0001");
            assertEquals("draft", released.get("status"));
            assertEquals(1L, released.get("attempts"));
            ok("start", "T-0001", "--revision", revision("T-0001"));
            assertEquals(0L, json("finish", "T-0001").get("attempts"));
        }
    }

    @Nested
    class PreflightCommand {

        @BeforeEach
        void twoDoneTasks() {
            ok("create", "--body", "{\"title\": \"Build\", \"preflight\": {}}");
            ok("create", "--no-preflight", "--title", "Ship", "--depends-on", "T-0001");
            ok("next", "--claim");
            ok("finish", "T-0001");
            ok("next", "--claim");
            ok("finish", "T-0001");
            ok("next", "--claim");
            ok("finish", "T-0002");
        }

        @Test
        void onADoneTaskItGoesToDraftAndItsDependantsWaitAgain() {
            var task = json("preflight", "T-0001", "--revision", revision("T-0001"), "--reason", "code moved");
            assertEquals("draft", task.get("status"));
            assertEquals("preflight", task.get("stage"));
            assertTrue(lastHistory("T-0001").contains("[done → draft] preflight lifecycle — preflight: code moved"),
                    lastHistory("T-0001"));
            assertEquals("open", json("show", "T-0002").get("status"));
            assertEquals("waiting", json("show", "T-0002").get("state"));
            assertEquals("T-0001", json("next").get("handle"));
        }

        @Test
        void onAnOpenTaskItGoesToDraft() {
            ok("redo", "--entry", "T-0001");
            var task = json("preflight", "T-0001", "--revision", revision("T-0001"));
            assertEquals("draft", task.get("status"));
            assertTrue(lastHistory("T-0001").contains("[open → draft] preflight lifecycle — preflight"),
                    lastHistory("T-0001"));
        }

        @Test
        void itIsRefusedWithoutAPreflightOnOtherStatusesAndToAnAgent() {
            refused(5, "preflight", "T-0002", "--revision", revision("T-0002"));
            asAgent();
            refused(5, "preflight", "T-0001", "--revision", revision("T-0001"));
            asHuman();
            ok("preflight", "T-0001", "--revision", revision("T-0001"));
            refused(5, "preflight", "T-0001", "--revision", revision("T-0001"));
            ok("start", "T-0001", "--revision", revision("T-0001"));
            refused(5, "preflight", "T-0001", "--revision", revision("T-0001"));
        }
    }

    @Nested
    class Display {

        @Test
        void listShowsTheStageAfterTheStateAndTheColumnStages() {
            ok("create", "--body", BLOCK);
            ok("create", "--no-preflight", "--title", "Ship");
            ok("create", "--body", "{\"title\": \"Check\", \"preflight\": {}}");
            ok("start", "T-0003", "--revision", "1");
            var md = ok("list", "--format", "md").stdout();
            assertTrue(md.contains("stages"), md);
            assertTrue(md.contains("draft/ready · preflight"), md);
            assertTrue(md.contains("in-progress · preflight"), md);
            var lines = md.lines().filter(l -> l.contains("T-000")).toList();
            assertTrue(lines.get(0).matches(".*\\| P +\\|.*"), lines.toString());
            assertFalse(lines.get(1).matches(".*\\| P +\\|.*"), lines.toString());
        }

        @Test
        void listHelpExplainsTheStage() {
            var help = ok("list", "--help").stdout();
            assertTrue(help.contains("stages") && help.contains("· preflight"), help);
        }
    }
}
