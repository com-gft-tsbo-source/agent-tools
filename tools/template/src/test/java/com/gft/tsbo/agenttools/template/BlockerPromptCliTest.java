package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import com.gft.tsbo.agenttools.template.adapter.cli.TemplateModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Prompt data carries {@code task.blockers}; a Blocker resolved without an answer is left out of it (Drafts and
 * Consult Levels item 16), an open or answered one stays. A scratch template reads them; the built-in ones render only
 * the answered ones ({@link HumanAnswersPromptCliTest}).
 */
class BlockerPromptCliTest {

    @TempDir
    Path dir;

    private CliHarness task;
    private CliHarness template;

    @BeforeEach
    void setUp() throws IOException {
        var ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                common:
                  author: human:tester
                template:
                  search-path: ["prompts/", "builtin:"]
                """);
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/blockers.md"), "{{ .task.title }}"
                + "{{ range .task.blockers }} | {{ .id }} {{ .question }}{{ with index . \"answer\" }} => {{ . }}{{ end }}"
                + "{{ end }}");
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
        at("create", "--title", "Build", "--template", "blockers", "--no-preflight", "--description", "Build.");
        at("blocker", "add", "T-0001", "--question", "Which database?");
    }

    private void at(String... args) {
        var run = task.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
    }

    private String prompt() {
        var run = template.run("at-template", "render", "--format", "text", "--task", "T-0001");
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.stdout().stripTrailing();
    }

    @Test
    void anOpenBlockerIsInThePrompt() {
        assertEquals("Build | B1 Which database?", prompt());
    }

    @Test
    void theAnswerIsInTheNextPrompt() {
        at("blocker", "resolve", "T-0001", "B1", "--answer", "PostgreSQL");
        assertEquals("Build | B1 Which database? => PostgreSQL", prompt());
    }

    @Test
    void withoutAnAnswerNothingOfTheBlockerIsInTheNextPrompt() {
        at("blocker", "resolve", "T-0001", "B1");
        at("blocker", "add", "T-0001", "--question", "Which port?");
        assertEquals("Build | B2 Which port?", prompt());
    }
}
