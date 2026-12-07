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
 * The Prompt data carries {@code task.dialogue}, the entries of the Task's {@code ## Dialogue} section (Drafts and
 * Consult Levels item 9), for the templates of a later phase; a scratch template reads them, and the description
 * leaves the section out.
 */
class DialoguePromptCliTest {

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
        Files.writeString(ws.resolve("prompts/dialogue.md"), "{{ .task.description }}"
                + "{{ range .task.dialogue }}{{ .entry }} {{ .stage }} {{ .opened }} open={{ .open }}: "
                + "{{ .questions }} / {{ .progress }}{{ range .rounds }} | {{ .round }} {{ .text }}{{ end }}"
                + "{{ if .decisions }} => {{ .decisions }}{{ end }}{{ end }}");
        Files.writeString(ws.resolve("q.md"), "Which store?");
        Files.writeString(ws.resolve("p.md"), "Half done.");
        Files.writeString(ws.resolve("r.md"), "The file store.");
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
    }

    private void at(String... args) {
        var run = task.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
    }

    private String prompt() {
        var run = template.run("at-template", "render", "--format", "text", "--task", "T-0001", "--stage",
                "execute");
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.stdout().stripTrailing();
    }

    @Test
    void noEntriesRenderNothing() {
        at("create", "--title", "Build", "--template", "dialogue", "--no-preflight", "--description", "Build. ");
        assertEquals("Build.", prompt());
    }

    @Test
    void theEntriesWithTheirRoundsAndDecisions() {
        at("create", "--title", "Build", "--template", "dialogue", "--no-preflight", "--description", "Build. ",
                "--consult.execute.level", "allowed");
        at("next", "--claim");
        at("consult", "T-0001", "--questions", "q.md", "--progress", "p.md");
        at("dialogue", "T-0001", "--entry", "r.md");
        assertEquals("Build.\nD1 execute consult open=true: Which store? / Half done. | 1 The file store.",
                prompt());
        at("dialogue", "T-0001", "--entry", "r.md", "--decisions");
        assertEquals("Build.\nD1 execute consult open=false: Which store? / Half done. | 1 The file store. "
                + "=> The file store.", prompt());
    }
}
