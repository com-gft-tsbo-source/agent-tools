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
 * {@code at-wayfinder import --dialect scratch} end to end (Detailing the scratch import, Ruled-out lines in the
 * scratch import), on the invented chart of {@code fixtures/scratch} copied to {@code .scratch/garden/} of a scratch
 * Workspace, with {@code at-roadmap} and {@code at-doc} run for real.
 */
class ImportScratchCliTest {

    private static final String MAP = ".scratch/garden/map.md";
    private static final String ISSUES = ".scratch/garden/issues/";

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
        var fixture = Path.of(getClass().getResource("/fixtures/scratch").toURI());
        try (Stream<Path> files = Files.walk(fixture)) {
            for (var file : files.filter(Files::isRegularFile).toList()) {
                var target = ws.resolve(".scratch/garden").resolve(fixture.relativize(file).toString());
                Files.createDirectories(target.getParent());
                Files.copy(file, target);
            }
        }
        cli = harness(new WayfinderModule());
        roadmap = harness(new RoadmapModule());
        doc = harness(new DocModule());
        ok(doc, "at-doc", "create", "--type", "adr", "--title", "Solenoid valves");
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
        var args = new ArrayList<>(List.of("import", MAP, "--dialect", "scratch"));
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
        var file = ws.resolve(".scratch/garden").resolve(path);
        Files.writeString(file, change.apply(Files.exists(file) ? Files.readString(file) : ""));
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
            assertEquals("MAP-0001", ((Map<?, ?>) imported.get("map")).get("handle"));
            var tickets = list(imported.get("tickets"));
            assertEquals(List.of("TICKET-0001", "TICKET-0002", "TICKET-0003", "TICKET-0004", "TICKET-0005",
                    "TICKET-0007"), tickets.stream().map(t -> t.get("handle")).toList());
            assertEquals(List.of("grilling", "research", "prototype", "errand", "research", "research"),
                    tickets.stream().map(t -> t.get("kind")).toList());
            assertEquals(List.of("resolved", "resolved", "open", "open", "out-of-scope", "open"),
                    tickets.stream().map(t -> t.get("status")).toList());
            assertEquals(ISSUES + "01-valve-choice.md", tickets.get(0).get("source"));
            assertEquals("roadmap/ticket/TICKET-0001-valve-choice.md", tickets.get(0).get("path"));
            assertTrue(tickets.stream().allMatch(t -> "".equals(t.get("renumbered"))));
        }

        @Test
        void theMapIsActiveTitledByItsH1OrByTitle() throws IOException {
            imports("--driver", "agent");
            assertEquals("active", frontmatter("MAP-0001").get("status"));
            assertEquals("Watering the garden", frontmatter("MAP-0001").get("title"));
            assertTrue(file("MAP-0001").contains("\n# Watering the garden\n"));
        }

        @Test
        void aMapWithoutAnH1TakesTitleAndKeepsItsNotesAndSections() throws IOException {
            edit("map.md", t -> t.replace("# Watering the garden\n\n", ""));
            imports("--driver", "agent", "--title", "Garden");
            var body = file("MAP-0001");
            assertEquals("Garden", frontmatter("MAP-0001").get("title"));
            assertTrue(body.contains("\n# Garden\n\n## Destination\n\nThe garden waters itself"), body);
            assertTrue(body.contains("agent:coder import content — **2026-04-10** Narrowed"), body);
            assertTrue(body.contains("> A note without a date."), body);
        }

        @Test
        void theMapsNotesDecisionsAndSectionsAreReadAsInFrontmatter() throws IOException {
            imports("--driver", "agent");
            var body = file("MAP-0001");
            assertTrue(body.contains("- 2026-04-10T00:00:00.000000000Z agent:coder import content — "
                    + "**2026-04-10** Narrowed to the [valve choice](../ticket/TICKET-0001-valve-choice.md)."), body);
            var notes = body.substring(body.indexOf("## Notes"), body.indexOf("## Not yet specified"));
            assertTrue(notes.contains("- Bed is a domain term.") && notes.contains("> A note without a date."), notes);
            assertFalse(body.contains("## Decisions so far"), body);
            assertTrue(body.indexOf("## Destination") < body.indexOf("## Notes")
                    && body.indexOf("## Not yet specified\n\n- Winter mode.") > 0, body);
        }

        @Test
        void aResolvedTicketsGistIsItsDecisionsLineWithLinksFromTheMap() {
            imports("--driver", "agent");
            assertEquals("solenoid valves, see [ADR 1](../../docs/adr/ADR-0001-solenoid-valves.md).",
                    frontmatter("TICKET-0001").get("gist"));
            assertEquals("rain sensors pay off, as the [Valve choice](../ticket/TICKET-0001-valve-choice.md) shows.",
                    frontmatter("TICKET-0002").get("gist"));
        }

        @Test
        void aWontfixTicketIsOutOfScopeWithItsOutOfScopeLineAsReasonDroppedFromTheSection() throws IOException {
            imports("--driver", "agent");
            assertEquals("out-of-scope", frontmatter("TICKET-0005").get("status"));
            assertEquals("mowing is not watering, see the [Valve choice](../ticket/TICKET-0001-valve-choice.md).",
                    frontmatter("TICKET-0005").get("reason"));
            var body = file("MAP-0001");
            var out = body.substring(body.indexOf("## Out of scope"), body.indexOf("## History"));
            assertTrue(out.contains("<!-- closed, never graduates -->") && out.contains("- Greenhouse."), out);
            assertFalse(out.contains("Lawn robot"), out);
            var shown = (String) ok(roadmap, "at-roadmap", "show", "MAP-0001").get("body");
            assertEquals(1, shown.split("\\[Lawn robot]", -1).length - 1, shown);
            assertTrue(shown.contains("- [Lawn robot](../ticket/TICKET-0005-lawn-robot.md): mowing is not watering"),
                    shown);
        }

        @Test
        void absentClaimedAndTheTriageRolesStayOpenAndUnclaimed() throws IOException {
            imports("--driver", "agent");
            for (var handle : List.of("TICKET-0003", "TICKET-0004", "TICKET-0007")) {
                assertEquals("open", frontmatter(handle).get("status"), handle);
            }
        }

        @Test
        void everyTriageRoleIsOpen() throws IOException {
            for (var role : List.of("needs-triage", "needs-info", "ready-for-human")) {
                edit("issues/07-frost-alert.md", t -> t.replaceFirst("Status: .*", "Status: " + role));
                var imported = imports("--driver", "agent", "--dry-run");
                assertEquals("open", list(imported.get("tickets")).get(5).get("status"), role);
            }
            assertTrue(nothingWritten());
        }

        @Test
        void typeGivesTheKindAndDriverGoesToTheErrand() {
            imports("--driver", "human");
            assertEquals("errand", frontmatter("TICKET-0004").get("kind"));
            assertEquals("human", frontmatter("TICKET-0004").get("driver"));
            assertEquals("prototype", frontmatter("TICKET-0003").get("kind"));
            assertFalse(frontmatter("TICKET-0003").containsKey("driver"));
        }

        @Test
        void blockedByBecomesDependsOnAndAmendedByAnAmendsRef() {
            imports("--driver", "agent");
            assertEquals(List.of("part-of MAP-0001", "depends-on TICKET-0003"), refs("TICKET-0004"));
            assertEquals(List.of("part-of MAP-0001", "depends-on TICKET-0001", "amends TICKET-0001"),
                    refs("TICKET-0002"));
            assertEquals(List.of("part-of MAP-0001"), refs("TICKET-0001"));
        }

        private List<String> refs(String handle) {
            return list(frontmatter(handle).get("refs")).stream().map(r -> r.get("rel") + " " + r.get("handle"))
                    .toList();
        }

        @Test
        void theHeaderLinesAreDroppedAnswerBecomesResolutionAndCommentsStay() throws IOException {
            imports("--driver", "agent");
            var first = file("TICKET-0001");
            assertTrue(first.contains("\n# Valve choice\n\n## Question\n"), first);
            assertTrue(first.contains("\n## Resolution\n\n> Amended by [Rain survey](TICKET-0002-rain-survey.md)"),
                    first);
            assertFalse(first.contains("Type:") || first.contains("Status:") || first.contains("## Answer"), first);
            var drip = file("TICKET-0003");
            assertTrue(drip.contains("\n# Drip prototype\n\n## Question\n"), drip);
            assertFalse(drip.contains("**Type:**"), drip);
            var survey = file("TICKET-0002");
            assertTrue(survey.contains("## Comments\n\n- Ann: the sensor on bed 3 drifted."), survey);
            assertFalse(survey.contains("Blocked by"), survey);
        }

        @Test
        void linksFollowTheirFilesAdrLinksPointAtTheAdrAndOthersAreRebased() throws IOException {
            var imported = imports("--driver", "agent");
            var first = file("TICKET-0001");
            assertTrue(first.contains("The [answer](#resolution) says."), first);
            assertTrue(first.contains("[ADR 1](../../docs/adr/ADR-0001-solenoid-valves.md#choice)"), first);
            var survey = file("TICKET-0002");
            assertTrue(survey.contains("[Valve choice](TICKET-0001-valve-choice.md)"), survey);
            assertTrue(survey.contains("[readings](../../.scratch/garden/data/readings.csv)"), survey);
            assertEquals(List.of(), imported.get("warnings"));
        }

        @Test
        void theHistoryNamesTheSourceAndTheStatusGiven() throws IOException {
            imports("--driver", "agent");
            assertTrue(file("TICKET-0003").contains("agent:coder import content — imported from " + ISSUES
                    + "03-drip-prototype.md, status: claimed\n"));
            assertTrue(file("TICKET-0007").contains("agent:coder import content — imported from " + ISSUES
                    + "07-frost-alert.md, status: ready-for-agent\n"));
            assertTrue(file("TICKET-0004").contains("agent:coder import content — imported from " + ISSUES
                    + "04-schedule-export.md\n"));
            assertTrue(file("TICKET-0001").contains("agent:coder import content — imported from " + ISSUES
                    + "01-valve-choice.md\n"));
            assertTrue(file("TICKET-0005").contains("agent:coder import content — imported from " + ISSUES
                    + "05-lawn-robot.md\n"));
        }

        @Test
        void theImportedRoadmapLintsClean() {
            imports("--driver", "agent");
            var run = roadmap.run("at-roadmap", "lint");
            assertEquals(0, run.exit(), run.stdout());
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
            assertTrue(run.stdout().matches("(?s).*\\| \\.scratch/garden/issues/05-lawn-robot\\.md +\\| TICKET-0005 "
                    + "+\\|.*\\| out-of-scope +\\|.*"), run.stdout());
            assertTrue(run.stdout().contains("- **handle**: MAP-0001\n- **path**: roadmap/map/MAP-0001-"),
                    run.stdout());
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
        void aMapWithoutAnH1AndWithoutTitle() throws IOException {
            edit("map.md", t -> t.replace("# Watering the garden\n\n", ""));
            violates(files(), MAP, "--title");
        }

        @Test
        void aResolvedTicketWithoutAnAnswer() throws IOException {
            edit("issues/01-valve-choice.md", t -> t.substring(0, t.indexOf("## Answer")));
            violates(files(), ISSUES + "01-valve-choice.md", "## Answer");
        }

        @Test
        void anOpenTicketWithAnAnswer() throws IOException {
            edit("issues/07-frost-alert.md", t -> t + "\n## Answer\n\nAt two degrees.\n");
            violates(files(), ISSUES + "07-frost-alert.md", "## Answer");
        }

        @Test
        void anUnknownStatus() throws IOException {
            edit("issues/07-frost-alert.md", t -> t.replace("Status: ready-for-agent", "Status: later"));
            violates(files(), ISSUES + "07-frost-alert.md", "later");
        }

        @Test
        void aMissingOrUnknownType() throws IOException {
            edit("issues/03-drip-prototype.md", t -> t.replace("**Type:** prototype\n", ""));
            edit("issues/07-frost-alert.md", t -> t.replace("Type: research", "Type: chore"));
            var files = files();
            violates(files, ISSUES + "03-drip-prototype.md", "Type");
            violates(files, ISSUES + "07-frost-alert.md", "chore");
        }

        @Test
        void aHeaderLineGivenTwice() throws IOException {
            edit("issues/05-lawn-robot.md", t -> t.replace("Status: wontfix\n", "Status: wontfix\nStatus: wontfix\n"));
            violates(files(), ISSUES + "05-lawn-robot.md", "more than one Status");
        }

        @Test
        void aTicketWithoutAnH1() throws IOException {
            edit("issues/07-frost-alert.md", t -> t.replace("# Frost alert\n\n", ""));
            violates(files(), ISSUES + "07-frost-alert.md", "H1");
        }

        @Test
        void aFileNameWithoutNumberOrANumberTwice() throws IOException {
            edit("issues/frost.md", t -> "# Frost\n\nType: research\n\n## Question\n\nFrost?\n");
            edit("issues/7-frost-again.md", t -> "# Frost again\n\nType: research\n\n## Question\n\nFrost?\n");
            var files = files();
            violates(files, ISSUES + "frost.md", "NN-slug.md");
            violates(files, ISSUES + "7-frost-again.md", "taken");
        }

        @Test
        void blockedByOutsideTheBatchItselfTwiceOrNoNumber() throws IOException {
            edit("issues/04-schedule-export.md", t -> t.replace("Blocked by: 3", "Blocked by: 6, 4, 3, 03, #2"));
            var files = files();
            var source = ISSUES + "04-schedule-export.md";
            violates(files, source, "names 6");
            violates(files, source, "itself");
            violates(files, source, "twice");
            violates(files, source, "#2");
        }

        @Test
        void aResolvedTicketWithoutADecisionsLine() throws IOException {
            edit("map.md", t -> t.replaceFirst("- \\[Rain survey].*\n", ""));
            violates(files(), ISSUES + "02-rain-survey.md", "Decisions so far");
        }

        @Test
        void aWontfixTicketWithoutAnOutOfScopeLine() throws IOException {
            edit("map.md", t -> t.replaceFirst("- \\[Lawn robot].*\n", ""));
            violates(files(), ISSUES + "05-lawn-robot.md", "Out of scope");
        }

        @Test
        void anOutOfScopeLineForATicketNotWontfixOrTwice() throws IOException {
            edit("map.md", t -> t + "- [Frost alert](issues/07-frost-alert.md): no frost here.\n"
                    + "- [Lawn robot](issues/05-lawn-robot.md): again.\n");
            var files = files();
            violates(files, ISSUES + "07-frost-alert.md", "is not out of scope");
            violates(files, ISSUES + "05-lawn-robot.md", "more than one line");
        }

        @Test
        void aCycleThatImportBatchFinds() throws IOException {
            edit("issues/03-drip-prototype.md", t -> t.replace("**Status:** claimed\n",
                    "**Status:** claimed\nBlocked by: 4\n"));
            var files = files();
            assertTrue(files.stream().anyMatch(f -> String.valueOf(f.get("source")).startsWith(ISSUES)),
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
    }
}
