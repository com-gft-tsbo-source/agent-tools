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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The review Run of {@code at-prompt-runner run --task} end to end (The loop of at-prompt-runner item 3): the real
 * Tools on a scratch Workspace, the reviewer a process of the {@code stub} adapter that calls its Agent Commands
 * through the launchers of a {@link ScratchDist}.
 */
class RunReviewTest {

    @TempDir
    static Path shared;

    private static Path dist;

    @TempDir
    Path dir;

    private Path ws;

    @BeforeAll
    static void install() throws IOException, URISyntaxException {
        dist = shared.resolve("dist");
        ScratchDist.create(dist, "at-task", "at-doc", "at-review", "at-prompt-runner");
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

    private String revision() {
        return String.valueOf(task().get("revision"));
    }

    /** T-0001, its work done and its review due. */
    private void inReview(String review, String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--role", "coder", "--review", review));
        args.addAll(more.length > 0 ? List.of(more) : List.of("--template", "work-on-task", "--no-preflight"));
        atTask(args.toArray(String[]::new));
        atTask("start", "T-0001", "--revision", "1");
        assertEquals("in-review", atTask("finish", "T-0001", "--summary", "built").get("status"));
    }

    /** What the reviewer of the next Run does. */
    private void script(Map<String, Object> more, List<?>... commands) throws IOException {
        var script = new LinkedHashMap<String, Object>(more);
        script.put("commands", List.of(commands));
        Files.writeString(dir.resolve("script.json"), new GsonJsonCodec().write(script));
    }

    private void verdict(String verdict) throws IOException {
        script(Map.of(), List.of("at-review", "create", "--task", "T-0001", "--verdict", verdict),
                List.of("at-review", "submit", "REVIEW-0001", "--revision", "1"));
    }

    private CliHarness.Run run(String... more) {
        var args = new ArrayList<>(List.of("run", "--task", "T-0001"));
        args.addAll(List.of(more));
        return cli(new PromptRunnerModule(), "at-prompt-runner", args.toArray(String[]::new));
    }

    private Map<String, Object> run(int exit, String outcome, String taskStatus) throws IOException {
        var run = run();
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        var held = run.jsonObject();
        String streams = Files.readString(ws.resolve("runs/" + held.get("run") + "/stderr.txt"));
        assertEquals(List.of("T-0001", "review", outcome, taskStatus), List.of(held.get("task"), held.get("stage"),
                held.get("outcome"), held.get("task-status")), () -> held + "\n" + streams);
        var fields = record(held).frontmatter();
        assertEquals(List.of("review", outcome, task().get("id")),
                List.of(fields.get("stage"), fields.get("status"), fields.get("task")));
        assertNull(task().get("run"), "no Run holds the review any more");
        return held;
    }

    private Document record(Map<String, Object> held) throws IOException {
        return new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser())
                .parse(Files.readString(ws.resolve((String) held.get("record"))));
    }

    /** By the commands of the Prompt {@code review-task}, the report pinned to the revision the Prompt shows. */
    @Test
    void anApprovalMakesTheTaskDone() throws IOException {
        inReview("agent");
        String claimed = "T-0001@" + (Long.parseLong(revision()) + 1);
        script(Map.of("model", "stub-1"), List.of("at-doc", "create", "--type", "review-report", "--title",
                        "Review of T-0001", "--ref", "reviews=" + claimed, "--field", "verdict=approved"),
                List.of("at-doc", "submit", "REVIEW-0001", "--revision", "1"),
                List.of("at-task", "review", "submit", "T-0001", "--report", "REVIEW-0001", "--revision", "2"));

        var held = run(0, "finished", "done");

        var record = record(held);
        assertTrue(record.body().startsWith("# Review of T-0001: Build"), record.body());
        assertTrue(record.body().contains("--ref reviews=" + claimed), record.body());
        assertTrue(String.valueOf(record.frontmatter().get("template")).endsWith("review-task.md"),
                record.frontmatter().toString());
        assertEquals("stub-1", record.frontmatter().get("model"));
        var history = task().get("history").toString();
        assertTrue(history.contains("human:tester run RUN-0001 review claim"), history);
        assertTrue(history.contains("agent:reviewer run RUN-0001 [in-review → done] review submit"), history);
        assertEquals(5, run().exit(), "a done Task is not run");
    }

    @Test
    void requestedChangesFinishTheRunToo() throws IOException {
        inReview("agent");
        verdict("changes-requested");

        run(0, "finished", "open");

        assertEquals(1L, task().get("rework"));
    }

    @Test
    void afterTheAgentsApprovalTheReviewIsTheHumans() throws IOException {
        inReview("agent+human");
        verdict("approved");

        run(0, "finished", "in-review");

        assertEquals(5, run().exit());
        assertFalse(Files.exists(ws.resolve("runs/RUN-0002")), "a refused claim leaves no Run");
    }

    @Test
    void theHumansReviewIsRefused() throws IOException {
        inReview("human");
        script(Map.of());
        String before = revision();

        var run = run();

        assertEquals(5, run.exit(), run.stdout());
        assertTrue(run.stderr().contains("its review is the human's"), run.stderr());
        assertEquals(before, revision());
        assertFalse(Files.exists(ws.resolve("runs/RUN-0001")), "a refused claim leaves no Run");
    }

    @Test
    void aBlockerIsBlocked() throws IOException {
        inReview("agent");
        script(Map.of(), List.of("at-task", "blocker", "add", "T-0001", "--question", "Which one?"));

        run(0, "blocked", "in-review");

        assertEquals(0L, task().get("attempts"));
        assertEquals(5, run().exit(), "the Blocker comes first");
    }

    @Test
    void anEndWithoutAVerdictCountsUpToTheBlocker() throws IOException {
        inReview("agent");
        script(Map.of(), List.of("at-task", "log", "T-0001", "--message", "half way"));

        for (long attempt = 1; attempt <= 3; attempt++) {
            var held = run(5, "failed", "in-review");
            assertEquals("the Agent ended without review submit or blocker add", held.get("reason"));
            assertEquals(held.get("reason"), record(held).frontmatter().get("reason"));
            assertEquals(attempt, task().get("attempts"));
        }

        assertTrue(task().get("blockers").toString().contains("Failed 3 times; last Run RUN-0003"), task().toString());
        assertEquals(5, run().exit());
        assertEquals(10, cli(new TaskModule(), "at-task", "next").exit());
    }

    @Test
    void theTimeoutOfTheTaskEndsItAsFailed() throws IOException {
        inReview("agent", "--template", "work-on-task", "--no-preflight", "--var", "run-timeout=3s");
        script(Map.of("delay-ms", 60_000));

        assertEquals("timeout", run(5, "failed", "in-review").get("reason"));

        assertEquals(1L, task().get("attempts"));
    }

    @Test
    void theUsageLimitAbortsAndCostsNoAttempt() throws IOException {
        inReview("agent");
        script(Map.of("is-error", true, "api-error-status", 429, "answer", "limit reached", "exit", 1));

        assertEquals(13, run().exit());

        assertEquals(List.of(0L, "in-review"), List.of(task().get("attempts"), task().get("status")));
        assertEquals("review", atTask("next").get("action"));
    }

    @Test
    void aPromptThatDoesNotRenderLeavesTheReviewDueAndRecordsNoRun() throws IOException {
        inReview("agent");
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/review-task.md"), "{{ .nothing.here }}\n");
        script(Map.of());

        var run = run();

        assertTrue(run.exit() != 0 && run.stdout().isEmpty(), run.stdout());
        assertEquals(List.of(0L, "in-review"), List.of(task().get("attempts"), task().get("status")));
        assertNull(task().get("run"));
        try (var runs = Files.list(ws.resolve("runs"))) {
            assertTrue(runs.noneMatch(p -> p.toString().endsWith(".md")), "no Run is recorded");
        }
        Files.delete(ws.resolve("prompts/review-task.md"));
        verdict("approved");
        assertEquals("RUN-0002", run(0, "finished", "done").get("run"));
    }

    @Test
    void aCommandTaskIsReviewedByAnAgent() throws IOException {
        inReview("agent", "--command", "echo built");
        verdict("approved");

        var fields = record(run(0, "finished", "done")).frontmatter();

        assertEquals("stub", fields.get("adapter"));
        assertNull(fields.get("command"));
    }

    @Test
    void readsAsATableInMarkdown() throws IOException {
        inReview("agent");
        script(Map.of());

        var run = run("--format", "md");

        assertEquals(5, run.exit(), run.stderr());
        assertTrue(run.stdout().contains("| stage       | review"), run.stdout());
    }
}
