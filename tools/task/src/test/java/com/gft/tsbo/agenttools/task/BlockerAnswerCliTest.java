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

/**
 * The Blocker answer is optional (Drafts and Consult Levels item 16): {@code blocker resolve} without
 * {@code --answer} records only "resolved"; a blank answer is a usage error.
 */
class BlockerAnswerCliTest {

    @TempDir
    Path dir;

    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        var ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        ok("create", "--title", "Build", "--no-preflight");
        ok("blocker", "add", "T-0001", "--question", "Which database?");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<?, ?> blocker() {
        return (Map<?, ?>) ((List<?>) ok("show", "T-0001").jsonObject().get("blockers")).get(0);
    }

    private String lastHistoryLine() {
        var history = (List<?>) ok("show", "T-0001").jsonObject().get("history");
        return String.valueOf(history.get(history.size() - 1));
    }

    @Test
    void withAnAnswerTheHistoryAndTheBlockerCarryIt() {
        ok("blocker", "resolve", "T-0001", "B1", "--answer", "PostgreSQL");
        assertTrue(lastHistoryLine().endsWith(" human:tester blocker resolve lifecycle — blocker B1 resolved: "
                + "PostgreSQL"), lastHistoryLine());
        assertEquals("PostgreSQL", blocker().get("answer"));
        assertEquals("human:tester", blocker().get("resolved-by"));
    }

    @Test
    void withoutAnAnswerTheHistorySaysResolvedAndShowKeepsTheBlocker() {
        ok("blocker", "resolve", "T-0001", "B1");
        assertTrue(lastHistoryLine().endsWith(" human:tester blocker resolve lifecycle — blocker B1 resolved"),
                lastHistoryLine());
        var blocker = blocker();
        assertEquals("Which database?", blocker.get("question"));
        assertFalse(blocker.containsKey("answer"), blocker.toString());
        assertEquals("human:tester", blocker.get("resolved-by"));
        assertTrue(blocker.containsKey("resolved"), blocker.toString());
    }

    @Test
    void aBlankAnswerIsAUsageError() {
        for (String answer : List.of("", "  ")) {
            var run = cli.run("at-task", "blocker", "resolve", "T-0001", "B1", "--answer", answer);
            assertEquals(2, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("leave it out"), run.stderr());
        }
        assertFalse(blocker().containsKey("resolved"));
    }

    @Test
    void theMarkdownOutputShowsTheTask() {
        String md = ok("blocker", "resolve", "T-0001", "B1", "--format", "md").stdout();
        assertTrue(md.contains("| status ") && md.contains("open"), md);
    }

    @Test
    void theHelpTextCallsTheAnswerOptional() {
        var help = ok("blocker", "resolve", "--help").stdout().replaceAll("\\s+", " ");
        assertTrue(help.contains("--answer <string> The answer, for the next Prompt; not blank. Output:"), help);
        assertTrue(help.contains("Without --answer the History says \"resolved\" and nothing of the Blocker goes "
                + "into the next Prompt"), help);
    }
}
