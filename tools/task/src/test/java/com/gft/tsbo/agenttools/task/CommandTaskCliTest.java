package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The {@code command} of a Command Task (The command of a Task as a template). */
class CommandTaskCliTest {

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

    private Map<String, Object> ok(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> create(String body) {
        return ok("create", "--body", body);
    }

    @Test
    void isShownRenderedAndStoredRaw() throws IOException {
        ok("group", "create", "--key", "g", "--title", "G", "--body", "{\"vars\": {\"dir\": \"src dir\"}}");
        String raw = "wc -l {{ .vars.dir }}/{{ .vars.file }} # {{ .task.handle }} {{ .group.key }}";
        var created = create("{\"title\": \"C\", \"group\": \"g\", \"command\": \"" + raw
                + "\", \"vars\": {\"file\": \"a.txt\"}}");

        String rendered = "wc -l src dir/a.txt # T-0001 g";
        assertEquals(rendered, created.get("command"));
        assertEquals(rendered, ok("show", "T-0001").get("command"));
        assertEquals(rendered, ok("next").get("command"));
        assertEquals(rendered, ok("start", "T-0001", "--revision", "1").get("command"));
        try (var files = Files.list(ws.resolve("tasks"))) {
            var file = files.filter(f -> f.getFileName().toString().startsWith("T-0001")).findFirst().orElseThrow();
            assertTrue(Files.readString(file).contains("{{ .vars.dir }}"));
        }
        assertTrue(cli.run("at-task", "show", "T-0001", "--format", "md").stdout().contains(rendered));
    }

    @Test
    void renderFalseAndDelimsApply() {
        assertEquals("echo {{ .x }}", create("{\"title\": \"C\", \"render\": false, \"command\": \"echo {{ .x }}\"}")
                .get("command"));
        assertEquals("echo {{ 7 }}", create("{\"title\": \"C\", \"delims\": [\"[[\", \"]]\"], \"command\": "
                + "\"echo {{ [[ .vars.n ]] }}\", \"vars\": {\"n\": 7}}").get("command"));
    }

    @Test
    void oneThatDoesNotRenderIsRefusedAndLaterRaisesABlocker() {
        var refused = cli.run("at-task", "create", "--title", "C", "--body", "{\"command\": \"cat {{ .vars.x }}\"}");
        assertEquals(2, refused.exit());
        assertTrue(refused.stderr().contains("command"), refused.stderr());

        ok("group", "create", "--key", "g", "--title", "G", "--body", "{\"vars\": {\"x\": \"a\"}}");
        create("{\"title\": \"C\", \"group\": \"g\", \"command\": \"cat {{ .vars.x }}\"}");
        assertEquals(2, cli.run("at-task", "group", "update", "g", "--revision", "1", "--body",
                "{\"unset\": [\"var.x\"]}").exit(), "a Group cannot take the variable away");
    }

    @Test
    void anInvalidOneOnDiskRaisesABlockerAtTheNextStart() throws IOException {
        create("{\"title\": \"C\", \"command\": \"cat {{ .vars.x }}\", \"vars\": {\"x\": \"a\"}}");
        var file = ws.resolve("tasks/T-0001-c.md");
        Files.writeString(file, Files.readString(file).replace("  x: a", "  y: a"));
        ok("reindex");

        var shown = ok("show", "T-0001");
        assertTrue(shown.containsKey("render-error"), shown.toString());
        assertEquals("cat {{ .vars.x }}", shown.get("command"));
        assertEquals(5, cli.run("at-task", "start", "T-0001", "--revision", "1").exit());
        assertFalse(((java.util.List<?>) ok("show", "T-0001").get("blockers")).isEmpty());
    }

    @Test
    void aCallableOneMayUseWhatOnlyItsSetHas() {
        assertEquals("ls {{ .vars.of_the_set }}", create("{\"title\": \"C\", \"callable\": true, \"command\": "
                + "\"ls {{ .vars.of_the_set }}\"}").get("command"));
    }

    @Test
    void anUpdateTaskShowsItsSet() {
        ok("create", "--type", "set", "--title", "S", "--body", "{\"generator\": {\"list\": [\"a\"]}}");

        assertEquals("S-0001", create("{\"title\": \"U\", \"update\": \"S-0001\"}").get("update"));
    }
}
