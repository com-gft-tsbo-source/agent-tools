package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import com.gft.tsbo.agenttools.template.adapter.cli.TemplateModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Prompt data carries {@code task.consult}, the Consult Levels in effect with {@code when} rendered (Drafts and
 * Consult Levels item 7), for the templates of a later phase; a scratch template reads them.
 */
class ConsultPromptCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness task;
    private CliHarness template;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                common:
                  author: human:tester
                template:
                  search-path: ["prompts/", "builtin:"]
                """);
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/levels.md"), "{{ .task.consult.preflight.level }} "
                + "{{ .task.consult.execute.level }}{{ range .task.consult.execute.when }}; {{ . }}{{ end }}"
                + "{{ range .task.consult.preflight.when }}; {{ . }}{{ end }}");
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
    }

    private Map<String, Object> at(String... args) {
        var run = task.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private String prompt(String handle) {
        var run = template.run("at-template", "render", "--format", "text", "--task", handle);
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.stdout().stripTrailing();
    }

    @Test
    void theBuiltInLevels() {
        at("create", "--title", "Build", "--template", "levels", "--no-preflight");
        assertEquals("tentative forbidden", prompt("T-0001"));
    }

    @Test
    void theLevelsInEffectWithWhenRendered() {
        at("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", \"defaults\": {\"consult\": "
                + "{\"preflight\": {\"level\": \"allowed\"}}}}");
        at("create", "--no-preflight", "--body", "{\"title\": \"Build\", \"group\": \"g\", \"template\": \"levels\", "
                + "\"vars\": {\"area\": \"schema\"}, \"consult\": {\"execute\": {\"level\": \"tentative\", "
                + "\"when\": [\"the {{ .vars.area }} changes\", \"a name is unclear\"]}}}");
        assertEquals("allowed tentative; the schema changes; a name is unclear", prompt("T-0001"));
    }
}
