package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import com.gft.tsbo.agenttools.template.adapter.cli.TemplateModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A ticket's Prompt (Re-scoping P3 and P5 to the Roadmap item 7): {@code render}, {@code which} and {@code lint}
 * with {@code --ticket}, the ticket read through {@code at-roadmap}, in a scratch Workspace.
 */
class TicketPromptCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness roadmap;
    private CliHarness task;
    private CliHarness template;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                common:
                  author: human:tester
                  vars: {project: demo}
                template:
                  search-path: ["prompts/{group}/", "prompts/{role}/", "prompts/", "builtin:"]
                """);
        roadmap = new CliHarness(new RoadmapModule(), ws, dir.resolve("home"));
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
        ok(roadmap, "at-roadmap", "create", "--title", "Roadmap of Demo", "--destination", "Done.");
    }

    private CliHarness.Run ok(CliHarness cli, String executable, String... args) {
        var run = cli.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private CliHarness.Run fails(int exit, String expected, String... args) {
        var run = template.run("at-template", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        assertTrue(run.stderr().contains(expected), run.stderr());
        return run;
    }

    private String ticket(String kind, String title, String... more) {
        var args = new java.util.ArrayList<>(List.of("ticket", "create", "--map", "MAP-0001", "--kind", kind,
                "--title", title, "--question", "Which parser\nfits best?"));
        args.addAll(List.of(more));
        if (List.of("grilling", "prototype").contains(kind)) {
            args.add("--amends-none");
        }
        return (String) ok(roadmap, "at-roadmap", args.toArray(String[]::new)).jsonObject().get("handle");
    }

    private void prompt(String name, String text) throws IOException {
        var file = ws.resolve("prompts").resolve(name + ".md");
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    @Nested
    class Render {

        @Test
        void rendersTheKindsDefaultWithTheTicketsFieldsQuestionAndMap() throws IOException {
            prompt("ticket/grilling", """
                    ---
                    requires: [ticket.handle]
                    ---
                    {{ .ticket.handle }} ({{ .ticket.kind }}, {{ .ticket.driver }}, {{ .ticket.status }}) in \
                    {{ .ticket.map.handle }} "{{ .ticket.map.title }}" for {{ .vars.project }}:
                    {{ .ticket.title }}: {{ .ticket.question }}""");
            var t = ticket("grilling", "Parser");

            var json = ok(template, "at-template", "render", "--ticket", t).jsonObject();

            assertEquals(t + " (grilling, human, open) in MAP-0001 \"Roadmap of Demo\" for demo:\n"
                    + "Parser: Which parser\nfits best?", json.get("prompt"));
            assertTrue(json.get("template").toString().replace('\\', '/').endsWith("prompts/ticket/grilling.md"));
        }

        @Test
        void rendersTheTemplateTheTicketNames() throws IOException {
            prompt("author/target-adr", "Target ADR for {{ .ticket.handle }} by {{ .ticket.template }}.");
            prompt("ticket/research", "Default.");
            var t = ticket("research", "Target", "--template", "author/target-adr");

            var text = ok(template, "at-template", "render", "--ticket", t, "--format", "text").stdout();

            assertEquals("Target ADR for " + t + " by author/target-adr.", text.strip());
        }

        @Test
        void takesAGivenTemplateOverTheTicketsAndSetsNoPlaceholder() throws IOException {
            prompt("ticket/errand", "Errand of {{ .ticket.driver }}.");
            prompt("other", "Other for {{ .ticket.handle }} and {{ .vars.x }}.");
            prompt("coder/other", "Role-specific.");
            var t = ticket("errand", "Inventory", "--driver", "agent", "--template", "ticket/errand");

            assertEquals("Other for " + t + " and y.", ok(template, "at-template", "render", "--ticket", t,
                    "--template", "other", "--var", "x=y").jsonObject().get("prompt"));
            assertEquals("Role-specific.", ok(template, "at-template", "render", "--ticket", t, "--template",
                    "other", "--role", "coder").jsonObject().get("prompt"));
        }

        @Test
        void rendersATicketInAnyStatus() throws IOException {
            prompt("ticket/research", "{{ .ticket.status }}: {{ .ticket.gist }}");
            var t = ticket("research", "Lexer");
            ok(roadmap, "at-roadmap", "claim", t, "--revision", "1");
            ok(roadmap, "at-roadmap", "ticket", "resolve", t, "--revision", "2", "--resolution", "Hand-written.",
                    "--gist", "A hand-written lexer.");

            assertEquals("resolved: A hand-written lexer.",
                    ok(template, "at-template", "render", "--ticket", t).jsonObject().get("prompt"));
        }

        @Test
        void refusesADetailTicket() throws IOException {
            prompt("ticket/detail", "Never.");
            ok(task, "at-task", "create", "--title", "Build it");
            var d = ticket("detail", "Detailing T-0001", "--tasks", "T-0001");

            fails(5, "Detail ticket", "render", "--ticket", d);
            fails(5, "Detail ticket", "render", "--ticket", d, "--template", "ticket/detail");
        }

        @Test
        void reportsAMissingTemplateAsNotFound() {
            var t = ticket("prototype", "Sketch");

            fails(3, "ticket/prototype", "render", "--ticket", t);
        }

        @Test
        void refusesATaskBesideIt() {
            var t = ticket("research", "Lexer");

            fails(2, "--task", "render", "--ticket", t, "--task", "T-0001");
            fails(2, "--task", "render", "--ticket", t, "--stage", "execute");
        }

        @Test
        void passesOnAnUnknownTicketAndAMap() {
            fails(3, "TICKET-0099", "render", "--ticket", "TICKET-0099");
            fails(2, "MAP-0001", "render", "--ticket", "MAP-0001");
        }

        @Test
        void printsItsPromptAsMarkdown() throws IOException {
            prompt("ticket/research", "# {{ .ticket.title }}");
            var t = ticket("research", "Lexer");

            var md = ok(template, "at-template", "render", "--ticket", t, "--format", "md").stdout();

            assertEquals("# Lexer", md.strip());
        }
    }

    @Nested
    class Which {

        @Test
        void looksUpTheTemplateRenderWouldTake() throws IOException {
            prompt("ticket/grilling", "Grill.");
            var t = ticket("grilling", "Parser");

            var which = ok(template, "at-template", "which", "--ticket", t).jsonObject();

            assertEquals(Map.of(), which.get("placeholders"));
            assertTrue(which.toString().replace('\\', '/').contains("prompts/ticket/grilling.md"), which.toString());
            ok(template, "at-template", "which", "--ticket", t, "--format", "md");
        }
    }

    @Nested
    class Lint {

        @Test
        void checksTheOneTemplateRenderWouldTake() throws IOException {
            prompt("ticket/grilling", "{{ .ticket.handle }} then `at-task preflight T-0001`.");
            prompt("ticket/research", "Fine.");
            var grilling = ticket("grilling", "Parser");
            var research = ticket("research", "Lexer");

            assertEquals(List.of(), ok(template, "at-template", "lint", "--ticket", research).json());
            var run = template.run("at-template", "lint", "--ticket", grilling);
            assertEquals(5, run.exit(), run.stderr() + run.stdout());
            assertTrue(run.stdout().contains("ticket/grilling"), run.stdout());
            var md = template.run("at-template", "lint", "--ticket", grilling, "--format", "md");
            assertTrue(md.stdout().contains("at-task preflight"), md.stdout());
        }

        @Test
        void refusesTemplatesOrADirBesideItAndADetailTicket() throws IOException {
            prompt("ticket/research", "Fine.");
            var t = ticket("research", "Lexer");
            ok(task, "at-task", "create", "--title", "Build it");
            var d = ticket("detail", "Detailing T-0001", "--tasks", "T-0001");

            fails(2, "--ticket", "lint", "--ticket", t, "ticket/research");
            fails(2, "--ticket", "lint", "--ticket", t, "--dir", "prompts");
            fails(5, "Detail ticket", "lint", "--ticket", d);
            fails(3, "ticket/prototype", "lint", "--ticket", ticket("prototype", "Sketch"));
        }
    }
}
