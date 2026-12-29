package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Who decided, on tickets (Interaction Modes in the Tools item 9; Marks checked when a Detail ticket is resolved). */
class DecisionMarkCliTest extends RoadmapFixture {

    static final String TASK = "T-0001";
    static final String MARKED = "Settled.\n\n1. **A**: one. [user]\n2. **B**: two. [agent]\n";

    String map;

    @BeforeEach
    void setUp() {
        map = map("Compiler");
        OtherOwnersModule.document(TASK, "T-01M8S4B9QFQ1GC0YPSYYN1EGG0", "task", "open", 1);
    }

    /** A claimed ticket, at revision 2. */
    String claimed(String kind, String title) {
        var handle = "detail".equals(kind) ? ticket(map, kind, title, "--tasks", TASK) : ticket(map, kind, title);
        ok("claim", handle, "--revision", "1");
        return handle;
    }

    static String[] resolving(String handle, String resolution, String... more) {
        var args = new java.util.ArrayList<>(List.of("ticket", "resolve", handle, "--revision", "2", "--resolution",
                resolution, "--gist", "The gist."));
        args.addAll(List.of(more));
        return args.toArray(String[]::new);
    }

    void replaceInFile(String handle, String from, String to) throws IOException {
        var path = file(handle);
        Files.writeString(path, Files.readString(path).replace(from, to));
    }

    @SuppressWarnings("unchecked")
    List<String> issues() {
        return ((List<Map<String, Object>>) run("lint").jsonObject().get("issues")).stream()
                .map(i -> i.get("severity") + " " + i.get("document") + ": " + i.get("message")).toList();
    }

    void assertIssue(String start) {
        var issues = issues();
        assertTrue(issues.stream().anyMatch(i -> i.startsWith(start)), () -> start + "\nnot in " + issues);
    }

    @Nested
    class Session {

        @Test
        void isWrittenOnADetailTicketAndShown() {
            var t = claimed("detail", "Detailing");

            ok(resolving(t, MARKED, "--session", "grilling"));

            assertEquals("grilling", frontmatter(t).get("session"));
            assertEquals("grilling", ok("ticket", "show", t).get("session"));
            assertTrue(run("ticket", "show", t, "--format", "md").stdout().contains("grilling"));
            assertEquals(List.of(), issues());
        }

        @Test
        void isOptionalAndThenNothingIsChecked() {
            var t = claimed("detail", "Detailing");

            ok(resolving(t, "1. No mark."));

            assertFalse(frontmatter(t).containsKey("session"));
            assertFalse(ok("ticket", "show", t).containsKey("session"));
            assertEquals(List.of(), issues());
        }

        @Test
        void isRefusedOnAnotherKindAndForAnotherValue() {
            var t = claimed("grilling", "Grammar");

            assertEquals(5, fails("only a Detail ticket has a session", resolving(t, MARKED, "--session",
                    "grilling")));
            assertEquals(2, fails(null, resolving(t, MARKED, "--session", "chat")));
            assertEquals("claimed", frontmatter(t).get("status"));
        }
    }

    @Nested
    class MarkRules {

        void refused(String problem, String resolution, String session) {
            var t = claimed("detail", "Detailing " + problem.length() + session);

            assertEquals(5, fails(problem, resolving(t, resolution, "--session", session)));

            assertEquals("claimed", frontmatter(t).get("status"));
            assertEquals(2L, revision(t));
            assertFalse(frontmatter(t).containsKey("session"));
        }

        @Test
        void namesTheItemsWithoutAMark() {
            refused("items 1, 3 of the Resolution do not end in [user] or [agent]",
                    "1. One.\n2. Two. [user]\n3. Three. [agent].\n", "grilling");
        }

        @Test
        void refusesAResolutionWithoutNumberedItems() {
            refused("the Resolution has no numbered item", "Decided. [agent]\n\n- A bullet. [agent]\n", "grilling");
        }

        @Test
        void refusesUserInASessionWithoutTheHuman() {
            refused("item 1 of the Resolution is marked [user]", "1. One. [user]\n2. Two. [agent]\n", "detailing");
        }

        @Test
        void theMarkComesAfterSubBulletsAndParagraphs() {
            refused("item 1 of the Resolution does not end in", "1. One: [user]\n   - sub\n\n   More.\n", "grilling");
            var t = claimed("detail", "Good");
            ok(resolving(t, "1. One:\n   - sub\n\n   More. [user]\n\nA closing paragraph.\n", "--session",
                    "grilling"));
        }

        @Test
        void nestedListsAndCodeBlocksAreNoItems() {
            var t = claimed("detail", "Nested");

            ok(resolving(t, "1. One:\n   1. nested\n   2. nested\n\n   Done. [agent]\n\n- bullet\n  1. nested\n\n"
                    + "```\n1. code\n```\n", "--session", "detailing"));

            assertEquals(List.of(), issues());
        }

        @Test
        void lintWarnsByTheSameRules() throws IOException {
            var t = claimed("detail", "Detailing");
            ok(resolving(t, MARKED, "--session", "grilling"));
            replaceInFile(t, "two. [agent]", "two.");
            ok("reindex");

            assertIssue("warning " + t + ": item 2 of the Resolution does not end in [user] or [agent]");
            assertEquals(0, run("lint").exit());
        }
    }

    @Nested
    class DecidedBy {

        @Test
        void marksTheTicketInTheMapInShowAndInTheList() {
            var agents = claimed("grilling", "Grammar");
            ok(resolving(agents, "We do A.", "--decided-by", "agent"));
            var humans = claimed("grilling", "Lexer");
            ok(resolving(humans, "We do B."));

            assertEquals("agent", ok("ticket", "show", agents).get("decided-by"));
            assertFalse(ok("ticket", "show", humans).containsKey("decided-by"));
            var line = "- [Grammar](../ticket/TICKET-0001-grammar.md) (decided by the Agent): The gist.\n"
                    + "- [Lexer](../ticket/TICKET-0002-lexer.md): The gist.\n";
            assertTrue(((String) ok("show", map).get("body")).contains(line));
            assertTrue(run("show", map, "--format", "md").stdout().contains("(decided by the Agent)"));
            assertTrue(run("ticket", "show", agents, "--format", "md").stdout().contains("decided-by"));
            var found = ok("list", "--filter", "decided-by = agent");
            assertEquals(1L, ((Number) found.get("total")).longValue());
            assertTrue(found.toString().contains(agents));
        }

        @Test
        void isRefusedOnADetailTicketAndForAnotherValue() {
            var t = claimed("detail", "Detailing");

            assertEquals(5, fails("a Detail ticket has no decided-by", resolving(t, "R.", "--decided-by", "agent")));
            assertEquals(2, fails(null, resolving(t, "R.", "--decided-by", "user")));
            assertEquals("claimed", frontmatter(t).get("status"));
        }

        @Test
        void keepsTheTicketFromBecomingADetailTicket() {
            var t = claimed("grilling", "Grammar");
            ok(resolving(t, "We do A.", "--decided-by", "agent"));

            assertEquals(5, fails("a Detail ticket has no decided-by", "ticket", "update", t, "--revision", "3",
                    "--kind", "detail", "--tasks", TASK));
        }
    }

    @Nested
    class ToolFields {

        @Test
        void aHandEditIsAnError() throws IOException {
            var t = ticket(map, "grilling", "Grammar");
            replaceInFile(t, "kind: grilling", "kind: grilling\ndecided-by: agent");

            assertIssue("error " + t + ": hand edit of Tool fields: decided-by");
            assertEquals(5, fails("hand edits of Tool fields", "ticket", "update", t, "--revision", "1", "--title",
                    "x"));
        }

        @Test
        void updateTakesNeither() {
            var t = ticket(map, "grilling", "Grammar");

            assertEquals(2, fails(null, "ticket", "update", t, "--revision", "1", "--body",
                    "{\"decided-by\": \"agent\"}"));
            assertEquals(2, fails(null, "ticket", "update", t, "--revision", "1", "--body",
                    "{\"session\": \"grilling\"}"));
        }

        @Test
        void lintReportsThemOnTheWrongKind() throws IOException {
            var decision = ticket(map, "grilling", "Grammar");
            var detail = ticket(map, "detail", "Detailing", "--tasks", TASK);
            handSet(decision, "session", "grilling");
            handSet(detail, "decided-by", "agent");

            assertIssue("error " + decision + ": only a Detail ticket has a session");
            assertIssue("error " + detail + ": a Detail ticket has no decided-by");
        }
    }
}
