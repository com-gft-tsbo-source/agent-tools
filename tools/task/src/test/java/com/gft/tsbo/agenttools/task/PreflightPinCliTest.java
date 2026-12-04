package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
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

/**
 * The Preflight Pin (Enforcing Preflight and ticket waits in at-task items 4, 5 and 7, Detailing P3 item 4,
 * Detailing T-0071): written by the end of a Preflight Run, checked by {@code next} and {@code start}, and the moves
 * to {@code draft} by {@code update} and {@code group update}; with a real doc store and roadmap store.
 */
class PreflightPinCliTest {

    /** A Task with a Preflight reading the analyses, the tickets, the Tasks and plain files by glob. */
    private static final String TASK = "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, "
            + "\"inputs\": [{\"name\": \"tickets\", \"glob\": \"roadmap/ticket/*.md\"}, "
            + "{\"name\": \"analyses\", \"glob\": \"docs/analysis/*.md\"}, "
            + "{\"name\": \"tasks\", \"glob\": \"tasks/*.md\"}, {\"name\": \"sources\", \"glob\": \"src/*\"}]}";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private CliHarness doc;
    private CliHarness roadmap;
    private String analysis;
    private String ticket;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.createDirectories(ws.resolve("src"));
        Files.writeString(ws.resolve("src/main.c"), "int main;\n");
        Files.writeString(ws.resolve("src/notes.md"), "# Notes\n");
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        roadmap = new CliHarness(new RoadmapModule(), ws, dir.resolve("home"));
        for (var h : List.of(cli, doc, roadmap)) {
            h.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        }
        analysis = (String) ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Parser").get("handle");
        ok(roadmap, "at-roadmap", "create", "--title", "Roadmap", "--destination", "Done");
        ticket = decided("Which parser");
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

    /**
     * A resolved ticket at r3: an open one a glob matches would hold the Task back (Enforcing Preflight and ticket
     * waits in at-task item 8).
     */
    private String decided(String title) {
        var handle = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind",
                "grilling", "--title", title, "--question", "Which one?").get("handle");
        ok(roadmap, "at-roadmap", "claim", handle, "--revision", "1");
        ok(roadmap, "at-roadmap", "ticket", "resolve", handle, "--revision", "2", "--resolution", "This one.",
                "--gist", "This one.");
        return handle;
    }

    /** A hand edit of the decided ticket: its revision raised to {@code revision}, {@code line} appended. */
    private void handEdit(long revision, String line) throws IOException {
        var file = fileOf(ok(roadmap, "at-roadmap", "ticket", "show", ticket));
        Files.writeString(file, Files.readString(file).replaceFirst("revision: \\d+", "revision: " + revision)
                .stripTrailing() + "\n" + line + "\n");
    }

    /** Revises the analysis the glob matches: r1 → r2. */
    private void reviseAnalysis() throws IOException {
        var shown = ok(doc, "at-doc", "show", analysis);
        Files.writeString(fileOf(shown), Files.readString(fileOf(shown)) + "\nMore findings.\n");
        ok(doc, "at-doc", "revise", analysis, "--revision", "1");
    }

    private String revision(Map<String, Object> view) {
        return String.valueOf(view.get("revision"));
    }

    private String docRevision(String handle) {
        return String.valueOf(((Map<?, ?>) ok(doc, "at-doc", "show", handle).get("frontmatter")).get("revision"));
    }

    private Path fileOf(Map<String, Object> shown) {
        return ws.resolve(String.valueOf(shown.get("path")));
    }

    /** T-0001 created with {@code body}, through its Preflight Run without a change: open with its Pin. */
    private Map<String, Object> preflighted(String body) {
        task("create", "--body", body);
        task("start", "T-0001", "--revision", "1");
        return task("finish", "T-0001");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> pin(Map<String, Object> view) {
        return (Map<String, Object>) view.get("preflight-pin");
    }

    @SuppressWarnings("unchecked")
    private List<String> stale(Map<String, Object> view) {
        return (List<String>) view.getOrDefault("stale", List.of());
    }

    @Nested
    class Writing {

        @Test
        void finishWritesThePinWithTheDocumentsAndTicketsTheGlobsMatchButNoPlainFileOrTask() throws IOException {
            var done = preflighted(TASK);

            assertEquals("open", done.get("status"));
            assertEquals(Map.of("revision", 3L, "refs", Map.of(ticket, 3L, analysis, 1L),
                    "matches", List.of(ticket, analysis)), pin(done));
            assertEquals(3L, done.get("revision"));
            assertEquals(pin(done), pin(task("show", "T-0001")));
            assertTrue(Files.readString(fileOf(done)).contains("preflight-pin:"), Files.readString(fileOf(done)));
        }

        @Test
        void anIdInputIsPinnedByItsHandle() {
            var done = preflighted("{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, \"inputs\": "
                    + "[{\"id\": \"" + analysis + "\", \"min-status\": \"draft\"}]}");

            assertEquals(Map.of("revision", 3L, "refs", Map.of(analysis, 1L), "matches", List.of()), pin(done));
        }

        @Test
        void aRefinedTaskAwaitingApprovalHasItsPinAtTheRevisionOfFinish() {
            task("create", "--body", TASK);
            task("start", "T-0001", "--revision", "1");
            task("refine", "T-0001", "--revision", "2", "--description", "Build it well.");
            var done = task("finish", "T-0001");

            assertEquals("awaiting-approval", done.get("status"));
            assertEquals(done.get("revision"), pin(done).get("revision"));
            task("approve", "T-0001", "--revision", revision(done));
            var next = task("next");
            assertEquals("open", next.get("status"));
            assertEquals(List.of(), stale(next));
        }

        @Test
        void updateAndRefineRefuseThePin() {
            task("create", "--body", TASK);
            refused(2, "update", "T-0001", "--revision", "1", "--body", "{\"preflight-pin\": {\"revision\": 1}}");
            task("start", "T-0001", "--revision", "1");
            refused(2, "refine", "T-0001", "--revision", "2", "--body", "{\"preflight-pin\": {\"revision\": 1}}");
        }
    }

    @Nested
    class Stale {

        @Test
        void aPreconditionChangeOfTheTaskWhileItRanMakesItStaleOnNext() {
            var done = preflighted(TASK);
            task("start", "T-0001", "--revision", revision(done));
            task("update", "T-0001", "--revision", "4", "--description", "Build it again.");
            task("release", "T-0001", "--outcome", "aborted");

            var next = task("next");

            assertEquals("draft", next.get("status"));
            assertEquals("preflight", next.get("stage"));
            assertEquals(List.of("T-0001 r3→r6 {description}"), stale(next));
            var history = (List<?>) next.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1)).contains(
                    "[open → draft] stale lifecycle — preconditions changed since the Preflight: T-0001 r3→r6 "
                            + "{description}"), String.valueOf(history));
        }

        @Test
        void aTitleOrLabelChangeAndALogDoNotMakeItStale() {
            var done = preflighted(TASK);
            task("start", "T-0001", "--revision", revision(done));
            task("update", "T-0001", "--revision", "4", "--title", "Build well", "--labels", "core");
            task("log", "T-0001", "--message", "working");
            task("release", "T-0001", "--outcome", "aborted");

            var next = task("next");

            assertEquals("open", next.get("status"));
            assertFalse(next.containsKey("stale"), String.valueOf(next));
        }

        @Test
        void submittingAndApprovingAnInputDocumentDoNotMakeItStaleANewMatchDoes() {
            preflighted(TASK);
            ok(doc, "at-doc", "submit", analysis, "--revision", "1");
            ok(doc, "at-doc", "approve", analysis, "--revision", docRevision(analysis));
            assertEquals("open", task("next").get("status"));

            var other = (String) ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Lexer")
                    .get("handle");
            var next = task("next");
            assertEquals(List.of("new match " + other), stale(next));
        }

        @Test
        void aRevisedInputDocumentMakesItStale() throws IOException {
            preflighted(TASK);
            reviseAnalysis();

            assertEquals(List.of(analysis + " r1→r2"), stale(task("next")));
        }

        @Test
        void aLifecycleLineOfAPinnedTicketIsNoChangeAContentLineIs() throws IOException {
            // An open ticket holds the Task back, a decided one is frozen: hand edits stand in for later changes.
            preflighted(TASK);
            handEdit(4, "- 2026-11-10T09:00:00Z r4 human:tester log lifecycle — Round 2");
            assertEquals("open", task("next").get("status"));

            handEdit(5, "- 2026-11-10T09:01:00Z r5 human:tester ticket update content {title} — updated");
            assertEquals(List.of(ticket + " r3→r5"), stale(task("next")));
        }

        @Test
        void anUnmarkedHistoryLineOfATicketSinceThePinCountsAsContent() throws IOException {
            preflighted(TASK);
            handEdit(4, "- 2026-11-10T09:00:00Z human:tester — rewrote the Question");

            assertEquals(List.of(ticket + " r3→r4"), stale(task("next")));
        }

        @Test
        void aNewAndAVanishedGlobMatchMakeItStale() throws IOException {
            // A second analysis keeps the glob matching once the first is gone.
            ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Lexer");
            preflighted(TASK);
            var second = decided("Which lexer");
            Files.delete(fileOf(ok(doc, "at-doc", "show", analysis)));

            assertEquals(List.of("new match " + second, "vanished match " + analysis), stale(task("next")));
        }

        @Test
        void anOpenTaskWithoutABlockOrAPinGoesToDraftOnNext() throws IOException {
            // A Task from before the Preflight (The Preflight in P3 item 1): open, no block, no Pin, behind a done one.
            task("create", "--no-preflight", "--title", "Plan");
            task("next", "--claim");
            assertEquals("done", task("finish", "T-0001").get("status"));
            var created = task("create", "--no-preflight", "--title", "Build", "--role", "coder", "--depends-on",
                    "T-0001");
            var file = fileOf(created);
            Files.writeString(file, Files.readString(file).replace("preflight: none\n", ""));

            var next = task("next");

            assertEquals("T-0002", next.get("handle"));
            assertEquals("draft", next.get("status"));
            assertEquals("preflight", next.get("stage"));
            assertEquals(Map.of("template", "preflight-task", "role", "coder", "approve", "human"),
                    next.get("preflight"));
            assertEquals(List.of("no Pin"), stale(next));
        }

        @Test
        void startOnAStaleTaskSendsItToDraftAndIsRefusedWithExit4() throws IOException {
            var done = preflighted(TASK);
            reviseAnalysis();

            var run = refused(4, "start", "T-0001", "--revision", revision(done));

            var problem = run.problem();
            assertEquals(List.of(analysis + " r1→r2"), problem.get("stale"));
            assertEquals(4L, ((Number) problem.get("revision")).longValue());
            assertTrue(String.valueOf(problem.get("detail")).contains("at-template render --task T-0001"),
                    String.valueOf(problem));
            var shown = task("show", "T-0001");
            assertEquals("draft", shown.get("status"));
            assertEquals("preflight", shown.get("stage"));
            task("start", "T-0001", "--revision", "4");
        }

        @Test
        void nextInMarkdownListsTheChanges() throws IOException {
            preflighted(TASK);
            reviseAnalysis();

            var md = cli.run("at-task", "next", "--format", "md").stdout();

            assertTrue(md.contains(analysis + " r1→r2"), md);
            assertTrue(md.contains("preflight-pin"), md);
        }
    }

    /** The Detail tickets naming a Task are in its Pin (A Detail ticket naming a Task as a precondition). */
    @Nested
    class DetailTickets {

        /** A Task with a Preflight reading the analyses only, so no glob matches a ticket. */
        private static final String ANALYSES = "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, "
                + "\"inputs\": [{\"name\": \"analyses\", \"glob\": \"docs/analysis/*.md\"}]}";

        private String detail(String task) {
            return (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind", "detail",
                    "--title", "Detailing " + task, "--question", "How?", "--tasks", task).get("handle");
        }

        @Test
        void finishPinsTheDetailTicketsNamingTheTask() {
            task("create", "--body", ANALYSES);
            var named = detail("T-0001");
            task("create", "--title", "Other", "--no-preflight");
            detail("T-0002");
            task("start", "T-0001", "--revision", "1");

            var done = task("finish", "T-0001");

            assertEquals(Map.of(analysis, 1L, named, 1L), pin(done).get("refs"));
            assertEquals(List.of(analysis), pin(done).get("matches"));
        }

        @Test
        void aNewDetailTicketSendsAnOpenTaskToDraftOnNext() {
            preflighted(ANALYSES);
            var named = detail("T-0001");

            var next = task("next");

            assertEquals("draft", next.get("status"));
            assertEquals("preflight", next.get("stage"));
            assertEquals(List.of("new Detail ticket " + named), stale(next));
        }

        @Test
        void aContentChangeOfAPinnedDetailTicketMakesItStaleAWithdrawnOneStaysPinned() {
            task("create", "--body", ANALYSES);
            var named = detail("T-0001");
            task("start", "T-0001", "--revision", "1");
            task("finish", "T-0001");

            ok(roadmap, "at-roadmap", "ticket", "update", named, "--revision", "1", "--question", "How exactly?");
            assertEquals(List.of(named + " r1→r2"), stale(task("next")));
            preflightAgain();

            // The withdrawal writes the reason, a content line: one more Preflight, then the ticket stays pinned.
            ok(roadmap, "at-roadmap", "ticket", "withdraw", named, "--revision", "2", "--reason", "Settled.");
            assertEquals(List.of(named + " r2→r3"), stale(task("next")));
            var done = preflightAgain();

            assertEquals(3L, ((Map<?, ?>) pin(done).get("refs")).get(named));
            assertEquals(List.of(), stale(task("next")));
        }

        private Map<String, Object> preflightAgain() {
            task("start", "T-0001", "--revision", revision(task("show", "T-0001")));
            return task("finish", "T-0001");
        }
    }

    /** A change by one of the Task's own Runs (A Task's own writes and its Preflight Pin). */
    @Nested
    class OwnRuns {

        /** The one change a decided ticket takes: it becomes a Detail ticket of another Task. */
        private void migrate(String... run) {
            var args = new ArrayList<>(List.of("ticket", "update", ticket, "--revision", "3", "--kind",
                    "detail", "--tasks", "T-0002"));
            args.addAll(List.of(run));
            ok(roadmap, "at-roadmap", args.toArray(String[]::new));
        }

        /** T-0001 through its Preflight, a second Task for the migrated ticket, T-0001 started by RUN-0001. */
        private void started() {
            var done = preflighted(TASK);
            task("create", "--title", "Other", "--no-preflight");
            task("start", "T-0001", "--revision", revision(done), "--run", "RUN-0001");
        }

        @Test
        void aChangeByTheTasksRunDoesNotMakeItsPinStale() {
            started();
            migrate("--run", "RUN-0001");
            task("release", "T-0001", "--outcome", "aborted");

            var restarted = task("start", "T-0001", "--revision", revision(task("show", "T-0001")));

            assertEquals("in-progress", restarted.get("status"));
            assertEquals("execute", restarted.get("stage"));
        }

        @Test
        void theSameChangeWithoutTheRunDoes() {
            started();
            migrate();
            task("release", "T-0001", "--outcome", "aborted");

            var run = refused(4, "start", "T-0001", "--revision", revision(task("show", "T-0001")));

            assertEquals(List.of(ticket + " r3→r4"), run.problem().get("stale"));
        }

        @Test
        void finishTakesTheRevisionTheRunWroteIntoThePin() {
            started();
            migrate("--run", "RUN-0001");

            var done = task("finish", "T-0001");

            assertEquals(Map.of(ticket, 4L, analysis, 1L), pin(done).get("refs"));
        }

        @Test
        void finishKeepsThePinnedRevisionOverAChangeOfAnotherRun() throws IOException {
            started();
            migrate("--run", "RUN-0001");
            handEdit(5, "- 2026-11-10T09:00:00Z r5 human:tester run RUN-0009 ticket update content {title} — x");

            var done = task("finish", "T-0001");

            assertEquals(Map.of(ticket, 3L, analysis, 1L), pin(done).get("refs"));
        }
    }

    @Nested
    class Updates {

        @Test
        void anUpdateOfAPreconditionSendsAnOpenTaskToDraftAtOnce() {
            var done = preflighted(TASK);

            var updated = task("update", "T-0001", "--revision", revision(done), "--body",
                    "{\"inputs\": [{\"glob\": \"src/*\"}]}");

            assertEquals("draft", updated.get("status"));
            assertEquals("preflight", updated.get("stage"));
            var history = (List<?>) updated.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1)).contains(
                    "[open → draft] update content {inputs}"), String.valueOf(history));
        }

        @Test
        void anUpdateOfAPreconditionSendsATaskAwaitingApprovalToDraft() {
            task("create", "--body", TASK);
            task("start", "T-0001", "--revision", "1");
            task("refine", "T-0001", "--revision", "2", "--description", "Build it well.");
            var done = task("finish", "T-0001");

            var updated = task("update", "T-0001", "--revision", revision(done), "--var", "x=1");

            assertEquals("draft", updated.get("status"));
        }

        @Test
        void anUpdateLeavesADraftARunningTaskAndATaskWithoutAPreflightAsTheyAre() {
            task("create", "--body", TASK);
            assertEquals("draft", task("update", "T-0001", "--revision", "1", "--description", "A.").get("status"));
            task("start", "T-0001", "--revision", "2");
            assertEquals("in-progress", task("update", "T-0001", "--revision", "3", "--description", "B.")
                    .get("status"));
            task("create", "--title", "Plain", "--no-preflight");
            assertEquals("open", task("update", "T-0002", "--revision", "1", "--description", "C.").get("status"));
        }

        @Test
        void aGroupUpdateSendsItsReRenderedOpenMembersWithAPreflightToDraft() {
            task("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", \"vars\": {\"lang\": \"c\"}}");
            task("create", "--body", "{\"title\": \"Build {{.vars.lang}}\", \"group\": \"g\", \"role\": \"coder\", "
                    + "\"preflight\": {}}");
            task("start", "T-0001", "--revision", "1");
            task("finish", "T-0001");
            task("create", "--body", "{\"title\": \"Ship {{.vars.lang}}\", \"group\": \"g\", \"role\": \"coder\", "
                    + "\"preflight\": {}}");
            var group = task("group", "show", "g");

            task("group", "update", "g", "--revision", revision(group), "--var", "lang=go");

            var first = task("show", "T-0001");
            assertEquals("draft", first.get("status"));
            var history = (List<?>) first.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1)).contains(
                    "[open → draft] group update content {vars}"), String.valueOf(history));
            assertEquals("draft", task("show", "T-0002").get("status"));
        }
    }
}
