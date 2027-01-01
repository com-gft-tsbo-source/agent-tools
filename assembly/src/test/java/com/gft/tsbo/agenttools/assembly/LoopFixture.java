package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.promptrunner.adapter.cli.PromptRunnerModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** A scratch Workspace for the loop, whose Agents are processes of the {@code stub} adapter. */
abstract class LoopFixture {

    static final List<String> FINISH = finish("T-0001");

    static List<String> finish(String task) {
        return List.of("at-task", "finish", task, "--summary", "done");
    }

    @TempDir
    static Path shared;

    static Path dist;

    @TempDir
    Path dir;

    Path ws;

    @BeforeAll
    static void install() throws IOException, URISyntaxException {
        dist = shared.resolve("dist");
        ScratchDist.create(dist, "at-task", "at-doc", "at-review", "at-roadmap", "at-prompt-runner");
    }

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.createDirectories(dir.resolve("scripts"));
        script("default", Map.of());
        config("");
    }

    void config(String stub) throws IOException {
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                task:
                  interaction-mode: automatic
                prompt-runner:
                  adapter: stub
                  adapters:
                    stub:
                      args: ["%s"]
                """.formatted(ScratchDist.slashes(dir.resolve("scripts"))) + stub);
    }

    /** The processes have the real clock, so the harness has it too. */
    CliHarness.Run cli(ToolModule module, String executable, String... args) {
        return cliAs("human:tester", module, executable, args);
    }

    CliHarness.Run cliAs(String author, ToolModule module, String executable, String... args) {
        var cli = new CliHarness(module, ws, dir.resolve("home")).clock(Clock.systemUTC());
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author).installation(dist);
        cli.environment().set("PATH", System.getenv("PATH"));
        return cli.run(executable, args);
    }

    Map<String, Object> ok(ToolModule module, String executable, String... args) {
        var run = cli(module, executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    Map<String, Object> atTask(String... args) {
        return ok(new TaskModule(), "at-task", args);
    }

    Map<String, Object> atRoadmap(String... args) {
        return ok(new RoadmapModule(), "at-roadmap", args);
    }

    Map<String, Object> task() {
        return task("T-0001");
    }

    Map<String, Object> task(String handle) {
        return atTask("show", handle);
    }

    /** A Task of the template {@code work-on-task}. */
    void create(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--role", "coder", "--template",
                "work-on-task"));
        args.addAll(List.of(more));
        atTask(args.toArray(String[]::new));
    }

    /** What the Agent of this Run does, of every other Run for {@code default}. */
    void script(String run, Map<String, Object> more, List<?>... commands) throws IOException {
        var script = new LinkedHashMap<String, Object>(more);
        script.put("commands", List.of(commands));
        Files.writeString(dir.resolve("scripts/" + run + ".json"), new GsonJsonCodec().write(script));
    }

    CliHarness.Run loop(String... more) {
        return loop(new PromptRunnerModule(), more);
    }

    CliHarness.Run loop(ToolModule module, String... more) {
        var args = new ArrayList<>(List.of("loop"));
        args.addAll(List.of(more));
        return cli(module, "at-prompt-runner", args.toArray(String[]::new));
    }

    /** The data of the last event, after checking the exit code and the cause. */
    Map<?, ?> assertStops(CliHarness.Run run, int exit, String reason, String cause) {
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout() + streams());
        var last = run.events().getLast();
        assertEquals(List.of("stopped", reason), List.of(last.get("event"), last.get("reason")));
        var data = (Map<?, ?>) last.get("data");
        assertEquals(cause, data.get("cause"), data.toString());
        return data;
    }

    String streams() {
        try (var files = Files.walk(ws.resolve("runs"))) {
            var text = new StringBuilder();
            for (var file : files.filter(f -> f.getFileName().toString().equals("stderr.txt")).sorted().toList()) {
                text.append('\n').append(file).append(":\n").append(Files.readString(file));
            }
            return text.toString();
        } catch (IOException e) {
            return "\nno streams: " + e;
        }
    }

    /** Each Run as {@code <subject> [<stage>] <outcome>}. */
    static List<String> runs(Map<?, ?> stopped) {
        return ((List<?>) stopped.get("runs")).stream().map(r -> (Map<?, ?>) r).map(r -> r.get("task") == null
                ? r.get("ticket") + " " + r.get("outcome")
                : r.get("task") + " " + r.get("stage") + " " + r.get("outcome")).toList();
    }

    static List<?> waiting(Map<?, ?> stopped) {
        return ((List<?>) stopped.get("waiting-for-human")).stream().map(i -> (Map<?, ?>) i)
                .map(i -> i.get("kind") + " " + i.get("handle") + " " + i.get("driver")).toList();
    }

    void group(String key) {
        atTask("group", "create", "--key", key, "--title", "Group " + key);
    }

    String summary() throws IOException {
        return Files.readString(ws.resolve("runs/stop-summary.md"));
    }

    /** A Map, and a Prompt for its research tickets. */
    void map() throws IOException {
        Files.createDirectories(ws.resolve("prompts/ticket"));
        Files.writeString(ws.resolve("prompts/ticket/research.md"), "Research {{ .ticket.handle }}.\n");
        atRoadmap("create", "--title", "Parser", "--destination", "A parser is chosen.");
    }

    void ticket(String kind) {
        var args = new ArrayList<>(List.of("ticket", "create", "--map", "MAP-0001", "--kind", kind, "--title",
                "A " + kind, "--question", "Which?"));
        if (List.of("grilling", "prototype").contains(kind)) {
            args.add("--amends-none");
        }
        atRoadmap(args.toArray(String[]::new));
    }
}
