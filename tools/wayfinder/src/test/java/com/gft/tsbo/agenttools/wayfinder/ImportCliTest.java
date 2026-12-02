package com.gft.tsbo.agenttools.wayfinder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.wayfinder.adapter.cli.WayfinderModule;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code at-wayfinder import --dialect frontmatter} end to end, on the invented chart of
 * {@code fixtures/frontmatter} copied to {@code chart/} of a scratch Workspace, with {@code at-roadmap} and
 * {@code at-doc} run for real.
 */
class ImportCliTest {

    private static final String MAP = "chart/map.md";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private CliHarness roadmap;
    private CliHarness doc;

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        var fixture = Path.of(getClass().getResource("/fixtures/frontmatter").toURI());
        try (Stream<Path> files = Files.walk(fixture)) {
            for (var file : files.filter(Files::isRegularFile).toList()) {
                var target = ws.resolve("chart").resolve(fixture.relativize(file).toString());
                Files.createDirectories(target.getParent());
                Files.copy(file, target);
            }
        }
        cli = harness(new WayfinderModule());
        roadmap = harness(new RoadmapModule());
        doc = harness(new DocModule());
        ok(doc, "at-doc", "create", "--type", "adr", "--title", "Brewing states");
    }

    private CliHarness harness(com.gft.tsbo.agenttools.common.port.operation.ToolModule module) {
        var harness = new CliHarness(module, ws, dir.resolve("home"));
        harness.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
        return harness;
    }

    private static Map<String, Object> ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> imports(String... more) {
        return ok(cli, "at-wayfinder", args(more));
    }

    private static String[] args(String... more) {
        var args = new ArrayList<>(List.of("import", MAP, "--dialect", "frontmatter"));
        args.addAll(List.of(more));
        return args.toArray(String[]::new);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> list(Object value) {
        return (List<Map<String, Object>>) value;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> frontmatter(String handle) {
        var shown = handle.startsWith("MAP") ? ok(roadmap, "at-roadmap", "show", handle)
                : ok(roadmap, "at-roadmap", "ticket", "show", handle);
        return (Map<String, Object>) shown.get("frontmatter");
    }

    private String file(String handle) throws IOException {
        var shown = handle.startsWith("MAP") ? ok(roadmap, "at-roadmap", "show", handle)
                : ok(roadmap, "at-roadmap", "ticket", "show", handle);
        return Files.readString(ws.resolve((String) shown.get("path")));
    }

    private void edit(String path, UnaryOperator<String> change) throws IOException {
        var file = ws.resolve("chart").resolve(path);
        Files.writeString(file, change.apply(Files.readString(file)));
    }

    private boolean nothingWritten() throws IOException {
        var store = ws.resolve("roadmap");
        if (!Files.isDirectory(store)) {
            return true;
        }
        try (Stream<Path> files = Files.walk(store)) {
            return files.noneMatch(f -> f.toString().endsWith(".md"));
        }
    }

    @Nested
    class Imported {

        @Test
        void theMapAndEachTicketGetTheirHandlesKindsAndStatuses() {
            var imported = imports("--driver", "agent");
            assertEquals(MAP, imported.get("source"));
            @SuppressWarnings("unchecked")
            var map = (Map<String, Object>) imported.get("map");
            assertEquals("MAP-0001", map.get("handle"));
            assertTrue(((String) map.get("path")).startsWith("roadmap/map/MAP-0001-"), map::toString);
            var tickets = list(imported.get("tickets"));
            assertEquals(List.of("TICKET-0001", "TICKET-0002", "TICKET-0003", "TICKET-0005", "TICKET-0006"),
                    tickets.stream().map(t -> t.get("handle")).toList());
            assertEquals(List.of("grilling", "research", "prototype", "errand", "research"),
                    tickets.stream().map(t -> t.get("kind")).toList());
            assertEquals(List.of("resolved", "resolved", "open", "open", "resolved"),
                    tickets.stream().map(t -> t.get("status")).toList());
            assertEquals("chart/tickets/001-brewing-model.md", tickets.get(0).get("source"));
            assertTrue(tickets.stream().allMatch(t -> "".equals(t.get("renumbered"))));
            assertEquals("roadmap/ticket/TICKET-0001-brewing-model.md", tickets.get(0).get("path"));
        }

        @Test
        void theMapIsActiveTitledByItsH1OrByTitle() throws IOException {
            imports("--driver", "agent");
            assertEquals("active", frontmatter("MAP-0001").get("status"));
            assertEquals("Map: Brewing tea on demand", frontmatter("MAP-0001").get("title"));
            assertTrue(file("MAP-0001").contains("\n# Map: Brewing tea on demand\n"));
        }

        @Test
        void titleOverridesTheH1() throws IOException {
            imports("--driver", "agent", "--title", "Tea");
            assertEquals("Tea", frontmatter("MAP-0001").get("title"));
            assertTrue(file("MAP-0001").contains("\n# Tea\n"));
            assertFalse(file("MAP-0001").contains("# Map: Brewing tea on demand"));
        }

        @Test
        void datedNotesBecomeHistoryOldestFirstAtTheStartOfTheirDay() throws IOException {
            imports("--driver", "agent");
            var body = file("MAP-0001");
            int reopened = body.indexOf("- 2026-02-15T00:00:00.000000000Z agent:coder import content — "
                    + "**Reopened 2026-02-15** after the first brew.");
            int later = body.indexOf("- 2026-03-02T00:00:00.000000000Z agent:coder import content — "
                    + "**2026-03-02** Reopened for the [timings](../ticket/TICKET-0006-timings.md).");
            int from = body.indexOf("agent:coder import content — imported from chart/map.md");
            int imported = body.indexOf("agent:coder import content — imported\n");
            assertTrue(reopened > 0 && later > reopened && from > later && imported > from, body);
        }

        @Test
        void undatedNotesAndWhatDecisionsSoFarHoldsBesidesTicketLinesGoToNotes() throws IOException {
            imports("--driver", "agent");
            var body = file("MAP-0001");
            var notes = body.substring(body.indexOf("## Notes"), body.indexOf("## Not yet specified"));
            assertTrue(notes.contains("- Brewing is a domain term."), notes);
            assertTrue(notes.contains("> A note without a date."), notes);
            assertTrue(notes.contains("Settled while charting: tea only."), notes);
            assertTrue(notes.contains("- A bullet without a ticket, about [the glossary](../../chart/glossary.md)."),
                    notes);
            assertFalse(body.contains("one line per closed ticket"), body);
            assertFalse(body.contains("## Decisions so far"), body);
        }

        @Test
        void theMapHasTheFourSectionsAMissingOneAddedEmpty() throws IOException {
            imports("--driver", "agent");
            var body = file("MAP-0001");
            int destination = body.indexOf("## Destination");
            int notes = body.indexOf("## Notes");
            int notYet = body.indexOf("## Not yet specified\n\n## Out of scope");
            int out = body.indexOf("## Out of scope\n\n- Coffee.");
            assertTrue(destination > 0 && notes > destination && notYet > notes && out > notYet, body);
        }

        @Test
        void aResolvedTicketsGistIsItsDecisionsLineWithLinksFromTheMap() {
            imports("--driver", "agent");
            assertEquals("brewing is a state machine of four states, see "
                    + "[ADR 1](../../docs/adr/ADR-0001-brewing-states.md).", frontmatter("TICKET-0001").get("gist"));
            assertEquals("no cache, as [Timings](../ticket/TICKET-0006-timings.md) show.",
                    frontmatter("TICKET-0002").get("gist"));
            assertEquals("a cold brew starts in 40 ms.", frontmatter("TICKET-0006").get("gist"));
        }

        @Test
        void theLabelGivesTheKindAndDriverGoesToTheErrand() {
            imports("--driver", "human");
            assertEquals("errand", frontmatter("TICKET-0005").get("kind"));
            assertEquals("human", frontmatter("TICKET-0005").get("driver"));
            assertEquals("prototype", frontmatter("TICKET-0003").get("kind"));
            assertFalse(frontmatter("TICKET-0003").containsKey("driver"));
            assertEquals("open", frontmatter("TICKET-0003").get("status"));
        }

        @Test
        void blockedByBecomesDependsOnAndAmendedByAnAmendsRef() {
            imports("--driver", "agent");
            assertEquals(List.of("part-of MAP-0001", "depends-on TICKET-0003"), refs("TICKET-0005"));
            assertEquals(List.of("part-of MAP-0001", "depends-on TICKET-0001", "amends TICKET-0001"),
                    refs("TICKET-0002"));
            assertEquals(List.of("part-of MAP-0001"), refs("TICKET-0001"));
        }

        private List<String> refs(String handle) {
            return list(frontmatter(handle).get("refs")).stream().map(r -> r.get("rel") + " " + r.get("handle"))
                    .toList();
        }

        @Test
        void linksFollowTheirFilesAdrLinksPointAtTheAdrAndOthersAreRebased() throws IOException {
            var imported = imports("--driver", "agent");
            var first = file("TICKET-0001");
            assertTrue(first.contains("The [states](#resolution) answer it."), first);
            assertTrue(first.contains("[ADR 1](../../docs/adr/ADR-0001-brewing-states.md#states)"), first);
            assertTrue(first.contains("> Amended by [Cache survey](TICKET-0002-cache-survey.md): no cache"), first);
            assertTrue(file("TICKET-0002").contains("[Brewing model](TICKET-0001-brewing-model.md)"));
            var timings = file("TICKET-0006");
            assertTrue(timings.contains("[ADR 99](../../adr/0099-timing-budget.md)"), timings);
            assertTrue(timings.contains("[timings.csv](../../chart/data/timings.csv)"), timings);
            assertEquals(List.of(Map.of("source", "chart/tickets/006-timings.md",
                    "link", "../../adr/0099-timing-budget.md")), imported.get("warnings"));
        }

        @Test
        void eachTicketGetsItsH1AndAHistoryNamingItsSourceAndAssignee() throws IOException {
            imports("--driver", "agent");
            assertTrue(file("TICKET-0001").contains("\n# Brewing model\n\n## Question\n"));
            assertTrue(file("TICKET-0003").contains("agent:coder import content — imported from "
                    + "chart/tickets/003-kettle-prototype.md, assignee: Jane Doe\n"));
            assertTrue(file("TICKET-0002").contains("agent:coder import content — imported from "
                    + "chart/tickets/002-cache-survey.md\n"));
        }

        @Test
        void theImportedRoadmapLintsCleanAndShowsItsDecisions() {
            imports("--driver", "agent");
            assertEquals(0, roadmap.run("at-roadmap", "lint").exit());
            var map = (String) ok(roadmap, "at-roadmap", "show", "MAP-0001").get("body");
            assertTrue(map.contains("## Decisions so far\n\n- [Brewing model](../ticket/TICKET-0001-brewing-model.md)"
                    + ": brewing is a state machine"), map);
        }

        @Test
        void ticketShowAddsNoSecondAmendedByLine() {
            imports("--driver", "agent");
            var body = (String) ok(roadmap, "at-roadmap", "ticket", "show", "TICKET-0001").get("body");
            assertEquals(1, body.split("Amended by", -1).length - 1, body);
        }

        @Test
        void aTakenHandleIsRenumbered() {
            var other = (String) ok(roadmap, "at-roadmap", "create", "--title", "Other",
                    "--destination", "Elsewhere.").get("handle");
            ok(roadmap, "at-roadmap", "ticket", "create", "--map", other, "--kind", "research", "--title", "Taken",
                    "--question", "Taken?");
            var imported = imports("--driver", "agent");
            var first = list(imported.get("tickets")).get(0);
            assertEquals("TICKET-0007", first.get("handle"));
            assertEquals("TICKET-0001", first.get("renumbered"));
            assertEquals("MAP-0002", ((Map<?, ?>) imported.get("map")).get("handle"));
        }

        @Test
        void dryRunWritesNothingAndAnswersAsTheImportWill() throws IOException {
            var dry = imports("--driver", "agent", "--dry-run");
            assertTrue(nothingWritten());
            assertEquals(dry, imports("--driver", "agent"));
        }

        @Test
        void mdRendersTheResponseAsTables() {
            var run = cli.run("at-wayfinder", args("--driver", "agent", "--format", "md"));
            assertEquals(0, run.exit(), run.stderr());
            assertTrue(run.stdout().matches("(?s).*\\| chart/tickets/001-brewing-model\\.md +\\| TICKET-0001 +\\|.*"),
                    run.stdout());
            assertTrue(run.stdout().contains("- **handle**: MAP-0001\n- **path**: roadmap/map/MAP-0001-"),
                    run.stdout());
            assertTrue(run.stdout().contains("../../adr/0099-timing-budget.md"), run.stdout());
        }
    }

    /** Run from outside the Workspace with {@code --workspace}: sources do not depend on where the caller stands. */
    @Nested
    class Sources {

        private Map<String, Object> importsFromOutside(String mapFile) {
            cli.environment().cd(dir);
            return ok(cli, "at-wayfinder", "import", mapFile, "--dialect", "frontmatter", "--driver", "agent",
                    "--workspace", "ws");
        }

        @Test
        void aChartInTheWorkspaceIsNamedRelativeToTheWorkspaceRoot() throws IOException {
            var imported = importsFromOutside("ws/" + MAP);
            assertEquals(MAP, imported.get("source"));
            assertEquals("chart/tickets/001-brewing-model.md", list(imported.get("tickets")).get(0).get("source"));
            assertTrue(file("MAP-0001").contains("agent:coder import content — imported from chart/map.md\n"),
                    file("MAP-0001"));
            assertTrue(file("TICKET-0002").contains("agent:coder import content — imported from "
                    + "chart/tickets/002-cache-survey.md\n"));
        }

        @Test
        void aChartOutsideTheWorkspaceIsNamedByItsAbsolutePath() throws IOException {
            var outside = dir.resolve("outside");
            Files.move(ws.resolve("chart"), outside);
            var chart = outside.toAbsolutePath().normalize().toString().replace('\\', '/');
            var imported = importsFromOutside("outside/map.md");
            assertEquals(chart + "/map.md", imported.get("source"));
            assertEquals(chart + "/tickets/001-brewing-model.md", list(imported.get("tickets")).get(0).get("source"));
            assertTrue(file("MAP-0001").contains("agent:coder import content — imported from " + chart + "/map.md\n"),
                    file("MAP-0001"));
            assertTrue(file("TICKET-0002").contains("agent:coder import content — imported from " + chart
                    + "/tickets/002-cache-survey.md\n"));
        }
    }

    @Nested
    class Refused {

        private List<Map<String, Object>> files(String... more) throws IOException {
            var run = cli.run("at-wayfinder", args(more.length == 0 ? new String[] {"--driver", "agent"} : more));
            assertEquals(5, run.exit(), run.stderr() + run.stdout());
            assertTrue(nothingWritten());
            return list(run.problem().get("files"));
        }

        private void violates(List<Map<String, Object>> files, String source, String part) {
            var violations = files.stream().filter(f -> source.equals(f.get("source")))
                    .flatMap(f -> ((List<?>) f.get("violations")).stream()).map(String::valueOf).toList();
            assertTrue(violations.stream().anyMatch(v -> v.contains(part)),
                    () -> source + " should violate '" + part + "': " + files);
        }

        @Test
        void aClosedTicketWithoutAResolution() throws IOException {
            edit("tickets/006-timings.md", t -> t.substring(0, t.indexOf("## Resolution")));
            violates(files(), "chart/tickets/006-timings.md", "Resolution");
        }

        @Test
        void anOpenTicketWithAResolution() throws IOException {
            edit("tickets/003-kettle-prototype.md", t -> t + "\n## Resolution\n\nA dial.\n");
            violates(files(), "chart/tickets/003-kettle-prototype.md", "Resolution");
        }

        @Test
        void anUnknownLabel() throws IOException {
            edit("tickets/003-kettle-prototype.md", t -> t.replace("[wayfinder:prototype]",
                    "[wayfinder:prototype, urgent]"));
            violates(files(), "chart/tickets/003-kettle-prototype.md", "urgent");
        }

        @Test
        void aMissingIdTitleOrStatus() throws IOException {
            edit("tickets/002-cache-survey.md", t -> t.replace("id: 002\n", ""));
            edit("tickets/003-kettle-prototype.md", t -> t.replace("title: Kettle prototype\n", ""));
            edit("tickets/006-timings.md", t -> t.replace("status: closed\n", ""));
            var files = files();
            violates(files, "chart/tickets/002-cache-survey.md", "id");
            violates(files, "chart/tickets/003-kettle-prototype.md", "title");
            violates(files, "chart/tickets/006-timings.md", "status");
        }

        @Test
        void blockedByOutsideTheBatchOrItself() throws IOException {
            edit("tickets/005-export-recipes.md", t -> t.replace("blocked_by: [3]", "blocked_by: [4, 5]"));
            var files = files();
            violates(files, "chart/tickets/005-export-recipes.md", "4");
            violates(files, "chart/tickets/005-export-recipes.md", "itself");
        }

        @Test
        void aFileNameContradictingTheId() throws IOException {
            edit("tickets/006-timings.md", t -> t.replace("id: 6\n", "id: 8\n"));
            violates(files(), "chart/tickets/006-timings.md", "8");
        }

        @Test
        void aResolvedTicketWithoutADecisionsLine() throws IOException {
            edit("map.md", t -> t.replace("- [Timings](tickets/006-timings.md): a cold brew starts in 40 ms.\n", ""));
            violates(files(), "chart/tickets/006-timings.md", "Decisions so far");
        }

        @Test
        void aClosedMap() throws IOException {
            edit("map.md", t -> t.replace("status: open", "status: closed"));
            violates(files(), MAP, "closed");
        }

        @Test
        void aCycleThatImportBatchFinds() throws IOException {
            edit("tickets/003-kettle-prototype.md", t -> t.replace("blocked_by: []", "blocked_by: [5]"));
            var files = files();
            assertTrue(files.stream().anyMatch(f -> String.valueOf(f.get("source")).startsWith("chart/tickets/00")),
                    files::toString);
        }
    }

    @Nested
    class Usage {

        @Test
        void anErrandNeedsDriver() throws IOException {
            assertEquals(2, cli.run("at-wayfinder", args()).exit());
            assertTrue(nothingWritten());
        }

        @Test
        void dialectIsRequiredAndAnUnknownOneRefused() {
            assertEquals(2, cli.run("at-wayfinder", "import", MAP, "--driver", "agent").exit());
            assertEquals(2, cli.run("at-wayfinder", "import", MAP, "--dialect", "markdown", "--driver", "agent")
                    .exit());
        }

        @Test
        void theContractPassesTheStartupChecks() {
            var run = cli.run("at-wayfinder", "import", "--help");
            assertEquals(0, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("--dialect"), run.stdout());
        }
    }
}
