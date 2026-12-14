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
 * A Loop takes its Group's defaults as a Task does, its own block merged over them field by field, and its Instance
 * Tasks inherit the merged block (A Loop and its Group's defaults).
 */
class LoopDefaultsCliTest {

    private static final String SET = "{\"type\": \"set\", \"title\": \"Items\", \"group\": \"g\", "
            + "\"generator\": {\"template\": \"a\"}}";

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
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    private String file(String handle) throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return Files.readString(files.filter(p -> p.getFileName().toString().startsWith(handle + "-"))
                    .findFirst().orElseThrow());
        }
    }

    private void group(String defaults) {
        ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", \"defaults\": " + defaults + "}");
    }

    @Test
    void theInstanceTasksOfALoopTakeItsGroupsPreflightAndQualityCheck() throws IOException {
        group("{\"preflight\": {\"always\": true}, \"quality-check\": {\"template\": \"qc\"}}");
        ok("create", "--body", SET);
        var loop = json("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", \"group\": \"g\", "
                + "\"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"title\": \"One\", \"role\": \"coder\"}, "
                + "{\"title\": \"Lint\", \"command\": \"true\"}]}");
        assertEquals(Map.of("template", "preflight-task", "approve", "human", "always", true),
                loop.get("preflight"));
        assertEquals(Map.of("template", "qc", "always", false), loop.get("quality-check"));
        assertTrue(file("L-0001").contains("preflight:\n  always: true\n"), file("L-0001"));
        assertTrue(file("L-0001").contains("quality-check:\n  template: qc\n"), file("L-0001"));
        ok("next");
        var instance = json("show", "T-0001");
        assertEquals(Map.of("template", "preflight-task", "role", "coder", "approve", "human", "always", true),
                instance.get("preflight"));
        assertEquals(Map.of("template", "qc", "role", "coder", "always", false), instance.get("quality-check"));
        assertFalse(json("show", "T-0002").containsKey("quality-check"), "a Command step takes none");
    }

    @Test
    void theLoopsOwnFieldsWinOverItsGroupsFieldByField() {
        group("{\"quality-check\": {\"template\": \"qc-code\", \"role\": \"reviewer\"}, "
                + "\"consult\": {\"execute\": {\"level\": \"allowed\", \"when\": [\"a\", \"b\"]}}}");
        ok("create", "--body", SET);
        var loop = json("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", \"group\": \"g\", "
                + "\"for-each\": {\"set\": \"S-0001\"}, \"quality-check\": {\"always\": true}, "
                + "\"consult\": {\"execute\": {\"when\": [\"c\"]}}, \"do\": [{\"title\": \"One\"}]}");
        assertEquals(Map.of("template", "qc-code", "role", "reviewer", "always", true), loop.get("quality-check"));
        assertEquals(Map.of("execute", Map.of("level", "allowed", "when", List.of("c"))), loop.get("consult"));
        ok("next");
        var instance = json("show", "T-0001");
        assertEquals(Map.of("template", "qc-code", "role", "reviewer", "always", true),
                instance.get("quality-check"));
        assertEquals(Map.of("level", "allowed", "when", List.of("c")),
                ((Map<?, ?>) instance.get("consult")).get("execute"));
    }

    @Test
    void aLoopTakesTheGroupsOtherDefaultsItAllows() throws IOException {
        group("{\"render\": false, \"role\": \"coder\"}");
        ok("create", "--body", SET);
        ok("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", \"group\": \"g\", "
                + "\"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"title\": \"One\"}]}");
        String loop = file("L-0001");
        assertTrue(loop.contains("render: false"), loop);
        assertFalse(loop.contains("role:"), "a Loop has no role: " + loop);
    }

    @Test
    void aLoopCreatedBeforeKeepsTheBlockItStores() throws IOException {
        group("{}");
        ok("create", "--body", SET);
        ok("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", \"group\": \"g\", "
                + "\"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"title\": \"One\"}]}");
        ok("group", "update", "g", "--revision", "1", "--body",
                "{\"defaults\": {\"quality-check\": {\"template\": \"qc\"}}}");
        assertFalse(file("L-0001").contains("quality-check"), file("L-0001"));
        ok("next");
        assertFalse(json("show", "T-0001").containsKey("quality-check"));
    }

    @Test
    void theHelpSaysSo() {
        String help = ok("create", "--help").stdout().replaceAll("\\s+", " ");
        assertTrue(help.contains("A Loop takes its Group's defaults as a Task does"), help);
        assertTrue(help.contains("Loops created before keep the blocks they store"), help);
    }
}
