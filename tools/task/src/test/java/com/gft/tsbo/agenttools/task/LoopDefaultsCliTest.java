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
 * Tasks inherit the merged block (A Loop and its Group's defaults). Its steps take the Group's other defaults and the
 * Loop's vars (Instance Tasks and their Group's other defaults).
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
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/work.md"), "Work\n");
        Files.writeString(ws.resolve("in.md"), "In\n");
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
        assertFalse(loop.contains("\nrole:"), "a Loop has no role: " + loop);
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

    /** Creates the Set and a Loop over it with these further fields; returns the Loop. */
    private Map<String, Object> loop(String fields) {
        ok("create", "--body", SET);
        return json("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", \"group\": \"g\", "
                + "\"for-each\": {\"set\": \"S-0001\"}, " + fields + "}");
    }

    private static Map<?, ?> step(Map<?, ?> loop, int index) {
        return (Map<?, ?>) ((List<?>) loop.get("do")).get(index);
    }

    private static Object var(Map<String, Object> task, String name) {
        return ((Map<?, ?>) task.get("vars")).get(name);
    }

    @Test
    void aStepTakesTheGroupsOtherDefaultsUnderItsOwnFields() {
        group("{\"role\": \"coder\", \"template\": \"work\", \"review\": \"none\", \"labels\": [\"x\"], "
                + "\"display\": \"D {{.item.value}}\", \"inputs\": [{\"name\": \"n\", \"glob\": \"in.md\"}], "
                + "\"outputs\": [{\"path\": \"out.md\"}]}");
        var loop = loop("\"do\": [{\"title\": \"One\"}, "
                + "{\"title\": \"Two\", \"role\": \"reviewer\", \"labels\": [\"y\"], \"template\": null}]");
        assertEquals("coder", step(loop, 0).get("role"), "show has the merged steps");
        assertFalse(step(loop, 1).containsKey("template"), "null declines the default");
        ok("next");
        var one = json("show", "T-0001");
        var plain = json("create", "--body", "{\"title\": \"Plain\", \"group\": \"g\", \"display\": \"D a\"}");
        for (var field : List.of("role", "template", "review", "labels", "display", "inputs", "outputs")) {
            assertEquals(plain.get(field), one.get(field), field + " as for a Task created in the Group");
        }
        var two = json("show", "T-0002");
        assertEquals("reviewer", two.get("role"));
        assertEquals(List.of("y"), two.get("labels"));
        assertFalse(two.containsKey("template"), "declined");
        assertEquals("none", two.get("review"));
    }

    @Test
    void aCommandStepTakesWhatACommandTaskTakesAndASetStepNoDefault() {
        group("{\"role\": \"coder\", \"template\": \"work\", \"render\": true, \"vars\": {\"a\": \"default\"}}");
        var loop = loop("\"vars\": {\"b\": \"loop\"}, \"do\": [{\"title\": \"Run\", \"command\": \"true\"}, "
                + "{\"type\": \"set\", \"title\": \"Inner\", \"generator\": {\"template\": \"{{.vars.b}}\"}}]");
        var command = json("create", "--body", "{\"title\": \"C\", \"group\": \"g\", \"command\": \"true\"}");
        assertEquals(command.get("role"), step(loop, 0).get("role"));
        assertEquals(command.get("template"), step(loop, 0).get("template"));
        assertEquals(Map.of("b", "loop"), step(loop, 1).get("vars"), "the Loop's vars, not the Group's defaults");
        assertFalse(step(loop, 1).containsKey("render"));
    }

    @Test
    void theMostSpecificPlaceWinsVariableByVariable() {
        group("{\"vars\": {\"a\": \"default\", \"b\": \"default\", \"c\": \"default\", \"d\": \"default\"}, "
                + "\"role\": \"coder\"}");
        loop("\"vars\": {\"b\": \"outer\", \"c\": \"outer\", \"d\": \"outer\"}, \"do\": [{\"type\": \"loop\", "
                + "\"title\": \"Inner\", \"for-each\": {\"set\": \"S-0001\", \"as\": \"x\"}, "
                + "\"vars\": {\"c\": \"inner\", \"d\": \"inner\"}, "
                + "\"do\": [{\"title\": \"One\", \"vars\": {\"d\": \"step\"}}]}]");
        ok("next");
        var one = json("show", "T-0001");
        assertEquals("coder", one.get("role"), "a nested Loop's step takes the defaults too");
        assertEquals(List.of("default", "outer", "inner", "step"),
                List.of(var(one, "a"), var(one, "b"), var(one, "c"), var(one, "d")));
    }

    @Test
    void nullVarsDeclineTheDefaultsButNotTheLoopsVars() {
        group("{\"vars\": {\"a\": \"default\"}}");
        var loop = loop("\"vars\": {\"b\": \"loop\"}, \"do\": [{\"title\": \"One\", \"vars\": null}]");
        assertEquals(Map.of("b", "loop"), step(loop, 0).get("vars"));
    }

    @Test
    void anOverridingVariableAndTheOnesThatReferToItStillRender() {
        group("{\"vars\": {\"base\": \"src\", \"path\": \"{{.vars.base}}/x\", \"name\": \"n\"}}");
        loop("\"vars\": {\"unit\": \"u\"}, \"do\": [{\"title\": \"One\", "
                + "\"vars\": {\"base\": \"lib\", \"name\": \"{{.vars.unit}}-{{.item.value}}\"}}]");
        ok("next");
        var one = json("show", "T-0001");
        assertEquals("lib/x", var(one, "path"), "a plain value keeps its place");
        assertEquals("u-a", var(one, "name"), "a template comes after what it refers to");
    }

    @Test
    void aLaterGroupUpdateChangesNoExistingLoop() {
        group("{\"role\": \"coder\"}");
        loop("\"do\": [{\"title\": \"One\"}]");
        ok("group", "update", "g", "--revision", "1", "--body",
                "{\"defaults\": {\"role\": \"reviewer\", \"labels\": [\"x\"]}}");
        ok("next");
        var one = json("show", "T-0001");
        assertEquals("coder", one.get("role"));
        assertFalse(one.containsKey("labels"), String.valueOf(one));
    }

    @Test
    void theHelpSaysSo() {
        String help = ok("create", "--help").stdout().replaceAll("\\s+", " ");
        assertTrue(help.contains("A Loop takes its Group's defaults as a Task does"), help);
        assertTrue(help.contains("Loops created before keep what they store"), help);
        assertTrue(help.contains("Its steps take the Group's other defaults"), help);
    }
}
