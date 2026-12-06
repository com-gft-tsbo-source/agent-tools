package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The human command {@code quality-check} (Preflight and Quality check item 7, Stages and Dialogues in the one value
 * item 4): a pending check on {@code open} after Execute, on {@code in-review} and {@code done} keeping the status,
 * {@code check-return} while it runs, notes returning there and errors reopening the Task.
 */
class ManualQualityCheckCliTest {

    private static final String ERROR = "{key: QC-1, confidence: observed, severity: error, issue: Fix the loop.}";
    private static final String NOTE = "{key: QC-2, confidence: observed, severity: note, issue: Rename x.}";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private int findings;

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

    private CliHarness.Run refused(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(5, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    private Path taskFile(String handle) throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return files.filter(p -> p.getFileName().toString().startsWith(handle + "-")).findFirst().orElseThrow();
        }
    }

    private String history(String handle) {
        return String.valueOf(json("show", handle).get("history"));
    }

    /** A Task without a Preflight with a Quality check, {@code more} its further create arguments. */
    private void create(String review, String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--no-preflight", "--review", review,
                "--quality-check.template", "qc"));
        args.addAll(List.of(more));
        ok(args.toArray(String[]::new));
    }

    /**
     * A draft {@code quality-check} Finding of T-0001 with these items, written now; the earlier ones are dated back
     * before the harness's fixed clock, so they belong to an earlier Run.
     *
     * @return its Document ID
     */
    private String finding(String... items) throws IOException {
        var folder = Files.createDirectories(ws.resolve("docs/finding"));
        ageFindings();
        findings++;
        String handle = "FINDING-%04d".formatted(findings);
        String id = "FINDING-01JDXK3R5Q8MZ7T2V9W4C6B0Q" + findings;
        Files.writeString(folder.resolve(handle + ".md"), """
                ---
                id: %s
                handle: %s
                type: finding
                title: Quality check %d
                status: draft
                revision: 1
                created: '2026-11-10T09:00:00Z'
                updated: '2026-11-10T09:00:00Z'
                author: agent:reviewer
                refs:
                - {id: T-0001, rel: derives-from}
                kind: quality-check
                items:
                %s
                ---
                Body.
                """.formatted(id, handle, findings, String.join("\n", List.of(items).stream()
                .map(i -> "- " + i).toList())));
        return id;
    }

    /** Dates every Finding back before the harness's fixed clock, so it belongs to an earlier Run. */
    private void ageFindings() throws IOException {
        try (var old = Files.list(ws.resolve("docs/finding"))) {
            for (var p : old.toList()) {
                Files.setLastModifiedTime(p, FileTime.from(CliHarness.NOW.minusSeconds(3600)));
            }
        }
    }

    /** Execute of T-0001 claimed and finished. */
    private Map<String, Object> execute() {
        ok("start", "T-0001", "--revision", revision("T-0001"));
        return json("finish", "T-0001", "--summary", "built");
    }

    /** The Quality-check Run of T-0001 started, its Finding written, finished. */
    private Map<String, Object> check(String... items) throws IOException {
        ok("start", "T-0001", "--revision", revision("T-0001"));
        finding(items);
        return json("finish", "T-0001", "--summary", "checked");
    }

    /** T-0001 through Execute and its first Quality check with a note: done, or in review with {@code human}. */
    private void finished(String review) throws IOException {
        create(review);
        execute();
        check(NOTE);
    }

    private Map<String, Object> request(String... reason) {
        var args = new ArrayList<>(List.of("quality-check", "T-0001", "--revision", revision("T-0001")));
        args.addAll(List.of(reason));
        return json(args.toArray(String[]::new));
    }

    @Nested
    class OnDone {

        @Test
        void keepsTheStatusAndStoresTheStage() throws IOException {
            finished("none");
            var task = request("--reason", "after a manual fix");
            assertEquals("done", task.get("status"));
            assertEquals("quality-check", task.get("stage"));
            assertFalse(task.containsKey("check-return"));
            assertTrue(Files.readString(taskFile("T-0001")).contains("stage: quality-check"));
            assertTrue(history("T-0001").contains("quality-check lifecycle — quality check requested: after a "
                    + "manual fix"), history("T-0001"));
            String list = ok("list", "--all", "--format", "md").stdout();
            assertTrue(list.contains("done · quality-check"), list);
        }

        @Test
        void startStoresWhereItReturnsTo() throws IOException {
            finished("none");
            request();
            assertEquals("T-0001", json("next").get("handle"));
            ok("next", "--claim");
            var task = json("show", "T-0001");
            assertEquals("in-progress", task.get("status"));
            assertEquals("quality-check", task.get("stage"));
            assertEquals("done", task.get("check-return"));
            assertTrue(history("T-0001").contains("[done → in-progress] start lifecycle — started the Quality check"),
                    history("T-0001"));
            String list = ok("list", "--format", "md").stdout();
            assertTrue(list.contains("in-progress · quality-check"), list);
        }

        @Test
        void notesReturnThereWithoutCheckReturn() throws IOException {
            finished("none");
            request();
            var task = check(NOTE);
            assertEquals("done", task.get("status"));
            assertFalse(task.containsKey("stage"));
            assertFalse(task.containsKey("check-return"));
            assertEquals(0L, task.get("rework"));
            String file = Files.readString(taskFile("T-0001"));
            assertFalse(file.contains("check-return"), file);
            assertFalse(file.contains("stage:"), file);
            assertTrue(history("T-0001").contains("[in-progress → done] finish lifecycle — finished the Quality "
                    + "check: checked; back to done"), history("T-0001"));
        }

        @Test
        void errorsReopenTheTaskForExecute() throws IOException {
            finished("none");
            request();
            ok("start", "T-0001", "--revision", revision("T-0001"));
            String id = finding(ERROR);
            var task = json("finish", "T-0001", "--summary", "checked");
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
            assertEquals(1L, task.get("rework"));
            assertFalse(task.containsKey("check-return"));
            assertTrue(((List<?>) task.get("inputs")).contains(Map.of("name", "quality-check", "id", id)),
                    task.toString());
            assertFalse(Files.readString(taskFile("T-0001")).contains("check-return"));
        }

        @Test
        void dependantsStayReadyDuringTheCheck() throws IOException {
            finished("none");
            ok("create", "--title", "Next", "--no-preflight", "--depends-on", "T-0001");
            request();
            var ready = String.valueOf(json("show", "T-0002").get("state"));
            assertEquals("ready", ready);
            ok("next", "--claim");
            assertEquals("ready", json("show", "T-0002").get("state"));
        }

        @Test
        void doneDependantsStayDoneAfterErrors() throws IOException {
            finished("none");
            ok("create", "--title", "Next", "--no-preflight", "--review", "none", "--depends-on", "T-0001");
            ok("start", "T-0002", "--revision", revision("T-0002"));
            ok("finish", "T-0002");
            request();
            assertEquals("open", check(ERROR).get("status"));
            assertEquals("done", json("show", "T-0002").get("status"));
        }

        @Test
        void aReleasedRunReturnsToThePendingCheck() throws IOException {
            finished("none");
            request();
            var run = String.valueOf(json("next", "--claim").get("run"));
            var released = json("release", "T-0001", "--run", run, "--outcome", "failed");
            assertEquals("done", released.get("status"));
            assertEquals("quality-check", released.get("stage"));
            assertFalse(released.containsKey("check-return"));
            assertEquals(1L, released.get("attempts"));
            assertFalse(Files.readString(taskFile("T-0001")).contains("check-return"));
            assertEquals("done", check(NOTE).get("status"));
        }

        @Test
        void aFailedRunReturnsToThePendingCheck() throws IOException {
            finished("none");
            request();
            ok("start", "T-0001", "--revision", revision("T-0001"));
            ageFindings();
            var failed = refused("finish", "T-0001");
            assertEquals(1L, failed.problem().get("attempts"));
            var task = json("show", "T-0001");
            assertEquals("done", task.get("status"));
            assertEquals("quality-check", task.get("stage"));
        }
    }

    @Nested
    class OnInReview {

        @Test
        void notesReturnToReview() throws IOException {
            finished("human");
            assertEquals("in-review", json("show", "T-0001").get("status"));
            var pending = request();
            assertEquals("in-review", pending.get("status"));
            assertEquals("quality-check", pending.get("stage"));
            ok("next", "--claim");
            assertEquals("in-review", json("show", "T-0001").get("check-return"));
            finding(NOTE);
            var task = json("finish", "T-0001", "--summary", "checked");
            assertEquals("in-review", task.get("status"));
            assertFalse(task.containsKey("stage"));
            assertTrue(history("T-0001").contains("finished the Quality check: checked; back to in-review"),
                    history("T-0001"));
        }

        @Test
        void errorsReopenTheTask() throws IOException {
            finished("human");
            request();
            var task = check(ERROR);
            assertEquals("open", task.get("status"));
            assertEquals(1L, task.get("rework"));
        }

        @Test
        void aReviewWaitsForThePendingCheck() throws IOException {
            finished("human");
            request();
            var run = refused("review", "submit", "T-0001", "--report", "REVIEW-0001", "--revision", "1");
            assertTrue(run.stderr().contains("Quality check is pending"), run.stderr());
        }

        @Test
        void cancelDropsThePendingCheck() throws IOException {
            finished("human");
            request();
            var task = json("cancel", "T-0001", "--revision", revision("T-0001"));
            assertEquals("cancelled", task.get("status"));
            assertFalse(task.containsKey("stage"));
            assertFalse(Files.readString(taskFile("T-0001")).contains("stage:"));
        }
    }

    @Nested
    class OnOpen {

        @Test
        void afterASuccessfulExecuteItSetsTheStage() throws IOException {
            create("none");
            execute();
            // The pending check lost its stage, e.g. by a hand edit: open after a successful Execute finish.
            var file = taskFile("T-0001");
            Files.writeString(file, Files.readString(file).replaceFirst("(?m)^stage: quality-check\n", ""));
            assertEquals("execute", json("show", "T-0001").get("stage"));
            var task = request();
            assertEquals("open", task.get("status"));
            assertEquals("quality-check", task.get("stage"));
            ok("next", "--claim");
            assertFalse(json("show", "T-0001").containsKey("check-return"));
            finding(NOTE);
            assertEquals("done", json("finish", "T-0001").get("status"));
        }

        @Test
        void neverFinishedIsRefused() {
            create("none");
            var run = refused("quality-check", "T-0001", "--revision", revision("T-0001"));
            assertTrue(run.stderr().contains("Execute"), run.stderr());
        }

        @Test
        void waitingForReworkIsRefused() throws IOException {
            create("none");
            execute();
            check(ERROR);
            refused("quality-check", "T-0001", "--revision", revision("T-0001"));
        }

        @Test
        void alreadyDueIsRefused() {
            create("none");
            execute();
            var run = refused("quality-check", "T-0001", "--revision", revision("T-0001"));
            assertTrue(run.stderr().contains("already"), run.stderr());
        }
    }

    @Nested
    class Refusals {

        @Test
        void anAgentIsRefused() throws IOException {
            finished("none");
            cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
            refused("quality-check", "T-0001", "--revision", revision("T-0001"));
        }

        @Test
        void aTaskWithoutABlockIsRefused() {
            ok("create", "--title", "Build", "--no-preflight", "--review", "none");
            ok("start", "T-0001", "--revision", revision("T-0001"));
            ok("finish", "T-0001");
            var run = refused("quality-check", "T-0001", "--revision", revision("T-0001"));
            assertTrue(run.stderr().contains("no Quality check"), run.stderr());
        }

        @Test
        void otherStatusesAreRefused() {
            create("none");
            ok("start", "T-0001", "--revision", revision("T-0001"));
            refused("quality-check", "T-0001", "--revision", revision("T-0001"));
            ok("create", "--title", "Draft", "--draft", "--no-preflight", "--quality-check.template", "qc");
            refused("quality-check", "T-0002", "--revision", revision("T-0002"));
        }

        @Test
        void aStaleRevisionIsAConflict() throws IOException {
            finished("none");
            assertEquals(4, cli.run("at-task", "quality-check", "T-0001", "--revision", "1").exit());
        }

        @Test
        void whilePendingASecondCheckAReviewRequestAndAPreflightAreRefused() throws IOException {
            ok("create", "--title", "Build", "--preflight.approve", "agent", "--review", "none",
                    "--quality-check.template", "qc");
            ok("next", "--claim");
            ok("finish", "T-0001");
            execute();
            check(NOTE);
            request();
            for (var args : List.of(List.of("quality-check"), List.of("review", "request", "--review", "human"),
                    List.of("preflight"))) {
                var all = new ArrayList<>(args);
                all.addAll(List.of("T-0001", "--revision", revision("T-0001")));
                var run = refused(all.toArray(String[]::new));
                assertTrue(run.stderr().contains("Quality check is pending"), args + run.stderr());
            }
        }

        @Test
        void redoDropsThePendingCheck() throws IOException {
            finished("none");
            request();
            ok("redo", "--entry", "T-0001");
            var task = json("show", "T-0001");
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
            assertFalse(Files.readString(taskFile("T-0001")).contains("stage:"));
        }
    }

    @Nested
    class Lint {

        private String lint() {
            var run = cli.run("at-task", "lint", "T-0001");
            return run.stdout() + run.stderr();
        }

        @Test
        void aPendingCheckOnDoneIsOnTheRule() throws IOException {
            finished("none");
            request();
            assertFalse(lint().contains("stage"), lint());
            ok("next", "--claim");
            assertFalse(lint().contains("check-return"), lint());
        }

        @Test
        void aStrayCheckReturnIsReportedAndRepairedByTheNextWrite() throws IOException {
            finished("none");
            request();
            var file = taskFile("T-0001");
            Files.writeString(file, Files.readString(file).replaceFirst("(?m)^stage: quality-check$",
                    "stage: quality-check\ncheck-return: done"));
            assertEquals("done", json("show", "T-0001").get("status"));
            assertTrue(lint().contains("stores check-return done"), lint());
            ok("update", "T-0001", "--revision", revision("T-0001"), "--title", "Built");
            String text = Files.readString(file);
            assertFalse(text.contains("check-return"), text);
            assertTrue(text.contains("stage: quality-check"), text);
        }
    }
}
