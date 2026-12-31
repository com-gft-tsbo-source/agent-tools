package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

/** {@code review claim}: a Run that holds the review of an in-review Task, and every way it ends. */
class ReviewClaimCliTest {

    private static final String OUTPUT = "{\"outputs\": [{\"path\": \"out.txt\"}]}";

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
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        doc.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:reviewer");
        ok("group", "create", "--key", "a", "--title", "A");
        ok("group", "create", "--key", "b", "--title", "B");
    }

    private Map<String, Object> ok(String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> refused(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.problem();
    }

    private Map<?, ?> stop(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        return (Map<?, ?>) run.jsonObject().get("data");
    }

    private String task(String group, String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "In " + group, "--group", group));
        args.addAll(List.of(more));
        return (String) ok(args.toArray(String[]::new)).get("handle");
    }

    private Map<String, Object> show(String task) {
        return ok("show", task);
    }

    private String revision(String task) {
        return String.valueOf(show(task).get("revision"));
    }

    private void start(String task) {
        ok("start", task, "--revision", revision(task));
    }

    private void write() throws IOException {
        // Later than the harness's fixed clock, so it counts as produced by the Run.
        Files.writeString(ws.resolve("out.txt"), "out");
    }

    private String inReview(String group, String review, String... more) {
        var args = new ArrayList<>(List.of("--review", review));
        args.addAll(List.of(more));
        String task = task(group, args.toArray(String[]::new));
        start(task);
        assertEquals("in-review", ok("finish", task).get("status"));
        return task;
    }

    private Map<String, Object> claim(String task, String run, String... more) {
        var args = new ArrayList<>(List.of("review", "claim", task, "--revision", revision(task), "--run", run));
        args.addAll(List.of(more));
        return ok(args.toArray(String[]::new));
    }

    private Map<String, Object> claimRefused(int exit, String task) {
        return refused(exit, "review", "claim", task, "--revision", revision(task), "--run", "RUN-0009");
    }

    private String report(String task, String verdict) {
        var run = doc.run("at-review", "create", "--task", task, "--verdict", verdict);
        assertEquals(0, run.exit(), run.stderr());
        return (String) run.jsonObject().get("handle");
    }

    private CliHarness.Run submit(String task, String verdict) {
        return doc.run("at-review", "submit", report(task, verdict), "--revision", "1");
    }

    private void unclaimed(String task, String status) throws IOException {
        var shown = show(task);
        assertEquals(status, shown.get("status"));
        assertFalse(shown.containsKey("run"), shown.toString());
        var text = Files.readString(ws.resolve((String) shown.get("path")));
        assertFalse(text.contains("lease-until:") || text.contains("started: "), text);
    }

    @Nested
    class TheClaim {

        @Test
        void recordsRunAndLeaseWhileTheStatusStays() throws IOException {
            String task = inReview("a", "agent");
            var shown = claim(task, "RUN-0001", "--lease-minutes", "30");

            assertEquals("in-review", shown.get("status"));
            assertEquals("RUN-0001", shown.get("run"));
            assertEquals("2026-11-10T09:00:00.000000000Z", shown.get("started"));
            assertFalse(shown.containsKey("stage") || shown.containsKey("run-mode"), shown.toString());
            var text = Files.readString(ws.resolve((String) shown.get("path")));
            assertTrue(text.contains("lease-until: 2026-11-10T09:30:00.000000000Z\n"), text);
            assertTrue(text.contains("review claim lifecycle — claimed the review"), text);
            assertEquals(0L, ok("lint", task).get("warnings"));
        }

        @Test
        void aSecondOneIsAConflictNamingTheHolder() {
            String task = inReview("a", "agent");
            String before = revision(task);
            claim(task, "RUN-0001");

            assertEquals("RUN-0001", claimRefused(4, task).get("run"));
            assertEquals("RUN-0001", refused(4, "review", "claim", task, "--revision", before, "--run", "RUN-0002")
                    .get("run"));
        }

        @Test
        void aStaleRevisionIsAConflictAndARunIsRequired() {
            String task = inReview("a", "agent");
            refused(4, "review", "claim", task, "--revision", "1", "--run", "RUN-0001");
            refused(2, "review", "claim", task, "--revision", revision(task));
        }

        @Test
        void onlyAnInReviewTaskAnAgentMayReview() {
            claimRefused(5, task("a"));
            String human = inReview("a", "human");
            assertTrue(claimRefused(5, human).get("reasons").toString().contains("human's"));

            ok("workmode", human, "automatic", "--revision", revision(human));
            claim(human, "RUN-0001");
        }

        @Test
        void isRefusedWithABlockerOrInADisabledGroup() {
            String task = inReview("a", "agent");
            ok("blocker", "add", task, "--question", "Which?");
            assertTrue(claimRefused(5, task).get("reasons").toString().contains("open Blocker"));
            ok("blocker", "resolve", task, "B1");
            ok("group", "disable", "a", "--revision", "1");
            assertTrue(claimRefused(5, task).get("reasons").toString().contains("disabled"));
        }

        @Test
        void aPendingQualityCheckAndAClaimedReviewExcludeEachOther() throws IOException {
            String task = inReview("a", "agent");
            // update takes the block only on an open Task or a draft.
            var file = ws.resolve((String) show(task).get("path"));
            Files.writeString(file, Files.readString(file).replace("\nreview: agent\n",
                    "\nreview: agent\nquality-check:\n  template: qc\n"));
            claim(task, "RUN-0001");
            refused(5, "quality-check", task, "--revision", revision(task));
            ok("release", task, "--outcome", "aborted");
            ok("quality-check", task, "--revision", revision(task));
            claimRefused(5, task);
        }
    }

    @Nested
    class ItsEnd {

        @Test
        void anApprovalMakesTheTaskDone() throws IOException {
            String task = inReview("a", "agent");
            claim(task, "RUN-0001");
            doc.environment().set("AGENT_TOOLS_COMMON_RUN", "RUN-0001");
            assertEquals(0, submit(task, "approved").exit());

            unclaimed(task, "done");
            assertTrue(show(task).get("history").toString().contains("RUN-0001"));
        }

        @Test
        void requestedChangesReopenIt() throws IOException {
            String task = inReview("a", "agent");
            claim(task, "RUN-0001");
            assertEquals(0, submit(task, "changes-requested").exit());

            unclaimed(task, "open");
            assertEquals(1L, show(task).get("rework"));
        }

        @Test
        void anAgentsApprovalBeforeTheHumansLeavesItInReview() throws IOException {
            String task = inReview("a", "agent+human");
            claim(task, "RUN-0001");
            assertEquals(0, submit(task, "approved").exit());

            unclaimed(task, "in-review");
            claimRefused(5, task);
        }

        @Test
        void aSubmitByAnotherRunIsAConflict() {
            String task = inReview("a", "agent");
            claim(task, "RUN-0001");
            doc.environment().set("AGENT_TOOLS_COMMON_RUN", "RUN-0002");
            var run = submit(task, "approved");

            assertEquals(4, run.exit(), run.stderr());
            assertEquals("RUN-0001", show(task).get("run"));
        }

        @Test
        void theSubmitNamesItsRunWithTheFlag() throws IOException {
            String task = inReview("a", "agent");
            claim(task, "RUN-0001");
            String report = report(task, "approved");
            assertEquals(0, doc.run("at-doc", "submit", report, "--revision", "1").exit());
            cli.environment().set("AGENT_TOOLS_COMMON_RUN", "RUN-0002"); // the flag goes before it

            refused(4, "review", "submit", task, "--report", report, "--revision", "2");
            refused(4, "review", "submit", task, "--report", report, "--revision", "2", "--run", "RUN-0003");
            ok("review", "submit", task, "--report", report, "--revision", "2", "--run", "RUN-0001");
            unclaimed(task, "done");
        }

        @Test
        void aBlockerEndsItAndTheReviewIsDueAgainOnceResolved() throws IOException {
            String task = inReview("a", "agent");
            claim(task, "RUN-0001");
            ok("blocker", "add", task, "--question", "Which?");

            unclaimed(task, "in-review");
            ok("blocker", "resolve", task, "B1", "--answer", "This.");
            assertEquals("review", ok("next").get("action"));
        }

        @Test
        void anAbortedRunCostsNoAttemptAndAFailedOneDoes() throws IOException {
            String task = inReview("a", "agent");
            claim(task, "RUN-0001");
            refused(4, "release", task, "--run", "RUN-0002", "--outcome", "failed");
            assertEquals(0L, ok("release", task, "--run", "RUN-0001", "--outcome", "aborted").get("attempts"));
            unclaimed(task, "in-review");
            refused(5, "release", task, "--outcome", "failed");

            claim(task, "RUN-0002");
            assertEquals(1L, ok("release", task, "--outcome", "failed").get("attempts"));
            unclaimed(task, "in-review");
            assertEquals("review", ok("next").get("action"));
        }

        @Test
        void failedRunsAboveTheLimitRaiseABlocker() throws IOException {
            String task = inReview("a", "agent");
            for (int i = 0; i < 3; i++) {
                assertEquals("in-review", show(task).get("state"));
                claim(task, "RUN-000" + i);
                ok("release", task, "--outcome", "failed", "--reason", "no verdict");
            }
            unclaimed(task, "in-review");
            assertTrue(show(task).get("blockers").toString().contains("Failed 3 times; last Run RUN-0002: no verdict"));
            stop(10, "next");
        }

        @Test
        void theReviewAndTheReworkGetTheirOwnAttempts() {
            String task = task("a", "--review", "agent");
            for (int i = 0; i < 2; i++) {
                start(task);
                ok("release", task, "--outcome", "failed");
            }
            start(task);
            assertEquals(0L, ok("finish", task).get("attempts"));
            claim(task, "RUN-0001");
            assertEquals(1L, ok("release", task, "--outcome", "failed").get("attempts"));
            claim(task, "RUN-0002");
            assertEquals(0, submit(task, "changes-requested").exit());
            assertEquals(0L, show(task).get("attempts"));
        }

        @Test
        void anExpiredLeaseIsReleasedAsAborted() throws IOException {
            cli.environment().set("AGENT_TOOLS_TASK_LEASE_MINUTES", "0");
            String task = inReview("a", "agent");
            claim(task, "RUN-0001");
            var shown = ok("next");
            assertEquals("review", shown.get("action"));
            assertEquals(0L, shown.get("attempts"));
            assertTrue(shown.get("history").toString().contains("released (aborted): lease expired"));

            claim(task, "RUN-0002");
            assertEquals(Map.of("released", List.of(task)), ok("recover"));
            unclaimed(task, "in-review");
        }

        @Test
        void redoAndCancelEndIt() throws IOException {
            String task = inReview("a", "agent");
            claim(task, "RUN-0001");
            assertEquals(List.of(task), ok("redo", "--entry", task).get("released"));
            unclaimed(task, "open");

            start(task);
            ok("finish", task);
            claim(task, "RUN-0002");
            ok("cancel", task, "--revision", revision(task));
            unclaimed(task, "cancelled");
        }
    }

    @Nested
    class Meanwhile {

        @Test
        void nextIsBusyAndOnlyItsOwnGroupIs() {
            String task = inReview("a", "agent");
            String other = task("b");
            claim(task, "RUN-0001");

            assertEquals(List.of(task), stop(14, "next").get("running"));
            assertEquals(List.of(task), stop(14, "next", "--group", "a").get("running"));
            assertEquals(other, ok("next", "--group", "b").get("handle"));
        }

        @Test
        void aReadyTaskWithTheSameOutputWaits() throws IOException {
            String task = task("a", "--review", "agent", "--body", OUTPUT);
            String same = task("b", "--body", OUTPUT);
            start(task);
            write();
            ok("finish", task);
            claim(task, "RUN-0001");

            assertEquals(List.of(task), stop(14, "ready").get("running"));
            assertTrue(refused(5, "start", same, "--revision", "1").get("reasons").toString().contains(task));
            var waiting = (Map<?, ?>) ((List<?>) stop(10, "next", "--group", "b").get("waiting-for-human")).get(0);
            assertEquals(List.of(task), waiting.get("waits-for"));

            String free = task("b", "--body", OUTPUT.replace("out.txt", "free.txt"));
            var ready = cli.run("at-task", "ready");
            assertEquals(0, ready.exit());
            assertTrue(ready.stdout().contains(free) && !ready.stdout().contains("\"handle\": \"" + same + "\""),
                    ready.stdout());
            ok("release", task, "--outcome", "aborted");
            start(same);
        }

        @Test
        void aReviewWaitsForARunningTaskWithTheSameOutput() throws IOException {
            String task = task("a", "--review", "agent", "--body", OUTPUT);
            String same = task("b", "--body", OUTPUT);
            start(task);
            write();
            ok("finish", task);
            start(same);

            assertTrue(claimRefused(5, task).get("reasons").toString().contains(same));
            assertEquals(List.of(Map.of("task", task, "kind", "waiting", "waits-for", List.of(same), "reason",
                    "its outputs overlap with those of the running " + same + " of Group b")),
                    stop(10, "next", "--group", "a").get("waiting-for-human"));
            String free = task("a");
            assertEquals(free, ok("next", "--group", "a").get("handle"));
        }

        @Test
        void theMarkdownShowsTheRun() {
            String task = inReview("a", "agent");
            var run = cli.run("at-task", "review", "claim", task, "--revision", revision(task), "--run", "RUN-0001",
                    "--format", "md");
            assertEquals(0, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("RUN-0001"), run.stdout());
        }
    }
}
