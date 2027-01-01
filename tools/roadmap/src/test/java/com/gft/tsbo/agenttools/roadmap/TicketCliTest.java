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

/**
 * Tickets through {@code at-roadmap} (The roadmap contract items 3-5 and 8; Detailing the roadmap store items 4-7, 9,
 * 10 and 19; Shared pieces for the roadmap store items 6-8): {@code ticket create}, {@code ticket update},
 * {@code ticket show}, blocking edges and their cycles.
 */
class TicketCliTest extends RoadmapFixture {

    private String map;

    @BeforeEach
    void setUp() {
        map = map("Parser");
    }

    private List<String> rels(String handle) {
        return refs(handle).stream().map(r -> r.get("rel") + "=" + r.get("handle")).toList();
    }

    @Nested
    class Create {

        @Test
        void writesAnOpenTicketWithItsMapFirstThenWhatBlocksItThenTheOtherRefs() throws IOException {
            var lexer = ticket(map, "research", "Lexer");
            var other = map("Backend");
            OtherOwnersModule.document("ADR-0007", "ADR-01M7MWR2BA5AAF4ZFV9R4MQZ5K", "adr", "approved", 3);

            var created = ok("ticket", "create", "--map", map, "--kind", "grilling", "--title", "Grammar",
                    "--question", "PEG or LR?", "--amends-none", "--ref", "derives-from=ADR-0007", "--blocked-by", lexer,
                    "--blocked-by", other);

            assertEquals("TICKET-0002", created.get("handle"));
            assertEquals("open", created.get("status"));
            assertTrue(((String) created.get("path")).startsWith("roadmap/ticket/TICKET-0002-"));
            assertEquals(List.of("part-of=" + map, "depends-on=" + lexer, "depends-on=" + other,
                    "derives-from=ADR-0007"), rels("TICKET-0002"));
            assertEquals("grilling", frontmatter("TICKET-0002").get("kind"));
            assertFalse(frontmatter("TICKET-0002").containsKey("driver"));
            var text = Files.readString(file("TICKET-0002"));
            assertTrue(text.contains("# Grammar\n\n## Question\n\nPEG or LR?\n\n## History\n\n"
                    + "- 2026-11-10T09:00:00.000000000Z r1 agent:meta ticket create content — created\n"), text);
        }

        @Test
        void recordsAGivenRunInItsHistoryLineOnly() throws IOException {
            ok("ticket", "create", "--map", map, "--kind", "research", "--title", "Lexer", "--question", "Which?",
                    "--run", "RUN-0007");

            assertFalse(frontmatter("TICKET-0001").containsKey("run"));
            assertTrue(Files.readString(file("TICKET-0001")).contains(
                    "r1 agent:meta run RUN-0007 ticket create content — created\n"));
        }

        @Test
        void takesTheRunOfTheEnvironmentUnlessGivenOne() throws IOException {
            cli.environment().set("AGENT_TOOLS_COMMON_RUN", "RUN-0009");
            var t = ticket(map, "research", "Lexer");
            ok("ticket", "update", t, "--revision", "1", "--question", "Which?", "--run", "RUN-0007");
            ok("claim", t, "--revision", "2");

            assertEquals("RUN-0009", frontmatter(t).get("run"));
            var text = Files.readString(file(t));
            assertTrue(text.contains("r1 agent:meta run RUN-0009 ticket create content"), text);
            assertTrue(text.contains("r2 agent:meta run RUN-0007 ticket update content"), text);

            ok("release", t, "--outcome", "aborted");
            ok("next", "--claim");
            assertFalse(frontmatter(t).containsKey("run"), "next --claim starts a Run of its own");
        }

        @Test
        void keepsAPinGivenOnARef() {
            OtherOwnersModule.document(SPEC, SPEC_ID, "spec", "draft", 2);

            ticket(map, "research", "Lexer", "--ref", "derives-from=" + SPEC + "@1");

            var ref = refs("TICKET-0001").get(1);
            assertEquals(SPEC_ID, ref.get("id"));
            assertEquals(1L, ref.get("revision"));
        }

        @Test
        void reportsAStalePinInItsResponse() {
            OtherOwnersModule.document(SPEC, SPEC_ID, "spec", "draft", 2);

            var created = ok("ticket", "create", "--map", map, "--kind", "research", "--title", "Lexer",
                    "--question", "Which?", "--ref", "derives-from=" + SPEC + "@1");

            assertEquals(List.of(Map.of("ref", "derives-from=" + SPEC, "pinned", 1L, "current", 2L)),
                    created.get("stale-pins"));
        }

        @Test
        void refusesPartOfAndDependsOnThroughRef() {
            assertEquals(2, fails("--map", "ticket", "create", "--map", map, "--kind", "research", "--title", "x",
                    "--question", "q", "--ref", "part-of=" + map));
            assertEquals(2, fails("--blocked-by", "ticket", "create", "--map", map, "--kind", "research", "--title",
                    "x", "--question", "q", "--ref", "depends-on=" + map));
        }

        @Test
        void needsADriverForAnErrandAndRefusesOneForTheOtherKinds() {
            assertEquals(5, fails("driver", "ticket", "create", "--map", map, "--kind", "errand", "--title", "x",
                    "--question", "q"));
            assertEquals(5, fails("driver", "ticket", "create", "--map", map, "--kind", "research", "--title", "x",
                    "--question", "q", "--driver", "human"));
            ticket(map, "errand", "Run the analysis", "--driver", "human");
            assertEquals("human", frontmatter("TICKET-0001").get("driver"));
        }

        @Test
        void refusesAReachedMap() throws IOException {
            handSet(map, "status", "reached");
            assertEquals(5, fails("is reached; open fog in a new Map", "ticket", "create", "--map", map, "--kind",
                    "research", "--title", "x", "--question", "q"));
        }

        @Test
        void refusesAnUnresolvedRefAndAMissingMap() {
            assertEquals(5, fails("ADR-0009", "ticket", "create", "--map", map, "--kind", "research", "--title",
                    "x", "--question", "q", "--ref", "derives-from=ADR-0009"));
            assertEquals(5, fails("MAP-0007", "ticket", "create", "--map", "MAP-0007", "--kind", "research",
                    "--title", "x", "--question", "q"));
        }

        @Test
        void printsItsResponseAsMarkdown() {
            var md = run("ticket", "create", "--map", map, "--kind", "research", "--title", "Lexer", "--question",
                    "q", "--format", "md");
            assertEquals(0, md.exit(), md.stderr());
            assertTrue(md.stdout().contains("TICKET-0001"), md.stdout());
        }
    }

    @Nested
    class Update {

        @Test
        void changesTheQuestionAndRecordsTheFields() throws IOException {
            var t = ticket(map, "research", "Lexer");

            var updated = ok("ticket", "update", t, "--revision", "1", "--title", "Lexer and tokens", "--question",
                    "Hand-written or generated?");

            assertEquals(2L, updated.get("revision"));
            var text = Files.readString(file(t));
            assertTrue(text.contains("# Lexer and tokens\n\n## Question\n\nHand-written or generated?\n"), text);
            assertTrue(text.contains("r2 agent:meta ticket update content {title, question} — updated\n"), text);
        }

        @Test
        void recordsAGivenRunInItsHistoryLineOnly() throws IOException {
            var t = ticket(map, "research", "Lexer");

            ok("ticket", "update", t, "--revision", "1", "--question", "Which?", "--run", "RUN-0007");

            assertFalse(frontmatter(t).containsKey("run"));
            assertTrue(Files.readString(file(t)).contains("r2 agent:meta run RUN-0007 ticket update content {question}"
                    + " — updated\n"));
        }

        @Test
        void replacesClearsAndRefusesBlockedBy() {
            var a = ticket(map, "research", "A");
            var b = ticket(map, "research", "B");
            var c = ticket(map, "research", "C", "--blocked-by", a);

            ok("ticket", "update", c, "--revision", "1", "--blocked-by", b);
            assertEquals(List.of("part-of=" + map, "depends-on=" + b), rels(c));
            assertEquals(2, fails("stands alone", "ticket", "update", c, "--revision", "2", "--blocked-by", "",
                    "--blocked-by", a));
            ok("ticket", "update", c, "--revision", "2", "--blocked-by", "");
            assertEquals(List.of("part-of=" + map), rels(c));
        }

        @Test
        void replacesTheOtherRefsKeepingAPinGivenAgain() {
            OtherOwnersModule.document(SPEC, SPEC_ID, "spec", "draft", 2);
            OtherOwnersModule.document("ADR-0007", "ADR-01M7MWR2BA5AAF4ZFV9R4MQZ5K", "adr", "approved", 3);
            var t = ticket(map, "research", "Lexer", "--ref", "derives-from=" + SPEC + "@1");

            ok("ticket", "update", t, "--revision", "1", "--ref", "derives-from=" + SPEC, "--ref",
                    "implements=ADR-0007");

            assertEquals(List.of("part-of=" + map, "derives-from=" + SPEC, "implements=ADR-0007"), rels(t));
            assertEquals(1L, refs(t).get(1).get("revision"));
        }

        @Test
        void changesOpenOnlyFieldsOnlyWhileOpen() throws IOException {
            var t = ticket(map, "research", "Lexer");
            var b = ticket(map, "research", "B");
            handSet(t, "status", "claimed");

            assertEquals(5, fails("only while it is open", "ticket", "update", t, "--revision", "1", "--question",
                    "q"));
            ok("ticket", "update", t, "--revision", "1", "--blocked-by", b);
            handSet(t, "status", "resolved", "gist", "Done.");
            assertEquals(5, fails("resolved", "ticket", "update", t, "--revision", "2", "--blocked-by", ""));
        }

        @Test
        void refusesStatusAndTheFieldsAtRoadmapKeeps() {
            var t = ticket(map, "research", "Lexer");
            assertEquals(2, fails("kept by at-roadmap itself", "ticket", "update", t, "--revision", "1", "--body",
                    "{\"status\": \"resolved\"}"));
            assertEquals(2, fails("kept by at-roadmap itself", "ticket", "update", t, "--revision", "1", "--body",
                    "{\"gist\": \"x\"}"));
            assertEquals(4, run("ticket", "update", t, "--revision", "9", "--question", "q").exit());
        }

        @Test
        void movesOutOfAReachedMapButNotIntoOne() throws IOException {
            var t = ticket(map, "research", "Lexer");
            var other = map("Backend");
            handSet(map, "status", "reached");

            ok("ticket", "update", t, "--revision", "1", "--map", other);
            assertEquals(List.of("part-of=" + other), rels(t));
            assertEquals(5, fails("is reached", "ticket", "update", t, "--revision", "2", "--map", map));
        }

        @Test
        void dropsTheDriverWhenAnErrandChangesItsKind() {
            var t = ticket(map, "errand", "Run it", "--driver", "human");

            ok("ticket", "update", t, "--revision", "1", "--kind", "research");

            assertFalse(frontmatter(t).containsKey("driver"));
            assertEquals(5, fails("driver", "ticket", "update", t, "--revision", "2", "--kind", "errand"));
        }

        @Test
        void refusesAMap() {
            assertEquals(2, fails("Use at-roadmap update " + map, "ticket", "update", map, "--revision", "1",
                    "--title", "x"));
        }

        @Test
        void reportsAStalePinInItsResponse() {
            OtherOwnersModule.document(SPEC, SPEC_ID, "spec", "draft", 1);
            var t = ticket(map, "research", "Lexer", "--ref", "derives-from=" + SPEC);
            OtherOwnersModule.document(SPEC, SPEC_ID, "spec", "draft", 2);

            var updated = ok("ticket", "update", t, "--revision", "1", "--question", "Still?");

            assertEquals(List.of(Map.of("ref", "derives-from=" + SPEC, "pinned", 1L, "current", 2L)),
                    updated.get("stale-pins"));
        }

        @Test
        void printsItsResponseAsMarkdown() {
            var t = ticket(map, "research", "Lexer");
            var md = run("ticket", "update", t, "--revision", "1", "--title", "L", "--format", "md");
            assertEquals(0, md.exit(), md.stderr());
            assertTrue(md.stdout().contains(t), md.stdout());
        }
    }

    @Nested
    class Template {

        @Test
        void isSetOnCreateAndShownByShow() {
            var t = ticket(map, "grilling", "Target", "--template", "author/target-adr");

            assertEquals("author/target-adr", frontmatter(t).get("template"));
            @SuppressWarnings("unchecked")
            var shown = (Map<String, Object>) ok("ticket", "show", t).get("frontmatter");
            assertEquals("author/target-adr", shown.get("template"));
            assertFalse(frontmatter(ticket(map, "research", "Plain")).containsKey("template"));
        }

        @Test
        void isChangedAndClearedByUpdateOnlyWhileOpen() throws IOException {
            var t = ticket(map, "research", "Lexer");

            ok("ticket", "update", t, "--revision", "1", "--template", "ticket/special");
            assertEquals("ticket/special", frontmatter(t).get("template"));
            assertTrue(Files.readString(file(t)).contains(" ticket update content {template} — updated\n"));
            ok("ticket", "update", t, "--revision", "2", "--template", "");
            assertFalse(frontmatter(t).containsKey("template"));

            handSet(t, "status", "claimed");
            assertEquals(5, fails("only while it is open", "ticket", "update", t, "--revision", "3",
                    "--template", "x"));
        }

        @Test
        void isRefusedOnADetailTicket() {
            OtherOwnersModule.document(DetailCliTest.TASK, DetailCliTest.TASK_ID, "task", "open", 1);

            assertEquals(5, fails("a Detail ticket has no template", "ticket", "create", "--map", map, "--kind",
                    "detail", "--title", "D", "--question", "Q?", "--tasks", DetailCliTest.TASK, "--template",
                    "ticket/x"));
            var d = ticket(map, "detail", "D", "--tasks", DetailCliTest.TASK);
            assertEquals(5, fails("a Detail ticket has no template", "ticket", "update", d, "--revision", "1",
                    "--template", "ticket/x"));
        }
    }

    @Nested
    class Cycles {

        @Test
        void refusesADirectEdge() {
            var a = ticket(map, "research", "A");
            var b = ticket(map, "research", "B", "--blocked-by", a);
            assertEquals(5, fails("would close a cycle", "ticket", "update", a, "--revision", "1", "--blocked-by",
                    b));
            assertEquals(5, fails("itself", "ticket", "update", a, "--revision", "1", "--blocked-by", a));
        }

        @Test
        void refusesATransitiveEdge() {
            var a = ticket(map, "research", "A");
            var b = ticket(map, "research", "B", "--blocked-by", a);
            var c = ticket(map, "research", "C", "--blocked-by", b);
            assertEquals(5, fails("would close a cycle", "ticket", "update", a, "--revision", "1", "--blocked-by",
                    c));
        }

        @Test
        void refusesAnEdgeOnItsOwnMap() {
            assertEquals(5, fails("a Map waits for its tickets", "ticket", "create", "--map", map, "--kind",
                    "research", "--title", "x", "--question", "q", "--blocked-by", map));
            var a = ticket(map, "research", "A");
            assertEquals(5, fails("would close a cycle", "ticket", "update", a, "--revision", "1", "--blocked-by",
                    map));
        }

        @Test
        void refusesACycleThroughAMap() {
            var other = map("Backend");
            var a = ticket(map, "research", "A", "--blocked-by", other);
            var b = ticket(other, "research", "B");
            assertEquals(5, fails("would close a cycle", "ticket", "update", b, "--revision", "1", "--blocked-by",
                    a));
            // Moving A into the Map it waits for is the same cycle.
            assertEquals(5, fails("would close a cycle", "ticket", "update", a, "--revision", "1", "--map", other));
        }

        @Test
        void refusesABlockingEdgeIntoAnotherStore() {
            OtherOwnersModule.document("ADR-0007", "ADR-01M7MWR2BA5AAF4ZFV9R4MQZ5K", "adr", "approved", 3);
            assertEquals(5, fails("derives-from=ADR-0007", "ticket", "create", "--map", map, "--kind", "research",
                    "--title", "x", "--question", "q", "--blocked-by", "ADR-0007"));
            assertEquals(5, fails("only by tickets and Maps", "ticket", "create", "--map", map, "--kind", "research",
                    "--title", "x", "--question", "q", "--blocked-by", "T-0001"));
        }
    }

    @Nested
    class Show {

        @Test
        void derivesTheDriverOfTheOtherKinds() {
            ticket(map, "research", "A");
            ticket(map, "grilling", "B");
            ticket(map, "prototype", "C");
            ticket(map, "errand", "D", "--driver", "human");

            assertEquals("agent", ok("ticket", "show", "TICKET-0001").get("driver"));
            assertEquals("human", ok("ticket", "show", "TICKET-0002").get("driver"));
            assertEquals("human", ok("ticket", "show", "TICKET-0003").get("driver"));
            assertEquals("human", ok("ticket", "show", "TICKET-0004").get("driver"));
        }

        @Test
        void addsAnAmendedByLineUnlessTheBodyLinksItAlready() throws IOException {
            var old = ticket(map, "grilling", "Grammar");
            var first = ticket(map, "grilling", "Grammar again", "--ref", "amends=" + old);
            var second = ticket(map, "grilling", "Grammar once more", "--ref", "amends=" + old);
            var path = file(old);
            Files.writeString(path, Files.readString(path).replace("## History", "## Resolution\n\n> Amended by "
                    + "[Grammar once more](" + file(second).getFileName() + "): LR after all.\n\nPEG.\n\n## History"));
            ok("reindex");

            var shown = ok("ticket", "show", old);

            var body = (String) shown.get("body");
            assertEquals(List.of(first, second), shown.get("amended-by"));
            assertTrue(body.contains("## Resolution\n\n> Amended by [Grammar again](" + file(first).getFileName()
                    + ")\n\n> Amended by [Grammar once more]"), body);
            assertEquals(1, body.split("Grammar once more", -1).length - 1, body);
            assertFalse(Files.readString(path).contains("Grammar again"));
        }

        @Test
        void refusesAMapNamingShow() {
            assertEquals(2, fails("Use at-roadmap show " + map, "ticket", "show", map));
        }

        @Test
        void printsAsMarkdown() {
            ticket(map, "research", "Lexer");
            var md = run("ticket", "show", "TICKET-0001", "--format", "md");
            assertEquals(0, md.exit(), md.stderr());
            assertTrue(md.stdout().contains("What about Lexer?"), md.stdout());
            assertTrue(md.stdout().contains("r1 agent:meta ticket create content — created"), md.stdout());
        }
    }

    /** {@code at-roadmap}'s writes keep the Pins of other Pin Contexts and {@code via} (Reference-native Preflight Pins). */
    @Nested
    class PinsInRefs {

        private void edit(String handle, String from, String to) throws IOException {
            var path = file(handle);
            var text = Files.readString(path);
            assertTrue(text.contains(from), text);
            Files.writeString(path, text.replace(from, to));
        }

        @Test
        void updateAndLogKeepPinsAndVia() throws IOException {
            Files.writeString(Files.createDirectories(ws.resolve(".agent-tools/types"))
                    .resolve("ticket.ext-selection.schema.json"), """
                    {"x-rels": {"selects": {"description": "selected", "via": true}}}
                    """);
            var lexer = ticket(map, "research", "Lexer");
            var parser = ticket(map, "research", "Parser");
            edit(parser, "    rel: part-of\n", """
                        rel: part-of
                        pins:
                          preflight:
                            revision: 1
                    """);
            edit(parser, "refs:\n", """
                    refs:
                      - id: %s
                        rel: selects
                        via:
                          - glob
                        pins:
                          preflight:
                            revision: 1
                    """.formatted(lexer));

            ok("ticket", "update", parser, "--revision", "1", "--question", "Which parser?");
            ok("log", parser, "--message", "Round 1: a PEG.");

            var refs = refs(parser);
            var pinned = Map.of("preflight", Map.of("revision", 1L));
            var byRel = new java.util.HashMap<Object, Map<String, Object>>();
            refs.forEach(r -> byRel.put(r.get("rel"), r));
            assertEquals(pinned, byRel.get("part-of").get("pins"));
            assertEquals(pinned, byRel.get("selects").get("pins"));
            assertEquals(List.of("glob"), byRel.get("selects").get("via"));
            assertEquals(lexer, byRel.get("selects").get("handle"));
        }
    }
}
