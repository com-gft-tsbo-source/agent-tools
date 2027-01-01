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
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Ticket waits (Enforcing Preflight and ticket waits in at-task items 8 and 9, An uninterrupted Task List item 8,
 * Detailing P3 items 4, 7 and 8): a Task waits on its own while a ticket that concerns it is unresolved, and the
 * two-phase stop; with a real roadmap store.
 */
class TicketWaitsCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private CliHarness roadmap;
    private String ticket;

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
        ok(roadmap, "at-roadmap", "create", "--title", "Roadmap", "--destination", "Done");
        ticket = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind", "grilling",
                "--title", "Which parser", "--question", "Which one?", "--amends-none").get("handle");
    }

    private Map<String, Object> ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> task(String... args) {
        return ok(cli, "at-task", args);
    }

    private CliHarness.Run refused(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private String revision(String handle) {
        return String.valueOf(task("show", handle).get("revision"));
    }

    private String ticketRevision() {
        return String.valueOf(((Map<?, ?>) ok(roadmap, "at-roadmap", "ticket", "show", ticket).get("frontmatter"))
                .get("revision"));
    }

    private String ticketId() {
        return String.valueOf(((Map<?, ?>) ok(roadmap, "at-roadmap", "ticket", "show", ticket).get("frontmatter"))
                .get("id"));
    }

    /** Claims and resolves the ticket: r1 → r3 when it was open. */
    private void resolveTicket() {
        if (!"claimed".equals(((Map<?, ?>) ok(roadmap, "at-roadmap", "ticket", "show", ticket).get("frontmatter"))
                .get("status"))) {
            ok(roadmap, "at-roadmap", "claim", ticket, "--revision", ticketRevision());
        }
        ok(roadmap, "at-roadmap", "ticket", "resolve", ticket, "--revision", ticketRevision(), "--resolution",
                "This one.", "--gist", "This one.");
    }

    /** The reasons a refused {@code start} gives. */
    private List<?> startRefused(String handle) {
        return (List<?>) refused(5, "start", handle, "--revision", revision(handle)).problem().get("reasons");
    }

    /** The data of a stop with exit 10. */
    private Map<?, ?> waiting(String... args) {
        var events = refused(10, args).events();
        assertEquals(1, events.size());
        assertEquals("stopped", events.get(0).get("event"));
        return (Map<?, ?>) events.get(0).get("data");
    }

    private Map<String, Object> awaitsEntry(String handle) {
        return Map.of("task", handle, "kind", "awaits", "ticket", ticket, "reason", "awaits " + ticket + " (open)");
    }

    @Nested
    class Concerning {

        @Test
        void anAwaitedTicketHoldsBackItsTaskAndTheRestGoesOn() {
            task("create", "--no-preflight", "--title", "Build");
            task("create", "--no-preflight", "--title", "Docs");
            var updated = task("update", "T-0001", "--revision", "1", "--awaits", ticket);
            assertEquals("open", updated.get("status"));

            assertEquals("T-0002", task("next").get("handle"));
            assertEquals(List.of("awaits " + ticket + " (open)."), startRefused("T-0001"));
            assertEquals("waiting", ((Map<?, ?>) ((List<?>) task("list").get("groups")).stream()
                    .map(g -> (Map<?, ?>) g).flatMap(g -> ((List<?>) g.get("tasks")).stream())
                    .filter(t -> "T-0001".equals(((Map<?, ?>) t).get("handle"))).findFirst().orElseThrow())
                    .get("state"));

            resolveTicket();
            task("start", "T-0001", "--revision", revision("T-0001"));
        }

        @Test
        void aTicketAnInputGlobMatchesHoldsBackItsTaskWhileUnresolved() {
            task("create", "--no-preflight", "--body", "{\"title\": \"Build\", \"inputs\": "
                    + "[{\"glob\": \"roadmap/ticket/*.md\"}]}");
            task("create", "--no-preflight", "--title", "Docs");

            assertEquals("T-0002", task("next").get("handle"));
            assertEquals(List.of("input roadmap/ticket/*.md matches " + ticket + " (open)."),
                    startRefused("T-0001"));

            resolveTicket();
            task("start", "T-0001", "--revision", revision("T-0001"));
        }

        @Test
        void aClaimedTicketStillHoldsItBack() {
            task("create", "--no-preflight", "--title", "Build");
            task("update", "T-0001", "--revision", "1", "--awaits", ticket);
            ok(roadmap, "at-roadmap", "claim", ticket, "--revision", "1");

            assertEquals(List.of("awaits " + ticket + " (claimed)."), startRefused("T-0001"));
        }

        @Test
        void aWithdrawnOrRuledOutTicketHoldsItBackNoLonger() {
            var other = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind",
                    "grilling", "--title", "Which lexer", "--question", "Which one?", "--amends-none").get("handle");
            task("create", "--no-preflight", "--title", "Build");
            task("update", "T-0001", "--revision", "1", "--body",
                    "{\"awaits\": [\"" + ticket + "\", \"" + other + "\"]}");
            assertEquals(2, startRefused("T-0001").size());

            ok(roadmap, "at-roadmap", "ticket", "withdraw", ticket, "--revision", "1", "--reason", "Obsolete.");
            ok(roadmap, "at-roadmap", "rule-out", other, "--revision", "1", "--reason", "Not needed.");
            task("start", "T-0001", "--revision", revision("T-0001"));
        }

        @Test
        void aTicketAnOpenBlockerNamesIsAReasonOfStartAndShow() {
            task("create", "--no-preflight", "--title", "Build");
            task("next", "--claim");
            task("blocker", "add", "T-0001", "--question", "Which parser? Decided in " + ticket + ".");

            var reasons = startRefused("T-0001");
            assertTrue(reasons.contains("T-0001 has an open Blocker."), String.valueOf(reasons));
            assertTrue(reasons.contains("its Blocker B1 names " + ticket + " (open)."), String.valueOf(reasons));
            var shown = task("show", "T-0001");
            assertEquals(List.of("its Blocker B1 names " + ticket + " (open)."), shown.get("waits"));
            assertEquals(List.of(Map.of("ticket", ticket, "status", "open", "via", "blocker", "source", "B1")),
                    shown.get("waits-on"));
        }

        @Test
        void awaitsMustNameATicket() {
            task("create", "--no-preflight", "--title", "Build");
            refused(5, "update", "T-0001", "--revision", "1", "--awaits", "TICKET-0099");
            refused(5, "update", "T-0001", "--revision", "1", "--awaits", "T-0001");
            refused(5, "update", "T-0001", "--revision", "1", "--awaits", "MAP-0001");
        }
    }

    @Nested
    class TwoPhaseStop {

        @Test
        void anOpenBlockerStopsTheLineAsKindBlockedNamingItsTicket() {
            task("create", "--no-preflight", "--title", "Build");
            task("create", "--no-preflight", "--title", "Docs");
            task("next", "--claim");
            task("blocker", "add", "T-0001", "--question", "Which parser? See " + ticket + ".");

            var data = waiting("next");

            assertEquals(Map.of("waiting-for-human", List.of(Map.of("task", "T-0001", "kind", "blocked",
                    "blocker", "B1", "reason", "Which parser? See " + ticket + ".", "ticket", ticket))), data);
            assertEquals(data, waiting("ready"));
        }

        @Test
        void aBlockerWithoutATicketHasNone() {
            task("create", "--no-preflight", "--title", "Build");
            task("next", "--claim");
            task("blocker", "add", "T-0001", "--question", "Which database?");

            assertEquals(Map.of("waiting-for-human", List.of(Map.of("task", "T-0001", "kind", "blocked",
                    "blocker", "B1", "reason", "Which database?"))), waiting("next"));
        }

        @Test
        void phaseTwoLetsOnlyTheAffectedTaskAndItsDependantsWait() {
            task("create", "--no-preflight", "--title", "Build");
            task("create", "--no-preflight", "--title", "Ship", "--depends-on", "T-0001");
            task("create", "--no-preflight", "--title", "Docs");
            task("next", "--claim");
            task("blocker", "add", "T-0001", "--question", "Which parser? See " + ticket + ".");

            task("update", "T-0001", "--revision", revision("T-0001"), "--awaits", ticket);
            task("blocker", "resolve", "T-0001", "B1", "--answer", "Wait for " + ticket + ".");

            assertEquals("T-0003", task("next", "--claim").get("handle"));
            task("finish", "T-0003");
            assertEquals(Map.of("waiting-for-human", List.of(awaitsEntry("T-0001"))), waiting("next"));

            resolveTicket();
            assertEquals("T-0001", task("next").get("handle"));
        }

        @Test
        void aGlobWaitIsNamedByItsInputAndAnAwaitedTicketAsAwaited() {
            task("create", "--no-preflight", "--title", "Build");
            task("update", "T-0001", "--revision", "1", "--awaits", ticket);
            task("create", "--no-preflight", "--body", "{\"title\": \"Docs\", \"inputs\": "
                    + "[{\"glob\": \"roadmap/ticket/*.md\"}]}");

            assertEquals(Map.of("waiting-for-human", List.of(awaitsEntry("T-0001"),
                    Map.of("task", "T-0002", "kind", "awaits", "ticket", ticket,
                            "reason", "input roadmap/ticket/*.md matches " + ticket + " (open)"))),
                    waiting("next"));
        }
    }

    @Nested
    class WithAPreflight {

        @Test
        void aPreflightSetsAwaitsThePinHoldsItAndItsResolutionRunsThePreflightAgain() {
            task("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}}");
            task("start", "T-0001", "--revision", "1");
            task("refine", "T-0001", "--revision", "2", "--awaits", ticket);
            var done = task("finish", "T-0001");
            assertEquals("awaiting-approval", done.get("status"));
            assertEquals(List.of(Map.of("id", ticketId(), "rel", "awaits", "handle", ticket,
                    "pins", Map.of("preflight", Map.of("revision", 1L)))), done.get("refs"));
            task("approve", "T-0001", "--revision", String.valueOf(done.get("revision")));

            assertEquals(Map.of("waiting-for-human", List.of(awaitsEntry("T-0001"))), waiting("next"));
            assertEquals(List.of("awaits " + ticket + " (open)."), startRefused("T-0001"));

            resolveTicket();
            var next = task("next");
            assertEquals("T-0001", next.get("handle"));
            assertEquals("draft", next.get("status"));
            assertEquals("preflight", next.get("stage"));
            assertEquals(List.of(ticket + " r1→r3"), next.get("stale"));
        }

        @Test
        void aRefineOfAwaitsAloneIsAChangeAndOneWithTheSameTicketsIsNone() {
            task("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}}");
            task("start", "T-0001", "--revision", "1");
            assertEquals(3L, task("refine", "T-0001", "--revision", "2", "--awaits", ticket).get("revision"));
            assertEquals(3L, task("refine", "T-0001", "--revision", "3", "--awaits", ticket).get("revision"));
        }

        @Test
        void anUpdateOfAwaitsSendsAnOpenTaskToDraftWhichWaitsForTheTicketBeforeItsPreflight() {
            task("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}}");
            task("start", "T-0001", "--revision", "1");
            var done = task("finish", "T-0001");
            assertEquals("open", done.get("status"));

            var updated = task("update", "T-0001", "--revision", String.valueOf(done.get("revision")), "--awaits",
                    ticket);

            assertEquals("draft", updated.get("status"));
            assertEquals("preflight", updated.get("stage"));
            var history = (List<?>) updated.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1)).contains(
                    "[open → draft] update content {awaits}"), String.valueOf(history));
            assertEquals(Map.of("waiting-for-human", List.of(awaitsEntry("T-0001"))), waiting("next"));

            resolveTicket();
            var next = task("next");
            assertEquals("draft", next.get("status"));
            task("start", "T-0001", "--revision", String.valueOf(next.get("revision")));
        }
    }

    @Nested
    class Show {

        @Test
        void showMarksAnAwaitedTicketAsDecidedOnceResolvedAndKeepsIt() {
            task("create", "--no-preflight", "--title", "Build");
            task("update", "T-0001", "--revision", "1", "--awaits", ticket);
            var open = task("show", "T-0001");
            assertEquals(List.of(Map.of("ticket", ticket, "status", "open", "decided", false)), open.get("awaits"));
            assertEquals(List.of("awaits " + ticket + " (open)."), open.get("waits"));
            assertEquals(List.of(Map.of("ticket", ticket, "status", "open", "via", "awaits")), open.get("waits-on"));

            resolveTicket();

            var decided = task("show", "T-0001");
            assertEquals(List.of(Map.of("ticket", ticket, "status", "resolved", "decided", true)),
                    decided.get("awaits"));
            assertFalse(decided.containsKey("waits"), String.valueOf(decided));
            String md = cli.run("at-task", "show", "T-0001", "--format", "md").stdout();
            assertTrue(md.contains(ticket) && md.contains("resolved"), md);
        }

        @Test
        void aTaskWhosePredecessorIsNotDoneIsNotListed() {
            task("create", "--no-preflight", "--title", "Plan");
            task("create", "--no-preflight", "--title", "Build", "--depends-on", "T-0001");
            task("update", "T-0002", "--revision", "1", "--awaits", ticket);
            task("update", "T-0001", "--revision", "1", "--awaits", ticket);

            assertEquals(Map.of("waiting-for-human", List.of(awaitsEntry("T-0001"))), waiting("next"));
        }
    }
}
