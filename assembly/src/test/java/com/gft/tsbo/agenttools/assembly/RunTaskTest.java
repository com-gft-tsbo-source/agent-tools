package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.Bash;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.promptrunner.adapter.cli.PromptRunnerModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code at-prompt-runner run --task} end to end (prompt-runner and source-inventory in P6): the real Tools on a
 * scratch Workspace, the Agent a process of the {@code stub} adapter that calls its Agent Commands through the
 * launchers of a {@link ScratchDist}.
 */
class RunTaskTest {

    private static final List<String> FINISH = List.of("at-task", "finish", "T-0001", "--summary", "done");

    @TempDir
    static Path shared;

    private static Path dist;

    @TempDir
    Path dir;

    private Path ws;

    @BeforeAll
    static void install() throws IOException, URISyntaxException {
        dist = shared.resolve("dist");
        ScratchDist.create(dist, "at-task", "at-doc", "at-prompt-runner");
    }

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                prompt-runner:
                  adapter: stub
                  adapters:
                    stub:
                      args: ["%s"]
                """.formatted(ScratchDist.slashes(dir.resolve("script.json"))));
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/qc.md"), "Check {{ .task.handle }}.\n");
    }

    /** The processes have the real clock, so the harness has it too. */
    private CliHarness.Run cli(ToolModule module, String executable, String... args) {
        var cli = new CliHarness(module, ws, dir.resolve("home")).at(Instant.now());
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester").installation(dist);
        cli.environment().set("PATH", System.getenv("PATH"));
        return cli.run(executable, args);
    }

    private Map<String, Object> atTask(String... args) {
        var run = cli(new TaskModule(), "at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> task() {
        return atTask("show", "T-0001");
    }

    /** T-0001 with only its Execute, unless {@code more} says otherwise. */
    private void create(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--role", "coder", "--review", "none",
                "--template", "work-on-task", "--no-preflight"));
        args.addAll(List.of(more));
        atTask(args.toArray(String[]::new));
    }

    /** What the Agent of the next Run does. */
    private void script(Map<String, Object> more, List<?>... commands) throws IOException {
        var script = new LinkedHashMap<String, Object>(more);
        script.put("commands", List.of(commands));
        Files.writeString(dir.resolve("script.json"), new GsonJsonCodec().write(script));
    }

    private CliHarness.Run run(String... more) {
        var args = new ArrayList<>(List.of("run", "--task", "T-0001"));
        args.addAll(List.of(more));
        return cli(new PromptRunnerModule(), "at-prompt-runner", args.toArray(String[]::new));
    }

    private Map<String, Object> run(int exit, String stage, String outcome, String taskStatus) {
        var run = run();
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout() + streams());
        var held = run.jsonObject();
        assertEquals(List.of("T-0001", stage, outcome, taskStatus), List.of(held.get("task"), held.get("stage"),
                held.get("outcome"), held.get("task-status")), () -> held + streams());
        return held;
    }

    private String streams() {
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

    private Document record(Map<String, Object> held) throws IOException {
        return new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser())
                .parse(Files.readString(ws.resolve((String) held.get("record"))));
    }

    @Nested
    class Stages {

        @Test
        void eachStageIsARunOfItsOwn() throws IOException {
            atTask("create", "--title", "Build", "--role", "coder", "--review", "none",
                    "--template", "work-on-task", "--preflight.role", "analyst", "--preflight.approve", "agent",
                    "--quality-check.template", "qc", "--quality-check.role", "reviewer");

            script(Map.of("model", "stub-1", "tokens", Map.of("input", 7)), FINISH);
            var preflight = run(0, "preflight", "finished", "open");
            var execute = run(0, "execute", "finished", "open");
            Files.writeString(ws.resolve("finding.json"), """
                    {"ref": ["derives-from=T-0001"], "fields": {"kind": "quality-check", "items":
                     [{"key": "QC-1", "confidence": "observed", "severity": "note", "issue": "Rename it."}]}}
                    """);
            script(Map.of(), List.of("at-doc", "create", "--type", "finding", "--title", "Check", "--body",
                    "@finding.json"), FINISH);
            var check = run(0, "quality-check", "finished", "done");

            assertEquals(List.of("RUN-0001", "RUN-0002", "RUN-0003"),
                    List.of(preflight.get("run"), execute.get("run"), check.get("run")));
            var record = record(preflight);
            var fields = record.frontmatter();
            assertEquals("preflight", fields.get("stage"));
            assertEquals("finished", fields.get("status"));
            assertEquals(task().get("id"), fields.get("task"));
            assertEquals("stub", fields.get("adapter"));
            assertEquals("stub-1", fields.get("model"));
            assertTrue(String.valueOf(fields.get("template")).endsWith("preflight-task.md"), fields.toString());
            assertEquals("human:tester", fields.get("author"));
            assertTrue(record.body().startsWith("# Preflight of T-0001: Build"), record.body());
            assertTrue(record(execute).body().startsWith("# T-0001: Build"), record(execute).body());
            assertEquals("Check T-0001.", record(check).body().strip());
            var history = task().get("history").toString();
            assertTrue(history.contains("human:tester run RUN-0001 [draft → in-progress] start"), history);
            assertTrue(history.contains("agent:analyst run RUN-0001 [in-progress → open] finish"), history);
            assertTrue(history.contains("agent:coder run RUN-0002 [in-progress → open] finish"), history);
            assertTrue(history.contains("agent:reviewer run RUN-0003 [in-progress → done] finish"), history);
        }

        @Test
        void aPreflightWhoseTaskChangedSinceIsHeldAgain() throws IOException {
            assertEquals(0, cli(new DocModule(), "at-doc", "create", "--type", "adr", "--title", "Use records").exit());
            atTask("create", "--title", "Build", "--template", "work-on-task", "--preflight.approve", "agent",
                    "--body", "{\"inputs\": [{\"name\": \"in\", \"glob\": \"docs/adr/*.md\"}]}");
            script(Map.of(), FINISH);
            run(0, "preflight", "finished", "open");
            assertEquals(0, cli(new DocModule(), "at-doc", "create", "--type", "adr", "--title", "Another").exit());

            var again = run(0, "preflight", "finished", "open");

            assertEquals("RUN-0002", again.get("run"));
            assertTrue(record(again).body().startsWith("# Preflight of T-0001"));
        }

        @Test
        void aWriteOfTheAgentNamesItsRunWithoutBeingTold() throws IOException {
            create();
            script(Map.of(), List.of("at-doc", "create", "--type", "adr", "--title", "Use records"), FINISH);

            run(0, "execute", "finished", "done");

            var adr = cli(new DocModule(), "at-doc", "show", "ADR-0001").stdout();
            assertTrue(adr.contains("agent:coder run RUN-0001 create content — created"), adr);
        }
    }

    @Nested
    class Outcomes {

        @Test
        void aBlockerIsBlocked() throws IOException {
            create();
            script(Map.of(), List.of("at-task", "blocker", "add", "T-0001", "--question", "Which one?"));

            var held = run(0, "execute", "blocked", "open");

            assertEquals("blocked", record(held).frontmatter().get("status"));
            assertEquals(0L, task().get("attempts"));
        }

        @Test
        void aConsultWaitsForTheHuman() throws IOException {
            create("--body", "{\"consult\": {\"execute\": {\"level\": \"allowed\"}}}");
            Files.writeString(ws.resolve("questions.md"), "1. Which store?\n");
            Files.writeString(ws.resolve("progress.md"), "The parser is done.\n");
            script(Map.of(), List.of("at-task", "consult", "T-0001", "--questions", "questions.md", "--progress",
                    "progress.md"));

            var held = run(0, "execute", "consult", "awaiting-human");

            assertEquals("consult", record(held).frontmatter().get("status"));
            assertEquals(0L, task().get("attempts"));
            assertEquals(5, run().exit(), "a Task awaiting the human is not run");
            assertFalse(Files.exists(ws.resolve("runs/RUN-0002")), "a refused start leaves no Run");
        }

        @Test
        void aMissingOutputFailsTheRunWhichAtTaskHasReleased() throws IOException {
            create("--body", "{\"outputs\": [{\"path\": \"out.txt\"}]}");
            script(Map.of(), FINISH);

            var held = run(5, "execute", "failed", "open");

            assertTrue(held.get("reason").toString().contains("out.txt"), held.toString());
            assertEquals(1L, task().get("attempts"));
            assertFalse(task().get("history").toString().contains("release lifecycle"), task().toString());
        }

        @Test
        void anAgentThatJustStopsFails() throws IOException {
            create();
            script(Map.of(), List.of("at-task", "log", "T-0001", "--message", "half way"));

            var held = run(5, "execute", "failed", "open");

            assertEquals("the Agent ended without finish, blocker add or consult", held.get("reason"));
            assertEquals(held.get("reason"), record(held).frontmatter().get("reason"));
            assertEquals(1L, task().get("attempts"));
        }

        @Test
        void theTimeoutOfTheTaskEndsItAsFailed() throws IOException {
            create("--var", "run-timeout=3s");
            script(Map.of("delay-ms", 60_000), FINISH);

            var held = run(5, "execute", "failed", "open");

            assertEquals("timeout", held.get("reason"));
            assertTrue((Long) record(held).frontmatter().get("duration-ms") < 30_000);
            assertEquals(1L, task().get("attempts"));
        }

        @Test
        void theUsageLimitAbortsWithItsOwnExitCode() throws IOException {
            create();
            script(Map.of("is-error", true, "api-error-status", 429, "answer", "limit reached", "exit", 1));

            var run = run();

            assertEquals(13, run.exit(), run.stderr());
            var stopped = run.events().get(0);
            assertEquals("stopped", stopped.get("event"));
            assertTrue(stopped.toString().contains("outcome=aborted"), stopped.toString());
            assertEquals(0L, task().get("attempts"));
            assertEquals("open", task().get("status"));
        }

        @Test
        void anAiCliThatCannotStartAbortsAndCostsNoAttempt() throws IOException {
            create();
            Files.writeString(ws.resolve(".agent-tools/config.yaml"),
                    "prompt-runner: {adapter: claude, adapters: {claude: {command: no-such-ai-cli}}}\n");

            var held = run(5, "execute", "aborted", "open");

            assertTrue(held.get("reason").toString().contains("Cannot start 'no-such-ai-cli'"), held.toString());
            assertEquals(0L, task().get("attempts"));
        }

        @Test
        void readsAsATableInMarkdown() throws IOException {
            create();
            script(Map.of());

            var run = run("--format", "md");

            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("| outcome     | failed "), run.stdout());
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void aSignalToTheRunnerAbortsTheRunAndReleasesTheTask() throws Exception {
        create();
        script(Map.of("delay-ms", 60_000), FINISH);
        var builder = new ProcessBuilder(Bash.required(), dist.resolve("bin/at-prompt-runner").toString(), "run",
                "--task", "T-0001").directory(ws.toFile()).redirectErrorStream(true)
                .redirectOutput(dir.resolve("out").toFile());
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        var launcher = builder.start();
        // The launcher, the JVM of the runner, the JVM of the Agent.
        ProcessHandle runner = null;
        for (long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(60); runner == null && launcher.isAlive()
                && System.nanoTime() < end;) {
            Thread.sleep(200);
            runner = launcher.children().filter(p -> p.children().findAny().isPresent()).findFirst().orElse(null);
        }
        assertTrue(runner != null, "no Agent started: " + Files.readString(dir.resolve("out")));
        var agent = runner.children().findFirst().orElseThrow();
        Thread.sleep(1_000);

        runner.destroy();

        assertTrue(launcher.waitFor(60, TimeUnit.SECONDS));
        assertFalse(agent.isAlive());
        assertEquals("open", task().get("status"));
        assertEquals(0L, task().get("attempts"));
        assertNull(task().get("run"));
        assertTrue(task().get("history").toString().contains("released (aborted): interrupted"), task().toString());
        try (var runs = Files.list(ws.resolve("runs"))) {
            assertEquals(1, runs.filter(p -> p.toString().endsWith(".md")).count(), "the Run is recorded");
        }
    }
}
