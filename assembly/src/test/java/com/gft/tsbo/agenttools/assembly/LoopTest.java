package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.Bash;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.promptrunner.adapter.cli.PromptRunnerModule;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * {@code at-prompt-runner loop} end to end (The loop of at-prompt-runner items 1, 2, 4 to 6 and 8): the real Tools on a
 * scratch Workspace, each Agent a process of the {@code stub} adapter that calls its Agent Commands through the
 * launchers of a {@link ScratchDist}. What the loop makes of each answer is {@code RunLoopTest}'s.
 */
class LoopTest extends LoopFixture {

    @Test
    void worksATaskWithoutTheHumanFromItsPreflightToItsReview() throws IOException {
        create("--review", "human");
        script("RUN-0001", Map.of("cost-usd", 0.1), List.of("at-task", "refine", "T-0001", "--revision", "2",
                "--description", "Build it well."), FINISH);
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
        assertEquals(1, approvals().size(), task().toString());
        assertTrue(approvals().getFirst().contains(" human:tester log "), approvals().toString());
    }

    /** The lines of the History that say who gave the approval, whose author is whoever started the loop. */
    private List<String> approvals() {
        return ((List<?>) task().get("history")).stream().map(String::valueOf)
                .filter(line -> line.endsWith("the loop of at-prompt-runner gave this approval")).toList();
    }

    @Test
    void anApprovalStandsWhenItsLineCannotBeWritten() throws IOException {
        create("--review", "none");
        script("default", Map.of(), List.of("at-task", "refine", "T-0001", "--revision", "2",
                "--description", "Build it well."), FINISH);

        var run = loop(before("log", () -> {
            throw new IllegalStateException("disk full");
        }));

        assertStops(run, 11, "done", "next");
        assertTrue(run.events().stream().anyMatch(e -> "approved".equals(e.get("event"))), run.stdout());
        assertEquals(List.of(), approvals());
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
        assertEquals("at-roadmap ticket show TICKET-0001 --format md", commands().getFirst());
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
        assertTrue(summary().contains("Wait until it resets"), summary());
    }

    @Test
    void aReviewPromptThatDoesNotRenderStopsAtTheSecondRefusal() throws IOException {
        group("p1");
        group("p2");
        create("--review", "none", "--no-preflight", "--group", "p2");
        create("--review", "agent", "--no-preflight", "--group", "p1");
        script("default", Map.of(), finish("T-0002"));
        Files.createDirectories(ws.resolve("prompts"));
        Files.writeString(ws.resolve("prompts/review-task.md"), "{{ .nothing.here }}\n");

        var stopped = assertStops(loop("--group", "p1"), 10, "waiting-for-human", "refused");

        assertEquals(List.of("T-0002 execute finished"), runs(stopped));
        assertEquals("in-review", task("T-0002").get("status"));
        assertEquals(List.of("at-task show T-0002 --format md", "at-prompt-runner loop --group p1"), commands());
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
        script("default", Map.of(), List.of("at-task", "refine", "T-0001", "--revision", "2",
                "--description", "Build it well."), FINISH);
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

    /** The ticket is worked on elsewhere, so there is nothing for the human to do. */
    @Test
    void aGroupThatWaitsOnlyForAClaimedTicketIsBusy() throws IOException {
        map();
        ticket("research");
        group("p1");
        create("--review", "none", "--no-preflight", "--group", "p1", "--body",
                "{\"inputs\": [{\"name\": \"choice\", \"glob\": \"roadmap/ticket/TICKET-0001-*.md\"}]}");
        atRoadmap("claim", "TICKET-0001", "--revision", "1");

        var stopped = assertStops(loop("--group", "p1"), 14, "busy", "next");

        assertEquals(List.of("TICKET-0001"), stopped.get("claimed"));
        assertFalse(stopped.containsKey("waiting-for-human"), stopped.toString());
        assertEquals(List.of(), runs(stopped));
    }

    @Test
    void anUnknownGroupIsRefused() {
        var run = loop("--group", "p9");

        assertEquals(3, run.exit(), run.stderr() + run.stdout());
        assertTrue(run.stderr().contains("p9"), run.stderr());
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
        // From a script: cmd.exe ends the command line of a .cmd launcher at a line break.
        var agent = Files.writeString(dir.resolve("agent.sh"),
                "at-task blocker add T-0001 --question $'Which\\n# one?'\n");
        script("RUN-0001", Map.of(), List.of(Bash.required(), ScratchDist.slashes(agent)));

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

    /** The exit code is the one of the process: Ctrl-C is 130, as for every command. */
    @ParameterizedTest
    @CsvSource({"TERM,143", "INT,130"})
    @DisabledOnOs(OS.WINDOWS)
    void aSignalEndsTheRunAndIsReportedLast(String signal, int exit) throws Exception {
        // The processes of a build in the background of a shell without job control may all ignore SIGINT.
        assumeTrue(3 == bash("trap 'exit 3' \"$0\"; kill -s \"$0\" $$; exit 0", signal), signal + " is ignored here");
        create("--review", "none", "--no-preflight");
        script("default", Map.of(), List.of(Bash.required(), "-c", "echo there > started; exec sleep 60"));
        var out = dir.resolve("out");
        var builder = new ProcessBuilder(Bash.required(), dist.resolve("bin/at-prompt-runner").toString(), "loop")
                .directory(ws.toFile()).redirectErrorStream(true).redirectOutput(out.toFile());
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        var launcher = builder.start();
        for (long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(60); !Files.exists(ws.resolve("started"))
                && launcher.isAlive() && System.nanoTime() < end;) {
            Thread.sleep(50);
        }
        assertTrue(Files.exists(ws.resolve("started")), "no Agent started: " + Files.readString(out) + streams());
        // The launcher, the JVM of the loop, the JVM of the Agent.
        var runner = launcher.children().filter(p -> p.children().findAny().isPresent()).findFirst().orElseThrow();

        assertEquals(0, bash("kill -s \"$0\" \"$1\"", signal, String.valueOf(runner.pid())));

        assertTrue(launcher.waitFor(90, TimeUnit.SECONDS));
        var run = new CliHarness.Run(launcher.exitValue(), Files.readString(out), "");
        var stopped = assertStops(run, exit, "interrupted", "interrupted");
        assertEquals(List.of("T-0001 execute aborted"), runs(stopped));
        assertEquals(List.of("run-started", "run-ended", "stopped"),
                run.events().stream().map(e -> e.get("event")).toList());
        assertTrue(summary().contains("RUN-0001: T-0001 execute, Build: aborted, "), summary());
        assertEquals(List.of("open", 0L), List.of(task().get("status"), task().get("attempts")));
        assertFalse(task().containsKey("run") && task().get("run") != null);
    }

    /** The exit code of a script, whose arguments are {@code $0}, {@code $1}, … */
    private static int bash(String script, String... args) throws Exception {
        var command = new ArrayList<>(List.of(Bash.required(), "-c", script));
        command.addAll(List.of(args));
        var process = new ProcessBuilder(command).start();
        assertTrue(process.waitFor(20, TimeUnit.SECONDS));
        return process.exitValue();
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
