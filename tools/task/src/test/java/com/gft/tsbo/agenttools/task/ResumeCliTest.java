package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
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
 * {@code resume} and the waiting human (Drafts and Consult Levels items 11, 13, 14, 15 and 17): back from
 * {@code awaiting-human} to the entry status of the Stage, with Decisions or a human's reason; {@code cancel} and
 * {@code redo} abandon the open entry; {@code next} lists the Task in {@code waiting-for-human} and hands out the rest.
 */
class ResumeCliTest {

    private static final String HUMAN = "human:tester";
    private static final String AGENT = "agent:coder";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        as(HUMAN);
        Files.writeString(ws.resolve("questions.md"), "1. Which store?\n   Recommended: the file store.\n");
        Files.writeString(ws.resolve("progress.md"), "The parser is done; the writer waits for the store.\n");
        Files.writeString(ws.resolve("round.md"), "The file store, said the human.\n");
        Files.writeString(ws.resolve("decisions.md"), "Use the file store.\n");
    }

    private void as(String author) {
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author);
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

    private String file() throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return Files.readString(files.filter(p -> p.getFileName().toString().startsWith("T-0001-"))
                    .findFirst().orElseThrow());
        }
    }

    private String history() {
        return String.valueOf(json("show", "T-0001").get("history"));
    }

    private String status() {
        return String.valueOf(json("show", "T-0001").get("status"));
    }

    private String revision() {
        return String.valueOf(json("show", "T-0001").get("revision"));
    }

    /** T-0001 with a Preflight (allowed to consult), its Preflight Run started. */
    private void inPreflight(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--consult.preflight.level", "allowed"));
        args.addAll(List.of(more));
        ok(args.toArray(String[]::new));
        ok("next", "--claim", "--run", "RUN-1");
    }

    /** T-0001 without a Preflight (allowed to consult), its Execute Run started. */
    private void inExecute(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--no-preflight", "--review", "none",
                "--consult.execute.level", "allowed"));
        args.addAll(List.of(more));
        ok(args.toArray(String[]::new));
        ok("next", "--claim", "--run", "RUN-1");
    }

    private void consulted() {
        ok("consult", "T-0001", "--run", "RUN-1", "--questions", "questions.md", "--progress", "progress.md");
    }

    private void decided() {
        ok("dialogue", "T-0001", "--entry", "decisions.md", "--decisions");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> entry(int number) {
        var entries = (List<Map<String, Object>>) json("show", "T-0001").get("dialogue");
        return entries.get(number - 1);
    }

    @Nested
    class Resume {

        @Test
        void aPreflightReturnsToDraftWithTheDecisions() {
            inPreflight();
            consulted();
            decided();
            String before = revision();
            as(AGENT);
            var task = json("resume", "T-0001", "--revision", before);
            assertEquals("draft", task.get("status"));
            assertEquals("preflight", task.get("stage"));
            assertEquals(Long.parseLong(before) + 1, task.get("revision"));
            assertEquals(0L, task.get("attempts"));
            assertTrue(history().contains("[awaiting-human → draft] resume lifecycle — resumed the Preflight with "
                    + "the Decisions of D1"), history());
            assertEquals("T-0001", json("next").get("handle"), "its Preflight is handed out again");
        }

        @Test
        void executeReturnsToOpen() throws IOException {
            inExecute();
            consulted();
            decided();
            var task = json("resume", "T-0001", "--revision", revision());
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
            assertFalse(file().contains("\nstage:"), file());
            assertTrue(history().contains("[awaiting-human → open] resume lifecycle — resumed the Execute with the "
                    + "Decisions of D1"), history());
        }

        @Test
        void withoutDecisionsItIsRefused() {
            inExecute();
            consulted();
            ok("dialogue", "T-0001", "--entry", "round.md");
            as(AGENT);
            assertTrue(refused(5, "resume", "T-0001", "--revision", revision()).contains("Decisions"));
            as(HUMAN);
            refused(5, "resume", "T-0001", "--revision", revision());
            assertEquals("awaiting-human", status());
        }

        @Test
        void anAgentCannotGiveAReason() {
            inExecute();
            consulted();
            as(AGENT);
            assertTrue(refused(5, "resume", "T-0001", "--revision", revision(), "--reason", "enough").contains(
                    "human"));
            decided();
            refused(5, "resume", "T-0001", "--revision", revision(), "--reason", "enough");
            assertEquals("awaiting-human", status());
        }

        @Test
        void aHumansReasonResumesWithoutDecisionsAndClosesTheEntry() throws IOException {
            inExecute();
            consulted();
            ok("resume", "T-0001", "--revision", revision(), "--reason", "answered by phone");
            assertEquals("open", status());
            assertTrue(history().contains("[awaiting-human → open] resume lifecycle — resumed the Execute without "
                    + "Decisions: answered by phone"), history());
            assertTrue(file().contains("#### Resumed\n\nanswered by phone\n\n## History"), file());
            assertEquals("answered by phone", entry(1).get("resumed"));
            assertEquals(false, entry(1).get("open"));
            ok("start", "T-0001", "--revision", revision(), "--run", "RUN-2");
            ok("dialogue", "T-0001", "--entry", "round.md");
            assertEquals(true, entry(2).get("open"), "a later round opens a new entry");
        }

        @Test
        void aHumansReasonBesideDecisionsIsRecorded() {
            inExecute();
            consulted();
            decided();
            ok("resume", "T-0001", "--revision", revision(), "--reason", "checked");
            assertTrue(history().contains("resumed the Execute with the Decisions of D1: checked"), history());
            assertEquals("", entry(1).get("resumed"));
        }

        @Test
        void onlyAnAwaitingHumanTaskResumesAtItsRevision() {
            inExecute();
            assertTrue(refused(5, "resume", "T-0001", "--revision", revision()).contains("awaiting-human"));
            consulted();
            decided();
            refused(4, "resume", "T-0001", "--revision", "1");
            assertEquals("awaiting-human", status());
        }

        @Test
        void theReturnIsNoNewEntryIntoTheStage() throws IOException {
            Files.writeString(ws.resolve(".agent-tools/config.yaml"), "task:\n  consult-limit: 1\n");
            inExecute();
            consulted();
            decided();
            ok("resume", "T-0001", "--revision", revision());
            ok("start", "T-0001", "--revision", revision(), "--run", "RUN-2");
            assertEquals(5, cli.run("at-task", "consult", "T-0001", "--run", "RUN-2", "--questions",
                    "questions.md", "--progress", "progress.md").exit());
        }

        @Test
        void theMarkdownOutputShowsTheTask() {
            inExecute();
            consulted();
            decided();
            String md = ok("resume", "T-0001", "--revision", revision(), "--format", "md").stdout();
            assertTrue(md.contains("| status ") && md.contains("open"), md);
        }
    }

    @Nested
    class LeavingTheDialogue {

        @Test
        void cancelAbandonsTheOpenEntry() throws IOException {
            inExecute();
            consulted();
            ok("cancel", "T-0001", "--revision", revision(), "--reason", "no longer needed");
            assertEquals("cancelled", status());
            assertTrue(history().contains("[awaiting-human → cancelled] cancel lifecycle — cancelled: no longer "
                    + "needed; Dialogue D1 abandoned"), history());
            assertTrue(file().contains("#### Abandoned\n\ncancelled: no longer needed\n\n## History"), file());
            assertEquals("cancelled: no longer needed", entry(1).get("abandoned"));
            refused(5, "resume", "T-0001", "--revision", revision());
        }

        @Test
        void aDecidedEntryIsNotAbandoned() throws IOException {
            inExecute();
            consulted();
            decided();
            ok("cancel", "T-0001", "--revision", revision());
            assertFalse(history().contains("abandoned"), history());
            assertFalse(file().contains("#### Abandoned"), file());
        }

        @Test
        void redoReopensAndAbandons() throws IOException {
            inExecute();
            consulted();
            var redo = json("redo", "--entry", "T-0001");
            assertEquals(List.of("T-0001"), redo.get("reopened"));
            var task = json("show", "T-0001");
            assertEquals("open", task.get("status"));
            assertEquals(0L, task.get("attempts"));
            assertTrue(history().contains("[awaiting-human → open] redo lifecycle — reopened: redo T-0001; "
                    + "Dialogue D1 abandoned"), history());
            assertTrue(file().contains("#### Abandoned\n\nreopened: redo T-0001\n"), file());
            refused(5, "resume", "T-0001", "--revision", revision());
            ok("next", "--claim", "--run", "RUN-2");
            ok("dialogue", "T-0001", "--entry", "round.md");
            assertEquals(true, entry(2).get("open"));
        }

        @Test
        void redoToDraftSendsAConsultingPreflightBack() {
            inPreflight();
            consulted();
            ok("redo", "--entry", "T-0001", "--to", "draft");
            assertEquals("draft", status());
            assertTrue(history().contains("[awaiting-human → draft] redo lifecycle — reopened: redo T-0001; "
                    + "Dialogue D1 abandoned"), history());
        }

        @Test
        void redoEntersTheStageAnew() throws IOException {
            Files.writeString(ws.resolve(".agent-tools/config.yaml"), "task:\n  consult-limit: 1\n");
            inExecute();
            consulted();
            ok("redo", "--entry", "T-0001");
            ok("next", "--claim", "--run", "RUN-2");
            ok("consult", "T-0001", "--run", "RUN-2", "--questions", "questions.md", "--progress", "progress.md");
            assertEquals("awaiting-human", status());
        }

        @Test
        void redoOfAGroupTakesItsAwaitingHumanTasks() {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\"}");
            inExecute("--group", "g");
            consulted();
            var redo = json("redo", "--group", "g");
            assertEquals(List.of("T-0001"), redo.get("reopened"));
            assertEquals("open", status());
        }
    }

    @Nested
    class WaitingForHuman {

        @Test
        void itNeverStopsTheLineOnlyItsDependantsWait() {
            inExecute();
            consulted();
            ok("create", "--title", "Independent", "--no-preflight", "--review", "none");
            ok("create", "--title", "Dependant", "--no-preflight", "--review", "none", "--depends-on", "T-0001");
            assertEquals("T-0002", json("next").get("handle"));
            ok("next", "--claim");
            ok("finish", "T-0002");
            var run = cli.run("at-task", "next");
            assertEquals(10, run.exit(), run.stderr() + run.stdout());
            var events = run.events();
            assertEquals(1, events.size());
            assertEquals("stopped", events.get(0).get("event"));
            assertEquals(Map.of("waiting-for-human", List.of(Map.of("task", "T-0001", "kind", "awaiting-human",
                    "stage", "execute", "dialogue", "D1", "reason",
                    "a Dialogue in its execute waits for the human: Work on T-0001"))), events.get(0).get("data"));
        }

        @Test
        void aConsultingPreflightIsListedWithItsStage() {
            inPreflight();
            consulted();
            var run = cli.run("at-task", "next", "--format", "md");
            assertEquals(10, run.exit());
            assertTrue(run.stdout().contains("a Dialogue in its preflight waits for the human: Work on T-0001"),
                    run.stdout());
        }

        @Test
        void afterTheResumeItIsHandedOutAgain() {
            inExecute();
            consulted();
            decided();
            ok("resume", "T-0001", "--revision", revision());
            assertEquals("T-0001", json("next").get("handle"));
        }

        @Test
        void itSharesTheRankOfInProgress() {
            inExecute();
            consulted();
            ok("create", "--title", "Open", "--no-preflight");
            assertEquals(List.of("T-0001"), handles("state >= in-progress"));
            assertEquals(List.of("T-0001"), handles("state <= in-progress and state > open"));
            assertEquals(List.of("T-0002"), handles("state < in-progress"));
            assertEquals(List.of(), handles("state > in-progress"));
            assertEquals(List.of("T-0001"), handles("state = awaiting-human"));
        }

        @SuppressWarnings("unchecked")
        private List<String> handles(String filter) {
            var tasks = new ArrayList<String>();
            for (var g : (List<Map<String, Object>>) json("list", "--filter", filter).get("groups")) {
                for (var t : (List<Map<String, Object>>) g.get("tasks")) {
                    tasks.add(String.valueOf(t.get("handle")));
                }
            }
            return tasks;
        }
    }
}
