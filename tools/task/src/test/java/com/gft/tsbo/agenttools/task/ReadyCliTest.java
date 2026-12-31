package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code ready}: the approvals, reviews and Tasks that can run at once, and {@code ready --group}. */
class ReadyCliTest {

    private static final String HUMAN = "human:tester";
    private static final String AGENT = "agent:coder";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        ok("group", "create", "--key", "a", "--title", "A");
        ok("group", "create", "--key", "b", "--title", "B");
    }

    private Map<String, Object> as(String author, String... args) {
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author);
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> ok(String... args) {
        return as(HUMAN, args);
    }

    /** A Task that declares {@code output}, or none when it is {@code null}; its Handle. */
    private String create(String group, String output, String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "In " + group, "--group", group));
        if (output != null) {
            args.addAll(List.of("--body", "{\"outputs\": [{\"path\": \"" + output + "\"}]}"));
        }
        args.addAll(List.of(more));
        return (String) ok(args.toArray(String[]::new)).get("handle");
    }

    private String task(String group, String output, String... more) {
        var args = new ArrayList<>(List.of("--no-preflight"));
        args.addAll(List.of(more));
        return create(group, output, args.toArray(String[]::new));
    }

    private String revision(String task) {
        return String.valueOf(ok("show", task).get("revision"));
    }

    private void start(String task) {
        as(AGENT, "start", task, "--revision", revision(task));
    }

    private String inReview(String group, String output, String review) throws IOException {
        String task = task(group, output, "--review", review);
        start(task);
        if (output != null) {
            Files.writeString(ws.resolve(output), "out");
        }
        assertEquals("in-review", as(AGENT, "finish", task).get("status"));
        return task;
    }

    private void claim(String task) {
        ok("review", "claim", task, "--revision", revision(task), "--run", "RUN-0001");
    }

    /** A Task that awaits its approval, by an Agent when {@code mode} is without the human. */
    private String awaitingApproval(String group, String output, String mode) {
        String task = create(group, output);
        start(task);
        as(AGENT, "refine", task, "--revision", revision(task), "--description", "Refined.");
        assertEquals("awaiting-approval", as(AGENT, "finish", task).get("status"));
        ok("workmode", task, mode, "--revision", revision(task));
        return task;
    }

    private CliHarness.Run ready(int exit, String... more) {
        var args = new ArrayList<>(List.of("ready"));
        args.addAll(List.of(more));
        var run = cli.run("at-task", args.toArray(String[]::new));
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        return run;
    }

    /** What {@code ready} returns, as {@code <Handle>} or {@code <Handle> <action>}. */
    private List<String> returned(String... more) {
        return ((List<?>) ready(0, more).json()).stream().map(e -> (Map<?, ?>) e)
                .map(e -> e.get("handle") + (e.containsKey("action") ? " " + e.get("action") : "")).toList();
    }

    private Map<?, ?> stop(int exit, String... more) {
        return (Map<?, ?>) ready(exit, more).jsonObject().get("data");
    }

    private static Map<String, Object> waiting(String task, String on, String reason) {
        return Map.of("task", task, "kind", "waiting", "waits-for", List.of(on), "reason", reason);
    }

    @Nested
    class AgentSteps {

        @Test
        void comeBeforeTheReadyTasksInPlannedOrder() throws IOException {
            String task = task("a", "a.txt");
            String review = inReview("a", "b.txt", "agent");
            String approval = awaitingApproval("b", "c.txt", "automatic");
            String last = inReview("b", "d.txt", "agent");

            assertEquals(List.of(review + " review", approval + " approve", last + " review", task), returned());
            assertEquals("awaiting-approval", ok("show", approval).get("status"), "nothing is started");
        }

        @Test
        void theHumansStayWithTheHuman() throws IOException {
            String approval = awaitingApproval("a", "a.txt", "co-work");
            String review = inReview("a", "b.txt", "human");

            var waiting = (List<?>) stop(10).get("waiting-for-human");
            assertEquals(List.of(approval, review), waiting.stream().map(e -> ((Map<?, ?>) e).get("task")).toList());
            String task = task("b", "c.txt");
            assertEquals(List.of(task), returned());
        }

        @Test
        void aClaimedReviewIsNotReturnedAgain() throws IOException {
            String review = inReview("a", "a.txt", "agent");
            String other = inReview("a", "b.txt", "agent");
            claim(review);

            assertEquals(List.of(other + " review"), returned());
            claim(other);
            assertEquals(List.of(review, other), stop(14).get("running"));
        }

        @Test
        void aDueReviewKeepsItsOutputsFromOthers() throws IOException {
            String same = task("a", "a.txt");
            String review = inReview("a", "a.txt", "agent");
            inReview("b", "a.txt", "agent");
            String free = task("b", "b.txt");

            assertEquals(List.of(review + " review", free), returned());
            assertEquals("ready", ok("show", same).get("state"));
        }

        @Test
        void aReviewWaitsForARunningTaskWithTheSameOutput() throws IOException {
            String same = task("b", "a.txt");
            String review = inReview("a", "a.txt", "agent");
            start(same);

            assertEquals(List.of(same), stop(14).get("running"));
            assertEquals(List.of(waiting(review, same, "its outputs overlap with those of the running " + same
                    + " of Group b")), stop(10, "--group", "a").get("waiting-for-human"));
        }

        @Test
        void anApprovalTakesNoOutputs() {
            String approval = awaitingApproval("a", "a.txt", "automatic");
            String same = task("a", "a.txt");
            assertEquals(List.of(approval + " approve", same), returned());
        }

        @Test
        void aDisabledGroupHasNone() throws IOException {
            inReview("a", null, "agent");
            ok("group", "disable", "a", "--revision", "1");

            var data = stop(10);
            assertEquals(List.of(), data.get("waiting-for-human"));
            assertEquals(1, ((List<?>) data.get("disabled-groups")).size());
        }

        @Test
        void theOtherFormatsKeepTheOrder() throws IOException {
            String task = task("a", "a.txt");
            String review = inReview("a", "b.txt", "agent");

            String md = ready(0, "--format", "md").stdout();
            assertTrue(md.contains("action") && md.indexOf(review) < md.indexOf(task), md);
            assertEquals(review + " " + task, ready(0, "--format", "print:{{.handle}}").stdout().strip()
                    .replaceAll("\\s+", " "));
            assertEquals(List.of("| " + review + " | in-review |", "| " + task + " | open      |"),
                    ready(0, "--format", "fields:handle,status").stdout().lines().skip(2).toList());
        }
    }

    @Nested
    class WithoutOutputs {

        @Test
        void isLeftOutBesideOthersAndReturnedAloneWhenItIsFirst() {
            String first = task("a", "a.txt");
            String alone = task("a", null);
            String last = task("b", "b.txt");
            assertEquals(List.of(first, last), returned());

            start(first);
            assertEquals(List.of(last), returned());
            as(HUMAN, "cancel", first, "--revision", revision(first));
            assertEquals(List.of(alone), returned());
        }

        @Test
        void keepsEveryOtherRunOutWhileItRuns() throws IOException {
            String review = inReview("a", "a.txt", "agent");
            String approval = awaitingApproval("a", "b.txt", "automatic");
            String alone = task("a", null);
            task("b", "c.txt");
            start(alone);

            assertEquals(List.of(approval + " approve"), returned());
            as(AGENT, "approve", approval, "--revision", revision(approval));
            assertEquals(List.of(alone), stop(14).get("running"));
            assertEquals("in-review", ok("show", review).get("status"));
        }

        @Test
        void waitsForADueAndForAClaimedReview() throws IOException {
            String review = inReview("a", "a.txt", "agent");
            String alone = task("a", null);

            assertEquals(List.of(review + " review"), returned());
            claim(review);
            assertEquals(List.of(review), stop(14).get("running"));
            ok("release", review, "--outcome", "aborted");
            as(HUMAN, "cancel", review, "--revision", revision(review));
            assertEquals(List.of(alone), returned());
        }

        @Test
        void isReturnedBesideAnApproval() {
            String alone = task("a", null);
            String approval = awaitingApproval("a", null, "automatic");
            assertEquals(List.of(approval + " approve", alone), returned());
        }

        @Test
        void itsPreflightAndItsReviewRunBesideOthers() throws IOException {
            String preflight = create("a", null);
            String review = inReview("a", null, "agent");
            String task = task("a", "a.txt");

            assertEquals(List.of(review + " review", preflight, task), returned());
            start(preflight);
            claim(review);
            assertEquals(List.of(task), returned());
        }

        /** Only its Execute Run may write what it does not declare. */
        @Test
        void itsQualityCheckRunsBesideOthers() {
            String check = task("a", null, "--review", "none", "--quality-check.template", "qc");
            start(check);
            assertEquals("quality-check", as(AGENT, "finish", check).get("stage"));
            String task = task("a", "a.txt");

            assertEquals(List.of(check, task), returned());
            start(task);
            assertEquals(List.of(check), returned());
            start(check);
            String other = task("b", "b.txt");
            assertEquals(List.of(other), returned());
        }

        @Test
        void nextStillHandsItOutBesideAnotherGroupsRun() {
            String running = task("a", "a.txt");
            String alone = task("b", null);
            start(running);

            assertEquals(alone, ok("next", "--group", "b").get("handle"));
            assertEquals("ready", ok("show", alone).get("state"));
        }
    }

    @Nested
    class OneGroup {

        @Test
        void returnsOnlyItsOwn() throws IOException {
            inReview("a", "a.txt", "agent");
            task("a", "b.txt");
            String task = task("b", "c.txt");
            String review = inReview("b", "d.txt", "agent");

            var group = ok("group", "show", "b");
            for (var ref : List.of("b", (String) group.get("handle"), (String) group.get("id"))) {
                assertEquals(List.of(review + " review", task), returned("--group", ref));
            }
            assertEquals(3, cli.run("at-task", "ready", "--group", "zzz").exit());
        }

        @Test
        void isDoneWhenNothingOfItIsLeft() {
            task("a", "a.txt");
            stop(11, "--group", "b");
        }

        @Test
        void isBusyOnlyWithItsOwn() {
            String running = task("a", "a.txt");
            String task = task("b", "b.txt");
            start(running);

            assertEquals(List.of(running), stop(14, "--group", "a").get("running"));
            assertEquals(List.of(task), returned("--group", "b"));
        }

        @Test
        void aBlockerOfAnotherGroupStopsIt() {
            String blocked = task("a", "a.txt");
            task("b", "b.txt");
            start(blocked);
            as(AGENT, "blocker", "add", blocked, "--question", "Which?");

            var entry = (Map<?, ?>) ((List<?>) stop(10, "--group", "b").get("waiting-for-human")).get(0);
            assertEquals(blocked, entry.get("task"));
            assertEquals("blocked", entry.get("kind"));
        }

        @Test
        void aTaskWithoutOutputsWaitsForAnotherGroupsRun() {
            String running = task("a", "a.txt");
            String alone = task("b", null);
            start(running);

            assertEquals(List.of(waiting(alone, running, "it declares no outputs and runs alone, not beside the "
                    + "running " + running + " of Group a")), stop(10, "--group", "b").get("waiting-for-human"));
        }

        @Test
        void itsReviewsAndTasksWaitForAnotherGroupsTaskWithoutOutputs() throws IOException {
            String review = inReview("b", "a.txt", "agent");
            String task = task("b", "b.txt");
            String alone = task("a", null);
            start(alone);

            String reason = "it cannot run beside one that declares no outputs, the running " + alone + " of Group a";
            assertEquals(List.of(waiting(review, alone, reason), waiting(task, alone, reason)),
                    stop(10, "--group", "b").get("waiting-for-human"));
        }

        @Test
        void onlyItsLoopsAreExpandedAlsoWhileAReviewIsDue() throws IOException {
            String review = inReview("b", "a.txt", "agent");
            for (var group : List.of("a", "b")) {
                String set = (String) ok("create", "--body", "{\"type\": \"set\", \"title\": \"S\", \"group\": \""
                        + group + "\", \"generator\": {\"list\": [\"" + group + "\"]}}").get("handle");
                ok("create", "--body", "{\"type\": \"loop\", \"title\": \"L\", \"group\": \"" + group
                        + "\", \"for-each\": {\"set\": \"" + set + "\", \"as\": \"i\"}, \"do\": [{\"title\": \"One\"}]}");
            }

            var returned = returned("--group", "b");
            assertEquals(2, returned.size(), returned.toString());
            assertEquals(review + " review", returned.get(0));
            assertFalse(ok("show", "L-0002").get("status").equals("open"));
            assertEquals("open", ok("show", "L-0001").get("status"));
        }
    }
}
