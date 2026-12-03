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
 * The draft model (Drafts and Consult Levels items 2, 4–6, 14 and 17, Preflight and Quality check item 3, Detailing
 * T-0069): status {@code draft}, field {@code stage}, status {@code awaiting-approval}, {@code approve},
 * {@code create --draft}, {@code redo --to}, {@code reopen-to} and the {@code waiting-for-human} list. No Task has a
 * Preflight before T-0070, so every draft here is one without.
 */
class DraftsCliTest {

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

    private void refused(int exit, String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
    }

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    /** The single {@code stopped} line of a stop, after asserting the exit code. */
    private Map<String, Object> stop(int exit, String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        var events = run.events();
        assertEquals(1, events.size());
        assertEquals("stopped", events.get(0).get("event"));
        return events.get(0);
    }

    /** The {@code waiting-for-human} list of a stop with exit 10. */
    private Object waitingForHuman(String command) {
        return ((Map<?, ?>) stop(10, command).get("data")).get("waiting-for-human");
    }

    /** Puts a Task's file into a status no command reaches before T-0070, as a Preflight would leave it. */
    private void setStatus(String handle, String status, String stage) throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            var path = files.filter(p -> p.getFileName().toString().startsWith(handle + "-")).findFirst()
                    .orElseThrow();
            String text = Files.readString(path).replaceFirst("(?m)^stage: \\S+\\R", "")
                    .replaceFirst("(?m)^status: \\S+$", "status: " + status + "\nstage: " + stage);
            Files.writeString(path, text);
        }
    }

    private String file(String handle) throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return Files.readString(files.filter(p -> p.getFileName().toString().startsWith(handle + "-"))
                    .findFirst().orElseThrow());
        }
    }

    private List<String> lastHistory(String handle) {
        var history = (List<?>) json("show", handle).get("history");
        return List.of(String.valueOf(history.get(history.size() - 1)));
    }

    @Nested
    class CreateDraft {

        @Test
        void aDraftWithoutAPreflightHasNoStageAndDerivesStateDraft() throws IOException {
            var task = json("create", "--title", "Build", "--draft");
            assertEquals("draft", task.get("status"));
            assertFalse(task.containsKey("stage"));
            assertFalse(file("T-0001").contains("stage:"), file("T-0001"));
            assertEquals("draft", task.get("state"));
            assertTrue(lastHistory("T-0001").get(0).contains("create content — created"), lastHistory("T-0001")
                    .toString());
        }

        @Test
        void anOpenTaskIsExecuteWithoutStoringIt() throws IOException {
            var task = json("create", "--title", "Build");
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
            assertFalse(file("T-0001").contains("stage:"), file("T-0001"));
        }

        @Test
        void onlyAPlainTaskTakesDraft() {
            refused(5, "create", "--title", "Run", "--command", "echo hi", "--draft");
            refused(5, "create", "--draft", "--body",
                    "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            assertEquals(List.of(), json("list", "--all").get("groups"));
        }

        @Test
        void aDraftIsNeverHandedOutNorStarted() {
            ok("create", "--title", "Build", "--draft");
            refused(5, "start", "T-0001", "--revision", "1");
            var data = stop(10, "next").get("data");
            assertEquals(Map.of("waiting-for-human", List.of(Map.of("task", "T-0001", "kind", "draft",
                    "reason", "a draft without a Preflight: detail it, then release it with approve"))), data);
        }

        @Test
        void itsDependantsWait() {
            ok("create", "--title", "Build", "--draft");
            ok("create", "--title", "Ship", "--depends-on", "T-0001");
            assertEquals("waiting", json("show", "T-0002").get("state"));
        }

        @Test
        void theHelpSaysOnlyADraftWithoutAPreflightWaitsForApprove() {
            var help = ok("create", "--help").stdout();
            assertTrue(help.contains("Every Task with a prompt has a Preflight by default"), help);
            assertTrue(help.contains("--draft alone gives the"), help);
            assertTrue(help.contains("(--draft --no-preflight) waits for a human"), help);
            assertFalse(help.contains("next never hands it out and its dependants wait; a human"), help);
        }

        @Test
        void aDraftCanBeCancelled() {
            ok("create", "--title", "Build", "--draft");
            assertEquals("cancelled", json("cancel", "T-0001", "--revision", "1").get("status"));
        }
    }

    @Nested
    class UpdateDraft {

        @Test
        void theOpenOnlyFieldsChangeOnADraft() {
            ok("create", "--title", "Build", "--draft");
            var task = json("update", "T-0001", "--revision", "1", "--role", "coder", "--review", "human");
            assertEquals("coder", task.get("role"));
            assertEquals("draft", task.get("status"));
        }

        @Test
        void butNotWhileAwaitingApproval() throws IOException {
            ok("create", "--title", "Build", "--draft");
            setStatus("T-0001", "awaiting-approval", "preflight");
            refused(5, "update", "T-0001", "--revision", "1", "--role", "coder");
            assertEquals("Built", json("update", "T-0001", "--revision", "1", "--title", "Built").get("title"));
        }
    }

    @Nested
    class Approve {

        @Test
        void approveReleasesADraftWithoutAPreflight() {
            ok("create", "--title", "Build", "--draft");
            var task = json("approve", "T-0001", "--revision", "1");
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
            assertEquals("ready", task.get("state"));
            assertEquals(2L, task.get("revision"));
            assertTrue(lastHistory("T-0001").get(0).endsWith(
                    "r2 human:tester [draft → open] approve lifecycle — approved"), lastHistory("T-0001").toString());
            assertEquals("T-0001", json("next").get("handle"));
        }

        @Test
        void approveConfirmsATaskAwaitingApproval() throws IOException {
            ok("create", "--title", "Build", "--draft");
            setStatus("T-0001", "awaiting-approval", "preflight");
            assertEquals("awaiting-approval", json("show", "T-0001").get("state"));
            var data = stop(10, "next").get("data");
            assertEquals(Map.of("waiting-for-human", List.of(Map.of("task", "T-0001", "kind", "awaiting-approval",
                    "reason", "its Preflight changed it: approve it"))), data);
            var task = json("approve", "T-0001", "--revision", "1");
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
        }

        @Test
        void approveRefusesAnyOtherStatusAndAStaleRevision() {
            ok("create", "--title", "Build", "--draft");
            refused(4, "approve", "T-0001", "--revision", "2");
            ok("approve", "T-0001", "--revision", "1");
            refused(5, "approve", "T-0001", "--revision", "2");
            ok("next", "--claim");
            refused(5, "approve", "T-0001", "--revision", "3");
            ok("finish", "T-0001");
            assertEquals("done", json("show", "T-0001").get("status"));
            refused(5, "approve", "T-0001", "--revision", "4");
        }

        @Test
        void approveIsAHumanCommandWithoutReason() {
            var help = ok("approve", "--help").stdout();
            assertTrue(help.contains("--revision"), help);
            assertFalse(help.contains("--reason"), help);
            assertFalse(help.contains("Agent Command"), help);
        }
    }

    @Nested
    class RedoTo {

        @BeforeEach
        void twoDoneTasks() {
            ok("create", "--title", "Build");
            ok("create", "--title", "Ship", "--depends-on", "T-0001");
            ok("next", "--claim");
            ok("finish", "T-0001");
            ok("next", "--claim");
            ok("finish", "T-0002");
        }

        @Test
        void toDraftSendsTheEntryToDraftAndItsDependantsToOpen() {
            var result = json("redo", "--entry", "T-0001", "--to", "draft");
            assertEquals(List.of("T-0001", "T-0002"), result.get("reopened"));
            var first = json("show", "T-0001");
            assertEquals("draft", first.get("status"));
            assertFalse(first.containsKey("stage"), "a draft without a Preflight has no Stage");
            assertEquals("open", json("show", "T-0002").get("status"));
            assertTrue(lastHistory("T-0001").get(0).contains("[done → draft] redo lifecycle"),
                    lastHistory("T-0001").toString());
        }

        @Test
        void toOpenIsTheDefault() {
            ok("redo", "--entry", "T-0001", "--to", "open");
            assertEquals("open", json("show", "T-0001").get("status"));
            ok("next", "--claim");
            ok("finish", "T-0001");
            ok("redo", "--entry", "T-0001");
            assertEquals("open", json("show", "T-0001").get("status"));
        }

        @Test
        void toDraftIsRefusedWithGroupOrOnASetOrLoop() {
            refused(2, "redo", "--group", "default", "--to", "draft");
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"template\": \"a\"}}");
            refused(2, "redo", "--entry", "S-0001", "--to", "draft");
            assertEquals("done", json("show", "T-0001").get("status"));
        }
    }

    @Nested
    class WaitingForHuman {

        @Test
        void draftsWhosePredecessorsAreNotDoneAreNotListed() {
            ok("create", "--title", "Build");
            ok("create", "--title", "Ship", "--depends-on", "T-0001", "--draft");
            ok("create", "--title", "Check", "--review", "human");
            assertEquals("T-0001", json("next", "--claim").get("handle"));
            ok("finish", "T-0001");
            assertEquals("T-0003", json("next", "--claim").get("handle"));
            ok("finish", "T-0003");
            assertEquals(List.of(Map.of("task", "T-0002", "kind", "draft", "reason",
                    "a draft without a Preflight: detail it, then release it with approve"),
                    Map.of("task", "T-0003", "kind", "in-review", "reason", "waits for its review")),
                    waitingForHuman("next"));
            assertEquals(stop(10, "next").get("data"), stop(10, "ready").get("data"));
        }

        @Test
        void aDraftBehindAnotherDraftIsLeftOutButStillKeepsTheLineFromEnding() {
            ok("create", "--title", "Build", "--draft");
            ok("create", "--title", "Ship", "--depends-on", "T-0001", "--draft");
            assertEquals(List.of(Map.of("task", "T-0001", "kind", "draft", "reason",
                    "a draft without a Preflight: detail it, then release it with approve")),
                    waitingForHuman("next"));
            ok("cancel", "T-0001", "--revision", "1");
            assertEquals(Map.of("waiting-for-human", List.of()), stop(10, "next").get("data"));
            ok("cancel", "T-0002", "--revision", "1");
            assertEquals(Map.of(), stop(11, "next").get("data"));
        }

        @Test
        void theMarkdownListNamesEachTaskKindAndReason() {
            ok("create", "--title", "Build", "--draft");
            var run = cli.run("at-task", "next", "--format", "md");
            assertEquals(10, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("T-0001") && run.stdout().contains("draft")
                    && run.stdout().contains("release it with approve"), run.stdout());
        }
    }

    @Nested
    class StateOrder {

        @Test
        void draftRanksFirstAndAwaitingApprovalWithInProgress() throws IOException {
            ok("create", "--title", "Build", "--draft");
            ok("create", "--title", "Ship");
            ok("create", "--title", "Check", "--draft");
            setStatus("T-0003", "awaiting-approval", "preflight");
            assertEquals(List.of("T-0001"), handles("state < ready"));
            assertEquals(List.of("T-0001", "T-0002"), handles("state <= open"));
            assertEquals(List.of("T-0003"), handles("state >= in-progress and state <= in-progress"));
            assertEquals(List.of("T-0003"), handles("state > open and state < in-review"));
            assertEquals(List.of("T-0001"), handles("status = draft"));
        }

        private List<Object> handles(String filter) {
            var groups = (List<?>) json("list", "--filter", filter).get("groups");
            return groups.stream().flatMap(g -> ((List<?>) ((Map<?, ?>) g).get("tasks")).stream())
                    .map(t -> ((Map<?, ?>) t).get("handle")).map(Object.class::cast).toList();
        }
    }
}
