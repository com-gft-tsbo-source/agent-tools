package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Writing Maps and tickets that already have a past with {@code at-roadmap import-batch} (Detailing the roadmap
 * import items 2 to 4): all or none, wished Handles, dated History, refs by key, links rebased.
 */
class ImportCliTest extends RoadmapFixture {

    static final String MAP_BODY = """
            # Roadmap of Example

            ## Destination

            A working example.

            ## Notes

            Started from [the first ticket](tickets/001-first.md); see [the vision](../VISION.md).

            ## Not yet specified

            ## Out of scope
            """;

    static Map<String, Object> doc(String key, String source, String type, String handle, String title, String status,
            Map<String, Object> fields, List<Map<String, Object>> refs, String body) {
        var doc = new LinkedHashMap<String, Object>();
        doc.put("key", key);
        doc.put("source", source);
        doc.put("type", type);
        if (handle != null) {
            doc.put("handle", handle);
        }
        doc.put("title", title);
        doc.put("status", status);
        doc.put("fields", fields);
        doc.put("refs", refs);
        doc.put("body", body);
        return doc;
    }

    static Map<String, Object> map() {
        var map = doc("map", "old/map.md", "map", null, "Roadmap of Example", "active", Map.of(), List.of(), MAP_BODY);
        map.put("history", List.of(Map.of("at", "2026-11-01", "text", "Charted."),
                Map.of("at", "2026-11-03T10:00:00Z", "text", "[First](tickets/001-first.md) resolved.")));
        return map;
    }

    static Map<String, Object> ref(String rel, String key) {
        return Map.of("rel", rel, "key", key);
    }

    static Map<String, Object> ticket(String key, int number, String title, String status, Map<String, Object> fields,
            List<Map<String, Object>> refs, String resolution) {
        var slug = title.toLowerCase();
        var body = "# " + title + "\n\n## Question\n\nWhat about " + title + "?\n"
                + (resolution == null ? "" : "\n## Resolution\n\n" + resolution + "\n");
        return doc(key, "old/tickets/%03d-%s.md".formatted(number, slug), "ticket", "TICKET-%04d".formatted(number),
                title, status, fields, refs, body);
    }

    /** A Map, a resolved ticket amended by another resolved one, an open errand and a ruled-out prototype. */
    static List<Map<String, Object>> example() {
        return List.of(map(),
                ticket("t1", 1, "First", "resolved", Map.of("kind", "grilling", "gist", "We do A."),
                        List.of(ref("part-of", "map")),
                        "> Amended by [Third](003-third.md): more.\n\nA, as [the vision](../../VISION.md) says."),
                ticket("t3", 3, "Third", "resolved", Map.of("kind", "research", "gist", "C.", "resolved",
                        "2026-11-05T12:00:00.000000000Z"), List.of(ref("amends", "t1"), ref("depends-on", "t1"),
                        ref("part-of", "map")), "C."),
                ticket("t4", 4, "Fourth", "open", Map.of("kind", "errand", "driver", "human"),
                        List.of(ref("part-of", "map"), ref("depends-on", "t3")), null),
                ticket("t5", 5, "Fifth", "out-of-scope", Map.of("kind", "prototype", "reason", "Not needed."),
                        List.of(ref("part-of", "map")), null));
    }

    CliHarness.Run importing(List<Map<String, Object>> documents, String... more) throws IOException {
        var body = new LinkedHashMap<String, Object>();
        body.put("documents", documents);
        var file = dir.resolve("batch.json");
        Files.writeString(file, new GsonJsonCodec().write(body));
        var args = new ArrayList<>(List.of("import-batch", "--body", "@" + file));
        args.addAll(List.of(more));
        return run(args.toArray(String[]::new));
    }

    @SuppressWarnings("unchecked")
    Map<String, Map<String, Object>> imported(List<Map<String, Object>> documents) throws IOException {
        var run = importing(documents);
        assertEquals(0, run.exit(), run.stderr() + run.stdout());
        var out = new LinkedHashMap<String, Map<String, Object>>();
        ((List<Map<String, Object>>) run.jsonObject().get("documents")).forEach(d -> out.put((String) d.get("key"), d));
        return out;
    }

    String text(String handle) throws IOException {
        return Files.readString(file(handle));
    }

    boolean nothingWritten() {
        return !Files.exists(ws.resolve("roadmap"));
    }

    @Nested
    class Writing {

        @Test
        void keepsTheWishedHandlesAndGivesTheMapTheNextFreeOne() throws IOException {
            var out = imported(example());
            assertEquals("MAP-0001", out.get("map").get("handle"));
            assertEquals(List.of("TICKET-0001", "TICKET-0003", "TICKET-0004", "TICKET-0005"),
                    List.of("t1", "t3", "t4", "t5").stream().map(k -> out.get(k).get("handle")).toList());
            out.values().forEach(d -> assertEquals("", d.get("renumbered")));
            assertEquals("roadmap/ticket/TICKET-0003-third.md", out.get("t3").get("path"));
            assertTrue(((String) out.get("t3").get("id")).startsWith("TICKET-"));
        }

        @Test
        void writesStatusesAndTheToolFields() throws IOException {
            imported(example());
            var first = frontmatter("TICKET-0001");
            assertEquals("resolved", first.get("status"));
            assertEquals("We do A.", first.get("gist"));
            assertEquals("2026-11-10T09:00:00.000000000Z", first.get("resolved"));
            assertEquals("2026-11-10T09:00:00.000000000Z", first.get("created"));
            assertEquals("agent:meta", first.get("author"));
            assertEquals("2026-11-05T12:00:00.000000000Z", frontmatter("TICKET-0003").get("resolved"));
            assertEquals("human", frontmatter("TICKET-0004").get("driver"));
            assertEquals("open", frontmatter("TICKET-0004").get("status"));
            assertEquals("Not needed.", frontmatter("TICKET-0005").get("reason"));
            assertEquals("active", frontmatter("MAP-0001").get("status"));
            ok("lint");
        }

        @Test
        void ordersTheRefsPartOfFirstAndResolvesKeys() throws IOException {
            imported(example());
            var refs = refs("TICKET-0003");
            assertEquals(List.of("part-of", "depends-on", "amends"), refs.stream().map(r -> r.get("rel")).toList());
            assertEquals(List.of("MAP-0001", "TICKET-0001", "TICKET-0001"),
                    refs.stream().map(r -> r.get("handle")).toList());
        }

        @Test
        void appendsTheDatedHistoryThenImported() throws IOException {
            imported(example());
            var map = text("MAP-0001");
            int charted = map.indexOf("- 2026-11-01T00:00:00.000000000Z agent:meta import content — Charted.");
            int resolved = map.indexOf("- 2026-11-03T10:00:00.000000000Z agent:meta import content — [First]");
            int imported = map.indexOf("- 2026-11-10T09:00:00.000000000Z r1 agent:meta import content — imported");
            assertTrue(charted > 0 && charted < resolved && resolved < imported, map);
            assertTrue(text("TICKET-0001").contains("r1 agent:meta import content — imported"));
        }

        @Test
        void rebasesLinksAndLetsLinksBetweenTheBatchFollowTheirFiles() throws IOException {
            imported(example());
            var map = text("MAP-0001");
            assertTrue(map.contains("[the first ticket](../ticket/TICKET-0001-first.md)"), map);
            assertTrue(map.contains("[the vision](../../VISION.md)"), map);
            assertTrue(map.contains("[First](../ticket/TICKET-0001-first.md) resolved."), map);
            var first = text("TICKET-0001");
            assertTrue(first.contains("> Amended by [Third](TICKET-0003-third.md): more."), first);
            assertTrue(first.contains("[the vision](../../VISION.md)"), first);
        }

        @Test
        void addsNoComputedAmendedByLineWhenTheBodyNamesTheAmender() throws IOException {
            imported(example());
            var shown = ok("ticket", "show", "TICKET-0001");
            assertEquals(List.of("TICKET-0003"), shown.get("amended-by"));
            var body = (String) shown.get("body");
            assertEquals(body.indexOf("Amended by"), body.lastIndexOf("Amended by"), body);
        }

        @Test
        void makesTheImportedTicketsWorkable() throws IOException {
            imported(example());
            assertEquals("TICKET-0004", ok("next").get("handle"));
            assertEquals("TICKET-0006", ticket("MAP-0001", "grilling", "Sixth"));
        }

        @Test
        void renumbersATakenHandleAndKeepsAGap() throws IOException {
            var other = map("Other");
            ticket(other, "grilling", "Taken");
            var out = imported(List.of(map(),
                    ticket("t1", 1, "First", "open", Map.of("kind", "grilling"), List.of(ref("part-of", "map")), null),
                    ticket("t7", 7, "Seventh", "open", Map.of("kind", "grilling"), List.of(ref("part-of", "map")),
                            null)));
            assertEquals("MAP-0002", out.get("map").get("handle"));
            assertEquals("TICKET-0008", out.get("t1").get("handle"));
            assertEquals("TICKET-0001", out.get("t1").get("renumbered"));
            assertEquals("TICKET-0007", out.get("t7").get("handle"));
            assertEquals("", out.get("t7").get("renumbered"));
        }

        @Test
        void putsTicketsIntoAMapOfTheStoreAndResolvesRefsIntoOtherStores() throws IOException {
            OtherOwnersModule.document(SPEC, SPEC_ID, "spec", "approved", 1);
            var existing = map("Existing");
            var t = ticket("t1", 1, "First", "open", Map.of("kind", "grilling"),
                    List.of(Map.of("rel", "derives-from", "handle", SPEC), Map.of("rel", "part-of", "handle", existing)),
                    null);
            imported(List.of(t));
            assertEquals(List.of("part-of", "derives-from"), refs("TICKET-0001").stream().map(r -> r.get("rel"))
                    .toList());
            assertEquals(SPEC_ID, refs("TICKET-0001").get(1).get("id"));
        }

        @Test
        void storesATaskGivenByDocumentIdByItsHandle() throws IOException {
            OtherOwnersModule.document(DetailCliTest.TASK, DetailCliTest.TASK_ID, "task", "open", 1);
            imported(List.of(map(), ticket("t1", 1, "First", "open", Map.of("kind", "detail", "tasks",
                    List.of(DetailCliTest.TASK_ID)), List.of(ref("part-of", "map")), null)));
            assertEquals(List.of(DetailCliTest.TASK), frontmatter("TICKET-0001").get("tasks"));
        }

        @Test
        void writesATemplateGivenAmongTheFields() throws IOException {
            imported(List.of(map(), ticket("t1", 1, "First", "open", Map.of("kind", "grilling", "template",
                    "author/target-adr"), List.of(ref("part-of", "map")), null)));
            assertEquals("author/target-adr", frontmatter("TICKET-0001").get("template"));
        }

        @Test
        void writesNothingOnADryRun() throws IOException {
            var run = importing(example(), "--dry-run");
            assertEquals(0, run.exit(), run.stderr());
            @SuppressWarnings("unchecked")
            var docs = (List<Map<String, Object>>) run.jsonObject().get("documents");
            assertEquals("TICKET-0001", docs.get(1).get("handle"));
            assertEquals("roadmap/map/MAP-0001-roadmap-of-example.md", docs.get(0).get("path"));
            assertEquals("", docs.get(1).get("id"));
            assertTrue(nothingWritten());
        }

        @Test
        void readsAsATableInMarkdown() throws IOException {
            var run = importing(example(), "--format", "md");
            assertEquals(0, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("| key "), run.stdout());
            assertTrue(run.stdout().contains("| t3 "), run.stdout());
        }
    }

    @Nested
    class Refusing {

        @SuppressWarnings("unchecked")
        List<String> violations(String key, List<Map<String, Object>> documents) throws IOException {
            var run = importing(documents);
            assertEquals(5, run.exit(), run.stdout() + run.stderr());
            assertTrue(nothingWritten());
            var broken = (List<Map<String, Object>>) run.problem().get("documents");
            return broken.stream().filter(d -> key.equals(d.get("key"))).findFirst()
                    .map(d -> (List<String>) d.get("violations")).orElseThrow(() -> new AssertionError(broken));
        }

        static Map<String, Object> grilling(String key, int number, String status, Map<String, Object> more,
                List<Map<String, Object>> refs) {
            var fields = new LinkedHashMap<String, Object>(Map.of("kind", "grilling"));
            fields.putAll(more);
            return ticket(key, number, "T" + number, status, fields, refs, null);
        }

        static boolean names(List<String> violations, String text) {
            return violations.stream().anyMatch(v -> v.contains(text));
        }

        @Test
        void noDeclarationOfWhatItAmendsIsAccepted() throws IOException {
            var t = (String) imported(List.of(map(), grilling("t1", 1, "open", Map.of(),
                    List.of(ref("part-of", "map"))))).get("t1").get("handle");

            assertTrue(run("lint", t).stdout().contains("does not say what it amends"));
        }

        @Test
        void aCycle() throws IOException {
            var v = violations("t2", List.of(map(),
                    grilling("t1", 1, "open", Map.of(), List.of(ref("part-of", "map"), ref("depends-on", "t2"))),
                    grilling("t2", 2, "open", Map.of(), List.of(ref("part-of", "map"), ref("depends-on", "t1")))));
            assertTrue(names(v, "would close a cycle"), v.toString());
        }

        @Test
        void aDecisionMark() throws IOException {
            for (var field : Map.of("decided-by", "agent", "session", "grilling").entrySet()) {
                var v = violations("t1", List.of(map(), grilling("t1", 1, "resolved", Map.of("gist", "G.",
                        field.getKey(), field.getValue()), List.of(ref("part-of", "map")))));
                assertTrue(names(v, "fields." + field.getKey() + " is kept by at-roadmap"), v.toString());
            }
        }

        @Test
        void aResolvedTicketWithoutAGist() throws IOException {
            var v = violations("t1", List.of(map(), grilling("t1", 1, "resolved", Map.of(),
                    List.of(ref("part-of", "map")))));
            assertTrue(names(v, "gist"), v.toString());
            var detail = String.valueOf(importing(List.of(map(), grilling("t1", 1, "resolved", Map.of(),
                    List.of(ref("part-of", "map"))))).problem().get("detail"));
            assertTrue(detail.endsWith("t1: A resolved ticket has a gist. Nothing was written."), detail);
        }

        @Test
        void aRuledOutTicketWithoutAReason() throws IOException {
            var v = violations("t1", List.of(map(), grilling("t1", 1, "out-of-scope", Map.of(),
                    List.of(ref("part-of", "map")))));
            assertTrue(names(v, "reason"), v.toString());
        }

        @Test
        void aClaimedTicketOrAMapThatIsNotActive() throws IOException {
            assertEquals(2, importing(List.of(map(), grilling("t1", 1, "claimed", Map.of(),
                    List.of(ref("part-of", "map"))))).exit());
            var notActive = map();
            notActive.put("status", "open");
            assertTrue(names(violations("map", List.of(notActive)), "active"));
            var ticket = grilling("t1", 1, "active", Map.of(), List.of(ref("part-of", "map")));
            assertTrue(names(violations("t1", List.of(map(), ticket)), "open, resolved, out-of-scope or withdrawn"));
            assertTrue(nothingWritten());
        }

        @Test
        void aDriverThatDoesNotFitTheKind() throws IOException {
            var v = violations("t1", List.of(map(), grilling("t1", 1, "open", Map.of("driver", "agent"),
                    List.of(ref("part-of", "map")))));
            assertTrue(names(v, "driver"), v.toString());
            var errand = ticket("t2", 2, "Errand", "open", Map.of("kind", "errand"), List.of(ref("part-of", "map")),
                    null);
            assertTrue(names(violations("t2", List.of(map(), errand)), "driver"));
        }

        @Test
        void aTemplateOnADetailTicket() throws IOException {
            OtherOwnersModule.document(DetailCliTest.TASK, DetailCliTest.TASK_ID, "task", "open", 1);
            var v = violations("t1", List.of(map(), ticket("t1", 1, "First", "open", Map.of("kind", "detail",
                    "tasks", List.of(DetailCliTest.TASK), "template", "ticket/x"), List.of(ref("part-of", "map")),
                    null)));
            assertTrue(names(v, "a Detail ticket has no template"), v.toString());
        }

        @Test
        void aRefToAnUnknownKeyOrADuplicateKey() throws IOException {
            var v = violations("t1", List.of(map(), grilling("t1", 1, "open", Map.of(),
                    List.of(ref("part-of", "map"), ref("depends-on", "nope")))));
            assertTrue(names(v, "nope"), v.toString());
            var twice = violations("map", List.of(map(), map()));
            assertTrue(names(twice, "key"), twice.toString());
        }

        @Test
        void aTicketWithoutItsMap() throws IOException {
            var v = violations("t1", List.of(grilling("t1", 1, "open", Map.of(), List.of())));
            assertTrue(names(v, "part-of"), v.toString());
        }

        @Test
        void aFieldAtRoadmapKeeps() throws IOException {
            var v = violations("t1", List.of(map(), grilling("t1", 1, "open", Map.of("run", "RUN-0001"),
                    List.of(ref("part-of", "map")))));
            assertTrue(names(v, "run"), v.toString());
        }

        @Test
        void aDetailTicketNamingAnUnknownTask() throws IOException {
            OtherOwnersModule.document(DetailCliTest.TASK, DetailCliTest.TASK_ID, "task", "open", 1);
            var batch = List.of(map(), ticket("t1", 1, "First", "open", Map.of("kind", "detail", "tasks",
                    List.of(DetailCliTest.TASK, "T-0099")), List.of(ref("part-of", "map")), null));
            assertEquals(List.of("T-0099 is no Task in at-task's store"), violations("t1", batch));
            var dry = importing(batch, "--dry-run");
            assertEquals(5, dry.exit(), dry.stdout() + dry.stderr());
            assertTrue(nothingWritten());
        }

        @Test
        void aDateThatIsNone() throws IOException {
            var broken = map();
            broken.put("history", List.of(Map.of("at", "yesterday", "text", "Charted.")));
            assertTrue(names(violations("map", List.of(broken)), "yesterday"));
        }

        @Test
        void aReachedMapOfTheStore() throws IOException {
            var reached = map("Reached");
            cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tsbo");
            ok("reach", reached, "--revision", String.valueOf(revision(reached)));
            var run = importing(List.of(grilling("t1", 1, "open", Map.of(),
                    List.of(Map.of("rel", "part-of", "handle", reached)))));
            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("reached"), run.stderr());
            assertFalse(Files.exists(ws.resolve("roadmap/ticket")));
        }
    }

    @Test
    void namesTheOperationInTheContract() {
        var run = run("import-batch", "--help");
        assertEquals(0, run.exit(), run.stderr());
        assertTrue(run.stdout().contains("--dry-run"), run.stdout());
    }
}
