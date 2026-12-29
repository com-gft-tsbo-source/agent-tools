package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** What the Interaction Mode decides: the mode of a Run, who approves, who reviews and whether a Run consults. */
class InteractionModeStepsCliTest {

    private static final String HUMAN = "human:tester";
    private static final String AGENT = "agent:coder";
    private static final String REVIEWER = "agent:reviewer";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private CliHarness doc;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        Files.writeString(ws.resolve("questions.md"), "Which one?\n");
        Files.writeString(ws.resolve("progress.md"), "Half done.\n");
        as(HUMAN, "group", "create", "--key", "a", "--title", "A");
    }

    private CliHarness.Run run(String author, String... args) {
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author);
        return cli.run("at-task", args);
    }

    private Map<String, Object> as(String author, String... args) {
        var run = run(author, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private String refused(String author, String... args) {
        var run = run(author, args);
        assertEquals(5, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.stderr();
    }

    private Map<String, Object> show() {
        return as(HUMAN, "show", "T-0001");
    }

    private String revision() {
        return String.valueOf(show().get("revision"));
    }

    /** T-0001 in Group a, with its Preflight. */
    private void task(String... args) {
        var all = new ArrayList<>(List.of("create", "--title", "One", "--group", "a"));
        all.addAll(List.of(args));
        as(HUMAN, all.toArray(String[]::new));
    }

    private void mode(String mode) {
        as(HUMAN, "workmode", "T-0001", mode, "--revision", revision());
    }

    private Map<String, Object> start() {
        return as(AGENT, "start", "T-0001", "--revision", revision());
    }

    private Map<String, Object> finish() {
        return as(AGENT, "finish", "T-0001");
    }

    /** A Preflight Run that changes the Task. */
    private Map<String, Object> preflight() {
        start();
        as(AGENT, "refine", "T-0001", "--revision", revision(), "--description", "Refined.");
        return finish();
    }

    private Map<String, Object> approve(String author) {
        return as(author, "approve", "T-0001", "--revision", revision());
    }

    private void refusedApprove() {
        assertTrue(refused(AGENT, "approve", "T-0001", "--revision", revision()).contains("Only a human approves"));
    }

    /** T-0001 from draft to in-review, approved by the human. */
    private void inReview() {
        preflight();
        approve(HUMAN);
        start();
        assertEquals("in-review", finish().get("status"));
    }

    private String report(String author, String verdict) {
        doc.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author);
        var run = doc.run("at-review", "create", "--task", "T-0001", "--verdict", verdict);
        assertEquals(0, run.exit(), run.stderr());
        return (String) run.jsonObject().get("handle");
    }

    /** Writes a Review Report and links it; the exit code of the submit. */
    private int review(String author, String verdict) {
        String report = report(author, verdict);
        return doc.run("at-review", "submit", report, "--revision", "1").exit();
    }

    private String consult() {
        return refused(AGENT, "consult", "T-0001", "--questions", "questions.md", "--progress", "progress.md");
    }

    @Nested
    class WithoutTheHuman {

        @ParameterizedTest
        @ValueSource(strings = {"automatic", "supported"})
        void anAgentTakesATaskFromDraftToDone(String mode) {
            task("--review", "human");
            mode(mode);

            assertEquals("awaiting-approval", preflight().get("status"));
            var approved = approve(AGENT);
            assertEquals("open", approved.get("status"));
            var history = (List<?>) approved.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1)).contains(AGENT), history.toString());
            start();
            assertEquals("in-review", finish().get("status"));
            assertEquals(0, review(REVIEWER, "approved"));

            assertEquals("done", show().get("status"));
            assertEquals("human", show().get("review"), "the stored value stays");
        }

        @Test
        void agentPlusHumanNeedsTheAgentOnly() {
            task("--review", "agent+human");
            mode("automatic");
            inReview();

            assertEquals(0, review(REVIEWER, "approved"));
            assertEquals("done", show().get("status"));
            assertEquals("agent+human", show().get("review"));
        }

        @Test
        void aHumanStillApprovesAndReviews() {
            task("--review", "human");
            mode("automatic");
            inReview();

            assertEquals(0, review(HUMAN, "approved"));
            assertEquals("done", show().get("status"));
        }

        @Test
        void reviewNoneStaysNone() {
            task("--review", "none");
            mode("automatic");
            preflight();
            approve(AGENT);
            start();

            assertEquals("done", finish().get("status"));
        }

        @Test
        void anAgentReleasesNoDraft() {
            task("--draft", "--no-preflight");
            mode("automatic");
            refusedApprove();
            assertEquals("open", approve(HUMAN).get("status"));
        }

        @Test
        void aPreflightThatChangedNothingNeedsNoApproval() {
            task();
            mode("automatic");
            start();
            assertEquals("open", finish().get("status"));
        }

        @Test
        void changesAboveTheReworkLimitRaiseABlocker() throws IOException {
            Files.writeString(ws.resolve(".agent-tools/config.yaml"), "task:\n  rework-limit: 0\n");
            task("--review", "human");
            mode("automatic");
            inReview();

            assertEquals(0, review(REVIEWER, "changes-requested"));
            assertEquals("open", show().get("status"));
            assertEquals("blocked", show().get("state"));
            assertEquals(1, ((List<?>) show().get("blockers")).size());
        }
    }

    @Nested
    class WithTheHuman {

        private void onlyTheHuman() {
            preflight();
            refusedApprove();
            approve(HUMAN);
            start();
            finish();
            assertEquals(5, review(REVIEWER, "approved"));
            assertEquals("in-review", show().get("status"));
        }

        @Test
        void coWorkRefusesTheAgent() {
            task("--review", "human");
            onlyTheHuman();
        }

        @ParameterizedTest
        @ValueSource(strings = {"group-detail", "group-review", "group-close"})
        void supportedRefusesTheAgentOnTheSpecialTasksOfAGroup(String type) {
            task("--review", "human", "--task-type", type);
            mode("supported");
            onlyTheHuman();
        }

        @Test
        void aRoadmapTaskRefusesTheAgentInEveryMode() {
            task("--review", "human", "--task-type", "roadmap");
            mode("automatic");
            onlyTheHuman();
        }

        @Test
        void automaticCoversTheSpecialTasksOfAGroup() {
            task("--task-type", "group-close");
            mode("automatic");
            preflight();
            assertEquals("open", approve(AGENT).get("status"));
        }

        @Test
        void coWorkLeavesStoredAgentValues() {
            task("--body", "{\"review\": \"agent\", \"preflight\": {\"approve\": \"agent\"}}");
            mode("co-work");

            assertEquals("open", preflight().get("status"));
            start();
            assertEquals("in-review", finish().get("status"));
            assertEquals(0, review(REVIEWER, "approved"));
            assertEquals("done", show().get("status"));
        }
    }

    @Nested
    class AModeThatChanges {

        @Test
        void duringARunReachesTheNextStepOnly() {
            task();
            assertNull(show().get("run-mode"));
            assertEquals("co-work", start().get("run-mode"));

            mode("automatic");

            assertEquals("co-work", show().get("run-mode"));
            assertEquals(Map.of("mode", "automatic", "source", "task", "human", false), show().get("interaction"));
            as(AGENT, "refine", "T-0001", "--revision", revision(), "--description", "Refined.");
            assertEquals("awaiting-approval", finish().get("status"));
            assertNull(show().get("run-mode"));
            assertEquals("open", approve(AGENT).get("status"));
            assertEquals("automatic", start().get("run-mode"));
        }

        @Test
        void whileATaskAwaitsApprovalDecidesWhoApproves() {
            task();
            preflight();
            refusedApprove();
            mode("automatic");
            mode("co-work");
            refusedApprove();
            mode("supported");
            assertEquals("open", approve(AGENT).get("status"));
        }

        @Test
        void whileATaskIsInReviewDecidesWhoReviews() {
            task("--review", "human");
            inReview();
            mode("automatic");
            assertEquals("in-review", show().get("status"), "workmode moves no Task");
            assertEquals(0, review(REVIEWER, "approved"));
            assertEquals("done", show().get("status"));
        }

        @Test
        void backToCoWorkInReviewNeedsTheHumanAgain() {
            task("--review", "human");
            mode("automatic");
            inReview();
            mode("co-work");
            assertEquals(5, review(REVIEWER, "approved"));
        }

        @Test
        void afterTheAgentsApprovalNeedsAnAgentsReportAnew() {
            task("--review", "agent+human");
            inReview();
            String first = report(REVIEWER, "approved");
            assertEquals(0, doc.run("at-review", "submit", first, "--revision", "1").exit());
            assertEquals("in-review", show().get("status"));

            mode("automatic");
            assertEquals("in-review", show().get("status"));
            assertEquals(4, run(REVIEWER, "review", "submit", "T-0001", "--report", first, "--revision", "2").exit(),
                    "its Pin is stale");

            assertEquals(0, review(REVIEWER, "approved"));
            assertEquals("done", show().get("status"));
        }
    }

    @Nested
    class TheModeOfARun {

        private String file() throws IOException {
            return Files.readString(ws.resolve("tasks/T-0001-one.md"));
        }

        private void running() throws IOException {
            assertEquals("automatic", start().get("run-mode"));
            assertTrue(file().contains("run-mode: automatic\n"), file());
        }

        private void gone() throws IOException {
            assertFalse(file().contains("run-mode:"), file());
        }

        @Test
        void isGoneHoweverTheRunEnds() throws IOException {
            task("--no-preflight", "--review", "human", "--body", "{\"outputs\": [{\"path\": \"out.txt\"}]}");
            mode("automatic");

            running();
            refused(AGENT, "finish", "T-0001");
            gone();

            running();
            as(HUMAN, "release", "T-0001", "--outcome", "aborted");
            gone();

            running();
            Files.writeString(ws.resolve("tasks/T-0001-one.md"),
                    file().replaceAll("lease-until: .*", "lease-until: '2020-01-01T00:00:00Z'"));
            as(HUMAN, "recover");
            gone();

            running();
            as(AGENT, "blocker", "add", "T-0001", "--question", "Why?");
            gone();
            as(HUMAN, "blocker", "resolve", "T-0001", "B1");

            running();
            as(HUMAN, "redo", "--entry", "T-0001");
            gone();

            running();
            as(HUMAN, "cancel", "T-0001", "--revision", revision(), "--reason", "no longer needed");
            gone();
        }

        @Test
        void isTheModeAsSetAndCoWorkOnARoadmapTask() {
            task("--no-preflight");
            as(HUMAN, "workmode", "a", "supported", "--revision",
                    String.valueOf(as(HUMAN, "group", "show", "a").get("revision")));
            assertEquals("supported", start().get("run-mode"));

            as(HUMAN, "create", "--title", "Chart", "--group", "a", "--task-type", "roadmap", "--no-preflight");
            assertEquals("co-work", as(AGENT, "start", "T-0002", "--revision", "1").get("run-mode"));
        }

        @Test
        void overridesTheConsultLevels() {
            task("--no-preflight", "--consult.execute.level", "required");
            mode("automatic");
            start();
            mode("co-work");

            var problem = consult();
            assertTrue(problem.contains("log") && problem.contains("blocker add"), problem);
            assertEquals("done", finish().get("status"), "no Dialogue needed");
            assertTrue(show().get("consult").toString().contains("required"), "the stored level stays");
        }

        @Test
        void leavesTheConsultLevelsToARunWithTheHuman() {
            task("--no-preflight", "--consult.execute.level", "required");
            start();
            mode("automatic");

            assertTrue(refused(AGENT, "finish", "T-0001").contains("Dialogue"));
            assertEquals("awaiting-human", as(AGENT, "consult", "T-0001", "--questions", "questions.md",
                    "--progress", "progress.md").get("status"));
            assertNull(show().get("run-mode"));
        }

        @Test
        void aRunWithoutOneIsHeldWithTheHuman() throws IOException {
            task("--no-preflight", "--consult.execute.level", "required");
            mode("automatic");
            start();
            Files.writeString(ws.resolve("tasks/T-0001-one.md"), file().replace("run-mode: automatic\n", ""));

            assertTrue(refused(AGENT, "finish", "T-0001").contains("Dialogue"));
        }
    }
}
