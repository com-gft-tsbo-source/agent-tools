package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.contract.ContractChecks;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;
import com.gft.tsbo.agenttools.common.usecase.LoadContract;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Maps through {@code at-roadmap} (Detailing the roadmap store items 8, 11 and 12), and what the store's commands
 * share: {@code list}, {@code resolve}, {@code reindex} and the contract.
 */
class MapCliTest extends RoadmapFixture {

    @Nested
    class Create {

        @Test
        void writesAnActiveMapWithItsSkeletonAndHistory() throws IOException {
            var created = ok("create", "--title", "Target architecture", "--destination", "Approved ADRs.",
                    "--notes", "Start with the parser.");

            assertEquals("MAP-0001", created.get("handle"));
            assertEquals("active", created.get("status"));
            assertEquals(1L, created.get("revision"));
            assertTrue(((String) created.get("path")).startsWith("roadmap/map/MAP-0001-"), created.toString());
            var text = Files.readString(ws.resolve((String) created.get("path")));
            assertTrue(text.contains("""
                    # Target architecture

                    ## Destination

                    Approved ADRs.

                    ## Notes

                    Start with the parser.

                    ## Not yet specified

                    ## Out of scope

                    ## History

                    - 2026-11-10T09:00:00.000000000Z r1 agent:meta create content — created
                    """), text);
            assertTrue(Files.exists(ws.resolve(".agent-tools/index/roadmap.json")));
        }

        @Test
        void needsADestination() {
            assertEquals(2, run("create", "--title", "No end").exit());
            assertEquals(2, fails("Destination", "create", "--title", "No end", "--destination", " "));
        }
    }

    @Nested
    class Update {

        @Test
        void replacesTheSectionsGivenAndKeepsTheHistory() throws IOException {
            var map = map("Parser");
            var updated = ok("update", map, "--revision", "1", "--title", "Parser rewrite", "--notes", "New notes.",
                    "--not-yet-specified", "- the lexer");

            assertEquals(2L, updated.get("revision"));
            assertEquals("Parser rewrite", updated.get("title"));
            var text = Files.readString(file(map));
            assertTrue(text.contains("# Parser rewrite\n\n## Destination\n\nWhere Parser ends.\n\n## Notes\n\nNew notes."
                    + "\n\n## Not yet specified\n\n- the lexer\n\n## Out of scope\n\n## History\n\n"), text);
            assertTrue(text.contains("r1 agent:meta create content — created\n"), text);
            assertTrue(text.contains("r2 agent:meta update content {title, notes, not-yet-specified} — updated\n"),
                    text);
        }

        @Test
        void refusesAStaleRevisionAReachedMapAndKeptFields() throws IOException {
            var map = map("Parser");
            assertEquals(4, run("update", map, "--revision", "7", "--notes", "x").exit());
            assertEquals(2, fails("kept by at-roadmap itself", "update", map, "--revision", "1", "--body",
                    "{\"status\": \"reached\"}"));
            handSet(map, "status", "reached");
            assertEquals(5, fails("is reached", "update", map, "--revision", "1", "--notes", "x"));
        }

        @Test
        void refusesATicket() {
            var map = map("Parser");
            var ticket = ticket(map, "research", "Lexer");
            assertEquals(2, fails("Use at-roadmap ticket update " + ticket, "update", ticket, "--revision", "1",
                    "--notes", "x"));
        }
    }

    @Nested
    class Show {

        @Test
        void generatesDecisionsSoFarAndTheRuledOutLinesWithoutStoringThem() throws IOException {
            var map = map("Parser");
            var lexer = ticket(map, "research", "Lexer");
            var grammar = ticket(map, "grilling", "Grammar");
            var macros = ticket(map, "grilling", "Macros");
            var plugins = ticket(map, "research", "Plugins");
            ticket(map, "research", "Still open");
            handSet(lexer, "status", "resolved", "gist", "Hand-written lexer.");
            handSet(grammar, "status", "resolved", "gist", "PEG.");
            handSet(macros, "status", "out-of-scope", "reason", "Not in the first release.");
            handSet(plugins, "status", "out-of-scope", "gist", "No plugins.", "reason", "Later.");
            var before = Files.readString(file(map));

            var body = (String) ok("show", map).get("body");

            var lexerLink = "../ticket/" + file(lexer).getFileName();
            assertTrue(body.contains("## Notes\n\n## Decisions so far\n\n- [Lexer](" + lexerLink
                    + "): Hand-written lexer.\n- [Grammar](../ticket/" + file(grammar).getFileName() + "): PEG.\n\n"
                    + "## Not yet specified\n"), body);
            assertTrue(body.contains("## Out of scope\n\n- [Macros](../ticket/" + file(macros).getFileName()
                    + "): Not in the first release.\n- [Plugins](../ticket/" + file(plugins).getFileName()
                    + "): No plugins.\n\n## History"), body);
            assertFalse(body.contains("Still open"), body);
            assertEquals(before, Files.readString(file(map)));
        }

        @Test
        void appendsToTheHandKeptOutOfScope() throws IOException {
            var map = map("Parser");
            ok("update", map, "--revision", "1", "--out-of-scope", "- Code generation.");
            var macros = ticket(map, "grilling", "Macros");
            handSet(macros, "status", "out-of-scope", "reason", "Later.");

            var body = (String) ok("show", map).get("body");

            assertTrue(body.contains("## Out of scope\n\n- Code generation.\n- [Macros]("), body);
        }

        @Test
        void refusesATicketNamingTicketShow() {
            var ticket = ticket(map("Parser"), "research", "Lexer");
            assertEquals(2, fails("Use at-roadmap ticket show " + ticket, "show", ticket));
        }
    }

    @Nested
    class List_ {

        @Test
        void filtersByTypeMapAndFilterAndHidesWithdrawnTickets() throws IOException {
            var parser = map("Parser");
            var backend = map("Backend");
            var lexer = ticket(parser, "research", "Lexer");
            ticket(parser, "grilling", "Grammar");
            ticket(backend, "research", "Codegen");
            var old = ticket(parser, "research", "Old");
            handSet(old, "status", "withdrawn", "reason", "Obsolete.");

            assertEquals(List.of("MAP-0001", "MAP-0002"), handles(ok("list", "--type", "map")));
            assertEquals(List.of(lexer, "TICKET-0002"), handles(ok("list", "--map", parser)));
            assertEquals(List.of(lexer, "TICKET-0002", old), handles(ok("list", "--map", parser, "--all")));
            assertEquals(List.of("TICKET-0002"), handles(ok("list", "--filter", "kind = grilling")));
            assertEquals(List.of(lexer), handles(ok("list", "--map", parser, "--filter", "kind = research")));
            assertEquals(2, run("list", "--type", "spec").exit());
        }

        @Test
        void printsATableAndTheFields() {
            ticket(map("Parser"), "research", "Lexer");

            var md = run("list", "--format", "md");
            var fields = run("list", "--type", "ticket", "--format", "fields:handle,kind");

            assertEquals(0, md.exit(), md.stderr());
            assertTrue(md.stdout().contains("| TICKET-0001 |"), md.stdout());
            assertEquals(0, fields.exit(), fields.stderr());
            assertTrue(fields.stdout().contains("| TICKET-0001 | research |"), fields.stdout());
        }

        @SuppressWarnings("unchecked")
        private List<String> handles(Map<String, Object> listed) {
            return ((List<Map<String, Object>>) listed.get("documents")).stream()
                    .map(d -> (String) d.get("handle")).toList();
        }
    }

    @Nested
    class Resolve {

        @Test
        void answersFoundAndMissingRefsInOneBatch() {
            var map = map("Parser");
            var id = (String) frontmatter(map).get("id");

            var results = (List<?>) ok("resolve", map, "TICKET-0009", id, SPEC).get("results");

            assertEquals(4, results.size());
            var found = (Map<?, ?>) results.get(0);
            assertEquals(id, found.get("id"));
            assertEquals("map", found.get("type"));
            assertEquals(1L, found.get("revision"));
            assertEquals(Map.of("ref", "TICKET-0009", "missing", true), results.get(1));
            assertEquals(map, ((Map<?, ?>) results.get(2)).get("handle"));
            assertEquals(Map.of("ref", SPEC, "missing", true), results.get(3));
        }

        @Test
        void printsATable() {
            map("Parser");
            var md = run("resolve", "MAP-0001", "MAP-0002", "--format", "md");
            assertEquals(0, md.exit(), md.stderr());
            assertTrue(md.stdout().contains("MAP-0002"), md.stdout());
        }
    }

    @Nested
    class Reindex {

        @Test
        void rebuildsTheIndexAndNamesSkippedFiles() throws IOException {
            map("Parser");
            ticket("MAP-0001", "research", "Lexer");
            Files.writeString(ws.resolve("roadmap/ticket/stray.md"), "# no identity\n");

            var reindexed = ok("reindex");
            var md = run("reindex", "--format", "md");

            assertEquals(2L, reindexed.get("documents"));
            assertEquals(1, ((List<?>) reindexed.get("skipped")).size());
            assertEquals(0, md.exit(), md.stderr());
            assertTrue(md.stdout().contains("stray.md"), md.stdout());
        }
    }

    @Nested
    class Contract {

        @Test
        void passesTheStartupChecksWithItsAgentCommands() {
            var contract = new LoadContract(new SnakeYamlCodec()).load(new RoadmapModule().contract(), "openapi.yaml");

            assertEquals(List.of(), ContractChecks.check(contract));
            assertEquals(Set.of("show", "list", "ticket.create", "ticket.show", "lint", "frontier", "claim", "ticket.resolve"), contract.operationsOf("at-roadmap").stream()
                    .filter(Operation::agent).map(Operation::id).collect(Collectors.toSet()));
            assertEquals(0, run("--help").exit());
        }

        @Test
        void printsEveryWriteAndReadAsMarkdown() {
            var create = run("create", "--title", "Parser", "--destination", "Done.", "--format", "md");
            var update = run("update", "MAP-0001", "--revision", "1", "--notes", "n", "--format", "md");
            var show = run("show", "MAP-0001", "--format", "md");

            for (var md : List.of(create, update, show)) {
                assertEquals(0, md.exit(), md.stderr());
                assertTrue(md.stdout().contains("MAP-0001"), md.stdout());
            }
            assertTrue(show.stdout().contains("## Decisions so far"), show.stdout());
        }
    }
}
