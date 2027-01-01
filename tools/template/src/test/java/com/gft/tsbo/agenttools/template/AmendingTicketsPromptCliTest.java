package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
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

/** The tickets that amend what a Task builds on, in its Prompt (Open tickets that amend a Task's inputs). */
class AmendingTicketsPromptCliTest {

    private static final String SECTION = "## Tickets that amend what the Task builds on";

    @TempDir
    Path dir;

    private Path ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws/.agent-tools")).getParent();
        ok(new RoadmapModule(), "at-roadmap", "create", "--title", "Roadmap", "--destination", "Done");
    }

    private CliHarness.Run run(ToolModule module, String executable, String... args) {
        var cli = new CliHarness(module, ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        var run = cli.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> ok(ToolModule module, String executable, String... args) {
        return run(module, executable, args).jsonObject();
    }

    private String ticket(String title, String... more) {
        var args = new ArrayList<>(List.of("ticket", "create", "--map", "MAP-0001", "--kind", "grilling", "--title",
                title, "--question", "Which one?"));
        args.addAll(List.of(more));
        if (args.stream().noneMatch(a -> a.startsWith("amends="))) {
            args.add("--amends-none");
        }
        return (String) ok(new RoadmapModule(), "at-roadmap", args.toArray(String[]::new)).get("handle");
    }

    private String resolved(String title, String... more) {
        var ticket = ticket(title, more);
        ok(new RoadmapModule(), "at-roadmap", "claim", ticket, "--revision", "1");
        ok(new RoadmapModule(), "at-roadmap", "ticket", "resolve", ticket, "--revision", "2", "--resolution",
                "This one.", "--gist", "This one.");
        return ticket;
    }

    private String build(String base) {
        return (String) ok(new TaskModule(), "at-task", "create", "--title", "Build", "--role", "coder", "--template",
                "work-on-task", "--no-preflight", "--description", "As " + base + " says.").get("handle");
    }

    private String prompt(String task) {
        return run(new TemplateModule(), "at-template", "render", "--task", task, "--format", "text").stdout();
    }

    @Test
    void listsTheResolvedOnesAndThoseTheTaskDoesNotWaitFor() {
        var base = resolved("Which parser");
        resolved("A faster parser", "--ref", "amends=" + base);
        var task = build(base);
        var open = ticket("Another parser", "--ref", "amends=" + base);
        ok(new TaskModule(), "at-task", "triage", open, "--not-waiting", task, "--reason", "Only the grammar.");
        ticket("An untriaged one", "--ref", "amends=" + base);

        var prompt = prompt(task);

        assertTrue(prompt.contains(SECTION), prompt);
        assertTrue(prompt.contains("- A faster parser (roadmap/ticket/TICKET-0002-a-faster-parser.md), resolved, amends "
                + base + "\n"), prompt);
        assertTrue(prompt.contains("- Another parser (roadmap/ticket/" + open + "-another-parser.md), open, amends "
                + base + "; not waited for: Only the grammar.\n"), prompt);
        assertFalse(prompt.contains("An untriaged one"), prompt);
    }

    @Test
    void saysNothingWithoutAny() {
        assertFalse(prompt(build(resolved("Which parser"))).contains(SECTION));
    }
}
