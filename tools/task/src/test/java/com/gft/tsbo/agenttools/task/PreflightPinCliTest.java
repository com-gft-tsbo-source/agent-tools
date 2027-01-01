package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.cli.Cli;
import com.gft.tsbo.agenttools.common.adapter.cli.Launcher;
import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Preflight Pin (Enforcing Preflight and ticket waits in at-task items 4, 5 and 7, Detailing P3 item 4), kept
 * in the Task's refs (Reference-native Preflight Pins): written by the end of a Preflight Run, checked by
 * {@code next} and {@code start}, and the moves to {@code draft} by {@code update} and {@code group update}; with a
 * real doc store and roadmap store.
 */
class PreflightPinCliTest {

    /** A Task with a Preflight reading the analyses, the tickets, the Tasks and plain files by glob. */
    private static final String TASK = "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, "
            + "\"inputs\": [{\"name\": \"tickets\", \"glob\": \"roadmap/ticket/*.md\"}, "
            + "{\"name\": \"analyses\", \"glob\": \"docs/analysis/*.md\"}, "
            + "{\"name\": \"tasks\", \"glob\": \"tasks/*.md\"}, {\"name\": \"sources\", \"glob\": \"src/*\"}]}";

    /** A Task reading the Map by glob, as a Detail Task does. */
    private static final String MAP_TASK = "{\"title\": \"Chart\", \"role\": \"meta\", \"preflight\": {}, "
            + "\"inputs\": [{\"name\": \"map\", \"glob\": \"roadmap/map/*.md\"}]}";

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
                "grilling", "--title", title, "--question", "Which one?", "--amends-none").get("handle");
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
    private Map<String, Object> validation(Map<String, Object> view) {
        return (Map<String, Object>) view.get("preflight-validation");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> refs(Map<String, Object> view) {
        return (List<Map<String, Object>>) view.getOrDefault("refs", List.of());
    }

    /** The Preflight Pins on the refs, as {@code <rel> <Handle>} to the pinned revision. */
    private Map<String, Long> pins(Map<String, Object> view) {
        var pins = new LinkedHashMap<String, Long>();
        for (var ref : refs(view)) {
            if (ref.get("pins") instanceof Map<?, ?> contexts && contexts.get("preflight") instanceof Map<?, ?> pin) {
                pins.put(ref.get("rel") + " " + ref.get("handle"), ((Number) pin.get("revision")).longValue());
            }
        }
        return pins;
    }

    /** The {@code via} of the {@code input} ref to {@code handle}. */
    private Object via(Map<String, Object> view, String handle) {
        return refs(view).stream().filter(r -> "input".equals(r.get("rel")) && handle.equals(r.get("handle")))
                .findFirst().orElseThrow().get("via");
    }

    /** The union of the glob matches: the {@code input} refs with {@code glob} in {@code via}. */
    private List<Object> matches(Map<String, Object> view) {
        return refs(view).stream().filter(r -> "input".equals(r.get("rel"))
                && ((List<?>) r.get("via")).contains("glob")).map(r -> r.get("handle")).toList();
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
            assertEquals(Map.of("revision", 3L, "policy", "v3"), validation(done));
            assertEquals(Map.of("input " + ticket, 3L, "input " + analysis, 1L), pins(done));
            assertEquals(List.of(ticket, analysis), matches(done));
            assertEquals(List.of("glob"), via(done, analysis));
            assertEquals(3L, done.get("revision"));
            var shown = task("show", "T-0001");
            assertEquals(validation(done), validation(shown));
            assertEquals(refs(done), refs(shown));
            var text = Files.readString(fileOf(done));
            assertTrue(text.contains("preflight-validation:") && !text.contains("preflight-pin:"), text);
        }

        @Test
        void anIdInputIsPinnedByItsHandle() {
            var done = preflighted("{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, \"inputs\": "
                    + "[{\"id\": \"" + analysis + "\", \"min-status\": \"draft\"}]}");

            assertEquals(Map.of("revision", 3L, "policy", "v3"), validation(done));
            assertEquals(Map.of("input " + analysis, 1L), pins(done));
            assertEquals(List.of("id"), via(done, analysis));
            assertEquals(List.of(), matches(done));
        }

        @Test
        void aRefinedTaskAwaitingApprovalHasItsPinAtTheRevisionOfFinish() {
            task("create", "--body", TASK);
            task("start", "T-0001", "--revision", "1");
            task("refine", "T-0001", "--revision", "2", "--description", "Build it well.");
            var done = task("finish", "T-0001");

            assertEquals("awaiting-approval", done.get("status"));
            assertEquals(done.get("revision"), validation(done).get("revision"));
            task("approve", "T-0001", "--revision", revision(done));
            var next = task("next");
            assertEquals("open", next.get("status"));
            assertEquals(List.of(), stale(next));
        }

        @Test
        void updateAndRefineRefuseThePin() {
            var record = "{\"preflight-validation\": {\"revision\": 1, \"policy\": \"v1\"}}";
            task("create", "--body", TASK);
            refused(2, "update", "T-0001", "--revision", "1", "--body", record);
            refused(2, "update", "T-0001", "--revision", "1", "--body", "{\"preflight-pin\": {\"revision\": 1}}");
            task("start", "T-0001", "--revision", "1");
            refused(2, "refine", "T-0001", "--revision", "2", "--body", record);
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
        void aChangedInputMapMakesItStaleOnNextAndStart() {
            var done = preflighted(MAP_TASK);
            assertEquals(Map.of("input MAP-0001", 1L), pins(done));
            updateMap();

            var run = refused(4, "start", "T-0001", "--revision", revision(done));

            assertEquals(List.of("MAP-0001 r1→r2"), run.problem().get("stale"));
            task("start", "T-0001", "--revision", revision(task("show", "T-0001")));
            assertEquals(Map.of("input MAP-0001", 2L), pins(task("finish", "T-0001")));
            ok(roadmap, "at-roadmap", "update", "MAP-0001", "--revision", "2", "--notes", "More");
            assertEquals(List.of("MAP-0001 r2→r3"), stale(task("next")));
        }

        @Test
        void finishKeepsThePinOfAnInputMapChangedDuringTheRun() {
            task("start", "T-0001", "--revision", revision(preflighted(MAP_TASK)));
            updateMap();

            assertEquals(Map.of("input MAP-0001", 1L), pins(task("finish", "T-0001")));
        }

        private void updateMap() {
            ok(roadmap, "at-roadmap", "update", "MAP-0001", "--revision", "1", "--notes", "Changed");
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
            assertEquals(Map.of("template", "preflight-task", "role", "coder", "approve", "human", "always", false),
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
            assertTrue(md.contains("preflight-validation"), md);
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

            assertEquals(Map.of("input " + analysis, 1L, "detailed-by " + named, 1L), pins(done));
            assertEquals(List.of(analysis), matches(done));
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

            assertEquals(3L, pins(done).get("detailed-by " + named));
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

            assertEquals(Map.of("input " + ticket, 4L, "input " + analysis, 1L), pins(done));
        }

        @Test
        void finishKeepsThePinnedRevisionOverAChangeOfAnotherRun() throws IOException {
            started();
            migrate("--run", "RUN-0001");
            handEdit(5, "- 2026-11-10T09:00:00Z r5 human:tester run RUN-0009 ticket update content {title} — x");

            var done = task("finish", "T-0001");

            assertEquals(Map.of("input " + ticket, 3L, "input " + analysis, 1L), pins(done));
        }
    }

    /**
     * A change of an input Document by one of the Task's own Runs (A Run on at-doc writes, A History for at-doc's
     * Documents): read from its History under the policy {@code v2}, by its content revision under {@code v1}.
     */
    @Nested
    class OwnDocumentRuns {

        /** T-0001 through its Preflight, then started by RUN-0001. */
        private void started() {
            var done = preflighted(TASK);
            task("start", "T-0001", "--revision", revision(done), "--run", "RUN-0001");
        }

        /** Revises the analysis by hand, then through {@code at-doc revise} with {@code run}. */
        private void revise(String... run) throws IOException {
            var shown = ok(doc, "at-doc", "show", analysis);
            Files.writeString(fileOf(shown), Files.readString(fileOf(shown)).replace("\n## History\n",
                    "\nMore findings.\n\n## History\n"));
            var args = new ArrayList<>(List.of("revise", analysis, "--revision", docRevision(analysis)));
            args.addAll(List.of(run));
            ok(doc, "at-doc", args.toArray(String[]::new));
        }

        private String restart() {
            task("release", "T-0001", "--outcome", "aborted");
            var run = cli.run("at-task", "start", "T-0001", "--revision", revision(task("show", "T-0001")));
            return run.exit() == 0 ? "started" : String.valueOf(run.problem().get("stale"));
        }

        @Test
        void aChangeByTheTasksRunDoesNotMakeItsPinStaleAndFinishMovesThePin() throws IOException {
            started();
            revise("--run", "RUN-0001");
            revise("--run", "RUN-0001");

            assertEquals("started", restart());
            assertEquals(Map.of("input " + ticket, 3L, "input " + analysis, 3L), pins(task("finish", "T-0001")));
        }

        @Test
        void aMixedChangeMakesItStale() throws IOException {
            started();
            revise("--run", "RUN-0001");
            revise("--run", "RUN-0009");

            assertEquals("[" + analysis + " r1→r3]", restart());
        }

        @Test
        void finishKeepsThePinOverAMixedChange() throws IOException {
            started();
            revise("--run", "RUN-0001");
            revise("--run", "RUN-0009");

            assertEquals(Map.of("input " + ticket, 3L, "input " + analysis, 1L), pins(task("finish", "T-0001")));
        }

        @Test
        void aChangeWithoutARunMakesItStale() throws IOException {
            started();
            revise();

            assertEquals("[" + analysis + " r1→r2]", restart());
        }

        @Test
        void aRevisionWithoutAHistoryLineMakesItStale() throws IOException {
            started();
            revise("--run", "RUN-0001");
            var file = fileOf(ok(doc, "at-doc", "show", analysis));
            var text = Files.readString(file);
            // A write before the Document had a History: r3 without its line.
            Files.writeString(file, text.replace("revision: 2\n", "revision: 3\n")
                    .replace("content-revision: 2\n", "content-revision: 3\n"));

            assertEquals("[" + analysis + " r1→r3]", restart());
        }

        @Test
        void aLifecycleChangeByAnotherRunIsNone() throws IOException {
            started();
            revise("--run", "RUN-0001");
            ok(doc, "at-doc", "submit", analysis, "--revision", "2", "--run", "RUN-0009");

            assertEquals("started", restart());
        }

        @Test
        void aV1RecordStillComparesTheContentRevision() throws IOException {
            started();
            var file = ws.resolve("tasks").resolve(Files.list(ws.resolve("tasks"))
                    .filter(p -> p.getFileName().toString().startsWith("T-0001")).findFirst().orElseThrow()
                    .getFileName());
            Files.writeString(file, Files.readString(file).replace("  policy: v3\n", "  policy: v1\n"));
            revise("--run", "RUN-0001");

            assertEquals("[" + analysis + " r1→r2]", restart());
        }
    }

    /** Where the Pin is kept: one ref per target, its selections in {@code via} (Reference-native Preflight Pins). */
    @Nested
    class InRefs {

        private Map<String, Object> preflightAgain() {
            task("start", "T-0001", "--revision", revision(task("show", "T-0001")));
            return task("finish", "T-0001");
        }

        @Test
        void anIdInputAGlobAlsoMatchesHasOneRefWithBothSelections() {
            var done = preflighted("{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, \"inputs\": "
                    + "[{\"name\": \"parser\", \"id\": \"" + analysis + "\", \"min-status\": \"draft\"}, "
                    + "{\"name\": \"analyses\", \"glob\": \"docs/analysis/*.md\"}]}");

            assertEquals(Map.of("input " + analysis, 1L), pins(done));
            assertEquals(List.of("id", "glob"), via(done, analysis));
            assertEquals(List.of(analysis), matches(done));
        }

        @Test
        void twoOverlappingGlobsShareOneRefAndItsTargetVanishesFromTheUnion() throws IOException {
            // A second analysis keeps the globs matching once the first is gone.
            var lexer = (String) ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Lexer").get("handle");
            var done = preflighted("{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, \"inputs\": "
                    + "[{\"name\": \"analyses\", \"glob\": \"docs/analysis/*.md\"}, "
                    + "{\"name\": \"docs\", \"glob\": \"docs/*/*.md\"}]}");

            assertEquals(Map.of("input " + analysis, 1L, "input " + lexer, 1L), pins(done));
            assertEquals(2, refs(done).size(), String.valueOf(refs(done)));
            assertEquals(List.of("glob"), via(done, analysis));
            Files.delete(fileOf(ok(doc, "at-doc", "show", analysis)));
            assertEquals(List.of("vanished match " + analysis), stale(task("next")));
        }

        @Test
        void anAwaitedTicketAGlobMatchesHasTwoRefsEachWithItsPin() {
            task("create", "--body", TASK);
            task("update", "T-0001", "--revision", "1", "--awaits", ticket);
            task("start", "T-0001", "--revision", "2");

            var done = task("finish", "T-0001");

            assertEquals(Map.of("awaits " + ticket, 3L, "input " + ticket, 3L, "input " + analysis, 1L), pins(done));
            assertEquals(List.of(ticket, analysis), matches(done));
        }

        @Test
        void aNewPreflightReplacesTheMaterializedReferencesAndAnAwaitsRefThatStaysKeepsItsPin() {
            task("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}, \"inputs\": "
                    + "[{\"name\": \"parser\", \"id\": \"" + analysis + "\", \"min-status\": \"draft\"}]}");
            task("update", "T-0001", "--revision", "1", "--awaits", ticket);
            task("start", "T-0001", "--revision", "2");
            var done = task("finish", "T-0001");
            var other = decided("Which lexer");

            var updated = task("update", "T-0001", "--revision", revision(done), "--body",
                    "{\"inputs\": [], \"awaits\": [\"" + ticket + "\", \"" + other + "\"]}");
            assertEquals("draft", updated.get("status"));
            assertEquals(Map.of("awaits " + ticket, 3L, "input " + analysis, 1L), pins(updated));

            var again = preflightAgain();
            assertEquals(Map.of("awaits " + ticket, 3L, "awaits " + other, 3L), pins(again));
        }

        @Test
        void aPinnedRefWhoseTargetVanishedIsStale() throws IOException {
            // A vanished input holds the Task back by itself; a vanished Detail ticket only through the Pin.
            task("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}}");
            var named = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind",
                    "detail", "--title", "Detailing T-0001", "--question", "How?", "--tasks", "T-0001")
                    .get("handle");
            task("start", "T-0001", "--revision", "1");
            assertEquals(Map.of("detailed-by " + named, 1L), pins(task("finish", "T-0001")));
            Files.delete(fileOf(ok(roadmap, "at-roadmap", "ticket", "show", named)));

            assertEquals(List.of("vanished " + named), stale(task("next")));
        }

        @Test
        void anAwaitedTicketThatVanishedIsStale() throws IOException {
            task("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}}");
            task("update", "T-0001", "--revision", "1", "--awaits", ticket);
            task("start", "T-0001", "--revision", "2");
            assertEquals(Map.of("awaits " + ticket, 3L), pins(task("finish", "T-0001")));
            Files.delete(fileOf(ok(roadmap, "at-roadmap", "ticket", "show", ticket)));

            assertEquals(List.of("vanished " + ticket), stale(task("next")));
        }

        @Test
        void aTaskThatStillHasTheLegacyPinIsALintErrorThatNextAndStartRefuse() throws IOException {
            var done = preflighted("{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}}");
            var file = fileOf(done);
            var text = Files.readString(file);
            assertTrue(text.contains("preflight-validation:\n  revision: 3\n  policy: v3\n"), text);
            Files.writeString(file, text.replace("preflight-validation:\n  revision: 3\n  policy: v3\n",
                    "preflight-pin:\n  revision: 3\n  refs: {}\n  matches: []\n"));

            var next = refused(5, "next");
            var start = refused(5, "start", "T-0001", "--revision", "3");
            var lint = refused(5, "lint");

            for (var run : List.of(next, start)) {
                assertTrue(run.stderr().contains("T-0001 still has the legacy preflight-pin; a human converts it "
                        + "with at-migrate preflight-pins."), run.stderr());
            }
            assertTrue(lint.stdout().contains("still has the legacy preflight-pin, which only at-migrate reads; next "
                    + "and start refuse it until a human runs at-migrate preflight-pins."), lint.stdout());
            assertEquals("open", task("show", "T-0001").get("status"));
        }

        @Test
        void aPreflightPinAndAnOrdinaryPinOnOneTargetDoNotOverwriteEachOther() throws IOException {
            var created = task("create", "--body", TASK);
            var file = fileOf(created);
            var text = Files.readString(file);
            assertTrue(text.contains("refs: []\n"), text);
            Files.writeString(file, text.replace("refs: []\n", "refs:\n  - id: " + analysis + "@1\n"
                    + "    rel: derives-from\n"));
            task("reindex");
            task("start", "T-0001", "--revision", "1");
            var done = task("finish", "T-0001");
            var derived = refs(done).stream().filter(r -> "derives-from".equals(r.get("rel"))).findFirst()
                    .orElseThrow();
            var input = refs(done).stream().filter(r -> "input".equals(r.get("rel"))
                    && analysis.equals(r.get("handle"))).findFirst().orElseThrow();
            assertEquals(1L, derived.get("revision"));
            assertFalse(derived.containsKey("pins"), String.valueOf(derived));
            assertFalse(input.containsKey("revision"), String.valueOf(input));

            reviseAnalysis();
            assertEquals(List.of(analysis + " r1→r2"), stale(task("next")));
            var again = preflightAgain();

            assertEquals(2L, pins(again).get("input " + analysis));
            assertEquals(1L, refs(again).stream().filter(r -> "derives-from".equals(r.get("rel"))).findFirst()
                    .orElseThrow().get("revision"));
        }

        @Test
        void aRunOfThePreflightIsNamedInTheValidationRecord() {
            task("create", "--body", TASK);
            task("start", "T-0001", "--revision", "1", "--run", "RUN-0001");

            var done = task("finish", "T-0001");

            assertEquals(Map.of("revision", 3L, "policy", "v3", "run", "RUN-0001"), validation(done));
        }

        @Test
        void aConcurrentWriteOfTheTaskAtFinishFailsAndWritesNoPin() throws IOException {
            task("create", "--body", TASK);
            task("start", "T-0001", "--revision", "1");
            var file = fileOf(task("show", "T-0001"));
            var analysisFile = fileOf(ok(doc, "at-doc", "show", analysis));
            // Another process writes the Task while finish reads the inputs it pins.
            var files = new ForeignWrite(analysisFile, () -> {
                try {
                    Files.writeString(file, Files.readString(file).replaceFirst("revision: 2\n", "revision: 3\n"));
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });

            var run = launch(files, "finish", "T-0001");

            assertEquals(4, run, Files.readString(file));
            assertTrue(files.fired());
            var text = Files.readString(file);
            assertFalse(text.contains("preflight-validation") || text.contains("rel: input"), text);
        }
    }

    /** {@code at-task} launched over {@code files}, as {@link CliHarness} launches it; the exit code. */
    private int launch(TextFiles files, String... args) {
        var services = new Cli.Services(cli.environment(), files, new SnakeYamlCodec(), new GsonJsonCodec(),
                new ByteArrayInputStream(new byte[0]), new PrintStream(new ByteArrayOutputStream(), true,
                StandardCharsets.UTF_8), new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8),
                Clock.fixed(CliHarness.NOW, ZoneOffset.UTC), CliHarness.CONTRACTS);
        return Launcher.launch("at-task", List.of(args), List.of(new TaskModule()), services);
    }

    /** The files, with {@code write} run once on the first read of {@code trigger}. */
    private static final class ForeignWrite implements TextFiles {

        private final TextFiles files = new NioTextFiles();
        private final Path trigger;
        private final Runnable write;
        private boolean fired;

        ForeignWrite(Path trigger, Runnable write) {
            this.trigger = trigger.toAbsolutePath().normalize();
            this.write = write;
        }

        boolean fired() {
            return fired;
        }

        @Override
        public Optional<String> read(Path path) {
            if (!fired && path.toAbsolutePath().normalize().equals(trigger)) {
                fired = true;
                write.run();
            }
            return files.read(path);
        }

        @Override
        public Optional<byte[]> bytes(Path path) {
            return files.bytes(path);
        }

        @Override
        public boolean isDirectory(Path path) {
            return files.isDirectory(path);
        }

        @Override
        public List<Path> list(Path dir) {
            return files.list(dir);
        }

        @Override
        public void write(Path path, String text) {
            files.write(path, text);
        }

        @Override
        public List<Path> glob(Path root, String glob) {
            return files.glob(root, glob);
        }

        @Override
        public void delete(Path path) {
            files.delete(path);
        }

        @Override
        public Optional<Instant> modified(Path path) {
            return files.modified(path);
        }

        @Override
        public Optional<Stamp> stamp(Path path) {
            return files.stamp(path);
        }

        @Override
        public Lock lock(Path path) {
            return files.lock(path);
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
