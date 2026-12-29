package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Decisions recorded with {@code log --decided-by --session}: the entries of {@code ## Clarifications} with their
 * Decision Mark, the pointer in the History, and the decisions in {@code show} and {@code progress}.
 */
class DecisionMarkCliTest {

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
        ok("create", "--title", "One", "--no-preflight");
        ok("create", "--title", "Two", "--no-preflight");
    }

    private Map<String, Object> ok(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private String md(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), run::stderr);
        return run.stdout();
    }

    private Map<String, Object> decide(String task, String by, String session, String answer) {
        return ok(decision(task, by, session, answer));
    }

    /** The {@code log} of a decision with every part its mark and session ask for. */
    private static String[] decision(String task, String by, String session, String answer) {
        var args = new ArrayList<>(List.of("log", task, "--decided-by", by, "--session", session, "--question",
                "Q: " + answer + "?", "--message", answer));
        if (session.equals("detailing")) {
            args.addAll(List.of("--reason", "Least surprising."));
        }
        if (by.equals("user")) {
            args.addAll(List.of("--proposed", "Files"));
        }
        return args.toArray(String[]::new);
    }

    private Path file(String task) {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return files.filter(p -> p.getFileName().toString().startsWith(task + "-")).findFirst().orElseThrow();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String body(String task) throws IOException {
        String text = Files.readString(file(task));
        return text.substring(text.indexOf("\n---\n") + 5);
    }

    /** A decision as the Tool wrote it before the section existed: a History line only. */
    private void oldLine(String task, String message) {
        try {
            Files.writeString(file(task), Files.readString(file(task)).stripTrailing()
                    + "\n- 2026-01-01T00:00:00Z agent:coder log lifecycle — " + message + "\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        ok("reindex");
    }

    private String usage(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(2, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.stderr();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> decisions(Map<String, Object> task) {
        return (List<Map<String, Object>>) task.get("decisions");
    }

    private Map<String, Object> show() {
        return ok("show", "T-0001");
    }

    @SuppressWarnings("unchecked")
    private String lastLine() {
        var history = (List<String>) show().get("history");
        return history.get(history.size() - 1);
    }

    private String revision() {
        return String.valueOf(show().get("revision"));
    }

    @ParameterizedTest
    @CsvSource({"user,grilling", "agent,grilling", "agent,detailing"})
    void theEntryAndItsPointerAreWrittenInOneWrite(String by, String session) throws IOException {
        var before = revision();
        var task = decide("T-0001", by, session, "SQLite — the store\n  stays small");
        assertTrue(lastLine().endsWith("human:tester log lifecycle — decision C1 [" + by + ", " + session + "]"),
                lastLine());
        assertEquals(before, revision(), "log raises no revision");
        assertEquals(1, decisions(task).size(), "the response shows it too");
        var decision = decisions(task).get(0);
        assertEquals(List.of("entry", "instant", "stage", "decided-by", "session", "question", "answer", "reason",
                "proposed"), List.copyOf(decision.keySet()));
        assertEquals("C1", decision.get("entry"));
        assertEquals("execute", decision.get("stage"));
        assertEquals(by, decision.get("decided-by"));
        assertEquals(session, decision.get("session"));
        assertEquals("Q: SQLite — the store stays small?", decision.get("question"));
        assertEquals("SQLite — the store stays small", decision.get("answer"));
        assertEquals(session.equals("detailing") ? "Least surprising." : "", decision.get("reason"));
        assertEquals(by.equals("user") ? "Files" : "", decision.get("proposed"));
        assertTrue(lastLine().startsWith(decision.get("instant") + " "), lastLine());
        String body = body("T-0001");
        assertTrue(body.contains("## Clarifications\n\n### C1 — " + decision.get("instant") + " execute [" + by + ", "
                + session + "]\n\n**Question**: Q: SQLite — the store stays small?\n\n"
                + "**Answer**: SQLite — the store stays small\n\n"
                + (session.equals("detailing") ? "**Why**: Least surprising.\n\n" : "")
                + (by.equals("user") ? "**Proposed**: Files\n\n" : "") + "## History\n"), body);
    }

    @Test
    void theReasonIsOptionalWithTheHumanAndAnEntryWithoutAStageLeavesItOut() throws IOException {
        ok("cancel", "T-0001", "--revision", revision(), "--reason", "not needed");
        ok("log", "T-0001", "--decided-by", "agent", "--session", "grilling", "--question", "Which?", "--message",
                "This **Answer**: one", "--reason", "It fits.");
        var decision = decisions(show()).get(0);
        assertEquals("", decision.get("stage"));
        assertEquals("It fits.", decision.get("reason"));
        assertEquals("This **Answer**: one", decision.get("answer"));
        assertTrue(body("T-0001").contains(decision.get("instant") + " [agent, grilling]\n"), body("T-0001"));
    }

    private static final String[] LOG = {"log", "T-0001", "--message", "x"};

    private String usageOfLog(String... more) {
        return usage(Stream.concat(Stream.of(LOG), Stream.of(more)).toArray(String[]::new));
    }

    @Test
    void theFlagsGoTogetherAndMustFit() throws IOException {
        String before = body("T-0001");
        assertTrue(usageOfLog("--decided-by", "user").contains("--session"));
        assertTrue(usageOfLog("--session", "grilling").contains("--decided-by"));
        assertTrue(usageOfLog("--decided-by", "user", "--session", "detailing").contains("without the human"));
        usageOfLog("--decided-by", "nobody", "--session", "grilling");
        usageOfLog("--decided-by", "agent", "--session", "chat");
        for (var flag : List.of("--question", "--reason", "--proposed")) {
            assertTrue(usageOfLog(flag, "y").contains(flag + " belongs to a decision"));
        }
        assertTrue(usageOfLog("--decided-by", "agent", "--session", "grilling").contains("--question is missing"));
        assertTrue(usageOfLog("--decided-by", "agent", "--session", "detailing", "--question", "q")
                .contains("--reason is missing"));
        assertTrue(usageOfLog("--decided-by", "user", "--session", "grilling", "--question", "q")
                .contains("--proposed is missing"));
        assertTrue(usageOfLog("--decided-by", "agent", "--session", "grilling", "--question", "q", "--proposed", "p")
                .contains("--proposed does not fit"));
        assertTrue(usageOfLog("--decided-by", "agent", "--session", "grilling", "--question", " \n")
                .contains("--question is blank"));
        assertTrue(usageOfLog("--decided-by", "agent", "--session", "grilling", "--question", "q", "--reason", " ")
                .contains("--reason is blank"));
        assertTrue(usageOfLog("--decided-by", "user", "--session", "grilling", "--question", "q", "--proposed", " ")
                .contains("--proposed is blank"));
        assertTrue(usage("log", "T-0001", "--message", " \n", "--decided-by", "agent", "--session", "grilling",
                "--question", "q").contains("--message is blank"));
        assertEquals(before, body("T-0001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"decision [user, grilling]: x", "decision [agent, detailing]: ",
            "decision [agent, grilling]:\nx", "decision C1 [user, grilling]", "decision C12 [agent, detailing] x"})
    void aPlainLogWithThePrefixIsRefused(String message) {
        var error = usage("log", "T-0001", "--message", message);
        assertTrue(error.contains("--decided-by") && error.contains("--session"), error);
        assertFalse(show().containsKey("decisions"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"decision: x", "decision [foo]: x", "decision [user, detailing]: x",
            "the decision [user, grilling]: x", "decision C1", "decision C1: x", "recorded in TICKET-0001: C1, C2"})
    void aPlainLogWithoutThePrefixIsAnEntry(String message) {
        ok("log", "T-0001", "--message", message);
        assertTrue(lastLine().endsWith("log lifecycle — " + message), lastLine());
        assertFalse(show().containsKey("decisions"));
    }

    @Test
    void anotherOperationWithThePrefixIsNoDecision() {
        ok("cancel", "T-0001", "--revision", revision(), "--reason", "decision [user, grilling]: x");
        assertFalse(show().containsKey("decisions"));
    }

    @Test
    void showListsThemOldestFirstAlsoAfterARedo() {
        decide("T-0001", "user", "grilling", "first");
        ok("log", "T-0001", "--message", "half way");
        ok("start", "T-0001", "--revision", revision());
        decide("T-0001", "agent", "detailing", "second");
        ok("finish", "T-0001");
        ok("redo", "--entry", "T-0001");
        decide("T-0001", "agent", "grilling", "third | last");
        assertEquals(List.of("C1 first", "C2 second", "C3 third | last"),
                decisions(show()).stream().map(d -> d.get("entry") + " " + d.get("answer")).toList());
        var md = md("show", "T-0001", "--format", "md");
        assertTrue(md.contains("## decisions\n\n| entry | instant "), md);
        assertTrue(md.contains("| user       | grilling  | Q: first? "), md);
        assertTrue(md.contains("third \\| last"), md);
    }

    @Test
    void progressCountsThemPerMark() {
        assertEquals(Map.of("user", 0L, "agent", 0L), counts());
        decide("T-0001", "user", "grilling", "a");
        decide("T-0001", "agent", "grilling", "b");
        decide("T-0002", "agent", "detailing", "c");
        ok("log", "T-0002", "--message", "no decision");
        oldLine("T-0002", "decision [agent, detailing]: d");
        assertEquals(Map.of("user", 1L, "agent", 3L), counts());
        var md = md("progress", "--format", "md");
        assertTrue(md.contains("## decisions\n\n- **user**: 1\n- **agent**: 3\n"), md);
    }

    @Test
    void anOldLineIsListedFirstWithItsTextAsTheAnswer() {
        oldLine("T-0001", "decision [user, grilling]: Which store? — SQLite");
        decide("T-0001", "agent", "grilling", "One table");
        var decisions = decisions(show());
        assertEquals(2, decisions.size());
        var old = decisions.get(0);
        assertEquals("Which store? — SQLite", old.get("answer"));
        assertEquals("user", old.get("decided-by"));
        assertEquals("grilling", old.get("session"));
        assertEquals("2026-01-01T00:00:00Z", old.get("instant"));
        for (var key : List.of("entry", "stage", "question", "reason", "proposed")) {
            assertEquals("", old.get(key), key);
        }
        assertEquals("C1", decisions.get(1).get("entry"), "old lines take no number");
    }

    @Nested
    class TheSection {

        private static final String PAIR = "Build it.\n\n## Clarifications\n\n### C1 — which store\n";

        private Path entry() throws IOException {
            return Files.writeString(ws.resolve("round.md"), "The human said so.\n");
        }

        @Test
        void isNoPartOfTheDescriptionAndIsNotRendered() throws IOException {
            ok("update", "T-0001", "--revision", revision(), "--description", "Build it.");
            decide("T-0001", "agent", "grilling", "{{ .nothing");
            assertEquals("Build it.", String.valueOf(show().get("description")).strip());
            assertFalse(show().containsKey("render-error"));
            assertTrue(body("T-0001").strip().startsWith("Build it.\n\n## Clarifications\n\n### C1"), body("T-0001"));
            assertTrue(md("list", "--filter", "description ~ '*Build*'").contains("T-0001"));
            assertFalse(md("list", "--filter", "description ~ '*nothing*'").contains("T-0001"));
        }

        @Test
        void standsAloneWithoutADescription() throws IOException {
            decide("T-0001", "agent", "grilling", "a");
            assertTrue(body("T-0001").strip().startsWith("## Clarifications\n\n### C1"), body("T-0001"));
            assertEquals("", String.valueOf(show().get("description")).strip());
            ok("update", "T-0001", "--revision", revision(), "--description", "Build it.");
            assertTrue(body("T-0001").strip().startsWith("Build it.\n\n## Clarifications\n\n### C1"), body("T-0001"));
        }

        @Test
        void standsAboveADialogueWhicheverCameFirst() throws IOException {
            entry();
            ok("start", "T-0001", "--revision", revision());
            decide("T-0001", "agent", "grilling", "a");
            ok("dialogue", "T-0001", "--entry", "round.md");
            decide("T-0001", "agent", "grilling", "b");
            ok("dialogue", "T-0001", "--entry", "round.md", "--decisions");
            String body = body("T-0001");
            var order = List.of("## Clarifications", "### C1", "### C2", "## Dialogue", "### D1", "#### Decisions",
                    "## History");
            for (int i = 1; i < order.size(); i++) {
                assertTrue(body.indexOf(order.get(i - 1) + (i == 1 ? "\n" : "")) < body.indexOf(order.get(i)), body);
            }
            assertEquals(2, decisions(show()).size());
            assertEquals(1, ((List<?>) show().get("dialogue")).size());
        }

        @Test
        void updateAndRefineKeepItAndADecisionLeavesThePreflightValid() throws IOException {
            ok("create", "--title", "Three", "--description", "Old.");
            ok("start", "T-0003", "--revision", "1");
            decide("T-0003", "agent", "grilling", "a");
            ok("refine", "T-0003", "--revision", "2", "--description", "New.");
            assertEquals("New.", String.valueOf(ok("show", "T-0003").get("description")).strip());
            assertEquals(1, decisions(ok("show", "T-0003")).size());
            ok("refine", "T-0003", "--revision", "3", "--description", "New.");
            assertEquals(3L, ((Number) ok("show", "T-0003").get("revision")).longValue(),
                    "the same description is no change");
            ok("finish", "T-0003");
            ok("approve", "T-0003", "--revision", "4");
            decide("T-0003", "agent", "grilling", "b");
            var task = ok("show", "T-0003");
            assertEquals("open", task.get("status"));
            assertEquals("ready", task.get("state"));
            ok("start", "T-0003", "--revision", "5");
            assertEquals(List.of("preflight", "execute"), decisions(ok("show", "T-0003")).stream()
                    .map(d -> d.get("stage")).toList());
        }

        @Test
        void doesNotCountForTheConsultLevelRequired() throws IOException {
            entry();
            ok("create", "--title", "Three", "--no-preflight", "--review", "none", "--consult.execute.level",
                    "required");
            ok("start", "T-0003", "--revision", "1");
            decide("T-0003", "user", "grilling", "a");
            var run = cli.run("at-task", "finish", "T-0003");
            assertEquals(5, run.exit(), run::stdout);
            ok("dialogue", "T-0003", "--entry", "round.md");
            ok("finish", "T-0003");
        }

        @Test
        void theHeadingAloneBelongsToTheDescription() throws IOException {
            String description = "Build it.\n\n## Clarifications\n\nNone yet.\n\n## Clarifications";
            ok("update", "T-0001", "--revision", revision(), "--description", description);
            assertEquals(description, String.valueOf(show().get("description")).strip());
            assertFalse(show().containsKey("decisions"));
            decide("T-0001", "agent", "grilling", "a");
            decide("T-0001", "agent", "grilling", "b");
            assertEquals(description, String.valueOf(show().get("description")).strip());
            assertEquals(List.of("C1", "C2"), decisions(show()).stream().map(d -> d.get("entry")).toList());
        }

        @Test
        void aDescriptionThatReadsAsTheSectionIsRefused() {
            assertTrue(usage("create", "--title", "Three", "--description", PAIR).contains("## Clarifications"));
            usage("update", "T-0001", "--revision", revision(), "--description", PAIR);
            var loop = cli.run("at-task", "create", "--type", "loop", "--title", "Each", "--body",
                    "{\"for-each\": {\"set\": \"{{ .x }}\"}, \"do\": [{\"title\": \"S\", \"description\": \""
                            + PAIR.replace("\n", "\\n") + "\"}]}");
            assertEquals(5, loop.exit(), loop::stdout);
            assertTrue(loop.stderr().contains("## Clarifications"), loop.stderr());
            ok("create", "--title", "Three");
            ok("start", "T-0003", "--revision", "1");
            usage("refine", "T-0003", "--revision", "2", "--description", PAIR);
            assertEquals("", String.valueOf(show().get("description")).strip());
        }
    }

    private Map<?, ?> counts() {
        var counts = (Map<?, ?>) ok("progress").get("decisions");
        assertEquals(List.of("user", "agent"), List.copyOf(counts.keySet()));
        return Map.of("user", ((Number) counts.get("user")).longValue(),
                "agent", ((Number) counts.get("agent")).longValue());
    }
}
