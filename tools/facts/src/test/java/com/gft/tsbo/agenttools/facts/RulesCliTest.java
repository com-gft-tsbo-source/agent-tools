package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import com.gft.tsbo.agenttools.facts.adapter.cli.FactsModule;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The regex rules of Extractors, run by {@code scan} (Extractors and chunks items 3 and 4). */
class RulesCliTest {

    /** Declares the kinds the others share, as the Extractors the Tool ships do. */
    private static final String SHIPPED = """
            {"name": "shipped", "version": "3", "kinds": [
              {"name": "symbol", "type": "entity", "description": "s", "attrs": {"type": "object",
               "additionalProperties": false, "properties": {"signature": {"type": "string"},
               "arity": {"type": "integer"}, "form": {"type": "string", "enum": ["proc", "unit"]}}}},
              {"name": "defines", "type": "relation", "description": "d", "from": ["file"], "to": ["symbol"]},
              {"name": "imports", "type": "relation", "description": "i", "from": ["file"], "to": ["symbol", "file"]},
              {"name": "calls", "type": "relation", "description": "c", "from": ["symbol"], "to": ["symbol"]}],
             "rules": [{"files": {"glob": ["**/*.shp"]}, "regex": "^unit (?<name>\\\\w+)",
              "entity": {"kind": "symbol", "name": "${name}", "key": "${name}", "attrs": {"form": "unit"}}}]}
            """;

    private static final String IGNORE = """
            "ignore": [{"files": {"glob": ["**/*.toy"]}, "regex": "#.*"},
                       {"files": {"glob": ["**/*.toy"]}, "regex": "'[^']*'"}]""";
    private static final String PROC = """
            {"files": {"glob": ["**/*.toy"]}, "regex": "^\\\\s*proc\\\\s+(?<name>\\\\w+)\\\\s*(?<params>\\\\([^)]*\\\\))",
             "entity": {"kind": "symbol", "name": "${name}", "key": "${file.path}#${name}${params}",
                        "attrs": {"signature": "${params}", "form": "proc"}},
             "relation": {"kind": "defines", "from": "file", "to": "entity"}}""";
    private static final String USE = """
            {"files": {"glob": ["**/*.toy"]}, "regex": "^use (?<name>\\\\w+)",
             "relation": {"kind": "imports", "from": "file", "to": {"kind": "symbol", "name": "${name}"}}}""";

    @TempDir
    Path dir;

    private ScanWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScanWorkspace(dir, new FactsModule(List.of(SHIPPED)));
    }

    private static String declaration(String name, String kinds, String ignore, String... rules) {
        return "{\"name\": \"" + name + "\", \"version\": \"1\", \"kinds\": [" + kinds + "], "
                + (ignore.isEmpty() ? "" : ignore + ", ") + "\"rules\": [" + String.join(", ", rules) + "]}";
    }

    private void extractor(String name, String ignore, String... rules) throws IOException {
        ws.file(".agent-tools/extractors/" + name + ".json", declaration(name, "", ignore, rules));
    }

    private List<Map<String, Object>> relations(String kind) throws IOException {
        return ws.relations().stream().filter(r -> r.get("kind").equals(kind)).toList();
    }

    private String hash(String path, String lines) throws IOException {
        return EvidenceAnchor.hash(Files.readAllBytes(ws.root.resolve(path)), lines).orElseThrow();
    }

    private static Object left(Object unresolved, Object ambiguous) {
        return Map.of("unresolved", unresolved, "ambiguous", ambiguous);
    }

    @Test
    void aRuleFileYieldsEntitiesAndRelationsWhereTheyAre() throws IOException {
        extractor("toy", IGNORE, PROC, USE);
        ws.file("legacy/a.toy", "use beta\n\n\nproc alpha(x,\n     y)\nproc last()")
                .file("legacy/b.toy", "\uFEFFproc beta (one)\r\n\r\nproc\r\n  gamma()\r\n");

        var answer = ws.scan();

        assertEquals(List.of("legacy/a.toy#alpha(x, y)", "legacy/a.toy#last()", "legacy/b.toy#beta(one)",
                "legacy/b.toy#gamma()"), ws.ids("symbol"));
        var alpha = ws.entity("symbol:legacy/a.toy#alpha(x, y)");
        assertEquals("alpha", alpha.get("name"));
        assertEquals("toy@1", alpha.get("extractor"));
        assertEquals("4-5", alpha.get("lines"), "without the empty lines the regex matched before it");
        assertEquals(hash("legacy/a.toy", "4-5"), alpha.get("hash"));
        assertEquals(Map.of("signature", "(x, y)", "form", "proc"), alpha.get("attrs"));
        var last = ws.entity("symbol:legacy/a.toy#last()");
        assertEquals(List.of("6", hash("legacy/a.toy", "6")), List.of(last.get("lines"), last.get("hash")));
        var gamma = ws.entity("symbol:legacy/b.toy#gamma()");
        assertEquals(List.of("3-4", hash("legacy/b.toy", "3-4")), List.of(gamma.get("lines"), gamma.get("hash")));
        assertEquals(4, relations("defines").size());
        var imports = relations("imports");
        assertEquals(1, imports.size());
        assertEquals(List.of("file:legacy/a.toy", "symbol:legacy/b.toy#beta(one)", "1", "toy@1"),
                List.of(imports.get(0).get("from"), imports.get(0).get("to"), imports.get(0).get("lines"),
                        imports.get(0).get("extractor")));
        assertEquals(Map.of(), answer.get("relations-left-out"));
        assertEquals(List.of(), answer.get("warnings"));
        assertEquals(List.of("builtin", "shipped", "toy"), ((List<?>) ws.manifest().get("extractors")).stream()
                .map(e -> ((Map<?, ?>) e).get("name")).toList());
    }

    @Test
    void whatStartsInACommentOrAStringIsNoFact() throws IOException {
        extractor("toy", IGNORE, PROC, """
                {"files": {"glob": ["**/*.toy"]}, "ignore": false, "regex": "from (?<name>\\\\w+)",
                 "entity": {"kind": "symbol", "name": "${name}", "key": "sql/${name}"}}""");
        ws.file("legacy/a.toy", """
                # it's proc no(a)
                proc
                #x
                 '
                proc quoted()
                ' # '
                proc real()
                run 'select from orders'
                """);

        ws.scan();

        assertEquals(List.of("legacy/a.toy#real()", "sql/orders"), ws.ids("symbol"));
    }

    @Test
    void aMatchThatStartsInACommentHidesNoCodeBehindIt() throws IOException {
        extractor("toy", IGNORE, PROC.replace("^\\\\s*proc", "proc"));
        ws.file("legacy/a.toy", "# proc\nproc real()\n");
        ws.scan();
        assertEquals(List.of("legacy/a.toy#real()"), ws.ids("symbol"));
    }

    @Test
    void overloadsAreTwoEntitiesOfOneNameWhichARelationCannotTellApart() throws IOException {
        extractor("toy", IGNORE, PROC, USE);
        ws.file("legacy/a.toy", "proc f(a)\nproc f(a,  b)\n").file("legacy/b.toy", "use f\nuse nothing\nuse f\n");

        var answer = ws.scan();

        assertEquals(List.of("legacy/a.toy#f(a)", "legacy/a.toy#f(a, b)"), ws.ids("symbol"));
        assertEquals(List.of(), relations("imports"));
        assertEquals(Map.of("imports", left(1L, 2L)), answer.get("relations-left-out"));
        assertEquals(Map.of("imports", left(1L, 2L)), ws.manifest().get("relations-left-out"));
        assertTrue(ws.run("--format", "md").stdout().contains("imports"));
    }

    @Test
    void theFirstMatchOfAnIdWinsAndEveryRelationStays() throws IOException {
        var rule = """
                {"files": {"glob": ["**/*.toy"]}, "regex": "^uses? (?<name>\\\\w+)",
                 "entity": {"kind": "symbol", "name": "${name}", "key": "${name}"},
                 "relation": {"kind": "imports", "from": "file", "to": "entity"}}""";
        extractor("b", "", rule);
        extractor("a-b", "", rule.replace("**/*.toy", "legacy/b.toy"));
        extractor("a", "", rule.replace("**/*.toy", "legacy/c.toy").replace("\"relation\"", "\"relation\""));
        ws.file("legacy/a.toy", "\nuse t\nuse t\nuse u\n").file("legacy/b.toy", "use t\n")
                .file("legacy/c.toy", "use u\nuse t\n").file("legacy/z.shp", "unit u\n");

        ws.scan();

        assertEquals(List.of("a@1", "legacy/c.toy", "2"), found("symbol:t"), "the Workspace's by name");
        assertEquals(List.of("shipped@3", "legacy/z.shp", "1"), found("symbol:u"), "the shipped one first");
        assertEquals(List.of("legacy/a.toy:2 b@1", "legacy/a.toy:3 b@1", "legacy/b.toy:1 a-b@1",
                "legacy/b.toy:1 b@1", "legacy/c.toy:2 a@1", "legacy/c.toy:2 b@1"), relations("imports").stream()
                .filter(r -> r.get("to").equals("symbol:t"))
                .map(r -> r.get("path") + ":" + r.get("lines") + " " + r.get("extractor")).sorted().toList());
    }

    private List<Object> found(String id) throws IOException {
        var entity = ws.entity(id);
        return List.of(entity.get("extractor"), entity.get("path"), entity.get("lines"));
    }

    @Test
    void attributesTakeTheTypeOfTheirKindAndWhatDoesNotFitIsLeftOut() throws IOException {
        extractor("toy", "", """
                {"files": {"language": ["Toy"]}, "regex": "^(?<form>\\\\w+) (?<name>\\\\w+)(?:/(?<arity>\\\\w+))?",
                 "entity": {"kind": "symbol", "name": "${name}", "attrs": {"form": "${form}", "arity": "${arity}"}}}""");
        ws.config("facts: {languages: {.toy: Toy}}\n").file("legacy/a.toy", "proc f/2\nproc g\nthing h\nproc i/x\n")
                .file("legacy/a.other", "proc no/1\n");

        var answer = ws.scan();

        assertEquals(List.of("legacy/a.toy#f", "legacy/a.toy#g"), ws.ids("symbol"));
        assertEquals(Map.of("form", "proc", "arity", 2L), ws.attrs("symbol:legacy/a.toy#f"));
        assertEquals(Map.of("form", "proc"), ws.attrs("symbol:legacy/a.toy#g"), "the group did not match");
        var warnings = String.valueOf(answer.get("warnings"));
        assertTrue(warnings.contains("rule 1 of the Extractor 'toy' left out 2 matches"), warnings);
        assertTrue(warnings.contains("legacy/a.toy line 3"), warnings);
    }

    @Test
    void aNameOnlyYieldsWhatItsGroupMatched() throws IOException {
        extractor("toy", "", """
                {"files": {"glob": ["**/*.toy"]}, "regex": "^x(?: (?<name>\\\\w+))?",
                 "entity": {"kind": "symbol", "name": "${name}"},
                 "relation": {"kind": "defines", "from": "file", "to": "entity"}}""");
        ws.file("legacy/a.toy", "x\nx y\n");
        var answer = ws.scan();
        assertEquals(List.of("legacy/a.toy#y"), ws.ids("symbol"));
        assertEquals(1, relations("defines").size());
        assertEquals(Map.of(), answer.get("relations-left-out"));
    }

    /** The backreference keeps Java from remembering what failed, which defuses simpler regexes. */
    @Test
    void anEndlessRegexStopsWithAWarningAndTheOtherFactsAreWritten() throws IOException {
        var slow = """
                {"files": {"glob": ["**/*.toy"]}, "regex": "(?<name>(a|aa)+)\\\\2!",
                 "entity": {"kind": "symbol", "name": "${name}"}}""";
        extractor("toy", IGNORE, slow, PROC);
        ws.file("legacy/a.toy", "proc f()\n" + "a".repeat(60) + "\n").file("legacy/b.toy", "aaa!\nproc g()\n");

        var answer = ws.scan();

        assertEquals(List.of("legacy/a.toy#f()", "legacy/b.toy#aa", "legacy/b.toy#g()"), ws.ids("symbol"));
        var warnings = (List<?>) answer.get("warnings");
        assertEquals(1, warnings.size(), warnings::toString);
        assertTrue(warnings.get(0).toString().contains("rule 1 of the Extractor 'toy'")
                && warnings.get(0).toString().contains("legacy/a.toy"), warnings::toString);
    }

    @Test
    void anEndlessIgnoreRegexTakesTheRulesThatNeedItAlong() throws IOException {
        extractor("toy", "\"ignore\": [{\"files\": {\"glob\": [\"**/*.toy\"]}, \"regex\": \"(a|aa)+\\\\1!\"}]", PROC,
                PROC.replace("\"regex\"", "\"ignore\": false, \"regex\"").replace("${file.path}#", "free/"));
        ws.file("legacy/a.toy", "proc f()\n" + "a".repeat(60) + "\n");

        var answer = ws.scan();

        assertEquals(List.of("free/f()"), ws.ids("symbol"), "a rule that may have matched a comment finds nothing");
        assertTrue(answer.get("warnings").toString().contains("ignore 1 of the Extractor 'toy'"),
                answer.get("warnings")::toString);
    }

    @Test
    void aLongStringOrCommentIsNoProblem() throws IOException {
        extractor("toy", "\"ignore\": [{\"files\": {\"glob\": [\"**/*.toy\"]}, \"regex\": \"'(?:[^'x]|x)*'\"}]", PROC);
        ws.file("legacy/a.toy", "'" + "proc no()\n".repeat(20_000) + "'\nproc f()\n");
        var answer = ws.scan();
        assertEquals(List.of(), answer.get("warnings"));
        assertEquals(List.of("legacy/a.toy#f()"), ws.ids("symbol"));
    }

    @Test
    void otherEncodingsAreReadAndBinaryFilesSkipped() throws IOException {
        extractor("toy", "", PROC);
        Files.createDirectories(ws.root.resolve("legacy"));
        Files.write(ws.root.resolve("legacy/latin.toy"), "# \u00e9\nproc f(\u00fc)\n".getBytes(StandardCharsets.ISO_8859_1));
        ws.file("legacy/binary.toy", "\0\nproc g()\n");
        ws.scan();
        assertEquals(List.of("legacy/latin.toy#f(\u00fc)"), ws.ids("symbol"));
        assertEquals(hash("legacy/latin.toy", "2"), ws.entities().stream().filter(e -> e.get("kind").equals("symbol"))
                .findFirst().orElseThrow().get("hash"));
    }

    @Test
    void theSameSourcesGiveTheSameFacts() throws IOException {
        extractor("toy", IGNORE, PROC, USE);
        extractor("more", "", USE);
        ws.file("legacy/a.toy", "use f\nproc g()\nuse g\n").file("legacy/b.toy", "proc f()\nuse f\nuse x\n");
        ws.scan();
        var first = ws.manifest();
        ws.scan();
        assertEquals(first.get("hash"), ws.manifest().get("hash"));
        assertEquals(first.get("relations-left-out"), ws.manifest().get("relations-left-out"));
    }

    @Test
    void ingestTakesSharedKindsKeepsTheNumbersAndRefusesAnExtractorWithRules() throws IOException {
        extractor("toy", IGNORE, PROC, USE);
        ws.file(".agent-tools/extractors/outside.json", "{\"name\": \"outside\", \"version\": \"1\", \"kinds\": []}")
                .file("legacy/a.toy", "proc f()\nproc g()\nuse x\n").scan();
        var call = "{\"kind\": \"calls\", \"from\": \"symbol:legacy/a.toy#f()\", \"to\": \"symbol:legacy/a.toy#g()\", "
                + "\"path\": \"legacy/a.toy\", \"lines\": \"1\"}";

        var ingested = ws.ingest("outside", call);
        assertEquals(0, ingested.exit(), ingested.stderr());
        assertEquals(1, relations("calls").size());
        assertEquals(Map.of("imports", left(1L, 0L)), ws.manifest().get("relations-left-out"));

        var closed = ws.ingest("outside", "{\"kind\": \"contains\", \"from\": \"directory:legacy\", \"to\": "
                + "\"file:legacy/a.toy\"}");
        assertEquals(5, closed.exit());
        assertTrue(closed.problem().toString().contains("only scan itself writes"), closed.problem()::toString);
        for (var name : List.of("toy", "shipped")) {
            var refused = ws.ingest(name, call);
            assertEquals(2, refused.exit());
            assertTrue(refused.problem().toString().contains("come from its rules"), refused.problem()::toString);
        }
    }

    @Test
    void aScanWithoutTheNumbersStaysReadable() throws IOException {
        ws.file(".agent-tools/extractors/outside.json", "{\"name\": \"outside\", \"version\": \"1\", \"kinds\": []}")
                .file("legacy/a.toy", "x\n").scan();
        var manifest = ws.current().resolve("manifest.json");
        var text = Files.readString(manifest);
        var old = text.replaceFirst("\\s*\"relations-left-out\": \\{\\},", "");
        assertFalse(old.equals(text), text);
        Files.writeString(manifest, old);
        assertEquals(0, ws.at("status").exit());
        assertEquals(0, ws.ingest("outside").exit());
        assertEquals(Map.of(), ws.manifest().get("relations-left-out"));
    }

    @Test
    void aBadRuleIsRefusedWhenItIsRead() throws IOException {
        ws.file("legacy/a.toy", "");
        bad(PROC.replace("(?<name>", "(?<name"), "rule 1: regex");
        bad(PROC.replace("${name}${params}", "${name}${args}"), "rule 1: '${args}' names no group of its regex");
        bad(PROC.replace("\"attrs\": {", "\"attrs\": {\"x\": \"y\", "), "rule 1: the kind 'symbol' has no attribute 'x'");
        bad(PROC.replace("\"kind\": \"symbol\"", "\"kind\": \"table\""), "rule 1: 'table' is no declared entity kind");
        bad(PROC.replace("\"kind\": \"symbol\"", "\"kind\": \"defines\""), "rule 1: 'defines' is no declared entity kind");
        bad(PROC.replace("\"kind\": \"symbol\"", "\"kind\": \"file\""), "rule 1: 'file' is a kind only scan itself writes");
        bad(PROC.replace("\"defines\"", "\"calls\""), "rule 1: the relation 'calls' goes out from symbol, not file");
        bad(USE.replace("\"kind\": \"symbol\"", "\"kind\": \"directory\""),
                "rule 1: the relation 'imports' goes to symbol, file, not directory");
        bad(USE.replace("{\"kind\": \"symbol\", \"name\": \"${name}\"}", "\"entity\""),
                "rule 1: 'entity' needs an entity the rule emits");
        bad("{\"files\": {\"glob\": [\"*\"]}, \"regex\": \"a\"}", "rule 1: emits neither an entity nor a relation");
        bad(PROC.replace("{\"glob\": [\"**/*.toy\"]}", "{}"), "rule 1: files needs a language or a glob");
        bad(PROC.replace("\"files\"", "\"fils\""), "declaration.rules[0]");

        ws.file(".agent-tools/extractors/toy.json", declaration("toy", "",
                "\"ignore\": [{\"files\": {\"glob\": [\"*\"]}, \"regex\": \"(\"}]", PROC));
        assertTrue(ws.refused(2).contains(".agent-tools/extractors/toy.json: ignore 1: regex"), ws.refused(2));
        ws.file(".agent-tools/extractors/toy.json", "{\"name\": \"toy\", \"version\": \"1\", \"kinds\": [], "
                + IGNORE + "}");
        assertTrue(ws.refused(2).contains("ignore needs rules"), ws.refused(2));
    }

    private void bad(String rule, String message) throws IOException {
        extractor("toy", "", rule);
        var detail = ws.refused(2);
        assertTrue(detail.startsWith(".agent-tools/extractors/toy.json: ") && detail.contains(message), detail);
    }

    @Test
    void aKindOfAnotherExtractorOfTheWorkspaceIsNotShared() throws IOException {
        ws.file("legacy/a.toy", "").file(".agent-tools/extractors/own.json", declaration("own",
                "{\"name\": \"job\", \"type\": \"entity\", \"description\": \"j\"}", "",
                PROC.replace("\"kind\": \"symbol\"", "\"kind\": \"job\"").replaceAll(",\\s*\"relation\".*", "}")));
        ws.scan();
        extractor("toy", "", PROC.replace("\"kind\": \"symbol\"", "\"kind\": \"job\""));
        assertTrue(ws.refused(2).contains("toy.json: rule 1: 'job' is a kind of the Extractor 'own'"), ws.refused(2));
    }

    @Test
    void theHelpDescribesTheRules() {
        var help = ws.at("scan", "--help").stdout().replaceAll("\\s+", " ");
        for (var part : List.of("rules", "ignore", "relations-left-out", "character reads", "${file.path}")) {
            assertTrue(help.contains(part), part + ": " + help);
        }
    }
}
