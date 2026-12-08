package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import com.gft.tsbo.agenttools.template.adapter.cli.TemplateModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code render --task} on a Task awaiting the human renders the built-in {@code dialogue/consult} (Drafts and Consult
 * Levels item 10): the Prompt of the Stage that consulted, the History since the Task entered it and the Dialogue
 * entry; {@code --stage} still renders the Stage's own Prompt.
 */
class ConsultSessionPromptCliTest {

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
        Files.writeString(ws.resolve("prompts/work.md"), "Work on {{ .task.handle }} as {{ .task.stage }}.\n");
        Files.writeString(ws.resolve("questions.md"), "1. Which store?\n   Recommended: the file store.\n");
        Files.writeString(ws.resolve("progress.md"), "The parser is done; the writer waits for the store.\n");
        Files.writeString(ws.resolve("round.md"), "The file store, said the human.\n");
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
    }

    private Map<String, Object> at(String... args) {
        var run = task.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private String render(String... more) {
        var args = new ArrayList<>(List.of("render", "--format", "text", "--task", "T-0001"));
        args.addAll(List.of(more));
        var run = template.run("at-template", args.toArray(String[]::new));
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.stdout();
    }

    private void consulted(String stage, String... create) {
        at(create);
        at("next", "--claim", "--run", "RUN-1");
        at("consult", "T-0001", "--run", "RUN-1", "--questions", "questions.md", "--progress", "progress.md");
        assertEquals(stage, at("show", "T-0001").get("stage"));
    }

    @Test
    void anExecuteConsultGetsTheDialogueWithTheExecutePrompt() {
        consulted("execute", "create", "--title", "Build", "--template", "work", "--no-preflight",
                "--consult.execute.level", "allowed");
        at("dialogue", "T-0001", "--entry", "round.md");
        String prompt = render();
        assertTrue(prompt.startsWith("# Dialogue on T-0001: Build\n"), prompt);
        assertTrue(prompt.contains("hand the Task back to its Execute"), prompt);
        assertTrue(prompt.contains("## The Dialogue D1\n\n### Questions\n\n1. Which store?"), prompt);
        assertTrue(prompt.contains("### Progress\n\nThe parser is done"), prompt);
        assertTrue(prompt.contains("### Round 1 — "), prompt);
        assertTrue(prompt.contains("The file store, said the human."), prompt);
        assertTrue(prompt.contains("consult lifecycle — consulted the human: Dialogue D1"), prompt);
        assertTrue(prompt.contains("create content — created"), "created into Execute, so all of its History");
        assertTrue(prompt.contains("at-task resume T-0001 --revision <n>"), prompt);
        assertTrue(prompt.contains("returns the Task to its Execute, `open`, ready for its next Run."), prompt);
        assertTrue(prompt.stripTrailing().endsWith("## The Prompt of the Execute\n\nWork on T-0001 as execute."),
                prompt);
    }

    @Test
    void aPreflightConsultIncludesTheWholePreflightPrompt() {
        consulted("preflight", "create", "--title", "Build", "--template", "work", "--consult.preflight.level",
                "allowed");
        String prompt = render();
        assertTrue(prompt.startsWith("# Dialogue on T-0001: Build\n"), prompt);
        assertTrue(prompt.contains("returns the Task to its Preflight, `draft`, ready for its next Run."), prompt);
        assertTrue(prompt.contains("## The Prompt of the Preflight\n\n# Preflight of T-0001: Build"), prompt);
        assertTrue(prompt.contains("Work on T-0001 as execute."), "the Preflight Prompt includes Execute's");
        assertTrue(prompt.contains("start lifecycle — started"), prompt);
    }

    @Test
    void theHistoryStartsAtTheEntryIntoTheStage() {
        consulted("preflight", "create", "--title", "Build", "--template", "work", "--consult.preflight.level",
                "allowed", "--consult.execute.level", "allowed");
        at("dialogue", "T-0001", "--entry", "round.md", "--decisions");
        at("resume", "T-0001", "--revision", String.valueOf(at("show", "T-0001").get("revision")));
        at("next", "--claim", "--run", "RUN-2");
        at("finish", "T-0001");
        at("next", "--claim", "--run", "RUN-3");
        at("consult", "T-0001", "--run", "RUN-3", "--questions", "questions.md", "--progress", "progress.md");
        String prompt = render();
        assertTrue(prompt.contains("## The Dialogue D2"), prompt);
        assertFalse(prompt.contains("create content — created"), "only the History since Execute was entered");
        assertFalse(prompt.contains("Dialogue D1"), prompt);
        assertTrue(prompt.contains("consulted the human: Dialogue D2"), prompt);
    }

    @Test
    void whichNamesTheDialogueAndStageRendersTheStagesOwnPrompt() {
        consulted("execute", "create", "--title", "Build", "--template", "work", "--no-preflight",
                "--consult.execute.level", "allowed");
        var run = template.run("at-template", "which", "--task", "T-0001");
        assertEquals(0, run.exit(), run.stderr());
        assertTrue(run.stdout().contains("dialogue/consult"), run.stdout());
        assertEquals("Work on T-0001 as execute.\n", render("--stage", "execute"));
    }

    @Test
    void theWorkspaceOverridesTheBuiltIn() throws IOException {
        Files.createDirectories(ws.resolve("prompts/dialogue"));
        Files.writeString(ws.resolve("prompts/dialogue/consult.md"), "Ask about {{ .consulted.entry.entry }}: "
                + "{{ .consulted.prompt }}");
        consulted("execute", "create", "--title", "Build", "--template", "work", "--no-preflight",
                "--consult.execute.level", "allowed");
        assertEquals("Ask about D1: Work on T-0001 as execute.\n", render());
    }

    @Test
    void afterTheResumeTheStagesPromptComesBack() {
        consulted("execute", "create", "--title", "Build", "--template", "work", "--no-preflight",
                "--consult.execute.level", "allowed");
        at("dialogue", "T-0001", "--entry", "round.md", "--decisions");
        at("resume", "T-0001", "--revision", String.valueOf(at("show", "T-0001").get("revision")));
        assertEquals("Work on T-0001 as execute.\n", render());
    }
}
