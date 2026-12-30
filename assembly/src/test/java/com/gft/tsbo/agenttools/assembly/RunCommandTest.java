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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code at-prompt-runner run --task} on a Command Task end to end (prompt-runner and source-inventory in P6 item 6):
 * the real Tools and a real {@code bash} on a scratch Workspace, the launchers of a {@link ScratchDist} on its
 * {@code PATH}. The configured AI CLI does not exist, so nothing here may start it.
 */
class RunCommandTest {

    @TempDir
    static Path shared;

    private static Path dist;

    @TempDir
    Path dir;

    private Path ws;

    @BeforeAll
    static void install() throws IOException, URISyntaxException {
        dist = shared.resolve("dist");
        ScratchDist.create(dist, "at-task", "at-prompt-runner");
    }

    @BeforeEach
    void setUp() throws IOException {
        Bash.required();
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        configure("");
    }

    private void configure(String more) throws IOException {
        Files.writeString(ws.resolve(".agent-tools/config.yaml"),
                "prompt-runner: {adapters: {claude: {command: no-such-ai-cli}}}\n" + more);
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

    private void create(String command, Map<String, Object> more) {
        var body = new LinkedHashMap<String, Object>(more);
        body.put("command", command);
        atTask("create", "--title", "Build", "--body", new GsonJsonCodec().write(body));
    }

    private CliHarness.Run run(String... more) {
        var args = new ArrayList<>(List.of("run", "--task", "T-0001"));
        args.addAll(List.of(more));
        return cli(new PromptRunnerModule(), "at-prompt-runner", args.toArray(String[]::new));
    }

    private Map<String, Object> run(int exit, String outcome, String taskStatus) {
        var run = run();
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        var held = run.jsonObject();
        assertEquals(List.of("T-0001", "execute", outcome, taskStatus), List.of(held.get("task"), held.get("stage"),
                held.get("outcome"), held.get("task-status")), held::toString);
        return held;
    }

    private Document record(Map<String, Object> held) throws IOException {
        return new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser())
                .parse(Files.readString(ws.resolve((String) held.get("record"))));
    }

    @Test
    void aCommandThatSucceedsFinishesItsTask() throws IOException {
        create("echo building\necho {{ .vars.what }} > out.txt\necho careful >&2",
                Map.of("vars", Map.of("what", "hello"), "outputs", List.of(Map.of("path", "out.txt"))));

        var held = run(0, "finished", "done");

        assertEquals("hello", Files.readString(ws.resolve("out.txt")).strip());
        var record = record(held);
        var fields = record.frontmatter();
        assertEquals("exec", fields.get("adapter"));
        assertEquals("execute", fields.get("stage"));
        assertEquals("finished", fields.get("status"));
        assertEquals(task().get("id"), fields.get("task"));
        assertEquals("echo building\necho hello > out.txt\necho careful >&2", fields.get("command"));
        assertEquals(0L, fields.get("exit-code"));
        assertEquals("human:tester", fields.get("author"));
        assertNull(fields.get("model"));
        assertNull(fields.get("template"));
        assertEquals("", record.body().strip());
        assertEquals("building", Files.readString(ws.resolve("runs/RUN-0001/stdout.txt")).strip());
        assertEquals("careful", Files.readString(ws.resolve("runs/RUN-0001/stderr.txt")).strip());
        var history = task().get("history").toString();
        assertTrue(history.contains("human:tester run RUN-0001 log lifecycle — command: echo building echo hello"),
                history);
        assertTrue(history.contains("human:tester run RUN-0001 [in-progress → done] finish lifecycle — finished: the "
                + "command exited 0"), history);
    }

    /** Through the launcher, whose JVM runs under UTF-8 whatever the locale of the build. */
    @Test
    void aCommandKeepsTextOutsideAscii() throws Exception {
        create("echo {{ .vars.what }} > out.txt",
                Map.of("vars", Map.of("what", "héllo → 漢字"), "outputs", List.of(Map.of("path", "out.txt"))));
        var argv = new ArrayList<>(ScratchDist.launcher(dist, "at-prompt-runner"));
        argv.addAll(List.of("run", "--task", "T-0001"));
        var log = dir.resolve("log");
        var builder = new ProcessBuilder(argv).directory(ws.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile());
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");

        var process = builder.start();

        assertTrue(process.waitFor(90, TimeUnit.SECONDS));
        assertEquals(0, process.exitValue(), Files.readString(log));
        assertEquals("héllo → 漢字", Files.readString(ws.resolve("out.txt")).strip());
        assertEquals("done", task().get("status"));
    }

    @Test
    void aReviewWaitsForACommandTaskToo() {
        create("true", Map.of("review", "human"));

        run(0, "finished", "in-review");
    }

    @Test
    void aFailingCommandCostsAnAttempt() throws IOException {
        create("echo no >&2; exit 3", Map.of());

        var held = run(5, "failed", "open");

        assertEquals("exit 3", held.get("reason"));
        assertEquals("exit 3", record(held).frontmatter().get("reason"));
        assertEquals(3L, record(held).frontmatter().get("exit-code"));
        assertEquals(1L, task().get("attempts"));
        assertTrue(task().get("history").toString().contains("command: echo no >&2; exit 3"), task().toString());
    }

    @Test
    void anUnknownCommandFailsButAShellThatCannotStartAborts() throws IOException {
        create("no-such-command", Map.of());
        assertEquals("exit 127", run(5, "failed", "open").get("reason"));
        assertEquals(1L, task().get("attempts"));

        configure("task: {shell: no-such-shell}\n");
        var held = run(5, "aborted", "open");

        assertTrue(held.get("reason").toString().contains("Cannot start 'no-such-shell'"), held.toString());
        assertEquals(1L, task().get("attempts"), "an aborted Run costs none");
    }

    @Test
    void aMissingOutputFailsTheRun() {
        create("true", Map.of("outputs", List.of(Map.of("path", "out.txt"))));

        var held = run(5, "failed", "open");

        assertTrue(held.get("reason").toString().contains("out.txt"), held.toString());
        assertEquals(1L, task().get("attempts"));
        assertFalse(task().get("history").toString().contains("release lifecycle"), task().toString());
    }

    @Test
    void theTimeoutEndsTheCommandAndAllItStarted() throws IOException {
        create("echo begun; sleep 60; echo late > late.txt", Map.of("vars", Map.of("run-timeout", "2s")));

        var held = run(5, "failed", "open");

        assertEquals("timeout", held.get("reason"));
        assertTrue((Long) record(held).frontmatter().get("duration-ms") < 30_000);
        assertEquals("begun", Files.readString(ws.resolve("runs/RUN-0001/stdout.txt")).strip());
        assertFalse(Files.exists(ws.resolve("late.txt")));
        assertEquals(1L, task().get("attempts"));
    }

    @Test
    void aCommandCanRaiseABlockerUnderItsOwnName() {
        create("at-task blocker add T-0001 --question \"Which $AGENT_TOOLS_COMMON_RUN?\"; exit 2", Map.of());

        var held = run(0, "blocked", "open");

        assertEquals(List.of("The Run had already ended when the command ended badly: exit 2"), held.get("warnings"));
        assertEquals(0L, task().get("attempts"));
        var history = task().get("history").toString();
        assertTrue(history.contains("agent:command run RUN-0001 [in-progress → open] blocker add"), history);
        assertTrue(history.contains("Which RUN-0001?"), history);
    }

    @Test
    void aCommandReadsAnEmptyStdinInTheWorkspaceRoot() throws IOException {
        create("cat; pwd > where.txt; echo \"$AGENT_TOOLS_WORKSPACE\" > root.txt; test -f .agent-tools/config.yaml",
                Map.of());

        run(0, "finished", "done");

        assertEquals(ws.toString(), Files.readString(ws.resolve("root.txt")).strip());
        assertEquals("", Files.readString(ws.resolve("runs/RUN-0001/stdout.txt")));
    }

    @Test
    void callableAndUpdateTasksAreRefusedWithoutARun() {
        atTask("create", "--type", "set", "--title", "S", "--body", "{\"generator\": {\"list\": [\"a\"]}}");
        create("true", Map.of("callable", true));
        atTask("create", "--title", "U", "--body", "{\"update\": \"S-0001\"}");

        assertEquals(5, run().exit());
        var update = cli(new PromptRunnerModule(), "at-prompt-runner", "run", "--task", "T-0002");
        assertEquals(5, update.exit(), update.stderr());
        assertTrue(update.stderr().contains("Update Task"), update.stderr());
        assertFalse(Files.exists(ws.resolve("runs/RUN-0001")));
    }

    @Test
    void readsAsATableInMarkdown() {
        create("exit 3", Map.of());

        var run = run("--format", "md");

        assertEquals(5, run.exit(), run.stderr());
        assertTrue(run.stdout().contains("| reason      | exit 3 "), run.stdout());
    }
}
