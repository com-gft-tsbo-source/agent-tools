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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What {@code start} records of a Task's inputs, what the end of a Preflight pins of it and what the end of an Execute
 * Run names (An input that changes during its Task's Preflight, A new glob match created by a Task's own Run, Inputs a
 * Preflight adds, creates or loses); with a real doc store and roadmap store.
 */
class InputsAtStartCliTest {

    private static final String TASK = "{\"title\": \"Build\", \"role\": \"coder\", \"inputs\": "
            + "[{\"name\": \"analyses\", \"glob\": \"docs/analysis/*.md\"}]%s}";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private CliHarness doc;
    private CliHarness roadmap;
    private String parser;
    private String lexer;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        roadmap = new CliHarness(new RoadmapModule(), ws, dir.resolve("home"));
        for (var h : List.of(cli, doc, roadmap)) {
            h.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        }
        parser = analysis("Parser");
        lexer = analysis("Lexer");
        ok(roadmap, "at-roadmap", "create", "--title", "Roadmap", "--destination", "Done");
    }

    private Map<String, Object> ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> task(String... args) {
        return ok(cli, "at-task", args);
    }

    private String analysis(String title, String... run) {
        var args = new ArrayList<>(List.of("create", "--type", "analysis", "--title", title));
        args.addAll(List.of(run));
        return (String) ok(doc, "at-doc", args.toArray(String[]::new)).get("handle");
    }

    private Path file(String handle) {
        return ws.resolve(String.valueOf(ok(doc, "at-doc", "show", handle).get("path")));
    }

    private void revise(String handle, String... run) throws IOException {
        var frontmatter = (Map<?, ?>) ok(doc, "at-doc", "show", handle).get("frontmatter");
        var file = file(handle);
        Files.writeString(file, Files.readString(file).replace("\n## History\n", "\nMore.\n\n## History\n"));
        var args = new ArrayList<>(List.of("revise", handle, "--revision",
                String.valueOf(frontmatter.get("revision"))));
        args.addAll(List.of(run));
        ok(doc, "at-doc", args.toArray(String[]::new));
    }

    private String detail(String... run) {
        var args = new ArrayList<>(List.of("ticket", "create", "--map", "MAP-0001", "--kind", "detail", "--title",
                "Detailing", "--question", "How?", "--tasks", "T-0001"));
        args.addAll(List.of(run));
        return (String) ok(roadmap, "at-roadmap", args.toArray(String[]::new)).get("handle");
    }

    private void resolve(String ticket, int revision) {
        ok(roadmap, "at-roadmap", "claim", ticket, "--revision", String.valueOf(revision));
        ok(roadmap, "at-roadmap", "ticket", "resolve", ticket, "--revision", String.valueOf(revision + 1),
                "--resolution", "So.", "--gist", "So.");
    }

    private Map<String, Object> create() {
        return task("create", "--body", TASK.formatted(""));
    }

    private Map<String, Object> start(String... run) {
        var args = new ArrayList<>(List.of("start", "T-0001", "--revision",
                String.valueOf(task("show", "T-0001").get("revision"))));
        args.addAll(List.of(run));
        return task(args.toArray(String[]::new));
    }

    private void refine(String... change) {
        var args = new ArrayList<>(List.of("refine", "T-0001", "--revision",
                String.valueOf(task("show", "T-0001").get("revision"))));
        args.addAll(List.of(change));
        task(args.toArray(String[]::new));
    }

    /** A Task in its Preflight Run RUN-0001. */
    private void preflight() {
        create();
        start("--run", "RUN-0001");
    }

    /** A Task in its Execute Run RUN-0002, after a Preflight without a change. */
    private void execute() {
        preflight();
        task("finish", "T-0001");
        start("--run", "RUN-0002");
    }

    private String text() throws IOException {
        return Files.readString(ws.resolve(String.valueOf(task("show", "T-0001").get("path"))));
    }

    private String last(Map<String, Object> shown) {
        var history = (List<?>) shown.get("history");
        return String.valueOf(history.get(history.size() - 1));
    }

    /** What the start after a finished Preflight finds changed; empty when it starts the Execute Run. */
    private List<?> stale() {
        var shown = task("show", "T-0001");
        if ("awaiting-approval".equals(shown.get("status"))) {
            shown = task("approve", "T-0001", "--revision", String.valueOf(shown.get("revision")));
        }
        var run = cli.run("at-task", "start", "T-0001", "--revision", String.valueOf(shown.get("revision")));
        if (run.exit() == 0) {
            assertEquals("execute", run.jsonObject().get("stage"));
            return List.of();
        }
        assertEquals(4, run.exit(), run.stderr());
        assertEquals("draft", task("show", "T-0001").get("status"));
        return (List<?>) run.problem().get("stale");
    }

    /** The Preflight Pins as {@code <rel> <Handle>} to the revision. */
    private Map<String, Object> pins(Map<String, Object> shown) {
        var pins = new LinkedHashMap<String, Object>();
        for (var item : (List<?>) shown.getOrDefault("refs", List.of())) {
            var ref = (Map<?, ?>) item;
            if (ref.get("pins") instanceof Map<?, ?> contexts) {
                pins.put(ref.get("rel") + " " + ref.get("handle"),
                        ((Map<?, ?>) contexts.get("preflight")).get("revision"));
            }
        }
        return pins;
    }

    @Nested
    class TheRecord {

        @Test
        void everyStartWritesItAndTheEndOfTheRunRemovesIt() throws IOException {
            create();
            var named = detail();
            start();
            assertTrue(text().contains("inputs-at-start:\n  revisions:\n    " + parser + ": 1\n    " + lexer
                    + ": 1\n    " + named + ": 1\n  matches:\n"), text());
            task("release", "T-0001", "--outcome", "aborted");
            assertFalse(text().contains("inputs-at-start"), text());

            start();
            task("finish", "T-0001");
            assertFalse(text().contains("inputs-at-start"), text());

            start();
            assertTrue(text().contains("inputs-at-start:"), text());
            task("blocker", "add", "T-0001", "--question", "Which?");
            assertFalse(text().contains("inputs-at-start"), text());
        }

        @Test
        void updateAndRefineRefuseIt() {
            preflight();
            var body = "{\"inputs-at-start\": {\"revisions\": {}, \"matches\": [], \"details\": []}}";

            assertEquals(2, cli.run("at-task", "update", "T-0001", "--revision", "2", "--body", body).exit());
            assertEquals(2, cli.run("at-task", "refine", "T-0001", "--revision", "2", "--body", body).exit());
        }
    }

    @Nested
    class APreflight {

        @Test
        void aChangeBySomebodyElseLeadsToANewPreflightAndFinishSucceeds() throws IOException {
            preflight();
            revise(parser);
            revise(lexer, "--run", "RUN-0009");

            var done = task("finish", "T-0001");

            assertEquals("open", done.get("status"));
            assertEquals(Map.of("input " + parser, 1L, "input " + lexer, 1L), pins(done));
            assertEquals(List.of(parser + " r1→r2", lexer + " r1→r2"), stale());
            start();
            task("finish", "T-0001");
            assertEquals(List.of(), stale());
        }

        @Test
        void aNewMatchAndANewDetailTicketOfSomebodyElseLeadToOne() {
            preflight();
            var other = analysis("Emitter");
            var named = detail();

            assertEquals(Map.of("input " + parser, 1L, "input " + lexer, 1L), pins(task("finish", "T-0001")));
            assertEquals(List.of("new match " + other, "new Detail ticket " + named), stale());
        }

        @Test
        void changesAndNewMatchesOfItsOwnRunDoNotAndArePinned() throws IOException {
            preflight();
            revise(parser, "--run", "RUN-0001");
            var own = analysis("Emitter", "--run", "RUN-0001");
            revise(own, "--run", "RUN-0001");
            var named = detail("--run", "RUN-0001");

            assertEquals(Map.of("input " + parser, 2L, "input " + lexer, 1L, "input " + own, 2L,
                    "detailed-by " + named, 1L), pins(task("finish", "T-0001")));
            assertEquals(List.of(), stale());
        }

        @Test
        void anOwnMatchSomebodyElseChangedLeadsToOne() throws IOException {
            preflight();
            var own = analysis("Emitter", "--run", "RUN-0001");
            revise(own);

            assertEquals(1L, pins(task("finish", "T-0001")).get("input " + own));
            assertEquals(List.of(own + " r1→r2"), stale());
        }

        @Test
        void aMatchThatLeftTheGlobLeadsToOne() throws IOException {
            task("create", "--body", TASK.formatted("").replace("*.md", "*er.md"));
            start("--run", "RUN-0001");
            var file = file(lexer);
            Files.move(file, file.resolveSibling(lexer + "-tokens.md"));

            assertEquals(Map.of("input " + parser, 1L, "input " + lexer, 1L), pins(task("finish", "T-0001")));
            assertEquals(List.of("vanished match " + lexer), stale());
            start();
            assertEquals(Map.of("input " + parser, 1L), pins(task("finish", "T-0001")));
            assertEquals(List.of(), stale());
        }

        @Test
        void aDeletedInputLeavesNoPinAndFinishSucceeds() throws IOException {
            preflight();
            Files.delete(file(lexer));

            var done = task("finish", "T-0001", "--summary", "checked");

            assertEquals("open", done.get("status"));
            assertFalse(done.containsKey("preflight-validation"), String.valueOf(done));
            assertTrue(last(done).endsWith("finished the Preflight: checked; no Preflight Pin, gone since the start: "
                    + lexer), last(done));
            assertEquals(List.of("no Pin"), stale());
            start();
            task("finish", "T-0001");
            assertEquals(List.of(), stale());
        }

        @Test
        void anInputOfAnOlderRevisionLeavesNoPin() throws IOException {
            var before = Files.readString(file(lexer));
            revise(lexer);
            preflight();
            // Another branch checked out: the file as it was.
            Files.writeString(file(lexer), before);

            var done = task("finish", "T-0001");

            assertTrue(last(done).contains("gone since the start: " + lexer), last(done));
            assertEquals(List.of("no Pin"), stale());
        }

        @Test
        void aChangedAwaitedTicketLeadsToOne() {
            create();
            var ticket = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind",
                    "grilling", "--title", "Which", "--question", "Which?", "--amends-none").get("handle");
            start("--run", "RUN-0001");
            refine("--body", "{\"awaits\": [\"" + ticket + "\"]}");
            resolve(ticket, 1);

            assertEquals(1L, pins(task("finish", "T-0001")).get("awaits " + ticket));
            assertEquals(List.of(ticket + " r1→r3"), stale());
        }

        @Test
        void aRunStartedWithoutTheRecordPinsWhatItFinds() throws IOException {
            preflight();
            withoutRecord();
            revise(parser);

            assertEquals(Map.of("input " + parser, 2L, "input " + lexer, 1L), pins(task("finish", "T-0001")));
            assertEquals(List.of(), stale());
        }
    }

    @Nested
    class ARefine {

        @Test
        void anInputItAddsIsPinnedAtItsRevisionThenWithoutARunToo() throws IOException {
            create();
            start();
            var named = detail();
            resolve(named, 1);
            refine("--input", "detail=roadmap/ticket/" + named + "-*.md");

            assertEquals(Map.of("input " + parser, 1L, "input " + lexer, 1L, "input " + named, 3L,
                    "detailed-by " + named, 3L), pins(task("finish", "T-0001")));
            assertEquals(List.of(), stale());
        }

        @Test
        void aChangeAfterItLeadsToANewPreflight() {
            create();
            start();
            var named = detail();
            refine("--input", "detail=roadmap/ticket/" + named + "-*.md");
            ok(roadmap, "at-roadmap", "ticket", "update", named, "--revision", "1", "--question", "How exactly?");
            resolve(named, 2);

            assertEquals(1L, pins(task("finish", "T-0001")).get("input " + named));
            assertEquals(List.of(named + " r1→r4"), stale());
        }

        @Test
        void anInputItRemovesIsNoVanishedMatch() {
            preflight();
            refine("--body", "{\"inputs\": [{\"name\": \"parser\", \"id\": \"" + parser
                    + "\", \"min-status\": \"draft\"}]}");

            assertEquals(Map.of("input " + parser, 1L), pins(task("finish", "T-0001")));
            assertEquals(List.of(), stale());
        }

        @Test
        void aChangeBeforeItOfAnInputThatStaysIsStillSeen() throws IOException {
            preflight();
            revise(parser);
            refine("--input", "extra=docs/analysis/" + lexer + "-*.md");

            task("finish", "T-0001");

            assertEquals(List.of(parser + " r1→r2"), stale());
        }
    }

    @Nested
    class AnExecuteRun {

        @Test
        void itsHistoryLineNamesExactlyTheChangedInputs() throws IOException {
            execute();
            revise(parser);
            var other = analysis("Emitter");
            revise(lexer, "--run", "RUN-0002");
            analysis("Linker", "--run", "RUN-0002");

            var done = task("finish", "T-0001", "--summary", "built");

            assertEquals("done", done.get("status"));
            assertTrue(last(done).endsWith("finish lifecycle — finished: built; inputs changed since the start: "
                    + "new match " + other + ", " + parser + " r1→r2"), last(done));
        }

        @Test
        void aLifecycleChangeAndOwnChangesAreNotNamed() throws IOException {
            execute();
            revise(parser, "--run", "RUN-0002");
            ok(doc, "at-doc", "submit", lexer, "--revision", "1");

            assertTrue(last(task("finish", "T-0001")).endsWith("— finished"));
        }

        @Test
        void aChangeBetweenThePreflightAndTheStartIsNotNamedAgain() throws IOException {
            execute();
            revise(parser);
            task("release", "T-0001", "--outcome", "aborted");
            assertEquals(List.of(parser + " r1→r2"), stale());
            start();
            task("finish", "T-0001");
            start();

            assertTrue(last(task("finish", "T-0001")).endsWith("— finished"));
        }

        @Test
        void aVanishedInputIsNamed() throws IOException {
            execute();
            Files.delete(file(lexer));

            assertTrue(last(task("finish", "T-0001")).endsWith("inputs changed since the start: vanished match "
                    + lexer));
        }

        @Test
        void itsNewMatchJoinsThePin() throws IOException {
            execute();
            var own = analysis("Emitter", "--run", "RUN-0002");
            revise(own, "--run", "RUN-0002");

            var done = task("finish", "T-0001");

            assertEquals(Map.of("input " + parser, 1L, "input " + lexer, 1L, "input " + own, 2L), pins(done));
        }

        @Test
        void itsNewMatchDoesNotMakeThePinStaleWhenTheRunIsReleased() {
            execute();
            analysis("Emitter", "--run", "RUN-0002");
            task("release", "T-0001", "--outcome", "aborted");

            assertEquals(List.of(), stale());
        }

        @Test
        void itsNewMatchSomebodyElseChangedDoes() throws IOException {
            execute();
            var own = analysis("Emitter", "--run", "RUN-0002");
            revise(own);
            task("release", "T-0001", "--outcome", "aborted");

            assertEquals(List.of(own + " r1→r2"), stale());
        }

        @Test
        void theEndingOfADueQualityCheckStaysLast() throws IOException {
            task("create", "--body", TASK.formatted(", \"quality-check\": {\"template\": \"path:check.md\"}"));
            start("--run", "RUN-0001");
            task("finish", "T-0001");
            start("--run", "RUN-0002");
            revise(parser);

            var done = task("finish", "T-0001");

            assertEquals("quality-check", done.get("stage"));
            assertTrue(last(done).endsWith("; inputs changed since the start: " + parser
                    + " r1→r2; Quality check due"), last(done));
        }

        @Test
        void aRunStartedWithoutTheRecordNamesNothing() throws IOException {
            execute();
            withoutRecord();
            revise(parser);

            assertTrue(last(task("finish", "T-0001")).endsWith("— finished"));
        }
    }

    @Test
    void aRunThatHeldTheReviewIsNoRunOfTheTask() throws IOException {
        task("create", "--body", TASK.formatted(", \"review\": \"agent\""));
        start("--run", "RUN-0001");
        task("finish", "T-0001");
        start("--run", "RUN-0002");
        revise(lexer, "--run", "RUN-0002");
        var inReview = task("finish", "T-0001");
        task("review", "claim", "T-0001", "--revision", String.valueOf(inReview.get("revision")), "--run", "RUN-0003");
        revise(parser, "--run", "RUN-0003");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "changes-requested")
                .get("handle");
        ok(doc, "at-review", "submit", report, "--revision", "1");

        assertTrue(stale().contains(parser + " r1→r2"));
    }

    /** The Task as a {@code start} before the record left it. */
    private void withoutRecord() throws IOException {
        var file = ws.resolve(String.valueOf(task("show", "T-0001").get("path")));
        var text = Files.readString(file);
        var without = text.replaceFirst("(?m)^inputs-at-start:\\n(?:[ -].*\\n)+", "");
        assertFalse(without.equals(text) || without.contains("inputs-at-start"), without);
        Files.writeString(file, without);
        task("reindex");
    }
}
