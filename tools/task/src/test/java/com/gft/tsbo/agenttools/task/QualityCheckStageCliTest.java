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
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Quality-check Stage (Preflight and Quality check items 5 and 6, Stages and Dialogues in the one value items 1
 * and 2): {@code open · quality-check} after Execute, its Run's {@code quality-check} Finding read by {@code finish},
 * errors as rework, notes going on, and {@code always} on both blocks.
 */
class QualityCheckStageCliTest {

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

    private Path taskFile(String handle) throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return files.filter(p -> p.getFileName().toString().startsWith(handle + "-")).findFirst().orElseThrow();
        }
    }

    private String history(String handle) {
        return String.valueOf(json("show", handle).get("history"));
    }

    /** A Task without a Preflight with a Quality check, {@code more} its further create arguments. */
    private void create(String... more) {
        var args = new java.util.ArrayList<>(List.of("create", "--title", "Build", "--no-preflight",
                "--review", "none", "--quality-check.template", "qc"));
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
        try (var old = Files.list(folder)) {
            for (var p : old.toList()) {
                Files.setLastModifiedTime(p, FileTime.from(CliHarness.NOW.minusSeconds(3600)));
            }
        }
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

    /** Execute of T-0001 claimed and finished. */
    private Map<String, Object> execute() {
        ok("next", "--claim");
        return json("finish", "T-0001", "--summary", "built");
    }

    /** The Quality-check Run of T-0001 claimed, its Finding written, finished. */
    private Map<String, Object> check(String... items) throws IOException {
        ok("next", "--claim");
        finding(items);
        return json("finish", "T-0001", "--summary", "checked");
    }

    @Nested
    class AfterExecute {

        @Test
        void aDueQualityCheckIsOpenWithItsStageStored() throws IOException {
            create();
            var task = execute();
            assertEquals("open", task.get("status"));
            assertEquals("quality-check", task.get("stage"));
            assertEquals(0L, task.get("attempts"));
            assertTrue(Files.readString(taskFile("T-0001")).contains("stage: quality-check"));
            assertTrue(history("T-0001").contains("[in-progress → open] finish lifecycle — finished: built; "
                    + "Quality check due"), history("T-0001"));
        }

        @Test
        void listShowsTheStage() {
            create();
            execute();
            assertTrue(ok("list", "--format", "md").stdout().contains("open/ready · quality-check"),
                    ok("list", "--format", "md").stdout());
            ok("next", "--claim");
            assertTrue(ok("list", "--format", "md").stdout().contains("in-progress · quality-check"),
                    ok("list", "--format", "md").stdout());
        }

        @Test
        void aTaskWithoutABlockGoesStraightOn() {
            ok("create", "--title", "Build", "--no-preflight", "--review", "none");
            assertEquals("done", execute().get("status"));
        }

        @Test
        void startStartsTheQualityCheckAndNamesItInTheHistory() {
            create();
            execute();
            var next = json("next", "--claim");
            assertEquals("T-0001", next.get("handle"));
            var task = json("show", "T-0001");
            assertEquals("in-progress", task.get("status"));
            assertEquals("quality-check", task.get("stage"));
            assertTrue(history("T-0001").contains("[open → in-progress] start lifecycle — started the Quality check"),
                    history("T-0001"));
        }

        @Test
        void dependantsWaitForTheQualityCheck() {
            create();
            ok("create", "--title", "Next", "--no-preflight", "--depends-on", "T-0001");
            execute();
            assertEquals("T-0001", json("next").get("handle"));
        }
    }

    @Nested
    class Notes {

        @Test
        void notesOnlyLetTheTaskGoOnToDone() throws IOException {
            create();
            execute();
            var task = check(NOTE);
            assertEquals("done", task.get("status"));
            assertFalse(task.containsKey("stage"));
            assertEquals(0L, task.get("rework"));
            assertFalse(String.valueOf(task.get("inputs")).contains("quality-check"), task.toString());
            assertTrue(Files.readString(ws.resolve("docs/finding/FINDING-0001.md")).contains("status: approved"));
            assertTrue(history("T-0001").contains("[in-progress → done] finish lifecycle — finished the Quality "
                    + "check: checked"), history("T-0001"));
        }

        @Test
        void orIntoReview() throws IOException {
            ok("create", "--title", "Build", "--no-preflight", "--review", "human", "--quality-check.template",
                    "qc");
            execute();
            assertEquals("in-review", check(NOTE).get("status"));
            assertTrue(history("T-0001").contains("finished the Quality check: checked; waiting for review"),
                    history("T-0001"));
        }
    }

    @Nested
    class Errors {

        @Test
        void sendTheTaskBackToExecuteWithTheFindingAsItsInput() throws IOException {
            create();
            execute();
            ok("next", "--claim");
            String id = finding(NOTE, ERROR);
            var task = json("finish", "T-0001", "--summary", "checked");
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
            assertEquals(1L, task.get("rework"));
            assertEquals(Map.of("name", "quality-check", "id", id), ((List<?>) task.get("inputs")).get(0));
            assertFalse(Files.readString(taskFile("T-0001")).contains("stage:"));
            assertTrue(history("T-0001").contains("[in-progress → open] finish lifecycle — finished the Quality "
                    + "check: checked; errors, back to execute"), history("T-0001"));
        }

        @Test
        void alwaysFalseRunsNoSecondQualityCheck() throws IOException {
            create();
            execute();
            check(ERROR);
            var task = execute();
            assertEquals("done", task.get("status"));
            var history = (List<?>) task.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1)).endsWith("finish lifecycle — finished: built"),
                    history.toString());
        }

        @Test
        void alwaysTrueChecksAfterEveryExecuteAndAnErrorReplacesTheInput() throws IOException {
            create("--quality-check.always");
            execute();
            check(ERROR);
            assertEquals("quality-check", execute().get("stage"));
            ok("next", "--claim");
            String second = finding(ERROR);
            var task = json("finish", "T-0001");
            assertEquals(2L, task.get("rework"));
            assertEquals(List.of(Map.of("name", "quality-check", "id", second)), task.get("inputs"));
            execute();
            assertEquals("done", check(NOTE).get("status"));
        }

        @Test
        void aboveTheReworkLimitRaiseABlocker() throws IOException {
            Files.writeString(ws.resolve(".agent-tools/config.yaml"), "task:\n  rework-limit: 0\n");
            create();
            execute();
            var task = check(ERROR);
            var blockers = (List<?>) task.get("blockers");
            assertEquals(1, blockers.size());
            assertTrue(blockers.get(0).toString().contains("The Quality check found errors 1 times; decide how to "
                    + "go on."), blockers.toString());
        }
    }

    @Nested
    class FailedRuns {

        @Test
        void noFindingIsAFailedRunThatStaysInTheStage() {
            create();
            execute();
            ok("next", "--claim");
            var failed = cli.run("at-task", "finish", "T-0001");
            assertEquals(5, failed.exit(), failed.stderr());
            assertEquals(1L, failed.problem().get("attempts"));
            assertTrue(failed.problem().get("violations").toString().contains("No quality-check Finding"),
                    failed.stderr());
            var task = json("show", "T-0001");
            assertEquals("open", task.get("status"));
            assertEquals("quality-check", task.get("stage"));
        }

        @Test
        void aFindingBreakingItsKindIsAFailedRun() throws IOException {
            create();
            execute();
            ok("next", "--claim");
            finding("{key: QC-1, confidence: observed, severity: fatal, issue: Fix it.}");
            var failed = cli.run("at-task", "finish", "T-0001");
            assertEquals(5, failed.exit(), failed.stderr());
            assertTrue(failed.problem().get("violations").toString().contains("FINDING-0001"), failed.stderr());
        }

        @Test
        void aReleaseReturnsToThePendingQualityCheckAndASuccessResetsAttempts() throws IOException {
            create();
            execute();
            var run = String.valueOf(json("next", "--claim").get("run"));
            var released = json("release", "T-0001", "--run", run, "--outcome", "failed");
            assertEquals("open", released.get("status"));
            assertEquals("quality-check", released.get("stage"));
            assertEquals(1L, released.get("attempts"));
            assertEquals(0L, check(NOTE).get("attempts"));
        }
    }

    @Nested
    class ThePreflight {

        /** A Task with a Preflight its Agent approves, run through it. */
        private void preflighted(String... more) {
            var args = new java.util.ArrayList<>(List.of("create", "--title", "Build", "--preflight.approve",
                    "agent", "--review", "none", "--quality-check.template", "qc"));
            args.addAll(List.of(more));
            ok(args.toArray(String[]::new));
            ok("next", "--claim");
            assertEquals("open", json("finish", "T-0001").get("status"));
        }

        @Test
        void aPendingQualityCheckChecksNoPinWhileTheNextExecuteDoes() throws IOException {
            preflighted();
            execute();
            ok("update", "T-0001", "--revision", String.valueOf(json("show", "T-0001").get("revision")),
                    "--description", "Changed.");
            var task = json("show", "T-0001");
            assertEquals("open", task.get("status"));
            assertEquals("quality-check", task.get("stage"));
            assertFalse(ok("list", "--format", "md").stdout().contains("· preflight"));

            var next = json("next", "--claim");
            assertFalse(next.containsKey("stale"), next.toString());
            finding(ERROR);
            json("finish", "T-0001");

            var stale = json("next");
            assertEquals("draft", stale.get("status"));
            assertTrue(stale.containsKey("stale"), stale.toString());
        }

        @Test
        void alwaysTrueSendsQualityCheckErrorsToDraft() throws IOException {
            preflighted("--preflight.always");
            execute();
            var task = check(ERROR);
            assertEquals("draft", task.get("status"));
            assertEquals("preflight", task.get("stage"));
            assertEquals(1L, task.get("rework"));
            assertTrue(history("T-0001").contains("errors, back to draft"), history("T-0001"));
        }

        @Test
        void alwaysTrueSendsChangesRequestedToDraft() throws IOException {
            ok("create", "--title", "Build", "--preflight.approve", "agent", "--preflight.always", "--review",
                    "human");
            ok("next", "--claim");
            json("finish", "T-0001");
            assertEquals("in-review", execute().get("status"));
            long revision = (Long) json("show", "T-0001").get("revision");
            var folder = Files.createDirectories(ws.resolve("docs/review-report"));
            Files.writeString(folder.resolve("REVIEW-0001.md"), """
                    ---
                    id: REVIEW-01JDXK3R5Q8MZ7T2V9W4C6B0R1
                    handle: REVIEW-0001
                    type: review-report
                    title: Review
                    status: approved
                    revision: 1
                    created: '2026-11-10T09:00:00Z'
                    updated: '2026-11-10T09:00:00Z'
                    author: human:tester
                    refs:
                    - {id: T-0001, rel: reviews, revision: %d}
                    verdict: changes-requested
                    ---
                    Body.
                    """.formatted(revision));
            var task = json("review", "submit", "T-0001", "--report", "REVIEW-0001", "--revision", "1");
            assertEquals("draft", task.get("status"));
            assertTrue(history("T-0001").contains("changes requested in REVIEW-0001; back to draft"),
                    history("T-0001"));
        }
    }

    @Nested
    class StoredStages {

        private void store(String status, String stage) throws IOException {
            var file = taskFile("T-0001");
            Files.writeString(file, Files.readString(file).replaceFirst("(?m)^stage: [a-z-]+\n", "")
                    .replaceFirst("(?m)^status: [a-z-]+$", "status: " + status + "\nstage: " + stage));
        }

        private String lint() {
            var run = cli.run("at-task", "lint", "T-0001");
            return run.stdout() + run.stderr();
        }

        @Test
        void aPendingQualityCheckIsOnTheRule() throws IOException {
            create();
            execute();
            assertFalse(lint().contains("stores stage"), lint());
        }

        @Test
        void aStrayQualityCheckIsReadAsItsStatusSaysAndRepairedByTheNextWrite() throws IOException {
            create();
            store("cancelled", "quality-check");
            assertFalse(json("show", "T-0001").containsKey("stage"));
            assertTrue(lint().contains("stores stage quality-check, which its status cancelled does not carry"),
                    lint());

            store("open", "preflight");
            assertEquals("execute", json("show", "T-0001").get("stage"));
            assertTrue(lint().contains("stores stage preflight, but its status open implies execute"), lint());
            ok("update", "T-0001", "--revision", String.valueOf(json("show", "T-0001").get("revision")),
                    "--title", "Built");
            assertFalse(Files.readString(taskFile("T-0001")).contains("stage:"));
        }

        @Test
        void aStoredQualityCheckOnOpenIsHandedOutAsIt() throws IOException {
            create();
            store("open", "quality-check");
            json("next", "--claim");
            assertTrue(history("T-0001").contains("started the Quality check"), history("T-0001"));
        }
    }
}
