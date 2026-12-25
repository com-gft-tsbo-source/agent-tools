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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Recovering from aborted Runs, the output-overlap rule and enrich outputs, end to end. */
class RecoveryCliTest {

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
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    @Test
    void anAbortedRunCostsNoAttemptAndAFailedOneDoes() {
        ok("create", "--title", "One");
        ok("next", "--claim", "--run", "RUN-0001");
        var aborted = json("release", "T-0001", "--run", "RUN-0001", "--outcome", "aborted", "--reason", "credits");
        assertEquals("open", aborted.get("status"));
        assertEquals(0L, aborted.get("attempts"));
        ok("next", "--claim", "--run", "RUN-0002");
        assertEquals(4, cli.run("at-task", "release", "T-0001", "--run", "RUN-9", "--outcome", "failed").exit());
        assertEquals(1L, json("release", "T-0001", "--outcome", "failed", "--reason", "time limit").get("attempts"));
    }

    @Test
    void threeFailedRunsRaiseABlocker() {
        ok("create", "--title", "One");
        for (int i = 0; i < 3; i++) {
            ok("next", "--claim");
            ok("release", "T-0001", "--outcome", "failed");
        }
        assertEquals("blocked", json("show", "T-0001").get("state"));
        assertEquals(10, cli.run("at-task", "next").exit());
    }

    @Test
    void anExpiredLeaseIsReleasedAsAbortedByTheNextNext() {
        cli.environment().set("AGENT_TOOLS_TASK_LEASE_MINUTES", "0");
        ok("create", "--title", "One");
        ok("next", "--claim");
        var again = json("next");
        assertEquals("T-0001", again.get("handle"));
        assertEquals("open", again.get("status"));
        assertEquals(0L, again.get("attempts"));
        assertTrue(again.get("history").toString().contains("released (aborted): lease expired"), again.toString());
    }

    @Test
    void recoverReleasesStaleTasks() {
        cli.environment().set("AGENT_TOOLS_TASK_LEASE_MINUTES", "0");
        ok("create", "--title", "One");
        ok("start", "T-0001", "--revision", "1");
        assertEquals(Map.of("released", List.of("T-0001")), json("recover"));
        assertEquals(Map.of("released", List.of()), json("recover"));
    }

    @Test
    void startWritesFixedWidthTimestamps() throws IOException {
        cli.environment().set("AGENT_TOOLS_TASK_LEASE_MINUTES", "30");
        ok("create", "--title", "One");
        ok("start", "T-0001", "--revision", "1");

        var task = json("show", "T-0001");
        assertEquals("2026-11-10T09:00:00.000000000Z", task.get("started"));
        var text = Files.readString(ws.resolve("tasks/T-0001-one.md"));
        assertTrue(text.contains("lease-until: 2026-11-10T09:30:00.000000000Z\n"), text);
        assertTrue(task.get("history").toString().contains("2026-11-10T09:00:00.000000000Z r2 human:tester [open → "
                + "in-progress] start lifecycle — started"), task.toString());
    }

    @Test
    void startTakesTheLengthOfTheLease() throws IOException {
        ok("create", "--title", "One");
        assertEquals(2, cli.run("at-task", "start", "T-0001", "--revision", "1", "--lease-minutes", "0").exit());
        ok("start", "T-0001", "--revision", "1", "--lease-minutes", "310");

        var text = Files.readString(ws.resolve("tasks/T-0001-one.md"));
        assertTrue(text.contains("lease-until: 2026-11-10T14:10:00.000000000Z\n"), text);
    }

    @Test
    void startTakesNoRunFromTheEnvironment() {
        cli.environment().set("AGENT_TOOLS_COMMON_RUN", "RUN-0009");
        ok("create", "--title", "One");
        ok("start", "T-0001", "--revision", "1");

        assertEquals(null, json("show", "T-0001").get("run"));
    }

    @Test
    void aLeaseWrittenBeforeFixedWidthTimestampsIsStillRead() throws IOException {
        ok("create", "--title", "One");
        ok("start", "T-0001", "--revision", "1");
        var task = ws.resolve("tasks/T-0001-one.md");
        Files.writeString(task, Files.readString(task).replaceAll("lease-until: .*", "lease-until: '2026-11-10T08:59:59.5Z'"));

        assertEquals(Map.of("released", List.of("T-0001")), json("recover"));
    }

    @Test
    void readyReturnsOnlyTasksWhoseOutputsDoNotOverlap() {
        ok("create", "--body", "{\"title\": \"A\", \"outputs\": [{\"path\": \"src/a.c\"}]}");
        ok("create", "--body", "{\"title\": \"B\", \"outputs\": [{\"path\": \"src/a.c\"}, {\"path\": \"src/b.c\"}]}");
        ok("create", "--body", "{\"title\": \"C\", \"outputs\": [{\"path\": \"src/c.c\"}]}");
        var ready = (List<?>) ok("ready").json();
        assertEquals(List.of("T-0001", "T-0003"), ready.stream().map(r -> ((Map<?, ?>) r).get("handle")).toList());
        ok("start", "T-0001", "--revision", "1");
        var whileRunning = (List<?>) ok("ready").json();
        assertEquals(List.of("T-0003"), whileRunning.stream().map(r -> ((Map<?, ?>) r).get("handle")).toList());
        assertEquals(5, cli.run("at-task", "start", "T-0002", "--revision", "1").exit());
    }

    @Test
    void anEnrichedDraftMustBeExtendedAndDeriveFromTheTask() throws IOException {
        spec("draft", 1, "");
        ok("create", "--body", "{\"title\": \"Extend\", \"outputs\": [{\"id\": \"SPEC-0001\", \"mode\": \"enrich\"}]}");
        ok("next", "--claim");
        assertTrue(Files.exists(ws.resolve("runs/T-0001-20261110T090000.000000000Z/before/SPEC-0001.md")));
        assertTrue(task().contains("enriched:\n  SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0N1: 1\n"), task());
        var failed = cli.run("at-task", "finish", "T-0001");
        assertEquals(5, failed.exit());
        assertEquals(2, ((List<?>) failed.problem().get("violations")).size(), failed.stderr());
        assertTrue(task().contains("enriched:\n  SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0N1: 1\n"), "kept until the first finish");

        ok("next", "--claim");
        spec("draft", 2, "\n- {id: T-0001, rel: derives-from}");
        assertEquals("done", json("finish", "T-0001").get("status"));
        assertFalse(task().contains("enriched:"), task());
    }

    @Test
    void theRevisionsBeforeTheFirstStartSurviveAReleaseAndANewStart() throws IOException {
        spec("draft", 1, "");
        ok("create", "--body", "{\"title\": \"Extend\", \"outputs\": [{\"id\": \"SPEC-0001\", \"mode\": \"enrich\"}]}");
        ok("next", "--claim");
        ok("release", "T-0001", "--outcome", "aborted");
        spec("draft", 2, "\n- {id: T-0001, rel: derives-from}");

        ok("next", "--claim");

        assertTrue(task().contains("enriched:\n  SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0N1: 1\n"), task());
        assertEquals("done", json("finish", "T-0001").get("status"));
        assertFalse(task().contains("enriched:"), task());
    }

    @Test
    void aStartWithoutRunSnapshotsUnderTheHandleAndItsStart() throws IOException {
        spec("draft", 1, "");
        ok("create", "--body", "{\"title\": \"Extend\", \"outputs\": [{\"id\": \"SPEC-0001\", \"mode\": \"enrich\"}]}");

        var started = json("next", "--claim");

        assertEquals("2026-11-10T09:00:00.000000000Z", started.get("started"));
        assertTrue(Files.exists(ws.resolve("runs/T-0001-20261110T090000.000000000Z/before/SPEC-0001.md")));
        assertFalse(task().contains("\nrun:"), task());
    }

    @Test
    void aLaterStartKeepsTheSnapshotTakenBeforeTheFailedRun() throws IOException {
        spec("draft", 1, "");
        ok("create", "--body", "{\"title\": \"Extend\", \"outputs\": [{\"id\": \"SPEC-0001\", \"mode\": \"enrich\"}]}");
        ok("next", "--claim");
        var first = ws.resolve("runs/T-0001-20261110T090000.000000000Z/before/SPEC-0001.md");
        String before = Files.readString(first);
        assertEquals(5, cli.run("at-task", "finish", "T-0001").exit());
        spec("draft", 2, "");

        cli.at(CliHarness.NOW.plusSeconds(3600));
        ok("next", "--claim");

        assertEquals(before, Files.readString(first));
        var second = ws.resolve("runs/T-0001-20261110T100000.000000000Z/before/SPEC-0001.md");
        assertTrue(Files.readString(second).contains("revision: 2"), Files.readString(second));
    }

    @Test
    void eachRunKeepsItsOwnSnapshot() throws IOException {
        spec("draft", 1, "");
        ok("create", "--body", "{\"title\": \"Extend\", \"outputs\": [{\"id\": \"SPEC-0001\", \"mode\": \"enrich\"}]}");
        ok("next", "--claim", "--run", "R1");
        String before = Files.readString(ws.resolve("runs/R1/before/SPEC-0001.md"));
        assertEquals(5, cli.run("at-task", "finish", "T-0001").exit());
        spec("draft", 2, "");

        ok("next", "--claim");
        ok("release", "T-0001", "--outcome", "aborted");
        ok("next", "--claim", "--run", "R2");

        assertEquals(before, Files.readString(ws.resolve("runs/R1/before/SPEC-0001.md")));
        assertTrue(Files.readString(ws.resolve("runs/R2/before/SPEC-0001.md")).contains("revision: 2"));
    }

    @Test
    void runExistsOnlyWhileTheTaskIsInProgressAndTheEndingLineNamesIt() {
        ok("create", "--body", "{\"title\": \"Done\", \"review\": \"none\"}");
        ok("create", "--body", "{\"title\": \"Reviewed\", \"review\": \"human\"}");
        ok("create", "--body", "{\"title\": \"Failing\", \"outputs\": [{\"path\": \"out.txt\"}]}");
        ok("create", "--title", "Blocked");
        ok("create", "--title", "Released");

        ok("start", "T-0001", "--revision", "1", "--run", "R1");
        assertEquals("R1", json("show", "T-0001").get("run"));
        assertEquals("done", json("finish", "T-0001").get("status"));
        ok("start", "T-0002", "--revision", "1", "--run", "R2");
        assertEquals("in-review", json("finish", "T-0002").get("status"));
        ok("start", "T-0003", "--revision", "1", "--run", "R3");
        assertEquals(5, cli.run("at-task", "finish", "T-0003").exit());
        ok("start", "T-0004", "--revision", "1", "--run", "R4");
        ok("blocker", "add", "T-0004", "--question", "Which way?");
        ok("start", "T-0005", "--revision", "1", "--run", "R5");
        ok("release", "T-0005", "--run", "R5", "--outcome", "aborted");

        var ends = Map.of("T-0001", "finished", "T-0002", "finished", "T-0003", "failed run",
                "T-0004", "blocker raised", "T-0005", "released");
        ends.forEach((handle, text) -> {
            var task = json("show", handle);
            assertFalse(task.containsKey("run"), task.toString());
            String run = "R" + handle.charAt(handle.length() - 1);
            assertTrue(task.get("history").toString().contains(" run " + run + " [in-progress → "),
                    handle + " " + text + ": " + task.get("history"));
        });
    }

    private String task() {
        try {
            return Files.readString(ws.resolve("tasks/T-0001-extend.md"));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Test
    void anApprovedDocumentCannotBeEnriched() throws IOException {
        spec("approved", 1, "");
        var run = cli.run("at-task", "create", "--body", "{\"title\": \"X\", \"outputs\": [{\"id\": \"SPEC-0001\", "
                + "\"mode\": \"enrich\"}]}");
        assertEquals(5, run.exit(), run.stderr());
    }

    private void spec(String status, int revision, String refs) throws IOException {
        var path = ws.resolve("docs/spec/SPEC-0001-x.md");
        Files.createDirectories(path.getParent());
        Files.writeString(path, """
                ---
                id: SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0N1
                handle: SPEC-0001
                type: spec
                title: X
                status: %s
                revision: %d
                created: '2026-11-10T09:00:00Z'
                updated: '2026-11-10T09:00:00Z'
                author: human:tester
                refs:%s
                ---
                Spec.
                """.formatted(status, revision, refs.isEmpty() ? " []" : refs));
    }
}
