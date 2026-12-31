package com.gft.tsbo.agenttools.promptrunner.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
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
import com.gft.tsbo.agenttools.promptrunner.adapter.system.NioRunDirectories;
import com.gft.tsbo.agenttools.promptrunner.adapter.system.ShutdownInterruption;
import com.gft.tsbo.agenttools.promptrunner.domain.AccessLevel;
import com.gft.tsbo.agenttools.promptrunner.domain.LoopLimits;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult.End;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig.AdapterConfig;
import com.gft.tsbo.agenttools.promptrunner.domain.TicketTarget;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import com.gft.tsbo.agenttools.promptrunner.port.Prompts.Prompt;
import com.gft.tsbo.agenttools.promptrunner.port.Tickets;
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
import java.util.OptionalLong;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The order of the steps and what each end does to the ticket, over a fake Roadmap and a fake process. */
class RunTicketTest {

    private static final String OK = "{\"is_error\": false, \"result\": \"done\"}";

    @TempDir
    Path ws;

    private final List<String> calls = new ArrayList<>();
    private String kind = "research";
    private String driver = "agent";
    private String history = "";
    private RuntimeException claimFails;
    private RuntimeException releaseFails;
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
        history += "- 2026-12-25T10:00:00.000000000Z r3 agent:research run RUN-0001 " + text + "\n";
    }

    private void humanDriven() {
        kind = "grilling";
        driver = "human";
    }

    private final Tickets tickets = new Tickets() {
        @Override
        public TicketTarget read(String ticket) {
            calls.add("read");
            return new TicketTarget("TICKET-0001", "TICKET-01M9TAEJ4Y18639PGVR2MB9BGK", 4, kind, driver,
                    History.parsed("## History\n\n" + history));
        }

        @Override
        public void claim(String ticket, long revision, String run, OptionalLong leaseMinutes) {
            calls.add("claim " + revision + " " + run + " " + leaseMinutes);
            if (claimFails != null) {
                throw claimFails;
            }
        }

        @Override
        public void release(String ticket, String run, String outcome, String reason) {
            calls.add("release " + run + " " + outcome + ": " + reason);
            if (releaseFails != null) {
                throw releaseFails;
            }
        }
    };

    private Held run(boolean interactive) {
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
                Map.of("research", AccessLevel.READ_ONLY));
        var executor = new ExecuteRun(records, (cmd, dir, env, in, limit) -> {
            calls.add("launch");
            argv = cmd;
            environment = env;
            stdin = in;
            timeout = limit;
            agent.run();
            return process;
        }, Clock.systemUTC(), "human:tester");
        return new RunTicket(tickets, ticket -> {
            calls.add("render");
            if (renderFails != null) {
                throw renderFails;
            }
            return new Prompt("Find out", "prompts/ticket/research.md");
        }, records, executor, (cmd, dir, env) -> {
            calls.add("attach");
            argv = cmd;
            environment = env;
            agent.run();
            return process;
        }, new ClaudeAdapter(claude, json), new RunnerConfig("claude", Map.of("claude", claude),
                Duration.ofMinutes(30), LoopLimits.NONE), interruption, ws,
                Map.of("PATH", "/tools/bin")).run("TICKET-0001",
                interactive);
    }

    private void assertNoRun() {
        assertFalse(Files.exists(ws.resolve("runs/RUN-0001")), "the reserved directory is removed");
    }

    @Test
    void rendersBeforeItClaimsAndTakesTheKindForTheRole() {
        agent = () -> line("[claimed → resolved] ticket resolve content — resolved");

        var held = run(false);

        assertEquals(List.of("read", "render", "claim 4 RUN-0001 OptionalLong[40]", "launch", "read"), calls);
        assertEquals(Map.of("PATH", "/tools/bin", "AGENT_TOOLS_COMMON_RUN", "RUN-0001", "AGENT_TOOLS_COMMON_AUTHOR",
                "agent:research"), environment);
        assertEquals("Find out", stdin);
        assertEquals(Duration.ofMinutes(30), timeout);
        assertTrue(argv.containsAll(List.of("-p", "dontAsk", "opus")), argv.toString());
        assertEquals(Map.of("run", "RUN-0001", "ticket", "TICKET-0001", "outcome", "finished", "record",
                "runs/RUN-0001-ticket-0001.md", "warnings", List.of()), held.toTree());
    }

    @Test
    void aHumanDrivenTicketNeedsASession() {
        humanDriven();

        var refused = assertThrows(ToolException.class, () -> run(false));

        assertEquals(ExitCode.REJECTED, refused.problem().exit());
        assertTrue(refused.getMessage().contains("--interactive"), refused.getMessage());
        assertEquals(List.of("read"), calls);
    }

    @Test
    void aDetailTicketIsLeftToRenderingWhichRefusesIt() {
        kind = "detail";
        driver = "human";
        renderFails = new ToolException(Problem.rejected("no Prompt"));

        assertEquals("no Prompt", assertThrows(ToolException.class, () -> run(false)).problem().detail());
        assertEquals(List.of("read", "render"), calls);
        assertNoRun();
    }

    @Test
    void aSessionReadsItsPromptFromAFileAndHasNoTimeLimit() throws IOException {
        humanDriven();
        process = new ProcessResult(0, "", "", Duration.ofHours(3));
        agent = () -> line("[claimed → resolved] ticket resolve content — resolved");

        var held = run(true);

        assertEquals(List.of("read", "render", "claim 4 RUN-0001 OptionalLong.empty", "attach", "read"), calls);
        assertEquals("Read the file runs/RUN-0001/prompt.md and follow it.", argv.get(1));
        assertEquals("Find out", Files.readString(ws.resolve("runs/RUN-0001/prompt.md")));
        assertEquals("agent:grilling", environment.get("AGENT_TOOLS_COMMON_AUTHOR"));
        assertTrue(argv.contains("acceptEdits"), "the default access: " + argv);
        assertEquals("finished", held.toTree().get("outcome"));
        var record = Files.readString(ws.resolve(held.record()));
        assertTrue(record.contains("session-id: " + argv.get(argv.indexOf("--session-id") + 1)), record);
        assertFalse(record.contains("tokens:"), record);
        assertEquals("", Files.readString(ws.resolve("runs/RUN-0001/stdout.txt")));
    }

    @Test
    void anAgentDrivenTicketMayRunAsASessionToo() {
        agent = () -> line("[claimed → resolved] ticket resolve content — resolved");

        assertFalse(run(true).unsuccessful());
        assertTrue(calls.contains("attach"));
    }

    @Test
    void aTicketLeftClaimedFailsHeadlessAndCostsNoAttemptAfterASession() {
        run(false);
        assertEquals("release RUN-0001 failed: the Agent ended without resolving the ticket",
                calls.get(calls.size() - 1));

        process = new ProcessResult(1, "", "", Duration.ofSeconds(1));
        history = "";
        calls.clear();
        run(true);
        assertEquals("release RUN-0002 aborted: Exit code 1.", calls.get(calls.size() - 1));
    }

    @Test
    void whatTheHistorySaysWinsOverABadEndWhichIsAWarning() {
        agent = () -> line("[claimed → resolved] ticket resolve content — resolved");
        process = new ProcessResult(143, "", "", Duration.ofMinutes(30), End.TIMED_OUT);

        var held = run(false);

        assertEquals("finished", held.toTree().get("outcome"));
        assertEquals(List.of("The Run had already ended when the AI CLI ended badly: timeout"), held.warnings());
    }

    @Test
    void theUsageLimitIsReported() {
        process = new ProcessResult(1, "{\"is_error\": true, \"api_error_status\": 429, \"result\": \"limit\"}", "",
                Duration.ofSeconds(1));

        var held = run(false);

        assertTrue(held.atLimit());
        assertEquals("aborted", held.toTree().get("outcome"));
    }

    @Test
    void aRefusedClaimOrPromptLeavesNoRun() {
        claimFails = new ToolException(Problem.conflict("revision 5"));
        assertEquals(ExitCode.CONFLICT, assertThrows(ToolException.class, () -> run(false)).problem().exit());
        assertNoRun();

        renderFails = ToolException.usage("no template");
        calls.clear();
        assertThrows(ToolException.class, () -> run(false));
        assertEquals(List.of("read", "render"), calls);
        assertNoRun();
    }

    @Test
    void aRefusedReleaseIsAWarningOfTheRecordedRun() {
        releaseFails = new ToolException(Problem.rejected("hand edits"));

        assertEquals(List.of("The ticket was not released: hand edits"), run(false).warnings());
    }

    @Test
    void aFailureOfTheRunnerItselfReleasesTheTicket() {
        agent = () -> {
            throw new IllegalStateException("broken");
        };

        assertThrows(IllegalStateException.class, () -> run(false));

        assertEquals("release RUN-0001 aborted: the prompt-runner failed: broken", calls.get(calls.size() - 1));
    }

    /** Such as no more memory: the Agent's process is gone with the launcher's failure, so nobody else ends the Run. */
    @Test
    void anErrorOfTheJvmReleasesItToo() {
        agent = () -> {
            throw new StackOverflowError();
        };

        assertThrows(StackOverflowError.class, () -> run(false));

        assertEquals("release RUN-0001 aborted: the prompt-runner failed: StackOverflowError", calls.getLast());
    }

    /** Once the JVM is ending nobody waits for a Run, so none may begin. */
    @Test
    void nothingBeginsOnceTheRunnerIsAskedToEnd() {
        interruption = new ShutdownInterruption();
        interruption.request();

        var refused = assertThrows(ToolException.class, () -> run(false)).problem();

        assertEquals(ExitCode.INTERRUPTED, refused.exit());
        assertTrue(calls.stream().noneMatch(c -> c.startsWith("start") || c.startsWith("claim")), calls.toString());
        assertFalse(Files.exists(ws.resolve("runs/RUN-0001")));
    }
}
