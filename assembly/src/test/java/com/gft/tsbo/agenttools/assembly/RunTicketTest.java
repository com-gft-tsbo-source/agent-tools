package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.promptrunner.adapter.cli.PromptRunnerModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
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
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@code at-prompt-runner run --ticket} end to end (Re-scoping P3 and P5 to the Roadmap item 4; prompt-runner and
 * source-inventory in P6 item 7): the real Tools on a scratch Workspace, the {@code stub} adapter as the AI CLI, whose
 * Agent Commands go through the launchers of a {@link ScratchDist}. A session with the human is started through the
 * launcher too, since it takes over the terminal of its process.
 */
class RunTicketTest {

    private static final List<String> RESOLVE = List.of("at-roadmap", "ticket", "resolve", "TICKET-0001", "--revision",
            "2", "--resolution", "Use ANTLR.", "--gist", "ANTLR");

    @TempDir
    static Path shared;

    private static Path dist;

    @TempDir
    Path dir;

    private Path ws;

    @BeforeAll
    static void install() throws IOException, URISyntaxException {
        dist = shared.resolve("dist");
        ScratchDist.create(dist, "at-roadmap", "at-prompt-runner");
    }

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        configure("30m");
        for (var kind : List.of("research", "errand", "grilling", "prototype")) {
            Files.createDirectories(ws.resolve("prompts/ticket"));
            Files.writeString(ws.resolve("prompts/ticket/" + kind + ".md"),
                    "# " + kind + " {{ .ticket.handle }}\n\n{{ .ticket.question }}\n");
        }
        atRoadmap("create", "--title", "Parser", "--destination", "A parser is chosen.");
    }

    private void configure(String timeout) throws IOException {
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                prompt-runner:
                  adapter: stub
                  timeout: %s
                  adapters:
                    stub:
                      args: ["%s"]
                """.formatted(timeout, ScratchDist.slashes(dir.resolve("script.json"))));
    }

    /** The processes have the real clock, so the harness has it too. */
    private CliHarness.Run cli(ToolModule module, String executable, String... args) {
        var cli = new CliHarness(module, ws, dir.resolve("home")).at(Instant.now());
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester").installation(dist);
        cli.environment().set("PATH", System.getenv("PATH"));
        return cli.run(executable, args);
    }

    private Map<String, Object> atRoadmap(String... args) {
        var run = cli(new RoadmapModule(), "at-roadmap", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    /** TICKET-0001. */
    private void ticket(String kind, String... more) {
        var args = new ArrayList<>(List.of("ticket", "create", "--map", "MAP-0001", "--kind", kind, "--title",
                "Libraries", "--question", "Which parser library?"));
        args.addAll(List.of(more));
        if (List.of("grilling", "prototype").contains(kind) && args.stream().noneMatch(a -> a.startsWith("amends="))) {
            args.add("--amends-none");
        }
        atRoadmap(args.toArray(String[]::new));
    }

    private Map<?, ?> fields() {
        return (Map<?, ?>) atRoadmap("ticket", "show", "TICKET-0001").get("frontmatter");
    }

    private String body() {
        return String.valueOf(atRoadmap("ticket", "show", "TICKET-0001").get("body"));
    }

    /** What the Agent of the next Run does. */
    private void script(Map<String, Object> more, List<?>... commands) throws IOException {
        var script = new LinkedHashMap<String, Object>(more);
        script.put("commands", List.of(commands));
        Files.writeString(dir.resolve("script.json"), new GsonJsonCodec().write(script));
    }

    private CliHarness.Run run(String... more) {
        var args = new ArrayList<>(List.of("run", "--ticket", "TICKET-0001"));
        args.addAll(List.of(more));
        return cli(new PromptRunnerModule(), "at-prompt-runner", args.toArray(String[]::new));
    }

    private Map<String, Object> run(int exit, String outcome, String status, long attempts) {
        var run = run();
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout() + stderr());
        var held = run.jsonObject();
        assertEquals("TICKET-0001", held.get("ticket"));
        assertEquals(outcome, held.get("outcome"), () -> held + stderr());
        assertFalse(held.containsKey("task") || held.containsKey("stage") || held.containsKey("task-status"),
                held.toString());
        assertStatus(status, attempts);
        return held;
    }

    private void assertStatus(String status, long attempts) {
        var fields = fields();
        assertEquals(status, fields.get("status"));
        assertEquals(attempts, fields.containsKey("attempts") ? fields.get("attempts") : 0L);
        assertFalse(fields.containsKey("run") || fields.containsKey("lease-until"), fields.toString());
    }

    private String stderr() {
        try {
            return "\n" + Files.readString(ws.resolve("runs/RUN-0001/stderr.txt"));
        } catch (IOException e) {
            return "\nno streams: " + e;
        }
    }

    private Document record(Map<String, Object> held) throws IOException {
        return new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser())
                .parse(Files.readString(ws.resolve((String) held.get("record"))));
    }

    private void assertRefused(int exit, String detail, String... more) {
        var run = run(more);
        assertEquals(exit, run.exit(), run.stderr() + run.stdout());
        assertTrue(run.stderr().contains(detail), run.stderr());
        assertFalse(Files.exists(ws.resolve("runs/RUN-0001")), "no Run was held");
    }

    @Nested
    class Headless {

        @Test
        void aResearchTicketIsResolvedByItsAgent() throws IOException {
            ticket("research");
            script(Map.of("model", "stub-1", "tokens", Map.of("input", 7)), RESOLVE);

            var held = run(0, "finished", "resolved", 0);

            var record = record(held);
            var fields = record.frontmatter();
            assertEquals(fields().get("id"), fields.get("ticket"));
            assertFalse(fields.containsKey("task") || fields.containsKey("stage"), fields.toString());
            assertEquals("finished", fields.get("status"));
            assertEquals("stub", fields.get("adapter"));
            assertEquals("stub-1", fields.get("model"));
            assertTrue(String.valueOf(fields.get("template")).endsWith("research.md"), fields.toString());
            assertEquals("# research TICKET-0001\n\nWhich parser library?", record.body().strip());
            var history = body();
            assertTrue(history.contains("human:tester run RUN-0001 [open → claimed] claim"), history);
            assertTrue(history.contains("agent:research run RUN-0001 [claimed → resolved] ticket resolve"), history);
        }

        @Test
        void anErrandOfAnAgentMayRuleItsTicketOut() throws IOException {
            ticket("errand", "--driver", "agent");
            script(Map.of(), List.of("at-roadmap", "rule-out", "TICKET-0001", "--revision", "2", "--reason",
                    "Not needed."));

            run(0, "finished", "out-of-scope", 0);
        }

        @Test
        void aReleaseOfTheAgentIsTheOutcomeItGave() throws IOException {
            ticket("research");
            script(Map.of(), List.of("at-roadmap", "release", "TICKET-0001", "--outcome", "failed", "--reason",
                    "no source"));

            var held = run(5, "failed", "open", 1);

            assertEquals("release: released (failed): no source", held.get("reason"));
        }

        @Test
        void aTicketLeftClaimedFailsAndItsLeaseCoversTheRun() throws IOException {
            configure("5h");
            ticket("research");
            script(Map.of(), List.of("at-roadmap", "log", "TICKET-0001", "--message", "half way"),
                    List.of("at-roadmap", "ticket", "show", "TICKET-0001"));

            var held = run(5, "failed", "open", 1);

            assertEquals("the Agent ended without resolving the ticket", held.get("reason"));
            assertTrue(body().contains("run RUN-0001 [claimed → open] release lifecycle — released (failed): the Agent"),
                    body());
            var shown = stderr();
            int at = shown.indexOf("\"lease-until\": \"") + "\"lease-until\": \"".length();
            var until = Instant.parse(shown.substring(at, shown.indexOf('"', at)));
            assertTrue(until.isAfter(Instant.now().plus(Duration.ofHours(5))), "log keeps the longer Lease: " + until);
        }

        @Test
        void theTimeoutFails() throws IOException {
            configure("3s");
            ticket("research");
            script(Map.of("delay-ms", 60_000), RESOLVE);

            assertEquals("timeout", run(5, "failed", "open", 1).get("reason"));
        }

        @Test
        void theUsageLimitAbortsWithItsOwnExitCode() throws IOException {
            ticket("research");
            script(Map.of("is-error", true, "api-error-status", 429, "answer", "limit reached", "exit", 1));

            var run = run();

            assertEquals(13, run.exit(), run.stderr());
            assertTrue(run.events().get(0).toString().contains("outcome=aborted"), run.stdout());
            assertStatus("open", 0);
        }

        @Test
        void readsAsATableInMarkdown() throws IOException {
            ticket("research");
            script(Map.of(), RESOLVE);

            var run = run("--format", "md");

            assertEquals(0, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("| ticket  | TICKET-0001 "), run.stdout());
            assertTrue(run.stdout().contains("| outcome | finished "), run.stdout());
        }
    }

    @Nested
    class Refused {

        @ParameterizedTest
        @ValueSource(strings = {"grilling", "prototype", "errand"})
        void aHumanDrivenTicketWithoutInteractive(String kind) {
            ticket(kind, kind.equals("errand") ? new String[] {"--driver", "human"} : new String[0]);

            assertRefused(5, "--interactive");
            assertStatus("open", 0);
        }

        @Test
        void aClaimedTicketWithTheExitCodeOfClaim() {
            ticket("research");
            atRoadmap("claim", "TICKET-0001", "--revision", "1");

            assertRefused(5, "is not takeable");
        }

        @Test
        void aTicketWithoutATemplate() throws IOException {
            ticket("research", "--template", "no/such");

            assertRefused(3, "no/such");
            assertStatus("open", 0);
        }

        @Test
        void aMapAndTheWrongOptions() {
            var runner = new PromptRunnerModule();
            assertEquals(2, cli(runner, "at-prompt-runner", "run", "--ticket", "MAP-0001").exit());
            assertEquals(2, cli(runner, "at-prompt-runner", "run").exit());
            assertEquals(2, cli(runner, "at-prompt-runner", "run", "--task", "T-0001", "--ticket", "TICKET-0001")
                    .exit());
            assertEquals(2, cli(runner, "at-prompt-runner", "run", "--task", "T-0001", "--interactive").exit());
        }

        @Test
        void aDetailTicketWhichHasNoPrompt() {
            var task = cli(new TaskModule(), "at-task", "create", "--title",
                    "Build", "--role", "coder", "--template", "work-on-task", "--no-preflight");
            assertEquals(0, task.exit(), task.stderr());
            ticket("detail", "--tasks", "T-0001");

            assertRefused(5, "is a Detail ticket");
            assertRefused(5, "is a Detail ticket", "--interactive");
        }
    }

    @Nested
    class Interactive {

        /** Through the launcher, {@code human} typed into its terminal. */
        private Map<?, ?> session(int exit, String... more) throws IOException, InterruptedException {
            var in = Files.writeString(dir.resolve("in"), "typed by the human\n");
            var out = dir.resolve("out");
            boolean windows = System.getProperty("os.name").startsWith("Windows");
            var argv = new ArrayList<>(windows ? ScratchDist.launcher(dist, "at-prompt-runner")
                    : List.of(dist.resolve("bin/at-prompt-runner").toString()));
            argv.addAll(List.of("run", "--ticket", "TICKET-0001", "--interactive"));
            argv.addAll(List.of(more));
            var builder = new ProcessBuilder(argv).directory(ws.toFile()).redirectInput(in.toFile())
                    .redirectOutput(out.toFile()).redirectError(dir.resolve("err").toFile());
            builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
            var process = builder.start();
            assertTrue(process.waitFor(90, TimeUnit.SECONDS));
            var text = Files.readString(out, StandardCharsets.UTF_8);
            assertEquals(exit, process.exitValue(), text + Files.readString(dir.resolve("err")));
            assertTrue(text.startsWith("> Read the file runs/RUN-0001/prompt.md and follow it."), text);
            assertTrue(text.contains("agreed"), "the session prints to the terminal: " + text);
            return (Map<?, ?>) new GsonJsonCodec().parse(text.substring(text.indexOf('{')));
        }

        @Test
        void aGrillingIsResolvedInItsSession() throws Exception {
            ticket("grilling");
            script(Map.of("answer", "agreed", "delay-ms", 4_000), RESOLVE);
            configure("1s");

            var held = session(0);

            assertEquals("finished", held.get("outcome"), "a session has no timeout: " + held);
            assertStatus("resolved", 0);
            assertTrue(body().contains("agent:grilling run RUN-0001 [claimed → resolved] ticket resolve"), body());
            var record = record(Map.of("record", held.get("record")));
            assertFalse(record.frontmatter().containsKey("tokens"), record.frontmatter().toString());
            assertEquals("# grilling TICKET-0001\n\nWhich parser library?", record.body().strip());
            assertEquals(record.body().strip(), Files.readString(ws.resolve("runs/RUN-0001/prompt.md")).strip());
            assertEquals("", Files.readString(ws.resolve("runs/RUN-0001/stdout.txt")));
        }

        @Test
        void aPrototypeLeftOpenGoesBackWithoutAnAttempt() throws Exception {
            ticket("prototype");
            script(Map.of("answer", "agreed"), List.of("at-roadmap", "log", "TICKET-0001", "--message", "Round 1"));

            var held = session(5);

            assertEquals("aborted", held.get("outcome"));
            assertEquals("the session ended without resolving the ticket", held.get("reason"));
            assertStatus("open", 0);
        }
    }
}
