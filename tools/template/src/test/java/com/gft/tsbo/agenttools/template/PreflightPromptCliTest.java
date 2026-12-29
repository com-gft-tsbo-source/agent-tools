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
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Prompt of a Task's current Stage (Preflight and Quality check item 8, Enforcing Preflight and ticket waits in
 * at-task item 10) and the built-in template {@code preflight-task}.
 */
class PreflightPromptCliTest {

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

    private String revision(String handle) {
        return String.valueOf(at("show", handle).get("revision"));
    }

    private String prompt(String... args) {
        var all = new java.util.ArrayList<>(java.util.List.of("render", "--format", "text"));
        all.addAll(java.util.List.of(args));
        return ok(template, "at-template", all.toArray(String[]::new)).stdout().stripTrailing();
    }

    @Test
    void thePromptReadsTheInteractionModeAndNoHistoryOfTheGroup() throws IOException {
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/mode.md"), "{{ .task.interaction.mode }} {{ .task.interaction.source }} "
                + "{{ .task.interaction.human }} {{ index .task \"task-type\" }}|{{ .group.description }}");
        at("group", "create", "--key", "g", "--title", "G", "--description", "The rules.");
        at("create", "--title", "Close", "--group", "g", "--template", "mode", "--task-type", "group-close",
                "--no-preflight");
        at("workmode", "g", "supported", "--revision", "1");

        assertEquals("supported group true group-close|The rules.", prompt("--task", "T-0001"));

        Files.writeString(ws.resolve("prompts/mode.md"), "{{ index .task \"run-mode\" }} {{ .task.interaction.mode }}");
        at("start", "T-0001", "--revision", "1");
        at("workmode", "g", "automatic", "--revision", "2");
        assertEquals("supported automatic", prompt("--task", "T-0001"), "the Run keeps the mode it was started in");
    }

    @Test
    void thePromptDataCarriesTheDecisionsOfTheTask() throws IOException {
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/marks.md"), "{{ len .task.decisions }}{{ range .task.decisions }} "
                + "{{ index . \"decided-by\" }}/{{ .session }}: {{ .entry }} {{ .question }} {{ .answer }}|{{ .reason }}|"
                + "{{ .proposed }};{{ end }}");
        at("create", "--title", "Build", "--template", "marks", "--no-preflight");
        assertEquals("0", prompt("--task", "T-0001"), "an empty list without decisions");

        at("log", "T-0001", "--question", "Store?", "--message", "SQLite", "--proposed", "Files", "--decided-by",
                "user", "--session", "grilling");
        at("log", "T-0001", "--message", "half way");
        at("log", "T-0001", "--question", "Tables?", "--message", "One", "--reason", "Simple.", "--decided-by",
                "agent", "--session", "detailing");
        assertEquals("2 user/grilling: C1 Store? SQLite||Files; agent/detailing: C2 Tables? One|Simple.|;",
                prompt("--task", "T-0001"));
    }

    @Nested
    class TheBuiltInTemplate {

        @Test
        void aDraftGetsThePreflightPromptWithTheTasksPromptIncluded() {
            at("create", "--title", "Build", "--template", "work-on-task", "--description", "Build the parser.");

            var text = prompt("--task", "T-0001");

            assertTrue(text.startsWith("# Preflight of T-0001: Build\n"), text);
            assertTrue(text.contains("`at-task start T-0001 --revision <n>`"), text);
            assertTrue(text.contains("(1 when this Prompt was rendered)"), text);
            assertTrue(text.contains("`at-task refine T-0001 --revision <n> --body @<file>`"), text);
            assertTrue(text.contains("must not contain `{{`"), text);
            assertTrue(text.contains("`agent-tools-core:grilling`"), text);
            // the Task's own Prompt, rendered for the Execute Stage, at the end
            int included = text.indexOf("## The Task's Prompt\n\n# T-0001: Build\n");
            assertTrue(included > 0, text);
            assertTrue(text.indexOf("Build the parser.") > included, text);
            assertTrue(text.lastIndexOf("`at-task finish T-0001 --summary") > included, text);
        }

        @Test
        void aDetailTicketNeedsNoPreflightAskedForTheOtherTasksItNames() {
            at("create", "--title", "Build", "--template", "work-on-task");

            var text = prompt("--task", "T-0001");

            // The new ticket sends them to draft itself (A Detail ticket naming a Task as a precondition).
            assertFalse(text.contains("at-task preflight"), text);
            assertTrue(text.contains("the new ticket sends one that is `open` back to `draft`"), text);
        }

        @Test
        void theApproveHintComesOnlyUnderApproveHuman() {
            at("create", "--title", "Human", "--template", "work-on-task");
            at("create", "--title", "Agent", "--template", "work-on-task", "--preflight.approve", "agent");

            var human = prompt("--task", "T-0001");
            var agent = prompt("--task", "T-0002");

            assertTrue(human.contains("Ask the human to run\n`! at-task approve T-0001 --revision <n>`"), human);
            assertFalse(agent.contains("Ask the human to run"), agent);
            assertTrue(agent.contains("## 5. Go on with the Execute Run"), agent);
        }

        @Test
        void theApproveHintNamesTheRevisionFinishWrote() {
            at("create", "--title", "Human", "--template", "work-on-task");
            at("create", "--title", "Agent", "--template", "work-on-task", "--preflight.approve", "agent");

            var human = prompt("--task", "T-0001");
            var agent = prompt("--task", "T-0002");

            // finish writes a revision of its own after the last refine (P3 review, finding 4).
            var hint = "--revision <n>`, with `n` the revision `finish` wrote";
            assertEquals(2, human.split(hint, -1).length - 1, human);
            assertEquals(1, agent.split(hint, -1).length - 1, agent);
            assertFalse(human.contains("after your last `refine`"), human);
        }
    }

    @Nested
    class TheStage {

        @BeforeEach
        void templates() throws IOException {
            Files.createDirectories(ws.resolve("prompts/meta"));
            Files.writeString(ws.resolve("prompts/work-on-task.md"), "Execute {{ .task.stage }}.");
            Files.writeString(ws.resolve("prompts/meta/preflight-task.md"),
                    "Preflight {{ .task.stage }} r{{ .task.revision }} by {{ .task.preflight.role }}: {{ .execute }}");
        }

        private void build() {
            at("create", "--title", "Build", "--role", "coder", "--template", "work-on-task", "--preflight.role",
                    "meta");
        }

        @Test
        void aDraftAndARunningPreflightRenderThePreflightPromptAndThenTheExecutePrompt() {
            build();
            assertEquals("Preflight preflight r1 by meta: Execute execute.", prompt("--task", "T-0001"));
            var which = ok(template, "at-template", "which", "--task", "T-0001").jsonObject();
            assertEquals("meta", ((Map<?, ?>) which.get("placeholders")).get("role"));
            assertTrue(String.valueOf(which.get("found")).replace('\\', '/')
                    .endsWith("prompts/meta/preflight-task.md"), which.toString());

            at("start", "T-0001", "--revision", "1");
            assertEquals("Preflight preflight r2 by meta: Execute execute.", prompt("--task", "T-0001"));

            assertEquals("open", at("finish", "T-0001").get("status"));
            assertEquals("Execute execute.", prompt("--task", "T-0001"));
            assertEquals("Preflight preflight r3 by meta: Execute execute.",
                    prompt("--task", "T-0001", "--stage", "preflight"));
        }

        @Test
        void aTaskAwaitingApprovalRendersTheExecutePrompt() throws IOException {
            build();
            at("start", "T-0001", "--revision", "1");
            Files.writeString(dir.resolve("refine.json"), "{\"description\": \"Build the lexer.\"}");
            at("refine", "T-0001", "--revision", revision("T-0001"), "--body", "@" + dir.resolve("refine.json"));
            assertEquals("awaiting-approval", at("finish", "T-0001").get("status"));

            assertEquals("Execute execute.", prompt("--task", "T-0001"));
        }

        @Test
        void anOpenTaskWithoutAPinRendersThePreflightPromptWithoutChangingIt() throws IOException {
            var created = at("create", "--no-preflight", "--title", "Build", "--role", "meta", "--template",
                    "work-on-task");
            var file = ws.resolve(String.valueOf(created.get("path")));
            Files.writeString(file, Files.readString(file).replace("preflight: none\n", ""));
            String before = Files.readString(file);

            assertTrue(prompt("--task", "T-0001").startsWith("Preflight preflight r1"));
            assertEquals(before, Files.readString(file));
            assertEquals("open", at("show", "T-0001").get("status"));

            // start then sends it to draft and refuses (exit 4); the Prompt stays the Preflight's
            assertEquals(4, task.run("at-task", "start", "T-0001", "--revision", "1").exit());
            assertEquals("draft", at("show", "T-0001").get("status"));
            assertTrue(prompt("--task", "T-0001").startsWith("Preflight preflight r2"));
            at("start", "T-0001", "--revision", revision("T-0001"));
            assertEquals("in-progress", at("show", "T-0001").get("status"));
        }

        @Test
        void stageExecuteOverridesTheStateAndATaskWithoutAPreflightHasNoPreflightPrompt() {
            build();
            at("create", "--no-preflight", "--title", "Plain", "--template", "work-on-task");

            assertEquals("Execute execute.", prompt("--task", "T-0001", "--stage", "execute"));
            assertEquals("Execute execute.", prompt("--task", "T-0002"));
            var refused = template.run("at-template", "render", "--task", "T-0002", "--stage", "preflight");
            assertEquals(5, refused.exit(), refused.stderr());
            assertTrue(refused.stderr().contains("T-0002 has no Preflight"), refused.stderr());
            var alone = template.run("at-template", "render", "--template", "work-on-task", "--stage", "execute");
            assertEquals(2, alone.exit(), alone.stderr());
        }
    }
}
