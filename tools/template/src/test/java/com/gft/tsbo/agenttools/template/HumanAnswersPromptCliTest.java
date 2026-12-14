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
 * The built-in partial {@code human-answers} renders the Task's answered Blockers and the Decisions of its Dialogues in
 * {@code work-on-task}, {@code preflight-task} and {@code dialogue/consult}, in every later Prompt and only once: a
 * Prompt embedded in another shows none (Answered Blockers and Dialogue Decisions in the Task Prompts).
 */
class HumanAnswersPromptCliTest {

    private static final String SECTION = "## Answers of the human";
    private static final String BLOCKER = "- B1: Which database?\n  Answer: PostgreSQL";
    private static final String DECISIONS = "#### D1 (execute)\n\nUse the file store.";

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
                """);
        Files.writeString(ws.resolve("questions.md"), "1. Which store?\n");
        Files.writeString(ws.resolve("progress.md"), "The parser is done.\n");
        Files.writeString(ws.resolve("decisions.md"), "Use the file store.\n");
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
    }

    private Map<String, Object> at(String... args) {
        var run = task.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private String revision() {
        return String.valueOf(at("show", "T-0001").get("revision"));
    }

    private String prompt() {
        var run = template.run("at-template", "render", "--format", "text", "--task", "T-0001");
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.stdout();
    }

    private static int count(String text, String part) {
        int n = 0;
        for (int at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + 1)) {
            n++;
        }
        return n;
    }

    private void create(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--description", "Build it.", "--template", "work-on-task",
                "--consult.execute.level", "allowed", "--consult.preflight.level", "allowed"));
        args.addAll(List.of(more));
        at(args.toArray(String[]::new));
    }

    /** An execute consult answered with Decisions and resumed: Dialogue D1. */
    private void decided() {
        at("next", "--claim", "--run", "RUN-1");
        at("consult", "T-0001", "--run", "RUN-1", "--questions", "questions.md", "--progress", "progress.md");
        at("dialogue", "T-0001", "--entry", "decisions.md", "--decisions");
        at("resume", "T-0001", "--revision", revision());
    }

    @Test
    void withoutAnswersThereIsNoSection() {
        create("--no-preflight");
        at("blocker", "add", "T-0001", "--question", "Which database?");
        assertFalse(prompt().contains(SECTION), "an open Blocker is no answer");
    }

    @Test
    void theAnsweredBlockersAreInEveryLaterPrompt() {
        create("--no-preflight");
        at("blocker", "add", "T-0001", "--question", "Which database?");
        at("blocker", "resolve", "T-0001", "B1", "--answer", "PostgreSQL");
        at("blocker", "add", "T-0001", "--question", "Which port?");
        at("blocker", "resolve", "T-0001", "B2");
        at("blocker", "add", "T-0001", "--question", "Which host?");
        String prompt = prompt();
        assertTrue(prompt.contains("\n\n" + SECTION + "\n\nThe human answered these questions about this Task; the "
                + "answers hold for the rest of the Task.\n\n### Blockers\n\n" + BLOCKER + "\n\nWhen your work raises"),
                prompt);
        assertFalse(prompt.contains("Which port?"), "resolved without an answer");
        assertFalse(prompt.contains("Which host?"), "still open");
        assertFalse(prompt.contains("### Dialogue Decisions"), prompt);
        at("blocker", "resolve", "T-0001", "B3");
        at("next", "--claim");
        at("log", "T-0001", "--message", "half done");
        assertTrue(prompt().contains(BLOCKER), "still there in the next Prompt");
    }

    @Test
    void theDecisionsOfADialogueComeAfterTheGroupBeforeTheInputs() {
        create("--no-preflight");
        decided();
        String prompt = prompt();
        assertTrue(prompt.contains("hold for the rest of the Task.\n\n### Dialogue Decisions\n\n" + DECISIONS + "\n\n"),
                prompt);
        assertFalse(prompt.contains("### Blockers"), prompt);
        assertTrue(prompt.indexOf("Build it.") < prompt.indexOf(SECTION), prompt);
    }

    @Test
    void aDialogueResumedWithoutDecisionsIsNotShown() {
        create("--no-preflight");
        at("next", "--claim", "--run", "RUN-1");
        at("consult", "T-0001", "--run", "RUN-1", "--questions", "questions.md", "--progress", "progress.md");
        at("resume", "T-0001", "--revision", revision(), "--reason", "Not needed.");
        assertFalse(prompt().contains(SECTION));
    }

    @Test
    void aPreflightPromptShowsThemOnceBeforeItsFirstStep() {
        create();
        at("next", "--claim");
        at("finish", "T-0001");
        at("blocker", "add", "T-0001", "--question", "Which database?");
        at("blocker", "resolve", "T-0001", "B1", "--answer", "PostgreSQL");
        decided();
        at("preflight", "T-0001", "--revision", revision());
        String prompt = prompt();
        assertTrue(prompt.startsWith("# Preflight of T-0001"), prompt);
        assertEquals(1, count(prompt, SECTION), prompt);
        assertEquals(1, count(prompt, BLOCKER), "the embedded Execute Prompt shows none");
        assertEquals(1, count(prompt, DECISIONS), prompt);
        assertTrue(prompt.indexOf(SECTION) < prompt.indexOf("## 1. Start the Preflight Run"), prompt);
        assertTrue(prompt.contains("own Prompt at the end says.\n\n" + SECTION), prompt);
    }

    @Test
    void aConsultSessionShowsThemOnceAfterItsFirstStep() {
        create("--no-preflight");
        at("blocker", "add", "T-0001", "--question", "Which database?");
        at("blocker", "resolve", "T-0001", "B1", "--answer", "PostgreSQL");
        decided();
        at("next", "--claim", "--run", "RUN-2");
        at("consult", "T-0001", "--run", "RUN-2", "--questions", "questions.md", "--progress", "progress.md");
        String prompt = prompt();
        assertTrue(prompt.startsWith("# Dialogue on T-0001"), prompt);
        assertEquals(1, count(prompt, SECTION), "the embedded Execute Prompt shows none");
        assertEquals(1, count(prompt, BLOCKER), prompt);
        assertEquals(1, count(prompt, DECISIONS), "the open D2 has no Decisions");
        assertTrue(prompt.indexOf("## 1. Read where the Run stopped") < prompt.indexOf(SECTION), prompt);
        assertTrue(prompt.indexOf(SECTION) < prompt.indexOf("## The Dialogue D2"), prompt);
    }

    @Test
    void aConsultedPreflightEmbedsTwoPromptsAndShowsThemOnce() {
        create();
        at("next", "--claim", "--run", "RUN-1");
        at("consult", "T-0001", "--run", "RUN-1", "--questions", "questions.md", "--progress", "progress.md");
        at("dialogue", "T-0001", "--entry", "decisions.md", "--decisions");
        at("resume", "T-0001", "--revision", revision());
        at("next", "--claim", "--run", "RUN-2");
        at("consult", "T-0001", "--run", "RUN-2", "--questions", "questions.md", "--progress", "progress.md");
        String prompt = prompt();
        assertTrue(prompt.contains("## The Prompt of the Preflight\n\n# Preflight of T-0001"), prompt);
        assertEquals(1, count(prompt, SECTION), prompt);
        assertEquals(1, count(prompt, "#### D1 (preflight)\n\nUse the file store."), prompt);
    }
}
