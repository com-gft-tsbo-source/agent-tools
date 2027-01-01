package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tickets that amend what a Task builds on (Open tickets that amend a Task's inputs, Amending tickets in the Preflight
 * Pin): the triage of undecided ones, and the resolved ones in the Preflight Pin; with a real roadmap store.
 */
class TicketTriageCliTest {

    private static final String AGENT = "agent:coder";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private CliHarness roadmap;
    /** A resolved ticket, which the Tasks build on. */
    private String base;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        var doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        roadmap = new CliHarness(new RoadmapModule(), ws, dir.resolve("home"));
        for (var h : List.of(cli, doc, roadmap)) {
            h.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        }
        roadmap("create", "--title", "Roadmap", "--destination", "Done");
        base = ticket("Which parser");
        resolve(base);
    }

    // --- the Tools

    private Map<String, Object> ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> roadmap(String... args) {
        return ok(roadmap, "at-roadmap", args);
    }

    private Map<String, Object> task(String... args) {
        return ok(cli, "at-task", args);
    }

    private CliHarness.Run refused(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private static String[] with(List<String> first, String... more) {
        var all = new ArrayList<>(first);
        all.addAll(List.of(more));
        return all.toArray(String[]::new);
    }

    // --- tickets

    private String ticket(String title, String... more) {
        var declared = Stream.of(more).anyMatch(a -> a.startsWith("amends=")) ? more
                : with(List.of("--amends-none"), more);
        return (String) roadmap(with(List.of("ticket", "create", "--map", "MAP-0001", "--kind", "grilling", "--title",
                title, "--question", "Which one?"), declared)).get("handle");
    }

    private String amending(String title, String amended, String... more) {
        return ticket(title, with(List.of("--ref", "amends=" + amended), more));
    }

    private String ticketRevision(String ticket) {
        return String.valueOf(((Map<?, ?>) roadmap("ticket", "show", ticket).get("frontmatter")).get("revision"));
    }

    private void claim(String ticket) {
        roadmap("claim", ticket, "--revision", ticketRevision(ticket));
    }

    private void resolve(String ticket, String... more) {
        claim(ticket);
        roadmap(with(List.of("ticket", "resolve", ticket, "--revision", ticketRevision(ticket), "--resolution",
                "This one.", "--gist", "This one."), more));
    }

    // --- Tasks

    private static String input(String... tickets) {
        return "[" + String.join(", ", List.of(tickets).stream()
                .map(t -> "{\"glob\": \"roadmap/ticket/" + t + "-*.md\"}").toList()) + "]";
    }

    /** A Task without a Preflight that has the tickets as inputs; its Handle. */
    private String build(String title, String... tickets) {
        return (String) task("create", "--no-preflight", "--body", "{\"title\": \"" + title + "\", \"inputs\": "
                + input(tickets) + "}").get("handle");
    }

    private String plain(String title, String... more) {
        return (String) task(with(List.of("create", "--no-preflight", "--title", title), more)).get("handle");
    }

    private String revision(String task) {
        return String.valueOf(task("show", task).get("revision"));
    }

    private Map<String, Object> start(String task, String... more) {
        return task(with(List.of("start", task, "--revision", revision(task)), more));
    }

    private void blocked(String task) {
        refused(5, "start", task, "--revision", revision(task));
    }

    private String next(String... more) {
        return (String) task(with(List.of("next"), more)).get("handle");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> waiting(String... args) {
        var events = refused(10, args).events();
        assertEquals(1, events.size());
        return (List<Map<String, Object>>) ((Map<String, Object>) events.get(0).get("data")).get("waiting-for-human");
    }

    private static Map<String, Object> entry(String ticket, String title, String amended, String... tasks) {
        return Map.of("kind", "triage", "ticket", ticket, "title", title, "ticket-status", "open", "amends",
                List.of(amended), "tasks", List.of(tasks), "reason", "amends " + amended + ", on which "
                        + String.join(", ", tasks) + (tasks.length == 1 ? " builds" : " build")
                        + ": triage whether to wait for it, or decide it");
    }

    private void waits(String ticket, String... tasks) {
        triage(ticket, "--waits", tasks);
    }

    private void doesNotWait(String ticket, String... tasks) {
        triage(ticket, "--not-waiting", tasks);
    }

    private void triage(String ticket, String flag, String... tasks) {
        var args = new ArrayList<>(List.of("triage", ticket, "--reason", "Settled."));
        for (var t : tasks) {
            args.addAll(List.of(flag, t));
        }
        task(args.toArray(String[]::new));
    }

    @Nested
    class Gate {

        @Test
        void anOpenTicketAmendingAnInputHoldsTheTaskAndTheOnesAfterIt() {
            var first = build("Build", base);
            plain("Docs");
            var open = amending("Another parser", base);

            assertEquals(List.of(entry(open, "Another parser", base, first)), waiting("next"));
            assertEquals(List.of(open + " (open) amends " + base + ", which it builds on, and is not triaged."),
                    refused(5, "start", first, "--revision", "1").problem().get("reasons"));
            assertEquals(List.of(Map.of("ticket", open, "status", "open", "amends", List.of(base), "answer", "open")),
                    task("show", first).get("triage"));
        }

        @Test
        void aClaimedOneDoesToo() {
            var first = build("Build", base);
            claim(amending("Another parser", base));

            assertEquals("claimed", waiting("next").getFirst().get("ticket-status"));
            blocked(first);
        }

        @Test
        void soDoesOneAmendingATicketTheDescriptionNames() {
            var first = plain("Build", "--description", "As [the parser](../x/" + base + ") says.");
            var open = amending("Another parser", base);

            assertEquals(List.of(entry(open, "Another parser", base, first)), waiting("next"));
        }

        @Test
        void aChainADetailsRefAndATicketOfTheGroupDescriptionDoNot() {
            task("group", "create", "--key", "a", "--title", "A", "--description", "See " + base + ".");
            var middle = amending("Middle", base);
            resolve(middle);
            amending("Chain", middle);
            var inGroup = plain("In the Group", "--group", "a");
            var built = build("Build", base);
            assertEquals(built, next());
            roadmap("ticket", "create", "--map", "MAP-0001", "--kind", "detail", "--title", "Detail", "--question",
                    "How?", "--tasks", inGroup, "--ref", "details=" + base);

            start(inGroup);
            start(built);
        }

        @Test
        void oneEntryPerTicketNamesAllTasksNotDoneInEveryGroup() {
            task("group", "create", "--key", "a", "--title", "A");
            task("group", "create", "--key", "b", "--title", "B");
            var first = plain("One", "--group", "a", "--description", base);
            var second = plain("Two", "--group", "b", "--description", base);
            start(second);
            var open = amending("Another parser", base);
            var other = amending("A third parser", base);

            assertEquals(List.of(entry(open, "Another parser", base, first, second),
                    entry(other, "A third parser", base, first, second)), waiting("next", "--group", "a"));
        }

        @Test
        void aTaskThatWaitsForSomethingElseTooIsPassedOver() {
            var waiting = plain("First");
            task("update", waiting, "--revision", "1", "--awaits", ticket("Unrelated"));
            var held = plain("Build", "--description", base, "--depends-on", waiting);
            var free = plain("Docs");
            amending("Another parser", base);

            assertEquals(free, next());
            blocked(held);
        }

        @Test
        void oneThatWaitsForTheTicketAnywayNeedsNoTriage() {
            var open = amending("Another parser", base);
            var awaiting = plain("Awaiting", "--description", base);
            task("update", awaiting, "--revision", "1", "--awaits", open);
            build("Reading", base, open);
            var free = plain("Docs");

            assertEquals(free, next());
        }

        @ParameterizedTest
        @ValueSource(strings = {"co-work", "supported", "automatic"})
        void itHoldsInEveryInteractionMode(String mode) {
            var first = build("Build", base);
            amending("Another parser", base);
            task("workmode", first, mode, "--revision", "1");

            assertEquals(List.of(first), waiting("next").getFirst().get("tasks"));
        }

        @Test
        void anAgentsApprovalComesBeforeTheStop() {
            var built = build("Build", base);
            var refined = (String) task("create", "--title", "Refined").get("handle");
            start(refined);
            task("refine", refined, "--revision", revision(refined), "--description", "Refined.");
            task("finish", refined);
            task("workmode", refined, "automatic", "--revision", revision(refined));
            amending("Another parser", base);

            assertEquals("approve", task("next").get("action"));
            task("approve", refined, "--revision", revision(refined));
            assertEquals(List.of(built), waiting("next").getFirst().get("tasks"));
        }

        @Test
        void readyEndsBeforeTheFirstOneAndStopsWhenItIsTheFirst() {
            var free = writing("Docs", "a.md");
            var held = build("Build", base);
            writing("Later", "b.md");
            var open = amending("Another parser", base);

            assertEquals(List.of(free), ((List<?>) cli.run("at-task", "ready").json()).stream()
                    .map(t -> ((Map<?, ?>) t).get("handle")).toList());
            task("cancel", free, "--revision", "1");
            assertEquals(List.of(entry(open, "Another parser", base, held)), waiting("ready"));
        }

        private String writing(String title, String path) {
            return (String) task("create", "--no-preflight", "--body", "{\"title\": \"" + title
                    + "\", \"outputs\": [{\"path\": \"" + path + "\"}]}").get("handle");
        }

        @Test
        void aDecidedTicketHoldsNothing() {
            build("Build", base);
            resolve(amending("Another parser", base));
            roadmap("ticket", "withdraw", amending("A third", base), "--revision", "1", "--reason", "Obsolete.");

            start("T-0001");
        }
    }

    @Nested
    class Answers {

        @Test
        void severalTasksInOneCallGoEachTheirWay() {
            var one = build("One", base);
            var two = build("Two", base);
            var three = build("Three", base);
            var open = amending("Another parser", base);

            var answer = task("triage", open, "--waits", one, "--waits", two, "--not-waiting", three, "--reason",
                    "Three reads only the grammar.");

            assertEquals(List.of("waits", "waits", "does not wait"), ((List<?>) answer.get("tasks")).stream()
                    .map(t -> ((Map<?, ?>) t).get("answer")).toList());
            assertEquals(three, next());
            assertEquals(List.of(Map.of("ticket", open, "status", "open", "decided", false)),
                    task("show", one).get("awaits"));
            assertEquals(List.of(Map.of("ticket", open, "status", "open", "amends", List.of(base), "answer",
                    "does not wait", "reason", "Three reads only the grammar.")), task("show", three).get("triage"));
            start(three);
        }

        @Test
        void anAgentMayOnlyLetTasksWait() {
            var one = build("One", base);
            var two = build("Two", base);
            var open = amending("Another parser", base);
            cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", AGENT);

            refused(5, "triage", open, "--waits", one, "--not-waiting", two, "--reason", "No.");
            assertEquals("1", revision(one));
            task("triage", open, "--waits", one, "--waits", two);
            assertEquals("2", revision(two));
        }

        @Test
        void theReasonIsRequiredOnlyForNotWaiting() {
            var one = build("One", base);
            var open = amending("Another parser", base);

            refused(2, "triage", open, "--not-waiting", one);
            refused(2, "triage", open);
            refused(2, "triage", open, "--not-waiting", one, "--waits", one, "--reason", "Both.");
            task("triage", open, "--waits", one);
        }

        @Test
        void aLaterAnswerReplacesTheEarlierOne() {
            var one = build("One", base);
            var open = amending("Another parser", base);

            doesNotWait(open, one);
            waits(open, one);
            assertFalse(task("show", one).containsKey("not-waiting"));
            blocked(one);
            doesNotWait(open, one);
            assertFalse(task("show", one).containsKey("awaits"));
            String written = revision(one);
            doesNotWait(open, one);
            assertEquals(written, revision(one), "the same answer writes nothing");
            start(one);
        }

        @Test
        void aRunningTaskIsTriagedToo() {
            var one = build("One", base);
            start(one);
            var open = amending("Another parser", base);

            waits(open, one);

            assertEquals("in-progress", task("show", one).get("status"));
            task("finish", one);
        }

        @Test
        void aDecidedTicketAndAnUnaffectedOrDoneTaskAreRefusedWithNothingWritten() {
            var one = build("One", base);
            var other = plain("Other");
            var done = build("Done", base);
            start(done);
            task("finish", done);
            var open = amending("Another parser", base);

            var problem = refused(5, "triage", open, "--waits", one, "--waits", other, "--waits", done).problem();

            assertEquals(List.of(open + " amends nothing " + other + " builds on.", done + " is done."),
                    problem.get("reasons"));
            assertEquals("1", revision(one));
            resolve(open);
            refused(5, "triage", open, "--waits", one);
            refused(3, "triage", "TICKET-0099", "--waits", one);
        }

        @Test
        void neitherAnswerCausesAPreflight() {
            var open = amending("Another parser", base);
            var one = preflighted("Build", base);
            doesNotWait(open, one);
            assertEquals("execute", start(one).get("stage"));
            task("release", one, "--outcome", "aborted");

            waits(open, one);
            assertEquals("open", task("show", one).get("status"));
            doesNotWait(open, one);
            assertEquals("execute", start(one).get("stage"));
        }
    }

    @Nested
    class AskedAgain {

        private String one;
        private String open;

        @BeforeEach
        void answered() {
            one = build("One", base);
            open = amending("Another parser", base);
            doesNotWait(open, one);
        }

        private void update(String... change) {
            roadmap(with(List.of("ticket", "update", open, "--revision", ticketRevision(open)), change));
        }

        @Test
        void afterANewQuestion() {
            update("--question", "Another one?");
            blocked(one);
        }

        @Test
        void afterAnotherAmendsRef() {
            var second = ticket("Which lexer");
            update("--ref", "amends=" + base, "--ref", "amends=" + second);
            blocked(one);
        }

        @Test
        void afterAnotherInputTheTicketAmends() {
            var second = ticket("Which lexer");
            resolve(second);
            update("--ref", "amends=" + base, "--ref", "amends=" + second);
            doesNotWait(open, one);
            task("update", one, "--revision", revision(one), "--body", "{\"inputs\": " + input(base, second) + "}");
            blocked(one);
        }

        @Test
        void notAfterAClaimALogLineATitleOrABlocker() {
            roadmap("log", open, "--message", "Thinking.");
            update("--title", "Yet another parser");
            update("--blocked-by", ticket("Before it"));
            update("--blocked-by", "");
            claim(open);
            start(one);
        }

        @Test
        void neverOnceItWaits() {
            waits(open, one);
            update("--question", "Another one?");
            var free = plain("Docs");

            assertEquals(free, next());
        }
    }

    @Nested
    class Affected {

        @Test
        void everyTaskIsListedDoneOnesIncludedWithItsAnswer() {
            var done = build("Done", base);
            start(done);
            task("finish", done);
            var open = amending("Another parser", base);
            var waiting = build("Waiting", base);
            var untriaged = build("Untriaged", base);
            plain("Other");
            waits(open, waiting);

            var affected = task("affected", open);

            assertEquals(List.of(base), affected.get("amends"));
            var tasks = (List<?>) affected.get("tasks");
            assertEquals(List.of(done + " done null", waiting + " open waits", untriaged + " open open"),
                    tasks.stream().map(t -> (Map<?, ?>) t)
                            .map(t -> t.get("task") + " " + t.get("status") + " " + t.get("answer")).toList());
            assertEquals(List.of(base), ((Map<?, ?>) tasks.getFirst()).get("amends"));
            assertEquals(List.of(), task("affected", base).get("tasks"));
            var md = cli.run("at-task", "affected", open, "--format", "md");
            assertTrue(md.stdout().contains(untriaged), md.stdout());
        }
    }

    /** A Task with a Preflight, through its Preflight Run without a change; its Handle. */
    private String preflighted(String title, String... tickets) {
        var handle = (String) task("create", "--body", "{\"title\": \"" + title + "\", \"preflight\": {}, \"inputs\": "
                + input(tickets) + "}").get("handle");
        if (task("show", handle).containsKey("triage")) {
            doesNotWait((String) ((Map<?, ?>) ((List<?>) task("show", handle).get("triage")).getFirst()).get("ticket"),
                    handle);
        }
        start(handle);
        task("finish", handle);
        return handle;
    }

    @Nested
    class Pin {

        private Object stale(String task) {
            return refused(4, "start", task, "--revision", revision(task)).problem().get("stale");
        }

        /** The Pins on the {@code amended-by} refs. */
        private Map<String, Object> amendedBy(String task) {
            var pins = new LinkedHashMap<String, Object>();
            for (var raw : (List<?>) task("show", task).get("refs")) {
                var ref = (Map<?, ?>) raw;
                if ("amended-by".equals(ref.get("rel"))) {
                    pins.put((String) ref.get("handle"),
                            ((Map<?, ?>) ((Map<?, ?>) ref.get("pins")).get("preflight")).get("revision"));
                }
            }
            return pins;
        }

        private String policy(String task) {
            return String.valueOf(((Map<?, ?>) task("show", task).get("preflight-validation")).get("policy"));
        }

        /** Gives the Pin the older policy, which holds no amending tickets. */
        private void olderPolicy(String task) throws IOException {
            Path file = ws.resolve(String.valueOf(task("show", task).get("path")));
            Files.writeString(file, Files.readString(file).replace("policy: v3", "policy: v2"));
        }

        @Test
        void finishPinsTheResolvedOnesAndAResolutionMakesItStale() {
            var known = amending("Known", base);
            resolve(known);
            var open = amending("Another parser", base);
            var one = preflighted("Build", base);
            assertEquals(Map.of(known, 3L), amendedBy(one));
            assertEquals("v3", policy(one));

            resolve(open);

            assertEquals(List.of("amending ticket " + open + " (resolved)"), stale(one));
            start(one);
            task("finish", one);
            assertEquals(Map.of(known, 3L, open, 3L), amendedBy(one));
            assertEquals("execute", start(one).get("stage"));
        }

        @Test
        void oneCreatedAndResolvedInOneGoCountsForNext() {
            var one = preflighted("Build", base);
            var open = amending("Another parser", base);
            resolve(open);

            var handed = task("next");

            assertEquals(one, handed.get("handle"));
            assertEquals(List.of("amending ticket " + open + " (resolved)"), handed.get("stale"));
            assertEquals("draft", handed.get("status"));
        }

        @Test
        void notOneOfItsOwnRunNorAWithdrawnOrRuledOutOne() {
            var one = preflighted("Build", base);
            start(one, "--run", "RUN-0001");
            resolve(amending("Own", base, "--run", "RUN-0001"), "--run", "RUN-0001");
            task("release", one, "--outcome", "aborted");
            roadmap("ticket", "withdraw", amending("Withdrawn", base), "--revision", "1", "--reason", "Obsolete.");
            roadmap("rule-out", amending("Ruled out", base), "--revision", "1", "--reason", "Not needed.");

            assertEquals("execute", start(one).get("stage"));
        }

        @Test
        void notOneThePinHoldsAsAnInputOrAwaited() {
            var input = amending("Input", base);
            resolve(input);
            var awaited = amending("Awaited", base);
            var one = (String) task("create", "--body", "{\"title\": \"Build\", \"preflight\": {}, \"inputs\": "
                    + input(base, input) + "}").get("handle");
            task("update", one, "--revision", "1", "--awaits", awaited);
            resolve(awaited);
            start(one);
            task("finish", one);

            assertEquals("execute", start(one).get("stage"));
        }

        @Test
        void underAnOlderPolicyOnlyOneResolvedAfterThePreflight() throws IOException {
            resolve(amending("Before", base));
            cli.at(CliHarness.NOW.plusSeconds(60));
            var one = preflighted("Build", base);
            olderPolicy(one);
            assertEquals("execute", start(one).get("stage"));
            task("release", one, "--outcome", "aborted");

            var after = amending("After", base);
            roadmap.at(CliHarness.NOW.plusSeconds(120));
            resolve(after);
            assertEquals(List.of("amending ticket " + after + " (resolved)"), stale(one));
        }
    }

    @Nested
    class Running {

        @Test
        void finishNamesWhatCameUpAndNothingInterrupts() {
            var one = (String) task("create", "--no-preflight", "--body", "{\"title\": \"Build\", \"review\": "
                    + "\"human\", \"inputs\": " + input(base) + "}").get("handle");
            resolve(amending("Before", base));
            start(one);
            var open = amending("Open", base);
            var resolved = amending("Resolved", base);
            resolve(resolved);

            task("finish", one, "--summary", "Built.");

            var history = String.valueOf(task("show", one).get("history"));
            assertEquals("in-review", task("show", one).get("status"));
            assertTrue(history.contains("inputs changed since the start: amending ticket " + open
                    + " (open), amending ticket " + resolved + " (resolved)"), history);
        }

        @Test
        void notOneItsOwnRunOpenedOrResolved() {
            var one = build("Build", base);
            start(one, "--run", "RUN-0001");
            amending("Open", base, "--run", "RUN-0001");
            resolve(amending("Resolved", base, "--run", "RUN-0001"), "--run", "RUN-0001");

            task("finish", one);

            assertFalse(String.valueOf(task("show", one).get("history")).contains("changed since"));
        }
    }
}
