package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.Bash;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** {@code next --group}, and the approvals and reviews {@code next} hands to an Agent. */
class NextForAGroupCliTest {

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

    private static String[] with(List<String> first, String... more) {
        var all = new ArrayList<>(first);
        all.addAll(List.of(more));
        return all.toArray(String[]::new);
    }

    /** A Task without a Preflight; its Handle. */
    private String task(String group, String... more) {
        return handle(ok(with(List.of("create", "--title", "In " + group, "--group", group, "--no-preflight"), more)));
    }

    private String entry(String body) {
        return handle(ok("create", "--body", body.replace('\'', '"')));
    }

    private static String handle(Map<String, Object> shown) {
        return (String) shown.get("handle");
    }

    private String revision(String task) {
        return String.valueOf(ok("show", task).get("revision"));
    }

    private void start(String task) {
        as(AGENT, "start", task, "--revision", revision(task));
    }

    private void finish(String task) {
        start(task);
        as(AGENT, "finish", task);
    }

    private void mode(String ref, String mode) {
        // A Group, given by its key, is unchanged since its creation.
        ok("workmode", ref, mode, "--revision", ref.startsWith("T-") ? revision(ref) : "1");
    }

    private String inReview(String group, String... more) {
        String task = task(group, List.of(more).contains("--review") ? more
                : with(List.of("--review", "human"), more));
        finish(task);
        assertEquals("in-review", ok("show", task).get("status"));
        return task;
    }

    private String awaitingApproval(String group, String... more) {
        String task = handle(ok(with(List.of("create", "--title", "In " + group, "--group", group), more)));
        start(task);
        as(AGENT, "refine", task, "--revision", revision(task), "--description", "Refined.");
        as(AGENT, "finish", task);
        assertEquals("awaiting-approval", ok("show", task).get("status"));
        return task;
    }

    private Map<String, Object> next(String... more) {
        return as(AGENT, with(List.of("next"), more));
    }

    private Map<?, ?> stop(int exit, String... more) {
        var run = cli.run("at-task", with(List.of("next"), more));
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        return (Map<?, ?>) run.jsonObject().get("data");
    }

    private static List<Map<?, ?>> waiting(Map<?, ?> data) {
        return ((List<?>) data.get("waiting-for-human")).stream().<Map<?, ?>>map(e -> (Map<?, ?>) e).toList();
    }

    private void handsOut(String task, String action, String... more) {
        var shown = next(more);
        assertEquals(task, shown.get("handle"));
        assertEquals(action, shown.get("action"));
    }

    private void leavesToTheHuman(String task, String kind) {
        var entry = waiting(stop(10)).get(0);
        assertEquals(task, entry.get("task"));
        assertEquals(kind, entry.get("kind"));
    }

    @Nested
    class OneGroup {

        @Test
        void itsReadyTaskIsHandedOutBehindAnEarlierGroupsByKeyHandleAndId() {
            String first = task("a");
            String task = task("b");
            var group = ok("group", "show", "b");

            assertEquals(first, handle(next()));
            for (var ref : List.of("b", handle(group), (String) group.get("id"))) {
                var shown = next("--group", ref);
                assertEquals(task, handle(shown));
                assertFalse(shown.containsKey("action"));
            }
            assertEquals("in-progress", next("--group", "b", "--claim").get("status"));
        }

        @Test
        void anUnknownGroupIsAnError() {
            assertEquals(3, cli.run("at-task", "next", "--group", "zzz").exit());
        }

        @Test
        void nothingLeftOfItIsDone() {
            task("a");
            stop(11, "--group", "b");
        }

        @Test
        void onlyItsOwnRunningTaskMakesItBusy() {
            String running = task("a");
            String task = task("b");
            start(running);

            stop(14);
            assertEquals(List.of(running), stop(14, "--group", "a").get("running"));
            assertEquals(task, handle(next("--group", "b")));
        }

        @Test
        void aBlockerInAnotherGroupStopsIt() {
            String blocked = task("a");
            task("b");
            start(blocked);
            as(AGENT, "blocker", "add", blocked, "--question", "Which?");

            var entry = waiting(stop(10, "--group", "b")).get(0);
            assertEquals(blocked, entry.get("task"));
            assertEquals("blocked", entry.get("kind"));
        }

        @Test
        void onlyWhatWaitsOfItIsListed() {
            inReview("a");
            String task = inReview("b");

            var waiting = waiting(stop(10, "--group", "b"));
            assertEquals(1, waiting.size());
            assertEquals(task, waiting.get(0).get("task"));
        }

        @Test
        void onlyItselfIsNamedAsDisabled() {
            task("a");
            task("b");
            for (var group : List.of("a", "b")) {
                ok("group", "disable", group, "--revision", "1");
            }

            var data = stop(10, "--group", "b");
            assertEquals(List.of(), data.get("waiting-for-human"));
            assertEquals(List.of(handle(ok("group", "show", "b"))), data.get("disabled-groups"));
        }

        @Test
        void aDependencyOutsideIsNamedAndOneInsideIsNot() {
            String outside = inReview("a");
            String task = task("b", "--depends-on", outside);
            task("b", "--depends-on", task);

            assertEquals(List.of(Map.of("task", task, "kind", "waiting", "waits-for", List.of(outside), "reason",
                    "waits for " + outside + " of Group a, which is in-review")), waiting(stop(10, "--group", "b")));
            assertEquals(1, waiting(stop(10)).size(), "without --group only the review waits for the human");
        }

        @Test
        void aLoopOutsideAnInputReadsIsNamed() {
            entry("{'type': 'set', 'title': 'S', 'group': 'a', 'generator': {'list': ['x']}}");
            String loop = entry("{'type': 'loop', 'title': 'L', 'group': 'a', 'for-each': {'set': 'S-0001', "
                    + "'as': 'i'}, 'do': [{'title': 'One'}]}");
            String reduce = task("b", "--body", "{\"inputs\": [{\"from\": \"" + loop + "\", \"outputs\": \"all\"}]}");
            String set = entry("{'type': 'set', 'title': 'R', 'group': 'b', 'generator': {'outputs-of': '" + loop
                    + "'}, 'mode': 'positional'}");

            var waiting = waiting(stop(10, "--group", "b"));
            assertEquals(List.of(reduce, set), waiting.stream().map(e -> e.get("task")).toList());
            waiting.forEach(e -> assertEquals(List.of(loop), e.get("waits-for")));
            assertEquals("open", ok("show", loop).get("status"), "a Loop of another Group is not expanded");
        }

        @Test
        void aSetOutsideThatIsNotProducedIsNamed() {
            String set = entry("{'type': 'set', 'title': 'S', 'group': 'a', 'generator': {'list': ['x']}}");
            String loop = entry("{'type': 'loop', 'title': 'L', 'group': 'b', 'for-each': {'set': '" + set
                    + "', 'as': 'i'}, 'do': [{'title': 'One'}]}");

            var entry = waiting(stop(10, "--group", "b")).get(0);
            assertEquals(loop, entry.get("task"));
            assertEquals(List.of(set), entry.get("waits-for"));
            assertEquals("open", ok("show", set).get("status"));
        }

        @Test
        void aRunningTaskOutsideWithTheSameOutputIsNamed() {
            String output = "{\"outputs\": [{\"path\": \"out.txt\"}]}";
            String running = task("a", "--body", output);
            String task = task("b", "--body", output);
            start(running);

            assertEquals(List.of(Map.of("task", task, "kind", "waiting", "waits-for", List.of(running), "reason",
                    "its outputs overlap with those of the running " + running + " of Group a")),
                    waiting(stop(10, "--group", "b")));
        }

        @Test
        void itsSetsAndLoopsAreExpandedBehindAnotherGroupsReadyTask() {
            task("a");
            entry("{'type': 'set', 'title': 'S', 'group': 'b', 'generator': {'list': ['x']}}");
            entry("{'type': 'loop', 'title': 'L', 'group': 'b', 'for-each': {'set': 'S-0001', 'as': 'i'}, "
                    + "'do': [{'title': 'One'}]}");

            var shown = next("--group", "b");
            assertEquals("One", shown.get("title"));
            assertEquals("b", shown.get("group"));
        }

        @Test
        void aFailingGeneratorOfAnotherGroupDoesNotStopIt() {
            Bash.required();
            entry("{'type': 'set', 'title': 'S', 'group': 'a', 'generator': {'command': 'exit 3'}}");
            String task = task("b");

            stop(10);
            assertEquals(task, handle(next("--group", "b")));
        }
    }

    @Nested
    class AgentSteps {

        @ParameterizedTest
        @ValueSource(strings = {"supported", "automatic"})
        void withoutTheHumanBothAreHandedOutBeforeAReadyTaskAndClaimStartsNothing(String mode) {
            task("a");
            String reviewed = inReview("a");
            String approved = awaitingApproval("b");
            mode(reviewed, mode);
            mode("b", mode);

            handsOut(reviewed, "review");
            handsOut(approved, "approve", "--group", "b");
            var claimed = next("--group", "b", "--claim", "--run", "RUN-0001");
            assertEquals("approve", claimed.get("action"));
            assertEquals("awaiting-approval", claimed.get("status"));
            assertFalse(claimed.containsKey("run"));
            as(AGENT, "approve", approved, "--revision", revision(approved));
            handsOut(approved, null, "--group", "b");
        }

        @Test
        void withTheHumanBothAreTheirs() {
            String approval = awaitingApproval("a");
            leavesToTheHuman(approval, "awaiting-approval");
            ok("cancel", approval, "--revision", revision(approval));
            leavesToTheHuman(inReview("a"), "in-review");
        }

        @ParameterizedTest
        @CsvSource({"supported,group-detail", "supported,group-review", "supported,group-close", "automatic,roadmap"})
        void aSpecialTaskKeepsTheHuman(String mode, String type) {
            String task = inReview("a", "--task-type", type);
            mode("a", mode);
            leavesToTheHuman(task, "in-review");
            ok("cancel", task, "--revision", revision(task));
            leavesToTheHuman(awaitingApproval("a", "--task-type", type), "awaiting-approval");
        }

        @Test
        void aStoredAgentReviewIsAnAgentsWithTheHumanToo() {
            handsOut(inReview("a", "--review", "agent"), "review");
        }

        @Test
        void agentAndHumanIsAnAgentsUntilOneApproved() {
            String task = inReview("a", "--review", "agent+human");
            handsOut(task, "review");

            var doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
            doc.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:reviewer");
            var report = doc.run("at-review", "create", "--task", task, "--verdict", "approved").jsonObject();
            assertEquals(0, doc.run("at-review", "submit", handle(report), "--revision", "1").exit());

            leavesToTheHuman(task, "in-review");
            mode(task, "automatic");
            handsOut(task, "review");
        }

        @Test
        void aRunningTaskAndABlockerComeFirst() {
            String task = inReview("a", "--review", "agent");
            String running = task("b");
            start(running);
            stop(14);
            handsOut(task, "review", "--group", "a");
            as(AGENT, "blocker", "add", running, "--question", "Which?");
            assertEquals("blocked", waiting(stop(10)).get(0).get("kind"));
        }

        @Test
        void aPendingQualityCheckComesBeforeTheReview() throws IOException {
            String task = task("a", "--review", "agent", "--quality-check.template", "qc");
            finish(task);
            start(task);
            Files.writeString(Files.createDirectories(ws.resolve("docs/finding")).resolve("FINDING-0001.md"), """
                    ---
                    id: FINDING-01JDXK3R5Q8MZ7T2V9W4C6B0Q1
                    handle: FINDING-0001
                    type: finding
                    title: Quality check
                    status: draft
                    revision: 1
                    created: '2026-11-10T09:00:00Z'
                    updated: '2026-11-10T09:00:00Z'
                    author: agent:reviewer
                    refs:
                    - {id: T-0001, rel: derives-from}
                    kind: quality-check
                    items: []
                    ---
                    Body.
                    """);
            as(AGENT, "finish", task);
            handsOut(task, "review");
            ok("quality-check", task, "--revision", revision(task));

            var shown = next();
            assertEquals("quality-check", shown.get("stage"));
            assertFalse(shown.containsKey("action"));
        }

        @Test
        void aDisabledGroupHandsOutNone() {
            inReview("a", "--review", "agent");
            ok("group", "disable", "a", "--revision", "1");

            var data = stop(10);
            assertEquals(List.of(), data.get("waiting-for-human"));
            assertEquals(List.of(handle(ok("group", "show", "a"))), data.get("disabled-groups"));
        }

        @Test
        void readyStillListsThemAsWaiting() {
            String task = inReview("a", "--review", "agent");
            var run = cli.run("at-task", "ready");
            assertEquals(10, run.exit());
            assertTrue(run.stdout().contains(task), run.stdout());
        }

        @Test
        void theMarkdownShowsTheAction() {
            inReview("a", "--review", "agent");
            assertTrue(cli.run("at-task", "next", "--format", "md").stdout().contains("action"));
        }
    }
}
