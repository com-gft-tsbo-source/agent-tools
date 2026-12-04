package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code lint} of the roadmap store (The roadmap contract item 9; Detailing the roadmap store item 18; Shared pieces
 * for the roadmap store items 9 and 10): each rule of its {@code StorePolicy}, stale pins of open tickets, refs into
 * other stores, and the report with exit 5.
 */
class LintCliTest extends RoadmapFixture {

    private String map;

    @BeforeEach
    void setUp() {
        map = map("Parser");
    }

    /** The issues of {@code lint}, as {@code <severity> <document>: <message>}. */
    @SuppressWarnings("unchecked")
    private List<String> issues(String... refs) {
        var args = new java.util.ArrayList<>(List.of("lint"));
        args.addAll(List.of(refs));
        var run = run(args.toArray(String[]::new));
        return ((List<Map<String, Object>>) run.jsonObject().get("issues")).stream()
                .map(i -> i.get("severity") + " " + i.get("document") + ": " + i.get("message")).toList();
    }

    private void assertIssue(String expected, List<String> issues) {
        assertTrue(issues.stream().anyMatch(i -> i.contains(expected)), () -> expected + " not in " + issues);
    }

    private void replaceInFile(String handle, String from, String to) throws IOException {
        var path = file(handle);
        Files.writeString(path, Files.readString(path).replace(from, to));
        ok("reindex");
    }

    @Test
    void aCleanStoreHasNoIssues() {
        ticket(map, "research", "Lexer");
        ticket(map, "errand", "Run it");

        var report = ok("lint");

        assertEquals(3L, report.get("documents"));
        assertEquals(List.of(), report.get("issues"));
    }

    @Test
    void reportsTheResolutionAndScopeFields() throws IOException {
        var resolved = ticket(map, "research", "A");
        var ruledOut = ticket(map, "research", "B");
        var withdrawn = ticket(map, "research", "C");
        handSet(resolved, "status", "resolved");
        handSet(ruledOut, "status", "out-of-scope");
        handSet(withdrawn, "status", "withdrawn");

        var issues = issues();

        assertIssue("error " + resolved + ": A resolved ticket has a gist.", issues);
        assertIssue("error " + ruledOut + ": A ticket that is out-of-scope has a reason.", issues);
        assertIssue("error " + withdrawn + ": A ticket that is withdrawn has a reason.", issues);
    }

    @Test
    void reportsADriverThatDoesNotFitTheKind() throws IOException {
        var errand = ticket(map, "errand", "Run it");
        var research = ticket(map, "research", "Look");
        replaceInFile(errand, "driver: agent\n", "");
        handSet(research, "driver", "human");

        var issues = issues();

        assertIssue("error " + errand + ": driver: an errand names its driver", issues);
        assertIssue("error " + research + ": driver: only an errand names a driver", issues);
    }

    @Test
    void reportsAFirstRefThatIsNotTheOnlyPartOf() throws IOException {
        var blocker = ticket(map, "research", "A");
        var t = ticket(map, "research", "B", "--blocked-by", blocker);
        var lines = new java.util.ArrayList<>(Files.readString(file(t)).lines().toList());
        int partOf = lines.indexOf("  - id: " + refs(t).get(0).get("id"));
        var moved = new java.util.ArrayList<>(lines.subList(partOf, partOf + 3));
        lines.subList(partOf, partOf + 3).clear();
        lines.addAll(partOf + 3, moved);
        Files.writeString(file(t), String.join("\n", lines) + "\n");
        ok("reindex");

        assertIssue("error " + t + ": A ticket's first ref is its only part-of ref, naming its Map; its part-of ref "
                + "is not first.", issues());
    }

    @Test
    void reportsABlockingEdgeIntoAnotherStore() throws IOException {
        OtherOwnersModule.document("ADR-0007", "ADR-01M7MWR2BA5AAF4ZFV9R4MQZ5K", "adr", "approved", 3);
        var t = ticket(map, "research", "A", "--ref", "derives-from=ADR-0007");
        replaceInFile(t, "rel: derives-from", "rel: depends-on");

        assertIssue("error " + t + ": depends-on ADR-01M7MWR2BA5AAF4ZFV9R4MQZ5K points at a adr", issues());
    }

    @Test
    void warnsAboutMissingAndStoredSections() throws IOException {
        var t = ticket(map, "research", "A");
        replaceInFile(map, "## Notes\n", "## Decisions so far\n\n- [x](y): z\n\n");
        replaceInFile(t, "## Question\n", "## Ask\n");

        var issues = issues();

        assertIssue("warning " + map + ": The body has no ## Notes", issues);
        assertIssue("warning " + map + ": The body stores ## Decisions so far", issues);
        assertIssue("warning " + t + ": The body has no ## Question.", issues);
    }

    @Test
    void warnsAboutAnOpenTicketInAReachedMap() throws IOException {
        var t = ticket(map, "research", "A");
        handSet(map, "status", "reached");

        assertIssue("warning " + t + ": The ticket is open in the reached Map " + map
                + "; move it to an active Map or withdraw it.", issues());
    }

    @Test
    void warnsAboutAStalePinOfAnOpenTicketOnly() throws IOException {
        OtherOwnersModule.document(SPEC, SPEC_ID, "spec", "draft", 1);
        var open = ticket(map, "research", "A", "--ref", "derives-from=" + SPEC);
        var resolved = ticket(map, "research", "B", "--ref", "derives-from=" + SPEC);
        handSet(resolved, "status", "resolved", "gist", "Done.");
        OtherOwnersModule.document(SPEC, SPEC_ID, "spec", "draft", 2);

        var issues = issues();

        assertIssue("warning " + open + ": stale-pin: derives-from=" + SPEC + " is pinned at 1", issues);
        assertTrue(issues.stream().noneMatch(i -> i.contains(resolved)), issues::toString);
    }

    @Test
    void reportsARefToAMissingAdrThroughItsOwner() throws IOException {
        OtherOwnersModule.document("ADR-0007", "ADR-01M7MWR2BA5AAF4ZFV9R4MQZ5K", "adr", "approved", 3);
        var t = ticket(map, "research", "A", "--ref", "derives-from=ADR-0007");
        OtherOwnersModule.reset();

        assertIssue("error " + t + ": refs names ADR-01M7MWR2BA5AAF4ZFV9R4MQZ5K, which is no Document in at-doc's "
                + "store.", issues(t));
    }

    @Test
    void reportsHandEditsOfToolFields() throws IOException {
        var t = ticket(map, "research", "A");
        var path = file(t);
        Files.writeString(path, Files.readString(path).replace("status: open", "status: claimed"));

        assertIssue("error " + t + ": hand edit of Tool fields: status (recorded 'open')", issues());
        assertEquals(5, fails("hand edits of Tool fields", "ticket", "update", t, "--revision", "1", "--title",
                "x"));
    }

    /** A written record behind its file, as a lost index save leaves it (TICKET-0004 of the P2b test chart). */
    @Test
    void reindexRepairsAWrittenRecordBehindItsFile() throws IOException {
        var t = ticket(map, "grilling", "A");
        var index = ws.resolve(".agent-tools/index/roadmap.json");
        var before = Files.readString(index);
        ok("ticket", "update", t, "--revision", "1", "--title", "B");
        Files.writeString(index, before);

        assertIssue("error " + t + ": hand edit of Tool fields: revision (recorded '1')", issues());
        assertEquals(5, fails("hand edits of Tool fields", "ticket", "update", t, "--revision", "2", "--title",
                "C"));

        ok("reindex");

        assertEquals(List.of(), issues());
        assertEquals(3L, ok("ticket", "update", t, "--revision", "2", "--title", "C").get("revision"));
    }

    /** A file older than the index's record, as a branch switch leaves it (P2b review finding 7). */
    @Test
    void namesReindexForAFileOlderThanItsRecord() throws IOException {
        var t = ticket(map, "grilling", "A");
        var path = file(t);
        var before = Files.readString(path);
        ok("ticket", "update", t, "--revision", "1", "--title", "B");
        Files.writeString(path, before);

        assertIssue("error " + t + ": hand edit of Tool fields: revision (recorded '2'); every write is refused "
                + "until they are restored. The file is older than the index's record, as after switching branches: "
                + "run at-roadmap reindex.", issues());
    }

    @Test
    void namesAnExpiredLeaseThatStaysOverAHandEdit() throws IOException {
        var t = ticket(map, "errand", "A", "--driver", "agent");
        ok("claim", t, "--revision", "1");
        var path = file(t);
        Files.writeString(path, Files.readString(path).replace("revision: 2", "revision: 3"));
        cli.at(ClaimCliTest.NOW.plus(java.time.Duration.ofHours(3)));

        assertIssue("error " + t + ": hand edit of Tool fields: revision (recorded '2'); every write is refused "
                + "until they are restored. Its Lease has expired and stays until an explicit release after the "
                + "restore.", issues());
    }

    @Test
    void exitsFiveWithTheReportInTheRequestedFormat() throws IOException {
        var t = ticket(map, "research", "A");
        handSet(t, "status", "resolved");

        var json = run("lint");
        var md = run("lint", "--format", "md");

        assertEquals(5, json.exit());
        assertEquals(1L, json.jsonObject().get("errors"));
        assertEquals(5, md.exit());
        assertTrue(md.stdout().lines().anyMatch(l -> l.startsWith("| error ") && l.contains("| " + t + " ")),
                md.stdout());
    }

    @Test
    void namesAFileThatCannotBeIndexed() throws IOException {
        Files.writeString(ws.resolve("roadmap/map/stray.md"), "# no identity\n");

        assertIssue("error roadmap/map/stray.md: not indexed", issues());
    }
}
