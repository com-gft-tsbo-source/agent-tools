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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Who decided: {@code log --decided-by --session}, and the decisions in {@code show} and {@code progress}. */
class DecisionMarkCliTest {

    @TempDir
    Path dir;

    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        var ws = Files.createDirectories(dir.resolve("ws"));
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

    private Map<String, Object> decide(String task, String by, String session, String message) {
        return ok("log", task, "--decided-by", by, "--session", session, "--message", message);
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
    void theToolWritesThePrefix(String by, String session) {
        var before = revision();
        var task = decide("T-0001", by, session, "SQLite — the store\nstays small");
        assertTrue(lastLine().endsWith("human:tester log lifecycle — decision [" + by + ", " + session
                + "]: SQLite — the store stays small"), lastLine());
        assertEquals(before, revision(), "log raises no revision");
        assertEquals(1, decisions(task).size(), "the response shows it too");
        var decision = decisions(task).get(0);
        assertEquals(List.of("decided-by", "session", "text", "instant"), List.copyOf(decision.keySet()));
        assertEquals(by, decision.get("decided-by"));
        assertEquals(session, decision.get("session"));
        assertEquals("SQLite — the store stays small", decision.get("text"));
        assertTrue(lastLine().startsWith(decision.get("instant") + " "), lastLine());
    }

    @Test
    void theFlagsGoTogetherAndMustFit() {
        assertTrue(usage("log", "T-0001", "--message", "x", "--decided-by", "user").contains("--session"));
        assertTrue(usage("log", "T-0001", "--message", "x", "--session", "grilling").contains("--decided-by"));
        assertTrue(usage("log", "T-0001", "--message", "x", "--decided-by", "user", "--session", "detailing")
                .contains("without the human"));
        usage("log", "T-0001", "--message", "x", "--decided-by", "nobody", "--session", "grilling");
        usage("log", "T-0001", "--message", "x", "--decided-by", "agent", "--session", "chat");
        assertTrue(usage("log", "T-0001", "--message", " \n", "--decided-by", "agent", "--session", "grilling")
                .contains("blank"));
        assertFalse(show().containsKey("decisions"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"decision [user, grilling]: x", "decision [agent, detailing]: ",
            "decision [agent, grilling]:\nx"})
    void aPlainLogWithThePrefixIsRefused(String message) {
        var error = usage("log", "T-0001", "--message", message);
        assertTrue(error.contains("--decided-by") && error.contains("--session"), error);
        assertFalse(show().containsKey("decisions"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"decision: x", "decision [foo]: x", "decision [user, detailing]: x",
            "the decision [user, grilling]: x"})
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
        assertEquals(List.of("first", "second", "third | last"),
                decisions(show()).stream().map(d -> d.get("text")).toList());
        var md = md("show", "T-0001", "--format", "md");
        assertTrue(md.contains("## decisions\n\n| decided-by | session"), md);
        assertTrue(md.contains("| user       | grilling  | first "), md);
        assertTrue(md.contains("third \\| last"), md);
    }

    @Test
    void progressCountsThemPerMark() {
        assertEquals(Map.of("user", 0L, "agent", 0L), counts());
        decide("T-0001", "user", "grilling", "a");
        decide("T-0001", "agent", "grilling", "b");
        decide("T-0002", "agent", "detailing", "c");
        ok("log", "T-0002", "--message", "no decision");
        assertEquals(Map.of("user", 1L, "agent", 2L), counts());
        var md = md("progress", "--format", "md");
        assertTrue(md.contains("## decisions\n\n- **user**: 1\n- **agent**: 2\n"), md);
    }

    private Map<?, ?> counts() {
        var counts = (Map<?, ?>) ok("progress").get("decisions");
        assertEquals(List.of("user", "agent"), List.copyOf(counts.keySet()));
        return Map.of("user", ((Number) counts.get("user")).longValue(),
                "agent", ((Number) counts.get("agent")).longValue());
    }
}
