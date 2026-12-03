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

/** Detail tickets (An uninterrupted Task List items 4 and 5; Detailing T-0068). */
class DetailCliTest extends RoadmapFixture {

    static final String TASK = "T-0001";
    static final String TASK_ID = "T-01M8S4B9QFQ1GC0YPSYYN1EGG0";
    static final String OTHER_TASK = "T-0002";

    String map;

    @BeforeEach
    void setUp() {
        map = map("Compiler");
        OtherOwnersModule.document(TASK, TASK_ID, "task", "open", 1);
        OtherOwnersModule.document(OTHER_TASK, "T-01M8S4B7C7562EG9WSFV48GY6Z", "task", "open", 1);
    }

    String detail(String title, String... more) {
        return ticket(map, "detail", title, more);
    }

    void resolve(String handle, String gist) {
        ok("claim", handle, "--revision", String.valueOf(revision(handle)));
        ok("ticket", "resolve", handle, "--revision", String.valueOf(revision(handle)), "--resolution",
                "Decided.", "--gist", gist);
    }

    @Nested
    class Create {

        @Test
        void recordsTheTasksByHandleWithADerivedHumanDriver() throws IOException {
            var handle = detail("Detailing T-0001", "--tasks", TASK_ID, "--tasks", OTHER_TASK);

            assertEquals(List.of(TASK, OTHER_TASK), frontmatter(handle).get("tasks"));
            assertEquals("human", ok("ticket", "show", handle).get("driver"));
            assertTrue(Files.readString(file(handle)).contains(" ticket create content — created\n"));
        }

        @Test
        void refusesADetailTicketWithoutTasks() {
            assertEquals(5, fails("names the Tasks it details", "ticket", "create", "--map", map, "--kind", "detail",
                    "--title", "D", "--question", "Q?"));
        }

        @Test
        void refusesAnUnknownTaskAndWritesNothing() {
            assertEquals(5, fails("T-0009", "ticket", "create", "--map", map, "--kind", "detail", "--title", "D",
                    "--question", "Q?", "--tasks", TASK, "--tasks", "T-0009"));
            assertEquals(1L, ((Number) ok("list").get("total")).longValue());
        }

        @Test
        void refusesATicketInTasks() {
            var other = ticket(map, "grilling", "Grammar");

            assertEquals(5, fails(other + " is no Task", "ticket", "create", "--map", map, "--kind", "detail",
                    "--title", "D", "--question", "Q?", "--tasks", other));
        }

        @Test
        void refusesTasksOnAnotherKind() {
            assertEquals(5, fails("only a Detail ticket names Tasks", "ticket", "create", "--map", map, "--kind",
                    "grilling", "--title", "D", "--question", "Q?", "--tasks", TASK));
        }

        @Test
        void refusesAmendsFromADetailTicket() {
            var old = ticket(map, "grilling", "Grammar");

            assertEquals(5, fails("never amends", "ticket", "create", "--map", map, "--kind", "detail", "--title",
                    "D", "--question", "Q?", "--tasks", TASK, "--ref", "amends=" + old));
        }

        @Test
        void takesDetailsToADecisionTicket() {
            var decision = ticket(map, "grilling", "Grammar");

            var handle = detail("Detailing", "--tasks", TASK, "--ref", "details=" + decision);

            assertEquals("details", refs(handle).get(1).get("rel"));
        }

        @Test
        void refusesDetailsFromAnotherKindAndToADetailTicket() {
            var decision = ticket(map, "grilling", "Grammar");
            var first = detail("Detailing", "--tasks", TASK);

            assertEquals(5, fails("only a Detail ticket details", "ticket", "create", "--map", map, "--kind",
                    "grilling", "--title", "G", "--question", "Q?", "--ref", "details=" + decision));
            assertEquals(5, fails("details " + first + ", a Detail ticket", "ticket", "create", "--map", map,
                    "--kind", "detail", "--title", "D", "--question", "Q?", "--tasks", TASK, "--ref",
                    "details=" + first));
        }
    }

    @Nested
    class Update {

        @Test
        void replacesTheTasksCheckedAsOnCreate() throws IOException {
            var handle = detail("Detailing", "--tasks", TASK);

            assertEquals(5, fails("T-0009", "ticket", "update", handle, "--revision", "1", "--tasks", "T-0009"));
            ok("ticket", "update", handle, "--revision", "1", "--tasks", OTHER_TASK);

            assertEquals(List.of(OTHER_TASK), frontmatter(handle).get("tasks"));
            assertTrue(Files.readString(file(handle)).contains(" ticket update content {tasks} — updated\n"));
        }

        @Test
        void changesTheTasksOfAClaimedTicket() {
            var handle = detail("Detailing", "--tasks", TASK);
            ok("claim", handle, "--revision", "1");

            ok("ticket", "update", handle, "--revision", "2", "--tasks", TASK, "--tasks", OTHER_TASK);

            assertEquals(List.of(TASK, OTHER_TASK), frontmatter(handle).get("tasks"));
        }

        @Test
        void refusesAKindChangeOfADetailTicket() {
            var handle = detail("Detailing", "--tasks", TASK);

            assertEquals(5, fails("stays a Detail ticket", "ticket", "update", handle, "--revision", "1", "--kind",
                    "grilling"));
        }

        @Test
        void refusesDetailAsTheNewKindOfATicketNotResolved() {
            var open = ticket(map, "grilling", "Grammar");
            var withdrawn = ticket(map, "grilling", "Lexer");
            ok("ticket", "withdraw", withdrawn, "--revision", "1", "--reason", "Obsolete.");

            assertEquals(5, fails("only a resolved grilling ticket", "ticket", "update", open, "--revision", "1",
                    "--kind", "detail", "--tasks", TASK));
            assertEquals(5, fails("only a resolved grilling ticket", "ticket", "update", withdrawn, "--revision",
                    "2", "--kind", "detail", "--tasks", TASK));
        }

        @Test
        void refusesAmendsOnADetailTicket() {
            var old = ticket(map, "grilling", "Grammar");
            var handle = detail("Detailing", "--tasks", TASK);

            assertEquals(5, fails("never amends", "ticket", "update", handle, "--revision", "1", "--ref",
                    "amends=" + old));
        }

        @Test
        void refusesAmendsOnResolve() {
            var old = ticket(map, "grilling", "Grammar");
            var handle = detail("Detailing", "--tasks", TASK);
            ok("claim", handle, "--revision", "1");

            assertEquals(5, fails("never amends", "ticket", "resolve", handle, "--revision", "2", "--resolution",
                    "R.", "--gist", "G.", "--ref", "amends=" + old));
        }
    }

    /** The migration of a resolved Detailing ticket (Detailing T-0076 item 1). */
    @Nested
    class Migration {

        String old;

        @BeforeEach
        void setUp() {
            old = ticket(map, "grilling", "Grammar");
        }

        String resolvedGrilling(String title, String... more) {
            var handle = ticket(map, "grilling", title, more);
            resolve(handle, "Detailed.");
            return handle;
        }

        String migrate(String handle, String... more) {
            var args = new java.util.ArrayList<>(List.of("ticket", "update", handle, "--revision",
                    String.valueOf(revision(handle)), "--kind", "detail"));
            args.addAll(List.of(more));
            ok(args.toArray(String[]::new));
            return handle;
        }

        int refused(String message, String handle, String... more) throws IOException {
            var before = Files.readString(file(handle));
            var args = new java.util.ArrayList<>(List.of("ticket", "update", handle, "--revision",
                    String.valueOf(revision(handle)), "--kind", "detail"));
            args.addAll(List.of(more));
            var exit = fails(message, args.toArray(String[]::new));
            assertEquals(before, Files.readString(file(handle)));
            return exit;
        }

        static String resolution(String text) {
            return text.substring(text.indexOf("## Resolution"), text.indexOf("## History"));
        }

        @Test
        void turnsAResolvedGrillingTicketWithAmendsIntoADetailTicket() throws IOException {
            var handle = resolvedGrilling("Detailing T-0001", "--ref", "amends=" + old);
            var before = frontmatter(handle);
            var text = Files.readString(file(handle));

            migrate(handle, "--tasks", TASK_ID, "--ref", "details=" + old);

            var after = frontmatter(handle);
            assertEquals("detail", after.get("kind"));
            assertEquals(List.of(TASK), after.get("tasks"));
            assertEquals(List.of("part-of", "details"), refs(handle).stream().map(r -> r.get("rel")).toList());
            assertEquals(old, refs(handle).get(1).get("handle"));
            for (var field : List.of("status", "gist", "resolved")) {
                assertEquals(before.get(field), after.get(field), field);
            }
            var migrated = Files.readString(file(handle));
            assertEquals(resolution(text), resolution(migrated));
            assertTrue(migrated.contains(" ticket update content {kind, ref, tasks} — updated\n"), migrated);
            assertEquals(List.of(handle), ok("ticket", "show", old).get("detailed-by"));
        }

        @Test
        void keepsTheRefsWithoutRef() {
            var handle = resolvedGrilling("Detailing T-0002", "--ref", "derives-from=" + old);
            var before = refs(handle);

            migrate(handle, "--tasks", OTHER_TASK);

            assertEquals("detail", frontmatter(handle).get("kind"));
            assertEquals(before, refs(handle));
        }

        @Test
        void refusesAnotherFlagBesideIt() throws IOException {
            var handle = resolvedGrilling("Detailing");

            assertEquals(5, refused("only --tasks and --ref", handle, "--tasks", TASK, "--title", "Other"));
        }

        @Test
        void refusesAnotherKindThanGrilling() throws IOException {
            var handle = ticket(map, "prototype", "Sketch");
            resolve(handle, "Sketched.");

            assertEquals(5, refused("only a resolved grilling ticket", handle, "--tasks", TASK));
        }

        @Test
        void refusesAnOpenGrillingTicket() throws IOException {
            var handle = ticket(map, "grilling", "Open");

            assertEquals(5, refused(handle + " is an open grilling ticket", handle, "--tasks", TASK));
        }

        @Test
        void refusesAnotherTargetThanDetail() throws IOException {
            var handle = resolvedGrilling("Detailing");
            var before = Files.readString(file(handle));

            assertEquals(5, fails("stays as it is", "ticket", "update", handle, "--revision",
                    String.valueOf(revision(handle)), "--kind", "research"));
            assertEquals(before, Files.readString(file(handle)));
        }

        @Test
        void refusesItWithoutTasks() throws IOException {
            var handle = resolvedGrilling("Detailing");

            assertEquals(5, refused("names the Tasks it details", handle, "--ref", "details=" + old));
        }

        @Test
        void refusesALeftOverAmends() throws IOException {
            var handle = resolvedGrilling("Detailing", "--ref", "amends=" + old);

            assertEquals(5, refused("never amends a decision (amends " + old + ")", handle, "--tasks", TASK));
        }

        @Test
        void refusesDetailsToADetailTicket() throws IOException {
            var target = detail("Detailing T-0001", "--tasks", TASK);
            var handle = resolvedGrilling("Detailing");

            assertEquals(5, refused("a Detail ticket", handle, "--tasks", TASK, "--ref", "details=" + target));
        }

        @Test
        void leavesTheDetailTicketFrozen() throws IOException {
            var handle = migrate(resolvedGrilling("Detailing"), "--tasks", TASK);
            var before = Files.readString(file(handle));

            assertEquals(5, fails("stays as it is", "ticket", "update", handle, "--revision",
                    String.valueOf(revision(handle)), "--tasks", OTHER_TASK));
            assertEquals(5, fails("only a resolved grilling ticket", "ticket", "update", handle, "--revision",
                    String.valueOf(revision(handle)), "--kind", "detail", "--tasks", OTHER_TASK));
            assertEquals(before, Files.readString(file(handle)));
        }
    }

    @Test
    void filtersByTask() {
        var first = detail("First", "--tasks", TASK);
        detail("Second", "--tasks", OTHER_TASK);

        @SuppressWarnings("unchecked")
        var documents = (List<Map<String, Object>>) ok("list", "--filter", "tasks ~ " + TASK).get("documents");

        assertEquals(List.of(first), documents.stream().map(d -> d.get("handle")).toList());
    }

    @Nested
    class Show {

        @Test
        void listsDetailTicketsPerTaskAndNotInDecisionsSoFar() {
            var decision = ticket(map, "grilling", "Grammar");
            resolve(decision, "PEG.");
            var both = detail("Detailing both", "--tasks", OTHER_TASK, "--tasks", TASK);
            resolve(both, "Both detailed.");
            var open = detail("Detailing one", "--tasks", TASK);

            var body = (String) ok("show", map).get("body");

            var decisions = body.substring(body.indexOf("## Decisions so far"), body.indexOf("## Details"));
            assertTrue(decisions.contains("PEG."), decisions);
            assertFalse(decisions.contains("Both detailed."), decisions);
            assertTrue(body.contains("## Details\n\n"
                    + "- " + TASK + "\n"
                    + "  - " + both + " [Detailing both](../ticket/" + file(both).getFileName() + "): resolved\n"
                    + "  - " + open + " [Detailing one](../ticket/" + file(open).getFileName() + "): open\n"
                    + "- " + OTHER_TASK + "\n"
                    + "  - " + both + " [Detailing both](../ticket/" + file(both).getFileName() + "): resolved\n"
                    + "\n## Not yet specified"), body);
        }

        @Test
        void hasNoDetailsSectionWithoutDetailTickets() {
            ticket(map, "grilling", "Grammar");

            assertFalse(((String) ok("show", map).get("body")).contains("## Details"));
        }

        @Test
        void printsTheDetailsInMarkdown() {
            detail("Detailing", "--tasks", TASK);

            var out = run("show", map, "--format", "md").stdout();

            assertTrue(out.contains("## Details"), out);
            assertTrue(out.contains("- " + TASK), out);
        }

        @Test
        void printsDetailedByOnTheDecisionTicket() {
            var decision = ticket(map, "grilling", "Grammar");
            var handle = detail("Detailing", "--tasks", TASK, "--ref", "details=" + decision);

            var shown = ok("ticket", "show", decision);

            assertEquals(List.of(handle), shown.get("detailed-by"));
            assertTrue(((String) shown.get("body")).contains("> Detailed by [Detailing]("
                    + file(handle).getFileName() + ")"), (String) shown.get("body"));
        }
    }

    @Nested
    class Frontier {

        @Test
        void leavesDetailTicketsOutButLetsThemBeClaimed() {
            var detail = detail("Detailing", "--tasks", TASK);
            var decision = ticket(map, "grilling", "Grammar");

            @SuppressWarnings("unchecked")
            var maps = (List<Map<String, Object>>) ok("frontier").get("maps");
            @SuppressWarnings("unchecked")
            var tickets = (List<Map<String, Object>>) maps.get(0).get("tickets");
            assertEquals(List.of(decision), tickets.stream().map(t -> t.get("handle")).toList());
            assertEquals(decision, ok("next").get("handle"));

            var claimed = ok("claim", detail, "--revision", "1");
            assertEquals("claimed", claimed.get("status"));
            assertTrue(String.valueOf(frontmatter(detail).get("lease-until")).startsWith("2026-11-10T13:00"));
            resolve(decision, "PEG.");
            ok("ticket", "resolve", detail, "--revision", "2", "--resolution", "R.", "--gist", "G.");
        }

        @Test
        void stopsAsIfThereWereNoDetailTickets() {
            detail("Detailing", "--tasks", TASK);

            var run = run("frontier");

            assertEquals(10, run.exit(), run.stdout() + run.stderr());
            assertFalse(run.stdout().contains("TICKET-0001"), run.stdout());
        }

        @Test
        void showsNoStateForADetailTicketInList() {
            detail("Detailing", "--tasks", TASK);

            var out = run("list", "--format", "md").stdout();

            assertFalse(out.contains("frontier"), out);
        }
    }

    @Nested
    class Graph {

        @Test
        void leavesDetailTicketsOutUnlessAsked() {
            var decision = ticket(map, "grilling", "Grammar");
            var handle = detail("Detailing", "--tasks", TASK, "--ref", "details=" + decision);

            var without = (String) ok("graph").get("mermaid");
            var with = (String) ok("graph", "--details").get("mermaid");

            assertFalse(without.contains(handle), without);
            assertTrue(with.contains(handle + ": Detailing"), with);
            assertTrue(with.contains("-.->|\"details\"|"), with);
            assertTrue(with.contains(">\"" + handle), with);
        }
    }

    @Nested
    class Lint {

        @Test
        void reportsDetailTicketsThatBreakTheRules() throws IOException {
            var old = ticket(map, "grilling", "Grammar");
            var noTasks = detail("No tasks", "--tasks", TASK);
            var amending = detail("Amending", "--tasks", TASK);
            var target = detail("Target", "--tasks", TASK);
            var detailing = ticket(map, "grilling", "Details from a grilling ticket");
            var gone = detail("Gone", "--tasks", TASK);
            var partOf = "    rel: part-of\n    handle: " + map + "\n";
            edit(noTasks, "tasks:\n  - " + TASK + "\n", "");
            edit(amending, partOf, partOf + "  - id: " + old + "\n    rel: amends\n");
            edit(detailing, partOf, partOf + "  - id: " + target + "\n    rel: details\n");
            edit(gone, "  - " + TASK + "\n", "  - T-0009\n");

            var run = run("lint");

            assertEquals(5, run.exit());
            var out = run.stdout();
            assertTrue(out.contains("names the Tasks it details"), out);
            assertTrue(out.contains("never amends"), out);
            assertTrue(out.contains("only a Detail ticket details"), out);
            assertTrue(out.contains("T-0009"), out);
        }

        private void edit(String handle, String from, String to) throws IOException {
            var path = file(handle);
            var text = Files.readString(path);
            assertTrue(text.contains(from), text);
            Files.writeString(path, text.replaceFirst(java.util.regex.Pattern.quote(from),
                    java.util.regex.Matcher.quoteReplacement(to)));
            ok("reindex");
        }
    }
}
