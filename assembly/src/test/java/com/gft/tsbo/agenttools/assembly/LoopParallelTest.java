package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.Bash;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.promptrunner.adapter.cli.PromptRunnerModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@code loop --parallel} end to end (The loop of at-prompt-runner items 9, 10, 12 and 13) on the real Tools. Which Run
 * a Task gets is open here, so one Agent plays every Stage: it finds its Task by its Run. What a test has it do first
 * is in {@link #before}; there it says and waits for signals, which are files, so no test depends on timing. What the
 * loop makes of each end is {@code ParallelLoopTest}'s.
 */
class LoopParallelTest extends LoopFixture {

    private static final String AGENT = """
            set -eu
            signals='%s'
            say() { : > "$signals/$1"; }
            has() { compgen -G "$1" > /dev/null; }
            until_there() {
              for _ in $(seq 1200); do if has "$1"; then return; fi; sleep 0.05; done
              echo "never there: $1"; exit 1
            }
            hear() { until_there "$signals/$1"; }
            run=$AGENT_TOOLS_COMMON_RUN
            say "active-$run"
            ls "$signals" | grep -c '^active-' >> "$signals/counts"
            leave() { rm "$signals/active-$run"; }
            trap leave EXIT
            file=$(grep -l "^run: $run\\$" tasks/T-*.md || true)
            if [ -z "$file" ]; then
              at-roadmap ticket resolve TICKET-0001 --revision 2 --resolution This. --gist This
              exit
            fi
            task=$(basename "$file" | cut -c1-6)
            if grep -q '^status: in-review' "$file"; then stage=review
            else stage=$(sed -n 's/^stage: //p' "$file"); fi
            if [ -e "$signals/../$task-$stage.sh" ]; then . "$signals/../$task-$stage.sh"; fi
            if [ "$stage" = review ]; then
              report=$(at-review create --task "$task" --verdict approved | grep -o 'REVIEW-[0-9]*' | head -1)
              at-review submit "$report" --revision 1
              exit
            fi
            for output in $(sed -n 's/^  - path: //p' "$file"); do echo "$run" > "$output"; done
            at-task finish "$task" --summary done
            """;

    private Path signals;

    @BeforeEach
    void agent() throws IOException {
        signals = Files.createDirectories(dir.resolve("signals"));
        var agent = Files.writeString(dir.resolve("agent.sh"), AGENT.formatted(ScratchDist.slashes(signals)));
        script("default", Map.of("cost-usd", 0.1), List.of(Bash.required(), ScratchDist.slashes(agent)));
    }

    /** What the Agent of this Task does first in this Stage. */
    private void before(String task, String stage, String commands) throws IOException {
        Files.writeString(dir.resolve(task + "-" + stage + ".sh"), commands + "\n");
    }

    private void task(String output, String... more) {
        var args = new ArrayList<>(List.of("--body", "{\"outputs\": [{\"path\": \"" + output + "\"}]}"));
        args.addAll(List.of(more));
        create(args.toArray(String[]::new));
    }

    /** A Task without Preflight and review. */
    private void plain(String output, String... more) {
        var args = new ArrayList<>(List.of("--review", "none", "--no-preflight"));
        args.addAll(List.of(more));
        task(output, args.toArray(String[]::new));
    }

    /** The most Agents that were at work at once. */
    private int most() throws IOException {
        return Files.readAllLines(signals.resolve("counts")).stream().mapToInt(l -> Integer.parseInt(l.strip())).max()
                .orElse(0);
    }

    /** By Task or ticket, those whose Runs were active at the same time as one of its own, from the events. */
    private static Map<String, Set<String>> beside(CliHarness.Run run) {
        var beside = new HashMap<String, Set<String>>();
        var active = new LinkedHashSet<String>();
        for (var event : run.events()) {
            var data = (Map<?, ?>) event.get("data");
            var subject = String.valueOf(data.get("task") == null ? data.get("ticket") : data.get("task"));
            if ("run-started".equals(event.get("event"))) {
                var others = beside.computeIfAbsent(subject, s -> new HashSet<>());
                others.addAll(active);
                active.forEach(other -> beside.get(other).add(subject));
                active.add(subject);
            } else if ("run-ended".equals(event.get("event"))) {
                active.remove(subject);
            }
        }
        return beside;
    }

    /** Each Run started before it ended, all ended ones are in the stop, in that order, each with its record. */
    private void assertAccounted(CliHarness.Run run, Map<?, ?> stopped) {
        var started = new HashSet<Object>();
        var ended = new ArrayList<Object>();
        for (var event : run.events()) {
            var data = (Map<?, ?>) event.get("data");
            if ("run-started".equals(event.get("event"))) {
                assertTrue(started.add(data.get("run")), data.toString());
            } else if ("run-ended".equals(event.get("event"))) {
                assertTrue(started.contains(data.get("run")), data.toString());
                ended.add(data);
                assertTrue(Files.isRegularFile(ws.resolve(String.valueOf(data.get("record")))), data.toString());
            }
        }
        assertEquals(ended, stopped.get("runs"));
        assertEquals(started.size(), ended.size());
        assertEquals((long) ended.size(), ((Map<?, ?>) stopped.get("totals")).get("runs"));
    }

    @Test
    void worksThreeTasksFromTheirPreflightToTheirReviewTwoAtATime() throws IOException {
        for (int i = 1; i <= 3; i++) {
            task(i + ".txt", "--review", "agent");
        }
        before("T-0001", "preflight", "say one; hear two");
        before("T-0002", "preflight", "say two; hear one");

        var run = loop("--parallel", "2");

        var stopped = assertStops(run, 11, "done", "next");
        assertAccounted(run, stopped);
        assertEquals(9, runs(stopped).size(), stopped.toString());
        assertTrue(runs(stopped).stream().allMatch(r -> r.endsWith(" finished")), stopped.toString());
        for (int i = 1; i <= 3; i++) {
            assertEquals("done", task("T-000" + i).get("status"));
        }
        assertEquals(2, most());
    }

    /** T-0004 runs beside T-0001 though T-0002, with the same output, and T-0003, without any, come before it. */
    @Test
    void whatConflictsWaitsAndWhatHasNoOutputsAndATicketRunAlone() throws IOException {
        map();
        ticket("research");
        plain("a.txt");
        plain("a.txt");
        create("--review", "none", "--no-preflight");
        plain("b.txt");
        before("T-0001", "execute", "hear four");
        before("T-0004", "execute", "say four");

        var run = loop("--parallel", "3");

        var stopped = assertStops(run, 10, "waiting-for-human", "next");
        assertEquals(List.of("map MAP-0001 human"), waiting(stopped));
        assertAccounted(run, stopped);
        assertEquals(5, runs(stopped).size(), stopped.toString());
        var beside = beside(run);
        assertTrue(beside.get("T-0001").contains("T-0004"), beside.toString());
        assertFalse(beside.get("T-0001").contains("T-0002"), beside.toString());
        assertEquals(Set.of(), beside.get("T-0003"), beside.toString());
        assertEquals(Set.of(), beside.get("TICKET-0001"), beside.toString());
        assertEquals("TICKET-0001 finished", runs(stopped).getLast(), "after every Task");
    }

    /** T-0001 is done for {@code at-task} long before its Agent ends; T-0002 has the same output. */
    @Test
    void anAgentStillOnAfterItsFinishKeepsTheOthersWaiting() throws IOException {
        plain("a.txt");
        plain("a.txt");
        plain("b.txt");
        before("T-0001", "execute", "echo x > a.txt; at-task finish T-0001 --summary done; say done; "
                + "until_there 'runs/RUN-0002-*.md'; exit");
        before("T-0003", "execute", "hear done");

        var run = loop("--parallel", "2");

        var stopped = assertStops(run, 11, "done", "next");
        assertEquals(List.of("T-0003 execute finished", "T-0001 execute finished", "T-0002 execute finished"),
                runs(stopped));
        assertEquals(Map.of("T-0001", Set.of("T-0003"), "T-0002", Set.of(), "T-0003", Set.of("T-0001")), beside(run));
    }

    /** {@code ready} still returns the Task as open; its start finds the change and holds the Preflight. */
    @Test
    void aTaskWhoseInputChangedSinceItsPreflightGoesBackToIt() throws IOException {
        ok(new DocModule(), "at-doc", "create", "--type", "transformation-plan", "--title", "Plan");
        create("--review", "none", "--body",
                "{\"inputs\": [{\"name\": \"plan\", \"glob\": \"docs/transformation-plan/*.md\"}], \"outputs\": [{\"path\": \"a.txt\"}]}");
        assertStops(loop("--parallel", "2", "--max-runs", "1"), 12, "iteration-limit", "max-runs");
        assertEquals("open", task().get("status"));
        var plan = ws.resolve((String) ok(new DocModule(), "at-doc", "show", "PLAN-0001").get("path"));
        Files.writeString(plan, Files.readString(plan).replace("## History", "Another plan.\n\n## History"));
        ok(new DocModule(), "at-doc", "revise", "PLAN-0001", "--revision", "1");

        var stopped = assertStops(loop("--parallel", "2"), 11, "done", "next");

        assertEquals(List.of("T-0001 preflight finished", "T-0001 execute finished"), runs(stopped));
    }

    @Test
    void aBlockerLetsTheOtherRunFinishAndStartsNothing() throws IOException {
        plain("a.txt");
        plain("b.txt");
        plain("c.txt");
        before("T-0001", "execute", "at-task blocker add T-0001 --question 'Which one?'; exit");
        before("T-0002", "execute", "until_there 'runs/RUN-0001-*.md'");

        var run = loop("--parallel", "2");

        var stopped = assertStops(run, 10, "waiting-for-human", "next");
        assertAccounted(run, stopped);
        assertEquals(List.of("T-0001 execute blocked", "T-0002 execute finished"), runs(stopped));
        assertEquals(List.of("task T-0001 human"), waiting(stopped));
        assertEquals("open", task("T-0003").get("status"));
        assertTrue(summary().contains("Which one?"), summary());
        assertFalse(summary().contains("--parallel"), summary());
    }

    @Test
    void theUsageLimitLetsTheOtherRunFinishAndNamesTheRunItEnded() throws IOException {
        plain("a.txt");
        plain("b.txt");
        plain("c.txt");
        script("RUN-0001", Map.of("is-error", true, "api-error-status", 429, "answer", "limit reached", "exit", 1));
        before("T-0002", "execute", "until_there 'runs/RUN-0001-*.md'; at-task blocker add T-0002 --question Why?; exit");

        var run = loop("--parallel", "2");

        var stopped = assertStops(run, 13, "budget-limit", "aborted-run");
        assertAccounted(run, stopped);
        assertEquals(List.of("T-0001 execute aborted", "T-0002 execute blocked"), runs(stopped));
        assertEquals("RUN-0001 (T-0001 execute) was aborted: Exit code 1: limit reached", stopped.get("detail"));
        assertEquals(List.of("open", 0L), List.of(task().get("status"), task().get("attempts")));
        assertEquals(List.of("task T-0002 human"), waiting(stopped));
        assertTrue(summary().contains("Wait until it resets") && summary().contains("Why?"), summary());
    }

    /** The two Runs prove that they were active together; a third place stays free. */
    @Test
    void theNumberOfRunsCountsTheActiveOnes() throws IOException {
        for (var output : List.of("a.txt", "b.txt", "c.txt")) {
            plain(output);
        }
        before("T-0001", "execute", "say one; hear two");
        before("T-0002", "execute", "say two; hear one");

        var stopped = assertStops(loop("--parallel", "3", "--max-runs", "2"), 12, "iteration-limit", "max-runs");

        assertEquals(2, runs(stopped).size());
        assertEquals("The limit max-runs 2 is reached; T-0003 execute was not started.", stopped.get("detail"));
        assertEquals("open", task("T-0003").get("status"));
    }

    @Test
    void theGrantForOneGroupStartsNothingOutsideIt() throws IOException {
        group("p1");
        group("p2");
        plain("a.txt", "--group", "p2");
        plain("b.txt", "--group", "p1");
        plain("c.txt", "--group", "p1");
        before("T-0002", "execute", "say two; hear three");
        before("T-0003", "execute", "say three; hear two");

        var stopped = assertStops(loop("--group", "p1", "--parallel", "3"), 11, "done", "next");

        assertEquals("p1", stopped.get("group"));
        assertEquals(List.of("T-0002 execute finished", "T-0003 execute finished"),
                runs(stopped).stream().sorted().toList());
        assertEquals("open", task().get("status"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "2"})
    void anAgentCannotGrantIt(String places) {
        plain("a.txt");

        var run = cliAs("agent:coder", new PromptRunnerModule(), "at-prompt-runner", "loop", "--parallel", places);

        assertEquals(5, run.exit(), run.stderr() + run.stdout());
        assertTrue(run.stderr().contains("Only a human grants Parallel Mode"), run.stderr());
        assertEquals("open", task().get("status"));
        assertFalse(Files.exists(ws.resolve("runs")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "two"})
    void aWrongNumberRunsNothing(String places) {
        plain("a.txt");

        var run = loop("--parallel=" + places);

        assertEquals(2, run.exit(), run.stderr() + run.stdout());
        assertEquals("open", task().get("status"));
    }

    @Test
    void theConfigurationCannotGrantIt() throws IOException {
        plain("a.txt");
        config("  loop:\n    parallel: 2\n");

        var run = loop();

        assertEquals(2, run.exit(), run.stderr() + run.stdout());
        assertTrue(run.stderr().contains("no key 'parallel'"), run.stderr());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void aSignalEndsAllActiveRuns() throws Exception {
        plain("a.txt");
        plain("b.txt");
        plain("c.txt");
        for (var task : List.of("T-0001", "T-0002")) {
            before(task, "execute", "echo $$ > \"pid-$task\"; mv \"pid-$task\" \"$signals/\"; hear never");
        }
        var out = dir.resolve("out");
        var builder = new ProcessBuilder(Bash.required(), dist.resolve("bin/at-prompt-runner").toString(), "loop",
                "--parallel", "2").directory(ws.toFile()).redirectErrorStream(true).redirectOutput(out.toFile());
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        var launcher = builder.start();
        var agents = List.of(agentOf("T-0001", launcher, out), agentOf("T-0002", launcher, out));
        // The launcher, the JVM of the loop, the JVMs of the Agents.
        var runner = launcher.children().filter(p -> p.children().findAny().isPresent()).findFirst().orElseThrow();

        runner.destroy();

        assertTrue(launcher.waitFor(90, TimeUnit.SECONDS));
        var run = new CliHarness.Run(130, Files.readString(out), "");
        var stopped = assertStops(run, 130, "interrupted", "interrupted");
        assertAccounted(run, stopped);
        assertEquals(List.of("T-0001 execute aborted", "T-0002 execute aborted"),
                runs(stopped).stream().sorted().toList());
        for (var task : List.of("T-0001", "T-0002")) {
            assertEquals(List.of("open", 0L), List.of(task(task).get("status"), task(task).get("attempts")));
            assertTrue(task(task).get("run") == null, task(task).toString());
        }
        assertTrue(agents.stream().noneMatch(pid -> ProcessHandle.of(pid).filter(ProcessHandle::isAlive).isPresent()));
        assertTrue(summary().contains("You ended the loop."), summary());
    }

    /** Waits until the Agent of the Task is at work; its process. */
    private long agentOf(String task, Process loop, Path out) throws Exception {
        var file = signals.resolve("pid-" + task);
        for (long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(60); !Files.exists(file) && loop.isAlive()
                && System.nanoTime() < end;) {
            Thread.sleep(50);
        }
        assertTrue(Files.exists(file), "no Agent of " + task + ": " + Files.readString(out) + streams());
        return Long.parseLong(Files.readString(file).strip());
    }
}
