package com.gft.tsbo.agenttools.promptrunner.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import com.gft.tsbo.agenttools.promptrunner.adapter.ai.ClaudeAdapter;
import com.gft.tsbo.agenttools.promptrunner.adapter.exec.ExecAdapter;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.NioRunDirectories;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.ShutdownInterruption;
import com.gft.tsbo.agenttools.promptrunner.domain.AccessLevel;
import com.gft.tsbo.agenttools.promptrunner.domain.LoopLimits;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult.End;
import com.gft.tsbo.agenttools.promptrunner.domain.RunTarget;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig.AdapterConfig;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import com.gft.tsbo.agenttools.promptrunner.port.Prompts.Prompt;
import com.gft.tsbo.agenttools.promptrunner.port.Tasks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The order of the steps and what each end does to the Task, over a fake Task List and a fake process. */
class RunTaskTest {

    private static final String OK = "{\"is_error\": false, \"result\": \"done\"}";

    @TempDir
    Path ws;

    private final List<String> calls = new ArrayList<>();
    private Map<String, Object> vars = Map.of();
    private Optional<String> command = Optional.empty();
    private boolean update;
    private RuntimeException finishFails;
    private String history = "";
    private boolean stale;
    private RuntimeException startFails;
    private RuntimeException releaseFails;
    private RuntimeException claimFails;
    private Optional<String> stage = Optional.of("execute");
    private RuntimeException renderFails;
    private ProcessResult process = new ProcessResult(0, OK, "", Duration.ofSeconds(1));
    private Runnable agent = () -> { };
    private Interruption interruption = Interruption.none();
    private List<String> argv;
    private Map<String, String> environment;
    private String stdin;
    private Duration timeout;

    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectories(ws.resolve(".agent-tools"));
    }

    private void line(String text) {
        history += "- 2026-12-25T10:00:00.000000000Z r3 agent:analyst run RUN-0001 " + text + "\n";
    }

    private String status = "open";

    private final Tasks tasks = new Tasks() {
        private RunTarget target() {
            return new RunTarget("T-0001", "T-01M9TAMDF97WVEVWWW9ZBHNQX5", 4, status, stage,
                    command.isPresent() ? Optional.empty() : Optional.of("analyst"), vars, command, update,
                    History.parsed("## History\n\n" + history));
        }

        @Override
        public boolean holds(String task, String run) {
            throw new AssertionError("Only the loop asks.");
        }

        @Override
        public RunTarget read(String task) {
            calls.add("read");
            return target();
        }

        @Override
        public RunTarget start(String task, long revision, String run, long leaseMinutes) throws StalePreflight {
            calls.add("start " + revision + " " + run + " " + leaseMinutes);
            if (stale) {
                stale = false;
                throw new StalePreflight("stale", null);
            }
            if (startFails != null) {
                throw startFails;
            }
            status = "in-progress";
            return target();
        }

        @Override
        public void claimReview(String task, long revision, String run, long leaseMinutes) {
            calls.add("claim " + revision + " " + run + " " + leaseMinutes);
            if (claimFails != null) {
                throw claimFails;
            }
            line("review claim lifecycle — claimed the review");
        }

        @Override
        public String approve(String task) {
            throw new AssertionError("a Run approves nothing");
        }

        @Override
        public void log(String task, String message) {
            calls.add("log " + message);
        }

        @Override
        public void finish(String task, String summary) {
            calls.add("finish " + summary);
            if (finishFails != null) {
                throw finishFails;
            }
            line("[in-progress → done] finish lifecycle — finished");
            status = "done";
        }

        @Override
        public void release(String task, String run, String outcome, String reason) {
            calls.add("release " + run + " " + outcome + ": " + reason);
            if (releaseFails != null) {
                throw releaseFails;
            }
            status = status.equals("in-review") ? status : "open";
        }
    };

    private Held run() {
        var workspace = new Workspace(ws);
        var json = new GsonJsonCodec();
        var types = new LoadTypes(new NioTextFiles(), json).require(Optional.of(FakeEnvironment.repositoryRoot()),
                Optional.empty(), Set.of("at-doc", "at-task", "at-prompt-runner", "at-roadmap"));
        var store = new DocumentStore(workspace, RunRecords.INDEX, List.of(RunRecords.directory(workspace)),
                RunRecords.POLICY, new NioTextFiles(),
                new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser()), json, types,
                Clock.systemUTC(), new SecureRandom(), own -> own);
        var records = new RunRecords(workspace, store, new NioRunDirectories(), new NioTextFiles());
        var claude = new AdapterConfig(Optional.empty(), List.of(), Optional.of("opus"),
                Map.of("analyst", AccessLevel.READ_ONLY));
        var executor = new ExecuteRun(records, (cmd, dir, env, in, limit) -> {
            calls.add("launch");
            argv = cmd;
            environment = env;
            stdin = in;
            timeout = limit;
            agent.run();
            return process;
        }, Clock.systemUTC(), "human:tester");
        return new RunTask(tasks, task -> {
            calls.add("render");
            if (renderFails != null) {
                throw renderFails;
            }
            return new Prompt("Do it", "prompts/work-on-task.md");
        }, records, executor, new ClaudeAdapter(claude, json),
                c -> new ExecAdapter("sh", new ShellFinder(false, Map.of(), f -> false), c), new RunnerConfig("claude",
                Map.of("claude", claude), Duration.ofMinutes(30), LoopLimits.NONE), interruption, ws,
                Map.of("PATH", "/tools/bin")).run("T-0001");
    }

    private void assertNoRun() {
        assertFalse(Files.exists(ws.resolve("runs/RUN-0001")), "the reserved directory is removed");
    }

    @Test
    void rendersBeforeItStartsAndGivesTheAgentItsRunItsAuthorAndItsAccess() {
        agent = () -> line("[in-progress → done] finish lifecycle — finished");

        var held = run();

        assertEquals(List.of("read", "render", "start 4 RUN-0001 40", "launch", "read", "read"), calls);
        assertEquals(Map.of("PATH", "/tools/bin", "AGENT_TOOLS_COMMON_RUN", "RUN-0001", "AGENT_TOOLS_COMMON_AUTHOR",
                "agent:analyst"), environment);
        assertEquals("Do it", stdin);
        assertEquals(Duration.ofMinutes(30), timeout);
        assertTrue(argv.containsAll(List.of("dontAsk", "opus")), argv.toString());
        assertEquals(Map.of("run", "RUN-0001", "task", "T-0001", "stage", "execute", "outcome", "finished",
                "task-status", "in-progress", "record", "runs/RUN-0001-t-0001-execute.md", "warnings", List.of()),
                held.toTree());
        assertFalse(held.unsuccessful());
    }

    @Test
    void theTimeoutOfTheVarsRulesTheRunAndTheLease() {
        vars = Map.of("run-timeout", "90s");

        run();

        assertEquals(Duration.ofSeconds(90), timeout);
        assertTrue(calls.contains("start 4 RUN-0001 12"), "rounded up: " + calls);
    }

    @Test
    void aWrongTimeoutIsAUsageErrorBeforeAnythingHappens() {
        vars = Map.of("run-timeout", "soon");

        var e = assertThrows(ToolException.class, this::run);

        assertEquals(2, e.problem().exit().code());
        assertEquals(List.of("read"), calls);
        assertNoRun();
    }

    @Test
    void aPromptThatDoesNotRenderLeavesTheTaskAlone() {
        renderFails = ToolException.usage("no variable");

        assertThrows(ToolException.class, this::run);

        assertEquals(List.of("read", "render"), calls);
        assertNoRun();
    }

    @Test
    void aRefusedStartKeepsItsExitCodeAndLeavesNoRun() {
        startFails = new ToolException(Problem.rejected("not ready"));

        assertEquals(5, assertThrows(ToolException.class, this::run).problem().exit().code());
        assertFalse(calls.contains("launch"));
        assertNoRun();
    }

    @Test
    void aStalePinIsRenderedAndStartedOnceMore() {
        stale = true;
        agent = () -> line("[in-progress → open] finish lifecycle — finished the Preflight");

        run();

        assertEquals(List.of("read", "render", "start 4 RUN-0001 40", "read", "render", "start 4 RUN-0001 40",
                "launch"), calls.subList(0, 7));
    }

    @Test
    void anAgentThatEndedItsRunBeforeTheTimeoutFinished() {
        agent = () -> line("[in-progress → in-review] finish lifecycle — finished");
        process = new ProcessResult(143, "", "", Duration.ofMinutes(30), End.TIMED_OUT);

        var held = run();

        assertEquals("finished", held.outcome().status().key());
        assertEquals(List.of("The Run had already ended when the AI CLI ended badly: timeout"), held.warnings());
        assertTrue(calls.stream().noneMatch(c -> c.startsWith("release")), calls.toString());
    }

    @Test
    void aRunSomebodyElseEndedIsAbortedAndNotReleased() {
        agent = () -> line("[in-progress → cancelled] cancel lifecycle — cancelled");

        var held = run();

        assertEquals("aborted", held.outcome().status().key());
        assertTrue(held.unsuccessful());
        assertTrue(calls.stream().noneMatch(c -> c.startsWith("release")), calls.toString());
    }

    @Test
    void aTaskLeftRunningIsReleased() {
        process = new ProcessResult(143, "", "", Duration.ofMinutes(30), End.TIMED_OUT);

        assertEquals("open", run().taskStatus());
        assertTrue(calls.contains("release RUN-0001 failed: timeout"), calls.toString());
    }

    @Test
    void theRecordIsWrittenEvenWhenTheReleaseFails() {
        releaseFails = new ToolException(Problem.conflict("runs elsewhere"));

        assertEquals(List.of("The Task was not released: runs elsewhere"), run().warnings());
        assertTrue(Files.exists(ws.resolve("runs/RUN-0001-t-0001-execute.md")));
    }

    @Test
    void aFailureOfTheRunnerItselfReleasesTheTask() {
        agent = () -> {
            throw new IllegalStateException("disk full");
        };

        assertThrows(IllegalStateException.class, this::run);

        assertTrue(calls.contains("release RUN-0001 aborted: the prompt-runner failed: disk full"), calls.toString());
    }

    @Test
    void aCommandRunsInTheShellWithoutAPromptAndIsFinished() throws IOException {
        command = Optional.of("make all\nmake test");

        var held = run();

        assertEquals(List.of("read", "start 4 RUN-0001 40", "log command: make all\nmake test", "launch", "read",
                "finish the command exited 0", "read", "read"), calls);
        assertEquals(List.of("sh", "-c", "make all\nmake test"), argv);
        assertEquals("", stdin);
        assertEquals("agent:command", environment.get("AGENT_TOOLS_COMMON_AUTHOR"));
        assertEquals("RUN-0001", environment.get("AGENT_TOOLS_COMMON_RUN"));
        assertEquals("finished", held.outcome().status().key());
        assertTrue(Files.readString(ws.resolve(held.record())).contains("adapter: exec"));
    }

    @Test
    void aCommandThatFailsIsReleasedAndNotFinished() {
        command = Optional.of("nope");
        process = new ProcessResult(127, "", "nope: not found", Duration.ofSeconds(1));

        assertEquals("failed", run().outcome().status().key());
        assertTrue(calls.contains("release RUN-0001 failed: exit 127"), calls.toString());
        assertTrue(calls.stream().noneMatch(c -> c.startsWith("finish")), calls.toString());
    }

    @Test
    void aCommandThatEndedItsRunIsNeitherFinishedNorReleased() {
        command = Optional.of("ask; exit 2");
        agent = () -> line("[in-progress → open] blocker add lifecycle — blocker raised: x");
        process = new ProcessResult(2, "", "", Duration.ofSeconds(1));

        var held = run();

        assertEquals("blocked", held.outcome().status().key());
        assertEquals(List.of("The Run had already ended when the command ended badly: exit 2"), held.warnings());
        assertTrue(calls.stream().noneMatch(c -> c.startsWith("finish") || c.startsWith("release")), calls.toString());
    }

    @Test
    void aRefusedFinishReleasesTheTask() {
        command = Optional.of("true");
        finishFails = new ToolException(Problem.conflict("locked"));

        assertEquals("finish was refused: locked", run().outcome().reason());
        assertTrue(calls.contains("release RUN-0001 failed: finish was refused: locked"), calls.toString());
    }

    private void inReview() {
        status = "in-review";
        stage = Optional.empty();
    }

    @Test
    void aReviewIsClaimedBeforeItsPromptIsRendered() {
        inReview();
        vars = Map.of("run-timeout", "90s");
        agent = () -> line("[in-review → done] review submit lifecycle — approved in REVIEW-0001");

        var held = run();

        assertEquals(List.of("read", "claim 4 RUN-0001 12", "render", "launch", "read", "read"), calls);
        assertEquals("agent:reviewer", environment.get("AGENT_TOOLS_COMMON_AUTHOR"));
        assertFalse(argv.contains("dontAsk"), "the access of the reviewer, not of the Task's role: " + argv);
        assertEquals(Duration.ofSeconds(90), timeout);
        assertEquals("review", held.toTree().get("stage"));
        assertEquals("runs/RUN-0001-t-0001-review.md", held.record());
        assertFalse(held.unsuccessful());
    }

    @Test
    void aReviewWithoutAVerdictIsReleased() {
        inReview();
        agent = () -> line("log lifecycle — half way");

        assertEquals("in-review", run().taskStatus());
        assertTrue(calls.contains("release RUN-0001 failed: the Agent ended without review submit or blocker add"),
                calls.toString());
    }

    @Test
    void aRefusedClaimRendersNothingAndLeavesNoRun() {
        inReview();
        claimFails = new ToolException(Problem.rejected("the human's"));

        assertEquals(5, assertThrows(ToolException.class, this::run).problem().exit().code());
        assertEquals(List.of("read", "claim 4 RUN-0001 40"), calls);
        assertNoRun();
    }

    @Test
    void aReviewPromptThatDoesNotRenderReleasesTheClaimAndUsesUpTheHandle() {
        inReview();
        renderFails = ToolException.usage("no variable");

        assertEquals(2, assertThrows(ToolException.class, this::run).problem().exit().code());

        assertEquals("release RUN-0001 aborted: the review Prompt does not render: no variable",
                calls.get(calls.size() - 1));
        assertTrue(Files.exists(ws.resolve("runs/RUN-0001")), "the History names it");
        assertFalse(calls.contains("launch"));
    }

    @Test
    void aCommandTaskIsReviewedByAnAgent() {
        inReview();
        command = Optional.of("make all");

        run();

        assertEquals("Do it", stdin);
        assertTrue(calls.stream().noneMatch(c -> c.startsWith("log") || c.startsWith("finish")), calls.toString());
    }

    @Test
    void aPendingQualityCheckOfATaskInReviewIsARunOfItsStage() {
        inReview();
        stage = Optional.of("quality-check");

        assertEquals("quality-check", run().toTree().get("stage"));
        assertTrue(calls.contains("start 4 RUN-0001 40"), calls.toString());
    }

    @Test
    void anUpdateTaskIsRefused() {
        update = true;

        assertEquals(5, assertThrows(ToolException.class, this::run).problem().exit().code());
        assertNoRun();
    }

    /** Such as no more memory: the Agent's process is gone with the launcher's failure, so nobody else ends the Run. */
    @Test
    void anErrorOfTheJvmReleasesItToo() {
        agent = () -> {
            throw new StackOverflowError();
        };

        assertThrows(StackOverflowError.class, () -> run());

        assertEquals("release RUN-0001 aborted: the prompt-runner failed: StackOverflowError", calls.getLast());
    }

    /** Once the JVM is ending nobody waits for a Run, so none may begin. */
    @Test
    void nothingBeginsOnceTheRunnerIsAskedToEnd() {
        interruption = new ShutdownInterruption();
        interruption.request();

        var refused = assertThrows(ToolException.class, () -> run()).problem();

        assertEquals(ExitCode.INTERRUPTED, refused.exit());
        assertTrue(calls.stream().noneMatch(c -> c.startsWith("start") || c.startsWith("claim")), calls.toString());
        assertFalse(Files.exists(ws.resolve("runs/RUN-0001")));
    }
}
