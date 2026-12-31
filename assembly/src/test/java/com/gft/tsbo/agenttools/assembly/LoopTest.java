package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.Bash;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.promptrunner.adapter.cli.PromptRunnerModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * {@code at-prompt-runner loop} end to end (The loop of at-prompt-runner items 1, 2, 4 to 6 and 8): the real Tools on a
 * scratch Workspace, each Agent a process of the {@code stub} adapter that calls its Agent Commands through the
 * launchers of a {@link ScratchDist}. What the loop makes of each answer is {@code RunLoopTest}'s.
 */
class LoopTest {

    private static final List<String> FINISH = finish("T-0001");

    private static List<String> finish(String task) {
        return List.of("at-task", "finish", task, "--summary", "done");
    }

    @TempDir
    static Path shared;

    private static Path dist;

    @TempDir
    Path dir;

    private Path ws;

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

    private void config(String stub) throws IOException {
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
    private CliHarness.Run cli(ToolModule module, String executable, String... args) {
        var cli = new CliHarness(module, ws, dir.resolve("home")).clock(Clock.systemUTC());
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester").installation(dist);
        cli.environment().set("PATH", System.getenv("PATH"));
        return cli.run(executable, args);
    }

    private Map<String, Object> ok(ToolModule module, String executable, String... args) {
        var run = cli(module, executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> atTask(String... args) {
        return ok(new TaskModule(), "at-task", args);
    }

    private Map<String, Object> atRoadmap(String... args) {
        return ok(new RoadmapModule(), "at-roadmap", args);
    }

    private Map<String, Object> task() {
        return atTask("show", "T-0001");
    }

    /** A Task of the template {@code work-on-task}. */
    private void create(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--role", "coder", "--template",
                "work-on-task"));
        args.addAll(List.of(more));
        atTask(args.toArray(String[]::new));
    }

    /** What the Agent of this Run does, of every other Run for {@code default}. */
    private void script(String run, Map<String, Object> more, List<?>... commands) throws IOException {
        var script = new LinkedHashMap<String, Object>(more);
        script.put("commands", List.of(commands));
        Files.writeString(dir.resolve("scripts/" + run + ".json"), new GsonJsonCodec().write(script));
    }

    private CliHarness.Run loop(String... more) {
        return loop(new PromptRunnerModule(), more);
    }

    private CliHarness.Run loop(ToolModule module, String... more) {
        var args = new ArrayList<>(List.of("loop"));
        args.addAll(List.of(more));
        return cli(module, "at-prompt-runner", args.toArray(String[]::new));
    }

    /** The data of the last event, after checking the exit code and the cause. */
    private Map<?, ?> assertStops(CliHarness.Run run, int exit, String reason, String cause) {
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout() + streams());
        var last = run.events().getLast();
        assertEquals(List.of("stopped", reason), List.of(last.get("event"), last.get("reason")));
        var data = (Map<?, ?>) last.get("data");
        assertEquals(cause, data.get("cause"), data.toString());
        return data;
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

    /** Each Run as {@code <subject> [<stage>] <outcome>}. */
    private static List<String> runs(Map<?, ?> stopped) {
        return ((List<?>) stopped.get("runs")).stream().map(r -> (Map<?, ?>) r).map(r -> r.get("task") == null
                ? r.get("ticket") + " " + r.get("outcome")
                : r.get("task") + " " + r.get("stage") + " " + r.get("outcome")).toList();
    }

    private static List<?> waiting(Map<?, ?> stopped) {
        return ((List<?>) stopped.get("waiting-for-human")).stream().map(i -> (Map<?, ?>) i)
                .map(i -> i.get("kind") + " " + i.get("handle") + " " + i.get("driver")).toList();
    }

    @Test
    void worksATaskWithoutTheHumanFromItsPreflightToItsReview() throws IOException {
        create("--review", "human");
        script("RUN-0001", Map.of("cost-usd", 0.1), List.of("at-task", "refine", "T-0001", "--revision", "2",
                "--body", "{\"description\": \"Build it well.\"}"), FINISH);
        script("RUN-0002", Map.of("cost-usd", 0.2, "tokens", Map.of("input", 5)), FINISH);
        script("RUN-0003", Map.of(), List.of("at-review", "create", "--task", "T-0001", "--verdict", "approved"),
                List.of("at-review", "submit", "REVIEW-0001", "--revision", "1"));

        var run = loop();

        var stopped = assertStops(run, 11, "done", "next");
        assertEquals(List.of("T-0001 preflight finished", "T-0001 execute finished", "T-0001 review finished"),
                runs(stopped));
        assertEquals(List.of("run-started", "run-ended", "approved", "run-started", "run-ended", "run-started",
                "run-ended", "stopped"), run.events().stream().map(e -> e.get("event")).toList());
        assertEquals(Map.of("run", "RUN-0001", "task", "T-0001", "stage", "preflight", "title", "Build"),
                run.events().get(0).get("data"));
        assertEquals(Map.of("task", "T-0001", "title", "Build", "task-status", "open"),
                run.events().get(2).get("data"));
        var totals = (Map<?, ?>) stopped.get("totals");
        assertEquals(List.of(3L, 0.3), List.of(totals.get("runs"), totals.get("cost-usd")));
        assertEquals(5L, ((Map<?, ?>) totals.get("tokens")).get("input"));
        assertEquals("done", task().get("status"));
    }

    @Test
    void runsAnAgentsTicketAndStopsAtTheHumans() throws IOException {
        map();
        ticket("grilling");
        ticket("research");
        script("RUN-0001", Map.of(), List.of("at-roadmap", "ticket", "resolve", "TICKET-0002", "--revision", "2",
                "--resolution", "This.", "--gist", "This"));

        var stopped = assertStops(loop(), 10, "waiting-for-human", "next");

        assertEquals(List.of("TICKET-0002 finished"), runs(stopped));
        assertEquals(List.of("ticket TICKET-0001 human"), waiting(stopped));
    }

    /** {@code at-roadmap} counts no attempts, so only the loop's own bound ends this. */
    @Test
    void aTicketThatIsNeverResolvedStops() throws IOException {
        map();
        ticket("research");

        var stopped = assertStops(loop(), 10, "waiting-for-human", "repeated");

        assertEquals(List.of("TICKET-0001 failed", "TICKET-0001 failed", "TICKET-0001 failed"), runs(stopped));
    }

    @Test
    void stopsAtTheHumansReview() throws IOException {
        create("--review", "human", "--no-preflight");
        atTask("workmode", "T-0001", "co-work", "--revision", "1");
        script("default", Map.of(), FINISH);

        var stopped = assertStops(loop("--max-cost-usd", "5", "--max-duration", "5400"), 10, "waiting-for-human",
                "next");

        assertEquals(List.of("T-0001 execute finished"), runs(stopped));
        assertEquals(List.of("task T-0001 human"), waiting(stopped));
        assertTrue(summary().contains("at-review create --task T-0001 --verdict approved"), summary());
        assertEquals("at-prompt-runner loop --max-duration 90m --max-cost-usd 5", commands().getLast());
    }

    @Test
    void stopsAtAGroupToCreate() throws IOException {
        ok(new DocModule(), "at-doc", "create", "--type", "transformation-plan", "--title", "Plan");
        var file = ws.resolve((String) ok(new DocModule(), "at-doc", "show", "PLAN-0001").get("path"));
        var text = Files.readString(file);
        Files.writeString(file, text.substring(0, text.indexOf("\n---\n") + 5)
                + "\n## Groups\n\n### p1: The parser\n\n" + text.substring(text.indexOf("## History")));
        ok(new DocModule(), "at-doc", "revise", "PLAN-0001", "--revision", "1");
        ok(new DocModule(), "at-doc", "approve", "PLAN-0001", "--revision", "2");

        var stopped = assertStops(loop(), 10, "waiting-for-human", "group");

        assertEquals(List.of("group p1 human"), waiting(stopped));
        assertEquals(List.of(), runs(stopped));

        for (var command : commands().subList(0, 2)) {
            var words = words(command);
            assertEquals("at-task", words.getFirst(), command);
            atTask(words.subList(1, words.size()).toArray(String[]::new));
        }
        script("default", Map.of(), FINISH);
        stopped = assertStops(loop("--max-runs", "1"), 12, "iteration-limit", "max-runs");

        assertEquals(List.of("T-0001 preflight finished"), runs(stopped));
        assertEquals("human", task().get("review"));
    }

    @Test
    void aFailedRunIsRetriedUpToItsBlocker() {
        create("--review", "none", "--no-preflight");

        var stopped = assertStops(loop(), 10, "waiting-for-human", "next");

        assertEquals(List.of("T-0001 execute failed", "T-0001 execute failed", "T-0001 execute failed"),
                runs(stopped));
        assertTrue(stopped.get("waiting-for-human").toString().contains("Failed 3 times"), stopped.toString());
    }

    @Test
    void stopsAtTheBlockerOfAnAgentThoughAnotherTaskIsReady() throws IOException {
        create("--review", "none", "--no-preflight");
        create("--review", "none", "--no-preflight");
        script("default", Map.of(), List.of("at-task", "blocker", "add", "T-0001", "--question", "Which one?"));

        var stopped = assertStops(loop(), 10, "waiting-for-human", "next");

        assertEquals(List.of("T-0001 execute blocked"), runs(stopped));
        assertTrue(stopped.get("waiting-for-human").toString().contains("Which one?"), stopped.toString());
    }

    @Test
    void anAiCliThatCannotStartStopsAtOnce() throws IOException {
        create("--review", "none", "--no-preflight");
        config("      command: no-such-program\n");

        var stopped = assertStops(loop(), 10, "waiting-for-human", "aborted-run");

        assertEquals(List.of("T-0001 execute aborted"), runs(stopped));
        assertTrue(stopped.get("detail").toString().contains("no-such-program"), stopped.toString());
        assertEquals(0L, task().get("attempts"));
    }

    @Test
    void theUsageLimitStopsWithItsOwnExitCode() throws IOException {
        create("--review", "none", "--no-preflight");
        script("default", Map.of("is-error", true, "api-error-status", 429, "answer", "limit reached", "exit", 1));

        var stopped = assertStops(loop(), 13, "budget-limit", "aborted-run");

        assertTrue(stopped.get("detail").toString().endsWith("limit reached"), stopped.toString());
    }

    @Test
    void aReviewPromptThatDoesNotRenderStopsAtTheSecondRefusal() throws IOException {
        create("--review", "agent", "--no-preflight");
        script("default", Map.of(), FINISH);
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/review-task.md"), "{{ .nothing.here }}\n");

        var stopped = assertStops(loop(), 10, "waiting-for-human", "refused");

        assertEquals(List.of("T-0001 execute finished"), runs(stopped));
        assertEquals("in-review", task().get("status"));
    }

    /** Somebody writes the Task just before the loop starts it: refused once, then run. */
    @Test
    void aTaskChangedBeforeItsStartIsAskedForAgain() throws IOException {
        create("--review", "none", "--no-preflight");
        script("default", Map.of(), FINISH);

        var stopped = assertStops(loop(before("start", () -> atTask("update", "T-0001", "--revision", "1", "--title",
                "Build more"))), 11, "done", "next");

        assertEquals(List.of("T-0001 execute finished"), runs(stopped));
        assertEquals("Build more", task().get("title"));
    }

    /** The mode changed after {@code next}: the approval is the human's now, whoever started the loop. */
    @Test
    void anApprovalThatBecameTheHumansIsNotGiven() throws IOException {
        create("--review", "none");
        script("default", Map.of(), List.of("at-task", "refine", "T-0001", "--revision", "2", "--body",
                "{\"description\": \"Build it well.\"}"), FINISH);
        var first = new boolean[] {true};

        var stopped = assertStops(loop(before("show", () -> {
            if ("awaiting-approval".equals(task().get("status")) && first[0]) {
                first[0] = false;
                atTask("workmode", "T-0001", "co-work", "--revision", String.valueOf(task().get("revision")));
            }
            return first[0];
        })), 10, "waiting-for-human", "next");

        assertEquals("awaiting-approval", task().get("status"));
        assertTrue(summary().contains("at-task approve T-0001 --revision <n>"), summary());
        assertEquals(List.of("task T-0001 human"), waiting(stopped));
    }

    /** The limit in the configuration alone, as a flag alone, and as a flag over a higher and a lower one. */
    @ParameterizedTest
    @CsvSource({"1,,1", ",1,1", "3,1,1", "1,2,2"})
    void theNumberOfRunsIsLimited(String configured, String flag, int runs) throws IOException {
        for (int i = 0; i < 3; i++) {
            create("--review", "none", "--no-preflight");
        }
        for (int i = 1; i <= 2; i++) {
            script("RUN-000" + i, Map.of(), finish("T-000" + i));
        }
        if (configured != null) {
            config("  loop:\n    max-runs: " + configured + "\n");
        }

        var stopped = assertStops(flag == null ? loop() : loop("--max-runs", flag), 12, "iteration-limit", "max-runs");

        assertEquals(List.of("T-0001 execute finished", "T-0002 execute finished").subList(0, runs), runs(stopped));
        assertEquals("The limit max-runs " + runs + " is reached; T-000" + (runs + 1) + " execute was not started.",
                stopped.get("detail"));
        assertEquals("at-prompt-runner loop" + (flag == null ? "" : " --max-runs " + flag), commands().getLast());
    }

    /** The Agent works far longer than the limit and still finishes. */
    @ParameterizedTest
    @CsvSource({"1s,", ",1s", "1h,1s"})
    void theTimeIsLimitedBetweenRuns(String configured, String flag) throws IOException {
        create("--review", "none", "--no-preflight");
        create("--review", "none", "--no-preflight");
        script("default", Map.of("delay-ms", 1_500), FINISH);
        if (configured != null) {
            config("  loop:\n    max-duration: " + configured + "\n");
        }

        var stopped = assertStops(flag == null ? loop() : loop("--max-duration", flag), 13, "budget-limit",
                "max-duration");

        assertEquals(List.of("T-0001 execute finished"), runs(stopped));
    }

    @ParameterizedTest
    @CsvSource({"0.2,", ",0.2", "5,0.2"})
    void theCostIsLimitedAndRunsWithoutOneAreCounted(String configured, String flag) throws IOException {
        for (int i = 0; i < 3; i++) {
            create("--review", "none", "--no-preflight");
        }
        script("RUN-0001", Map.of(), FINISH);
        script("RUN-0002", Map.of("cost-usd", 0.25), finish("T-0002"));
        if (configured != null) {
            config("  loop:\n    max-cost-usd: " + configured + "\n");
        }

        var stopped = assertStops(flag == null ? loop() : loop("--max-cost-usd", flag), 13, "budget-limit",
                "max-cost-usd");

        assertEquals(List.of("T-0001 execute finished", "T-0002 execute finished"), runs(stopped));
        var totals = (Map<?, ?>) stopped.get("totals");
        assertEquals(List.of(0.25, 1L), List.of(totals.get("cost-usd"), totals.get("runs-without-cost")));
    }

    @ParameterizedTest
    @CsvSource({"--max-runs,0", "--max-duration,soon", "--max-cost-usd,-1", "--max-cost-usd,NaN"})
    void aWrongLimitRunsNothing(String flag, String value) {
        create("--review", "none", "--no-preflight");

        var run = loop(flag + "=" + value);

        assertEquals(2, run.exit(), run.stderr() + run.stdout());
        assertTrue(run.stderr().contains(flag + " '"), run.stderr());
        assertEquals("open", task().get("status"));
    }

    private void group(String key) {
        atTask("group", "create", "--key", key, "--title", "Group " + key);
    }

    @Test
    void aFinishedGroupEndsTheLoopAndLeavesTheOthersAlone() throws IOException {
        map();
        ticket("research");
        group("p1");
        group("p2");
        create("--review", "none", "--no-preflight", "--group", "p2");
        create("--review", "none", "--no-preflight", "--group", "p1");
        script("default", Map.of(), finish("T-0002"));

        var stopped = assertStops(loop("--group", "G-0001"), 11, "done", "next");

        assertEquals(List.of("T-0002 execute finished"), runs(stopped));
        assertEquals("p1", stopped.get("group"));
        assertEquals("open", task().get("status"));
    }

    @Test
    void aGroupThatNeedsTheHumanStopsThoughAnotherHasReadyTasks() throws IOException {
        group("p1");
        group("p2");
        create("--review", "human", "--no-preflight", "--group", "p1");
        create("--review", "none", "--no-preflight", "--group", "p2");
        atTask("workmode", "T-0001", "co-work", "--revision", "1");
        script("default", Map.of(), FINISH);

        var stopped = assertStops(loop("--group", "p1"), 10, "waiting-for-human", "next");

        assertEquals(List.of("T-0001 execute finished"), runs(stopped));
        assertEquals(List.of("task T-0001 human"), waiting(stopped));
    }

    @Test
    void aGroupThatWaitsForAnotherOneNamesItsTask() {
        group("p1");
        group("p2");
        create("--review", "none", "--no-preflight", "--group", "p1");
        create("--review", "none", "--no-preflight", "--group", "p2", "--depends-on", "T-0001");

        var stopped = assertStops(loop("--group", "p2"), 10, "waiting-for-human", "next");

        assertEquals(List.of(), runs(stopped));
        assertEquals(List.of("task T-0002 human"), waiting(stopped));
        var item = (Map<?, ?>) ((List<?>) stopped.get("waiting-for-human")).getFirst();
        assertEquals(List.of("T-0001"), item.get("waits-for"));
        assertTrue(item.get("reason").toString().contains("waits for T-0001 of Group p1"), stopped.toString());
    }

    /** Only what concerns the Group is listed: not the ticket another Group's Task reads. */
    @Test
    void aTicketTheGroupReadsIsListedAndNotStarted() throws IOException {
        map();
        ticket("research");
        ticket("research");
        group("p1");
        group("p2");
        create("--review", "none", "--no-preflight", "--group", "p1", "--body",
                "{\"inputs\": [{\"name\": \"choice\", \"glob\": \"roadmap/ticket/TICKET-0001-*.md\"}]}");
        create("--review", "none", "--no-preflight", "--group", "p2", "--body",
                "{\"inputs\": [{\"name\": \"choice\", \"glob\": \"roadmap/ticket/TICKET-0002-*.md\"}]}");

        var stopped = assertStops(loop("--group", "p1"), 10, "waiting-for-human", "next");

        assertEquals(List.of(), runs(stopped));
        assertEquals(List.of("ticket TICKET-0001 agent"), waiting(stopped));
    }

    @Test
    void anotherGroupsBlockerStopsTheGroupAndItsTicketIsNotStarted() throws IOException {
        map();
        ticket("research");
        group("p1");
        group("p2");
        create("--review", "none", "--no-preflight", "--group", "p2");
        create("--review", "none", "--no-preflight", "--group", "p1");
        atTask("blocker", "add", "T-0001", "--question", "See TICKET-0001?");

        var stopped = assertStops(loop("--group", "p1"), 10, "waiting-for-human", "next");

        assertEquals(List.of(), runs(stopped));
        assertEquals(List.of("task T-0001 human", "ticket TICKET-0001 agent"), waiting(stopped));
    }

    @Test
    void anUnknownGroupIsRefused() {
        var run = loop("--group", "p9");

        assertEquals(3, run.exit(), run.stderr() + run.stdout());
        assertTrue(run.stderr().contains("p9"), run.stderr());
    }

    private String summary() throws IOException {
        return Files.readString(ws.resolve("runs/stop-summary.md"));
    }

    /** The command lines of the Stop Summary. */
    private List<String> commands() throws IOException {
        return summary().lines().filter(line -> line.startsWith("at-")).toList();
    }

    /** A command line as a shell splits it, a placeholder in quotes being just a text. */
    private static List<String> words(String command) {
        return Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"|\\S+").matcher(command).results()
                .map(m -> m.group(1) == null ? m.group() : m.group(1).replaceAll("\\\\(.)", "$1")).toList();
    }

    @Test
    void theSecondStopReplacesTheSummaryOfTheFirst() throws IOException {
        create("--review", "none", "--no-preflight");
        script("RUN-0001", Map.of(), List.of("at-task", "blocker", "add", "T-0001", "--question", "Which\n# one?"));

        var stopped = assertStops(loop(), 10, "waiting-for-human", "next");

        assertEquals("runs/stop-summary.md", stopped.get("summary"));
        assertTrue(summary().contains("- RUN-0001: T-0001 execute, Build: blocked"), summary());
        assertTrue(summary().contains("- T-0001, Build: Blocker B1: Which # one?"), summary());
        assertTrue(summary().contains("at-task blocker resolve T-0001 B1 --answer"), summary());

        atTask("blocker", "resolve", "T-0001", "B1", "--answer", "This one.");
        script("RUN-0002", Map.of(), FINISH);
        assertStops(loop(), 11, "done", "next");

        assertTrue(summary().contains("- RUN-0002: T-0001 execute, Build: finished"), summary());
        assertFalse(summary().contains("RUN-0001") || summary().contains("Which"), summary());
    }

    @Test
    void theWorkspaceAndTheGroupOverrideTheTemplateOfTheSummary() throws IOException {
        group("p1");
        Files.createDirectories(ws.resolve("prompts/p1"));
        Files.writeString(ws.resolve("prompts/stop-summary.md"), "Mine: {{ .stop.detail }}");
        Files.writeString(ws.resolve("prompts/p1/stop-summary.md"), "Of p1: {{ .stop.reason }}");
        Files.writeString(ws.resolve(".agent-tools/config.yaml"),
                "template:\n  search-path: [\"prompts/{group}/\", \"prompts/\", \"builtin:\"]\n");

        assertStops(loop(), 11, "done", "next");
        assertEquals("Mine: Nothing is left to do.\n", summary());

        assertStops(loop("--group", "p1"), 11, "done", "next");
        assertEquals("Of p1: done\n", summary());
    }

    @Test
    void aSummaryThatDoesNotRenderIsAWarning() throws IOException {
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/stop-summary.md"), "{{ .nothing.here }}");

        var stopped = assertStops(loop(), 11, "done", "next");

        assertFalse(stopped.containsKey("summary"), stopped.toString());
        assertTrue(stopped.get("warnings").toString().contains("could not be written"), stopped.toString());
        assertFalse(Files.exists(ws.resolve("runs/stop-summary.md")));
    }

    @Test
    void aSummaryThatCannotBeSavedIsAWarning() throws IOException {
        create("--review", "none", "--no-preflight");
        script("default", Map.of(), FINISH);
        Files.createDirectories(ws.resolve("runs/stop-summary.md/in-the-way"));

        var stopped = assertStops(loop(), 11, "done", "next");

        assertEquals(List.of("T-0001 execute finished"), runs(stopped));
        assertTrue(stopped.get("warnings").toString().contains("could not be written"), stopped.toString());
    }

    /** A call refused before the loop starts leaves the file alone. */
    @Test
    void anErrorThatEndsTheLoopIsSummedUpToo() throws IOException {
        create("--review", "none", "--no-preflight");
        assertEquals(3, loop("--group", "p9").exit());
        assertFalse(Files.exists(ws.resolve("runs/stop-summary.md")));

        var run = loop(before("start", () -> {
            throw new IllegalStateException("out of\norder");
        }));

        assertEquals(1, run.exit(), run.stderr() + run.stdout());
        assertTrue(summary().contains("IllegalStateException: out of order"), summary());
        assertTrue(summary().contains("at-prompt-runner next --format md"), summary());
    }

    @Test
    void readsAsALinePerEvent() throws IOException {
        create("--review", "none", "--no-preflight");
        script("default", Map.of(), FINISH);

        var run = loop("--format", "md");

        assertEquals(11, run.exit(), run.stderr());
        var lines = run.stdout().lines().toList();
        assertEquals(3, lines.size(), run.stdout());
        assertTrue(lines.get(0).endsWith(" run-started run=RUN-0001 task=T-0001 stage=execute title=Build"),
                run.stdout());
        assertTrue(lines.get(2).contains(" stopped done "), run.stdout());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void aSignalEndsTheRunAndIsReportedLast() throws Exception {
        create("--review", "none", "--no-preflight");
        script("default", Map.of("delay-ms", 60_000), FINISH);
        var out = dir.resolve("out");
        var builder = new ProcessBuilder(Bash.required(), dist.resolve("bin/at-prompt-runner").toString(), "loop")
                .directory(ws.toFile()).redirectErrorStream(true).redirectOutput(out.toFile());
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        var launcher = builder.start();
        // The launcher, the JVM of the loop, the JVM of the Agent.
        ProcessHandle runner = null;
        for (long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(60); runner == null && launcher.isAlive()
                && System.nanoTime() < end;) {
            Thread.sleep(200);
            runner = launcher.children().filter(p -> p.children().findAny().isPresent()).findFirst().orElse(null);
        }
        assertTrue(runner != null, "no Agent started: " + Files.readString(out));
        Thread.sleep(1_000);

        runner.destroy();

        assertTrue(launcher.waitFor(60, TimeUnit.SECONDS));
        var run = new CliHarness.Run(130, Files.readString(out), "");
        var stopped = assertStops(run, 130, "interrupted", "interrupted");
        assertEquals(List.of("T-0001 execute aborted"), runs(stopped));
        assertEquals(List.of("run-started", "run-ended", "stopped"),
                run.events().stream().map(e -> e.get("event")).toList());
        assertTrue(summary().contains("RUN-0001: T-0001 execute, Build: aborted, "), summary());
        assertEquals(List.of("open", 0L), List.of(task().get("status"), task().get("attempts")));
        assertFalse(task().containsKey("run") && task().get("run") != null);
    }

    /** A Map, and a Prompt for its research tickets. */
    private void map() throws IOException {
        Files.createDirectories(ws.resolve("prompts/ticket"));
        Files.writeString(ws.resolve("prompts/ticket/research.md"), "Research {{ .ticket.handle }}.\n");
        atRoadmap("create", "--title", "Parser", "--destination", "A parser is chosen.");
    }

    private void ticket(String kind) {
        atRoadmap("ticket", "create", "--map", "MAP-0001", "--kind", kind, "--title", "A " + kind, "--question",
                "Which?");
    }

    /** Whether to act again before the next call of the operation. */
    private interface Meanwhile {
        Object act();
    }

    /** The prompt runner, with somebody acting right before its first call of this {@code at-task} operation. */
    private static ToolModule before(String operation, Meanwhile somebody) {
        var module = new PromptRunnerModule();
        var again = new boolean[] {true};
        Consumer<Object[]> meanwhile = args -> {
            if (again[0] && "at-task".equals(args[0]) && operation.equals(args[1])) {
                again[0] = Boolean.TRUE.equals(somebody.act());
            }
        };
        OperationHandler loop = (request, context) -> module.handlers().get("loop").handle(request,
                (InvocationContext) Proxy.newProxyInstance(LoopTest.class.getClassLoader(),
                        new Class<?>[] {InvocationContext.class}, (proxy, method, args) -> {
                            if (method.getName().equals("call")) {
                                meanwhile.accept(args);
                            }
                            return invoke(context, method, args);
                        }));
        return (ToolModule) Proxy.newProxyInstance(LoopTest.class.getClassLoader(), new Class<?>[] {ToolModule.class},
                (proxy, method, args) -> {
                    if (!method.getName().equals("handlers")) {
                        return invoke(module, method, args);
                    }
                    var handlers = new LinkedHashMap<>(module.handlers());
                    handlers.put("loop", loop);
                    return handlers;
                });
    }

    private static Object invoke(Object target, java.lang.reflect.Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }
}
