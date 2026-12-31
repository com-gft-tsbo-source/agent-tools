package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code at-source-inventory ingest} end to end (Finding and ingesting Facts items 3 to 7). */
class IngestCliTest {

    private static final String TABLE = "{\"id\": \"table:orders\", \"kind\": \"table\", \"name\": \"orders\", "
            + "\"path\": \"legacy/schema.sql\", \"lines\": \"2\", \"attrs\": {\"columns\": 3}}";
    private static final String READS = "{\"kind\": \"reads\", \"from\": \"file:legacy/app.py\", "
            + "\"to\": \"table:orders\", \"path\": \"legacy/app.py\", \"lines\": \"1\"}";

    @TempDir
    Path dir;

    private ScanWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScanWorkspace(dir);
        ws.file("legacy/schema.sql", "-- schema\ncreate table orders;\n").file("legacy/app.py", "select()\n");
        declare("sql", "1", "table", "reads", "[\"file\"]", "[\"table\"]");
        ws.scan();
    }

    private void declare(String name, String version, String entity, String relation, String from, String to)
            throws IOException {
        ws.file(".agent-tools/extractors/" + name + ".json", "{\"name\": \"" + name + "\", \"version\": \"" + version
                + "\", \"kinds\": [{\"name\": \"" + entity + "\", \"type\": \"entity\", \"description\": \"d\", "
                + "\"attrs\": {\"type\": \"object\", \"additionalProperties\": false, \"properties\": "
                + "{\"columns\": {\"type\": \"integer\"}}}}, {\"name\": \"" + relation
                + "\", \"type\": \"relation\", \"description\": \"d\", \"from\": " + from + ", \"to\": " + to + "}]}");
    }

    private static Map<String, Object> ok(CliHarness.Run run) {
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.jsonObject();
    }

    /** The violations as {@code <line>: <message>}, after checking that nothing was written. */
    private List<String> refused(String extractor, String... lines) throws IOException {
        var before = ws.current();
        var run = ws.ingest(extractor, lines);
        assertEquals(5, run.exit(), () -> run.stderr() + run.stdout());
        assertEquals(before, ws.current());
        try (var scans = Files.list(before.getParent())) {
            assertTrue(scans.allMatch(p -> p.equals(before) || !p.getFileName().toString().startsWith(".")));
        }
        return ((List<?>) run.problem().get("violations")).stream().map(v -> (Map<?, ?>) v)
                .map(v -> v.get("line") + ": " + v.get("message")).toList();
    }

    @Test
    void theFactsJoinThoseOfTheCurrentScanInANewOne() throws IOException {
        var before = ws.current();
        int entities = ws.entities().size();
        int relations = ws.relations().size();

        // The relation comes before the entity it ends at, with an empty line and CRLF between them.
        var answer = ok(ws.ingest("sql", READS + "\r", "", TABLE));

        assertEquals(List.of("scan", "based-on", "extractor", "entities", "relations", "replaced-entities",
                "replaced-relations"), List.copyOf(answer.keySet()));
        assertEquals(before.getFileName().toString(), answer.get("based-on"));
        assertEquals(ws.current().getFileName().toString(), answer.get("scan"));
        assertEquals("sql@1", answer.get("extractor"));
        assertEquals(List.of(1L, 1L, 0L, 0L), List.of(answer.get("entities"), answer.get("relations"),
                answer.get("replaced-entities"), answer.get("replaced-relations")));
        assertEquals(before.getFileName().toString(), ws.manifest().get("based-on"));
        assertEquals(List.of(Map.of("name", "builtin", "version", "1"), Map.of("name", "python", "version", "1"),
                        Map.of("name", "sql", "version", "1")),
                ws.manifest().get("extractors"));
        assertEquals(entities + 1, ws.entities().size());
        assertEquals(relations + 1, ws.relations().size());
        var table = ws.entity("table:orders");
        assertEquals("sql@1", table.get("extractor"));
        assertEquals("2", table.get("lines"));
        assertEquals("sha256:" + sha256("create table orders;\n"), table.get("hash"));
        assertEquals(Map.of("columns", 3L), table.get("attrs"));
        assertTrue(Files.exists(before.resolve("manifest.json")), "the Scan before stays");
    }

    private static String sha256(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void theInputMayBeAFileAndRepeatWhatTheToolComputes() throws IOException {
        var hash = "sha256:" + sha256("create table orders;\n");
        ws.file("facts.jsonl", TABLE.replace("\"lines\"", "\"hash\": \"" + hash
                + "\", \"extractor\": \"sql@1\", \"lines\"") + "\n");

        ws.ok("ingest", "--extractor", "sql", "--file", "facts.jsonl");

        assertEquals(hash, ws.entity("table:orders").get("hash"));
        Files.write(ws.root.resolve("latin1.jsonl"), new byte[] {'"', (byte) 0xe4, '"'});
        for (var file : List.of("missing.jsonl", "latin1.jsonl")) {
            assertEquals(2, ws.at("ingest", "--extractor", "sql", "--file", file).exit());
        }
    }

    @Test
    void ingestingAgainReplacesTheFactsOfAnyVersionAndAnEmptyInputRemovesThem() throws IOException {
        ok(ws.ingest("sql", TABLE, READS));
        declare("sql", "2", "table", "reads", "[\"file\"]", "[\"table\"]");

        var again = ok(ws.ingest("sql", TABLE.replace("orders", "items").replace("schema.items", "schema.sql")));

        assertEquals(List.of("sql@2", 1L, 0L, 1L, 1L), List.of(again.get("extractor"), again.get("entities"),
                again.get("relations"), again.get("replaced-entities"), again.get("replaced-relations")));
        assertEquals(List.of("items"), ws.ids("table"));
        assertEquals(List.of(Map.of("name", "builtin", "version", "1"), Map.of("name", "python", "version", "1"),
                        Map.of("name", "sql", "version", "2")),
                ws.manifest().get("extractors"));

        ok(ws.ingest("sql", ""));
        assertEquals(List.of(), ws.ids("table"));
        assertEquals(List.of("python@1", "sql@2"), ((List<?>) ws.ok("summary").get("extractors")).stream()
                .map(e -> ((Map<?, ?>) e).get("extractor")).toList());
    }

    @Test
    void aNewScanStartsWithoutIngestedFacts() throws IOException {
        ok(ws.ingest("sql", TABLE));

        ws.scan();

        assertEquals(List.of(), ws.ids("table"));
        assertFalse(ws.manifest().containsKey("based-on"));
    }

    @Test
    void aFactOfAnotherExtractorMayBeTheEndButNotLoseIt() throws IOException {
        declare("orm", "1", "mapping", "maps", "[\"mapping\"]", "[\"table\"]");
        ok(ws.ingest("sql", TABLE));
        ok(ws.ingest("orm", "{\"id\": \"mapping:Order\", \"kind\": \"mapping\", \"name\": \"Order\", "
                + "\"path\": \"legacy/app.py\"}", "{\"kind\": \"maps\", \"from\": \"mapping:Order\", "
                + "\"to\": \"table:orders\"}"));

        assertEquals(List.of("null: Relation 'maps' from 'mapping:Order' to 'table:orders': the Scan has no entity "
                + "'table:orders'."), refused("sql", ""));
        ok(ws.ingest("sql", TABLE));
    }

    @Test
    void factsWhoseDeclarationIsGoneRefuseTheIngest() throws IOException {
        declare("orm", "1", "mapping", "maps", "[\"mapping\"]", "[\"file\"]");
        ok(ws.ingest("sql", TABLE));
        Files.delete(ws.root.resolve(".agent-tools/extractors/sql.json"));

        assertEquals(List.of("null: Entity 'table:orders': 'table' is no declared entity kind."), refused("orm", ""));
    }

    @Test
    void everyBrokenLineIsNamed() throws IOException {
        ws.file("legacy/new.sql", "x\n");
        Files.write(ws.root.resolve("legacy/app.py"), "changed()\n".getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of(
                "1: is no JSON object.",
                "2: is no JSON object.",
                "3: the entity has no 'name'.",
                "3: the entity has no 'path'.",
                "4: 'colour' is no field of an entity; what a kind declares goes into attrs.",
                "5: 'lines' must be a text.",
                "6: 'attrs' must be an object.",
                "7: 'file' is a kind only scan itself writes.",
                "8: 'contains' is a kind only scan itself writes.",
                "9: 'reads' is no declared entity kind.",
                "10: extractor must be 'sql@1', as declared, not 'sql@0'.",
                "11: the relation has no 'to'.",
                "12: lines and hash need a 'path'.",
                "13: 'legacy/new.sql' is no file of the current Scan; give the path relative to the Workspace root, or "
                        + "run at-source-inventory scan first when the file is new.",
                "14: 'legacy' is no file of the current Scan; give the path relative to the Workspace root, or run "
                        + "at-source-inventory scan first when the file is new.",
                "15: legacy/app.py changed since the current Scan; run at-source-inventory scan first, then the "
                        + "Extractor again.",
                "16: '3' is no line range in legacy/schema.sql.",
                "17: 'x' is no line range in legacy/schema.sql.",
                "18: hash must be 'sha256:" + sha256("create table orders;\n") + "', what the Tool computes, not "
                        + "'sha256:0'; it may be left out."),
                refused("sql", "{", "[]", "{\"id\": \"table:a\", \"kind\": \"table\"}",
                        TABLE.replace("\"attrs\"", "\"colour\": \"red\", \"attrs\""),
                        TABLE.replace("\"lines\": \"2\"", "\"lines\": 2"),
                        TABLE.replace("{\"columns\": 3}", "[]"),
                        TABLE.replace("table:orders", "file:x").replace("\"table\"", "\"file\""),
                        READS.replace("reads", "contains"),
                        TABLE.replace("\"table\"", "\"reads\""),
                        TABLE.replace("\"attrs\"", "\"extractor\": \"sql@0\", \"attrs\""),
                        "{\"kind\": \"reads\", \"from\": \"file:legacy/app.py\"}",
                        "{\"kind\": \"reads\", \"from\": \"a\", \"to\": \"b\", \"lines\": \"1\"}",
                        TABLE.replace("schema.sql", "new.sql"),
                        TABLE.replace("legacy/schema.sql", "legacy"),
                        TABLE.replace("schema.sql", "app.py"),
                        TABLE.replace("\"2\"", "\"3\""),
                        TABLE.replace("\"2\"", "\"x\""),
                        TABLE.replace("\"attrs\"", "\"hash\": \"sha256:0\", \"attrs\"")));
    }

    @Test
    void theRulesOfTheKindsHoldWithTheLineOfTheInput() throws IOException {
        assertEquals(List.of(
                "2: Entity 'table:orders' is given twice.",
                "3: Entity 'orders': the id must be 'table:<key>'.",
                "4: Entity 'table:b': attrs.columns must be an integer, not the string \"many\".",
                "5: Relation 'reads' from 'table:orders' to 'table:none': 'from' must be of kind file, not table.",
                "5: Relation 'reads' from 'table:orders' to 'table:none': the Scan has no entity 'table:none'."),
                refused("sql", TABLE, TABLE, TABLE.replace("table:orders", "orders"),
                        TABLE.replace("table:orders", "table:b").replace("3}", "\"many\"}"),
                        "{\"kind\": \"reads\", \"from\": \"table:orders\", \"to\": \"table:none\"}"));
    }

    @Test
    void manyViolationsAreCountedButNotAllListed() {
        var run = ws.ingest("sql", "x\n".repeat(150));

        assertEquals(100, ((List<?>) run.problem().get("violations")).size());
        assertTrue(run.problem().get("detail").toString().startsWith(
                "Nothing was ingested: 150 violations, the first 100 listed. The first: line 1:"), run.stderr());
    }

    @Test
    void onlyADeclaredExtractorIngestsAndOnlyIntoAScan() throws IOException {
        for (var name : List.of("other", "builtin")) {
            assertEquals(2, ws.ingest(name, "").exit());
        }
        var fresh = new ScanWorkspace(Files.createDirectories(dir.resolve("fresh")));
        Files.createDirectories(fresh.root.resolve(".agent-tools/extractors"));
        Files.copy(ws.root.resolve(".agent-tools/extractors/sql.json"),
                fresh.root.resolve(".agent-tools/extractors/sql.json"));
        var run = fresh.ingest("sql", "");
        assertEquals(3, run.exit());
        assertTrue(run.problem().get("detail").toString().contains("at-source-inventory scan"), run.stderr());
    }
}
