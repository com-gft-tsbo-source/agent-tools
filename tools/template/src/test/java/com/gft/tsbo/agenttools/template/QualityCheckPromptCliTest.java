package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * The Prompt of the Quality-check Stage (Preflight and Quality check item 8): its block's template and role, picked
 * while the Quality check is pending or running, and shown for any Task that has one with {@code --stage}. The
 * built-in {@code quality-check-*} templates come later, so a scratch template stands in.
 */
class QualityCheckPromptCliTest {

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
                  search-path: ["prompts/{role}/", "prompts/", "builtin:"]
                """);
        Files.createDirectories(ws.resolve("prompts/reviewer"));
        Files.writeString(ws.resolve("prompts/work-on-task.md"), "Execute {{ .task.stage }}.");
        Files.writeString(ws.resolve("prompts/reviewer/qc.md"),
                "Check {{ .task.stage }} of {{ .task.handle }} by {{ index .task \"quality-check\" \"role\" }}.");
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
    }

    private CliHarness.Run ok(CliHarness cli, String executable, String... args) {
        var run = cli.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> at(String... args) {
        return ok(task, "at-task", args).jsonObject();
    }

    private String prompt(String... args) {
        var all = new ArrayList<>(List.of("render", "--format", "text"));
        all.addAll(List.of(args));
        return ok(template, "at-template", all.toArray(String[]::new)).stdout().stripTrailing();
    }

    private void build(String qcTemplate) {
        at("create", "--title", "Build", "--role", "coder", "--template", "work-on-task", "--no-preflight",
                "--review", "none", "--quality-check.template", qcTemplate, "--quality-check.role", "reviewer");
    }

    @Test
    void aPendingAndARunningQualityCheckGetTheBlocksTemplateAndRole() {
        build("qc");
        assertEquals("Execute execute.", prompt("--task", "T-0001"));
        at("next", "--claim");
        assertEquals("open", at("finish", "T-0001").get("status"));

        assertEquals("Check quality-check of T-0001 by reviewer.", prompt("--task", "T-0001"));
        var which = ok(template, "at-template", "which", "--task", "T-0001").jsonObject();
        assertTrue(String.valueOf(which.get("found")).replace('\\', '/').endsWith("prompts/reviewer/qc.md"),
                which.toString());

        at("next", "--claim");
        assertEquals("Check quality-check of T-0001 by reviewer.", prompt("--task", "T-0001"));
        assertEquals("Execute execute.", prompt("--task", "T-0001", "--stage", "execute"));
    }

    @Test
    void stageQualityCheckShowsItBeforeItIsDue() {
        build("qc");
        assertEquals("Check quality-check of T-0001 by reviewer.",
                prompt("--task", "T-0001", "--stage", "quality-check"));
    }

    @Test
    void aTaskWithoutAQualityCheckHasNoSuchPrompt() {
        at("create", "--title", "Build", "--template", "work-on-task", "--no-preflight");
        var run = template.run("at-template", "render", "--task", "T-0001", "--stage", "quality-check");
        assertEquals(5, run.exit(), run.stderr());
        assertTrue(run.stderr().contains("has no Quality check"), run.stderr());
    }

    @Test
    void aMissingTemplateFailsAsForAnyStage() {
        build("qc-missing");
        at("next", "--claim");
        at("finish", "T-0001");
        var run = template.run("at-template", "render", "--task", "T-0001");
        assertEquals(3, run.exit(), run.stderr());
        assertTrue(run.stderr().contains("qc-missing"), run.stderr());
    }
}
