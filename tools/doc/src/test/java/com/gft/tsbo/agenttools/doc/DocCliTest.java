package com.gft.tsbo.agenttools.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code at-doc} and {@code at-spec} reading the store end to end, in a scratch Workspace. */
class DocCliTest {

    private static final String ULID = "01JDXK3R5Q8MZ7T2V9W4C6B0";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.createDirectories(ws.resolve("src"));
        Files.writeString(ws.resolve("src/parser.c"), "int a;\n".repeat(30));
        cli = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        document("spec", "SPEC-0001", "A1", "approved", "Parser", """
                evidence: [{path: src/parser.c, lines: '10-20'}]
                """, "The parser reads tokens.\n");
        document("spec", "SPEC-0002", "A2", "superseded", "Old lexer", "", "Old.\n");
        document("spec", "SPEC-0003", "A3", "draft", "Lexer", """
                refs: [{id: SPEC-%sA2, rel: supersedes}]
                """.formatted(ULID), "Splits the input.\n");
        document("adr", "ADR-0001", "B1", "approved", "Use a hand-written parser", """
                refs: [{id: SPEC-%sA1, rel: depends-on}]
                """.formatted(ULID), "# Use a hand-written parser\n\nRecursive descent.\n");
        document("brief", "BRIEF-0001", "C1", "draft", "Migrate the parser", """
                kind: migration
                target-architecture: given
                goals: [keep behaviour, faster builds]
                """, "Goals: migrate the parser.\n");
    }

    private void document(String type, String handle, String tail, String status, String title, String extra,
            String body) throws IOException {
        String prefix = handle.substring(0, handle.lastIndexOf('-'));
        var text = """
                ---
                id: %s-%s%s
                handle: %s
                type: %s
                title: %s
                status: %s
                revision: 1
                created: '2026-11-10T09:00:00Z'
                updated: '2026-11-10T09:00:00Z'
                author: human:tester
                %s%s---
                %s""".formatted(prefix, ULID, tail, handle, type, title, status,
                extra.contains("refs:") ? "" : "refs: []\n", extra, body);
        var path = ws.resolve("docs").resolve(type).resolve(handle + ".md");
        Files.createDirectories(path.getParent());
        Files.writeString(path, text);
    }

    private CliHarness.Run run(String executable, String... args) {
        return cli.run(executable, args);
    }

    private CliHarness.Run ok(String executable, String... args) {
        var run = run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private void fails(int exit, String expected, String executable, String... args) {
        var run = run(executable, args);
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        var detail = String.valueOf(run.problem().get("detail"));
        assertTrue(detail.contains(expected), detail);
    }

    @SuppressWarnings("unchecked")
    private List<String> handles(String executable, String... args) {
        var documents = (List<Map<String, Object>>) ok(executable, args).jsonObject().get("documents");
        return documents.stream().map(d -> (String) d.get("handle")).toList();
    }

    @Nested
    class Find {

        @Test
        void returnsSummariesSortedByHandleWithoutSuperseded() {
            var result = ok("at-doc", "find").jsonObject();
            assertEquals(4L, result.get("total"));
            @SuppressWarnings("unchecked")
            var first = ((List<Map<String, Object>>) result.get("documents")).get(0);
            assertEquals(List.of("id", "handle", "type", "title", "status", "path"), List.copyOf(first.keySet()));
            assertEquals(List.of("ADR-0001", "BRIEF-0001", "SPEC-0001", "SPEC-0003"), handles("at-doc", "find"));
        }

        @Test
        void filtersByTypeAndAnExplicitStatusReplacesTheDefault() {
            assertEquals(List.of("SPEC-0001", "SPEC-0003"), handles("at-doc", "find", "--type", "spec"));
            assertEquals(List.of("SPEC-0002", "SPEC-0003"), handles("at-doc", "find", "--status", "superseded",
                    "--status", "draft", "--type", "spec"));
        }

        @Test
        void whereMatchesDotPathsAnyListElementAndGlobs() {
            assertEquals(List.of("SPEC-0001"), handles("at-doc", "find", "--where", "evidence.path=src/parser.c"));
            assertEquals(List.of("BRIEF-0001"), handles("at-doc", "find", "--where", "goals=faster builds"));
            assertEquals(List.of("ADR-0001", "SPEC-0003"), handles("at-doc", "find", "--where", "refs.rel~{depends-on,supersedes}"));
            assertEquals(List.of("ADR-0001", "BRIEF-0001", "SPEC-0001"), handles("at-doc", "find", "--where",
                    "refs.rel!=supersedes"));
            assertEquals(List.of("SPEC-0001"), handles("at-doc", "find", "--where", "title~Pars*",
                    "--where", "status=approved"));
        }

        @Test
        void aFieldNoTypeDeclaresIsAUsageError() {
            fails(2, "colour", "at-doc", "find", "--where", "colour=blue");
            fails(2, "kind", "at-doc", "find", "--type", "spec", "--where", "kind=migration");
            fails(2, "--where", "at-doc", "find", "--where", "no operator");
        }

        @Test
        void followsReferencesOneStepEitherWay() {
            assertEquals(List.of("ADR-0001"), handles("at-doc", "find", "--ref-to", "SPEC-0001"));
            assertEquals(List.of("SPEC-0003"), handles("at-doc", "find", "--ref-to", "SPEC-0002", "--rel",
                    "supersedes"));
            assertEquals(List.of(), handles("at-doc", "find", "--ref-to", "SPEC-0002", "--rel", "depends-on"));
            assertEquals(List.of("SPEC-0002"), handles("at-doc", "find", "--ref-from", "SPEC-0003",
                    "--status", "superseded"));
            fails(3, "SPEC-0099", "at-doc", "find", "--ref-to", "SPEC-0099");
        }

        @Test
        void coversMatchesAnchorsOnThePathWhoseLinesOverlap() {
            assertEquals(List.of("SPEC-0001"), handles("at-doc", "find", "--covers", "src/*.c"));
            assertEquals(List.of("SPEC-0001"), handles("at-doc", "find", "--covers", "src/parser.c:20-25"));
            assertEquals(List.of(), handles("at-doc", "find", "--covers", "src/parser.c:21"));
        }

        @Test
        void grepScansTheBodiesOfTheOtherwiseMatchingDocuments() {
            assertEquals(List.of("ADR-0001"), handles("at-doc", "find", "--grep", "[Rr]ecursive"));
            fails(2, "--grep", "at-doc", "find", "--grep", "(");
        }

        @Test
        void fieldsAddFrontmatterAndLimitCapsWhileTotalCountsAll() {
            var result = ok("at-doc", "find", "--fields", "kind,goals", "--limit", "1", "--type", "brief")
                    .jsonObject();
            assertEquals(1L, result.get("total"));
            @SuppressWarnings("unchecked")
            var brief = ((List<Map<String, Object>>) result.get("documents")).get(0);
            assertEquals("migration", brief.get("kind"));
            assertEquals(List.of("keep behaviour", "faster builds"), brief.get("goals"));
            assertEquals(List.of("ADR-0001", "BRIEF-0001"), handles("at-doc", "find", "--limit", "2"));
            assertEquals(4L, ok("at-doc", "find", "--limit", "2").jsonObject().get("total"));
        }

        @Test
        void jsonLinesGivesOneSummaryPerLine() {
            var lines = ok("at-doc", "find", "--type", "spec", "--format", "jsonl").stdout().lines().toList();
            assertEquals(2, lines.size());
            assertTrue(lines.get(0).startsWith("{\"id\":\"SPEC-"), lines.get(0));
        }

        @Test
        void markdownIsATableOfTheMatches() {
            var md = ok("at-doc", "find", "--type", "spec", "--format", "md").stdout();
            assertTrue(md.startsWith("| field | value |\n| ----- | ----- |\n| total | 2     |\n\n## documents\n\n"
                    + "| id "), md);
            assertTrue(md.contains("| SPEC-0003 | spec | Lexer  | draft    | docs/spec/SPEC-0003.md |"), md);
        }
    }

    @Nested
    class ListAndShow {

        @Test
        void listReturnsAllUnlessLimitedAndOffsetSkipsOnlyWithALimit() {
            assertEquals(List.of("ADR-0001", "BRIEF-0001", "SPEC-0001", "SPEC-0003"), handles("at-doc", "list"));
            var result = ok("at-doc", "list", "--offset", "1", "--limit", "2").jsonObject();
            assertEquals(4L, result.get("total"));
            assertEquals(List.of("BRIEF-0001", "SPEC-0001"), handles("at-doc", "list", "--offset", "1",
                    "--limit", "2"));
            assertEquals(List.of("SPEC-0003"), handles("at-doc", "find", "--limit", "2", "--offset", "3"));
            assertEquals(List.of("SPEC-0003"), handles("at-spec", "list", "--limit", "1", "--offset", "2"));
            fails(2, "--offset needs --limit", "at-doc", "list", "--offset", "1");
            fails(2, "--offset needs --limit", "at-doc", "find", "--offset", "1");
        }

        @Test
        void showReturnsFrontmatterAndBody() {
            var shown = ok("at-doc", "show", "ADR-0001").jsonObject();
            assertEquals("ADR-0001", shown.get("handle"));
            assertEquals("docs/adr/ADR-0001.md", shown.get("path"));
            assertEquals("approved", ((Map<?, ?>) shown.get("frontmatter")).get("status"));
            assertEquals("# Use a hand-written parser\n\nRecursive descent.\n", shown.get("body"));
            fails(3, "ADR-0009", "at-doc", "show", "ADR-0009");
        }

        @Test
        void showInMarkdownPrintsTheBodyRaw() {
            var md = ok("at-doc", "show", "ADR-0001", "--format", "md").stdout();
            assertTrue(md.startsWith("| field  | value                |\n"), md);
            assertTrue(md.contains("## frontmatter\n\n| field "), md);
            assertTrue(md.contains("### refs\n\n| id "), md);
            assertTrue(md.contains("| depends-on |\n\n## body\n\n"), md);
            assertTrue(md.endsWith("## body\n\n# Use a hand-written parser\n\nRecursive descent.\n\n"), md);
        }
    }

    @Nested
    class Index {

        @Test
        void isRefreshedOnEveryCallAndRebuiltByReindex() throws IOException {
            ok("at-doc", "find");
            var path = ws.resolve("docs/spec/SPEC-0003.md");
            Files.writeString(path, Files.readString(path).replace("title: Lexer", "title: Tokenizer"));
            assertEquals(List.of("SPEC-0003"), handles("at-doc", "find", "--where", "title=Tokenizer"));
            assertTrue(Files.readString(ws.resolve(".agent-tools/index/documents.json")).contains("Tokenizer"));

            Files.writeString(ws.resolve("docs/spec/stray.md"), "# no frontmatter\n");
            var reindexed = ok("at-doc", "reindex").jsonObject();
            assertEquals(5L, reindexed.get("documents"));
            assertEquals(1, ((List<?>) reindexed.get("skipped")).size());
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> issues(Map<String, Object> tree) {
        return (List<Map<String, Object>>) tree.get("issues");
    }

    /** {@code severity document: message} per issue, for compact assertions. */
    private static List<String> lines(Map<String, Object> tree) {
        return issues(tree).stream().map(i -> i.get("severity") + " " + i.get("document") + ": " + i.get("message"))
                .toList();
    }

    private static void contains(List<String> lines, String expected) {
        assertTrue(lines.stream().anyMatch(l -> l.contains(expected)), () -> expected + " not in\n"
                + String.join("\n", lines));
    }

    /** A Workspace Finding Kind with one required item field and a key pattern. */
    private void moduleSummaryKind() throws IOException {
        Files.createDirectories(ws.resolve(".agent-tools/types"));
        Files.writeString(ws.resolve(".agent-tools/types/finding.kind-module-summary.schema.json"), """
                {"type": "object", "description": "What a module is for.", "x-key": {"pattern": "module:.+"},
                 "properties": {"responsibility": {"type": "string", "x-merge": "same"}},
                 "required": ["responsibility"]}
                """);
    }

    @Nested
    class Lint {

        @Test
        void aCleanStoreHasOnlyWarningsWithASeverityEach() {
            var result = ok("at-doc", "lint").jsonObject();

            assertEquals(5L, result.get("documents"));
            assertEquals(0L, result.get("errors"));
            assertEquals(1L, result.get("warnings"));
            assertEquals(List.of("severity", "document", "message"), List.copyOf(issues(result).get(0).keySet()));
            assertEquals(List.of("warning SPEC-0001: stale-evidence: src/parser.c lines 10-20 has changed."),
                    lines(result));
        }

        @Test
        void markdownListsTheIssuesInATableWithTheirSeverity() {
            var md = ok("at-doc", "lint", "--format", "md").stdout();

            assertTrue(md.startsWith("""
                    | field     | value |
                    | --------- | ----- |
                    | documents | 5     |
                    | errors    | 0     |
                    | warnings  | 1     |

                    ## issues

                    | severity | document  | message                                               |
                    | -------- | --------- | ----------------------------------------------------- |
                    | warning  | SPEC-0001 | stale-evidence: src/parser.c lines 10-20 has changed. |
                    """), md);
        }

        @Test
        void errorsExit5WithTheIssuesInTheProblem() throws IOException {
            document("brief", "BRIEF-0002", "C2", "draft", "Broken", """
                    kind: migration
                    target-architecture: given
                    colour: blue
                    refs:
                      - {id: SPEC-%sZZ, rel: depends-on}
                      - {id: SPEC-0001, rel: derives-from}
                      - {id: T-%sA1, rel: implements}
                      - {id: NOPE-0001, rel: depends-on}
                      - {id: SPEC-0099, rel: depends-on}
                    evidence:
                      - {path: src/parser.c, lines: '1-2', hash: 'sha256:00'}
                      - {path: docs/spec/SPEC-0001.md}
                      - {path: src/gone.c}
                    """.formatted(ULID, ULID), "See [the spec][spec].\n");

            var run = run("at-doc", "lint");

            assertEquals(5, run.exit(), run.stderr());
            assertEquals("", run.stdout());
            assertTrue(String.valueOf(run.problem().get("detail")).contains("8 errors and 2 warnings"),
                    run.stderr());
            var lines = lines(run.problem());
            contains(lines, "error BRIEF-0002: frontmatter.colour is not a field of type 'brief'");
            contains(lines, "error BRIEF-0002: refs names SPEC-" + ULID + "ZZ, which is no Document");
            contains(lines, "warning BRIEF-0002: refs names SPEC-0001 by Handle");
            contains(lines, "error BRIEF-0002: refs names SPEC-0099, which is no Document in the store.");
            assertTrue(lines.stream().noneMatch(l -> l.contains("SPEC-0099 by Handle")), "only a resolvable Handle "
                    + "is replaced by the next write");
            contains(lines, "error BRIEF-0002: refs names NOPE-0001, whose prefix is no Document Type's");
            contains(lines, "error BRIEF-0002: stale-evidence: src/parser.c lines 1-2 has changed.");
            contains(lines, "error BRIEF-0002: evidence points at the Document docs/spec/SPEC-0001.md");
            contains(lines, "error BRIEF-0002: stale-evidence: src/gone.c no longer exists.");
            contains(lines, "error BRIEF-0002: The body cites [spec], which no refs or evidence entry names.");
            assertTrue(lines.stream().noneMatch(l -> l.contains("T-" + ULID)), "a Task ref is checked by form only");
        }

        @Test
        void filesThatCannotBeIndexedAreErrorsOfTheirPath() throws IOException {
            Files.writeString(ws.resolve("docs/spec/stray.md"), "# no frontmatter\n");
            var copy = Files.readString(ws.resolve("docs/adr/ADR-0001.md")).replace("B1", "B9");
            Files.writeString(ws.resolve("docs/adr/ADR-0001-copy.md"), copy);

            var run = run("at-doc", "lint");

            assertEquals(5, run.exit(), run.stderr());
            var lines = lines(run.problem());
            contains(lines, "error docs/spec/stray.md: not indexed: no valid id, handle and type in the frontmatter.");
            contains(lines, "error docs/adr/ADR-0001.md: not indexed: duplicate Handle ADR-0001, also used by "
                    + "docs/adr/ADR-0001-copy.md.");
        }

        @Test
        void findingsAreCheckedAgainstTheirKind() throws IOException {
            moduleSummaryKind();
            var items = """
                    kind: module-summary
                    items:
                      - {key: parser, confidence: observed}
                    """;
            document("finding", "FINDING-0001", "D1", "draft", "Draft finding", items, "");
            document("finding", "FINDING-0002", "D2", "approved", "Approved finding", items, "");
            document("finding", "FINDING-0003", "D3", "approved", "Unknown kind", "kind: gone\n", "");

            var lines = lines(run("at-doc", "lint").problem());

            contains(lines, "error FINDING-0001: kind-mismatch: frontmatter.items[0].key 'parser' does not match");
            contains(lines, "error FINDING-0001: kind-mismatch: frontmatter.items[0].responsibility is required");
            contains(lines, "warning FINDING-0002: kind-mismatch: frontmatter.items[0].key 'parser'");
            contains(lines, "warning FINDING-0003: kind-mismatch: frontmatter.kind 'gone' is not a known Finding "
                    + "Kind");
        }

        @Test
        void namedDocumentsOnly() {
            var result = ok("at-doc", "lint", "ADR-0001", "BRIEF-0001").jsonObject();

            assertEquals(2L, result.get("documents"));
            assertEquals(List.of(), issues(result));
            fails(3, "SPEC-0099", "at-doc", "lint", "SPEC-0099");
        }

        @Test
        void atSpecLintsOnlySpecsAndAdrs() throws IOException {
            document("brief", "BRIEF-0002", "C2", "draft", "Broken", "colour: blue\n", "");
            Files.writeString(ws.resolve("docs/brief/stray.md"), "# no frontmatter\n");

            var result = ok("at-spec", "lint").jsonObject();

            assertEquals(4L, result.get("documents"));
            assertEquals(1, issues(result).size());
            assertEquals(1L, ok("at-spec", "lint", "SPEC-0003").jsonObject().get("documents"));
            fails(2, "at-doc lint BRIEF-0001", "at-spec", "lint", "BRIEF-0001");
        }
    }

    @Nested
    class Validate {

        @Test
        void checksDocumentsAndFilesOutsideTheStoreAgainstTheSchemaOnly() throws IOException {
            Files.writeString(ws.resolve("draft.md"), Files.readString(ws.resolve("docs/adr/ADR-0001.md"))
                    .replace("B1", "B7").replace("ADR-0001", "ADR-0007"));

            var result = ok("at-doc", "validate", "SPEC-0001", "draft.md").jsonObject();

            assertEquals(2L, result.get("documents"));
            assertEquals(List.of(), issues(result), "stale evidence is lint's business");
        }

        @Test
        void violationsExit5AndNameTheDocumentOrFile() throws IOException {
            Files.createDirectories(ws.resolve("out"));
            Files.writeString(ws.resolve("out/bad.md"), "---\ntype: spec\ntitle: Bad\n---\nBody.\n");
            document("brief", "BRIEF-0002", "C2", "draft", "Broken", "colour: blue\n", "");

            var run = run("at-doc", "validate", "out/bad.md", "BRIEF-0002", "SPEC-0001");

            assertEquals(5, run.exit(), run.stderr());
            var lines = lines(run.problem());
            contains(lines, "error out/bad.md: frontmatter.id is required");
            contains(lines, "error BRIEF-0002: frontmatter.colour is not a field of type 'brief'");
            assertTrue(lines.stream().noneMatch(l -> l.contains("SPEC-0001")), String.join("\n", lines));
        }

        @Test
        void aFindingIsCheckedAgainstItsKind() throws IOException {
            moduleSummaryKind();
            document("finding", "FINDING-0001", "D1", "approved", "Finding", """
                    kind: module-summary
                    items:
                      - {key: 'module:parser', confidence: observed}
                    """, "");

            var lines = lines(run("at-doc", "validate", "FINDING-0001").problem());

            assertEquals(List.of("error FINDING-0001: frontmatter.items[0].responsibility is required."), lines);
        }

        @Test
        void needsAtLeastOneExistingDocumentOrFile() {
            fails(2, "missing argument <documents>...", "at-doc", "validate");
            fails(3, "nothing.md", "at-doc", "validate", "nothing.md");
            fails(3, "SPEC-0099", "at-doc", "validate", "SPEC-0099");
        }
    }

    @Nested
    class Schema {

        @Test
        @SuppressWarnings("unchecked")
        void printsTheEffectiveSchemaOfAType() throws IOException {
            Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.writeString(ws.resolve(".agent-tools/types/brief.ext-team.schema.json"),
                    "{\"properties\": {\"team\": {\"type\": \"string\"}}}");

            var result = type(ok("at-doc", "schema", "brief"), 0);

            assertEquals("brief", result.get("type"));
            assertEquals("BRIEF", result.get("prefix"));
            assertEquals(List.of("document.schema.json", "brief.schema.json", "brief.ext-team.schema.json"),
                    result.get("sources"));
            var schema = (Map<String, Object>) result.get("schema");
            assertEquals(false, schema.get("additionalProperties"));
            assertTrue(((Map<String, Object>) schema.get("properties")).containsKey("team"));
            fails(3, "colour", "at-doc", "schema", "colour");
        }

        @SuppressWarnings("unchecked")
        private Map<String, Object> type(CliHarness.Run run, int i) {
            return ((List<Map<String, Object>>) run.jsonObject().get("types")).get(i);
        }

        @Test
        @SuppressWarnings("unchecked")
        void withoutATypeItPrintsAllTypesInNameOrder() {
            var types = (List<Map<String, Object>>) ok("at-doc", "schema").jsonObject().get("types");

            var names = types.stream().map(t -> (String) t.get("type")).toList();
            assertEquals(names.stream().sorted().toList(), names);
            assertTrue(names.containsAll(List.of("adr", "brief", "finding", "spec", "task")), names.toString());
            assertEquals(List.of("adr", "spec"), ((List<Map<String, Object>>) ok("at-doc", "schema", "spec", "adr")
                    .jsonObject().get("types")).stream().map(t -> t.get("type")).toList());
        }

        @Test
        void aFindingListsItsKindsWithWhatTheyAllow() throws IOException {
            moduleSummaryKind();

            assertEquals(List.of(
                    Map.of("name", "module-summary", "description", "What a module is for.", "items", true,
                            "key", "module:.+"),
                    Map.of("name", "note", "description", "Built-in Finding Kind 'note': prose only. A note "
                            + "Finding carries no items; its result is the body.", "items", false, "key", "")),
                    type(ok("at-doc", "schema", "finding"), 0).get("kinds"));
        }

        @Test
        @SuppressWarnings("unchecked")
        void kindNarrowsTheItemsOfAFindingToThatKind() throws IOException {
            moduleSummaryKind();

            var finding = type(ok("at-doc", "schema", "finding", "--kind", "module-summary"), 0);

            assertEquals("module-summary", finding.get("kind"));
            assertTrue(!finding.containsKey("kinds"));
            var properties = (Map<String, Object>) ((Map<String, Object>) finding.get("schema")).get("properties");
            assertEquals(List.of("module-summary"), ((Map<String, Object>) properties.get("kind")).get("enum"));
            var item = (Map<String, Object>) ((Map<String, Object>) properties.get("items")).get("items");
            assertEquals("What a module is for.", item.get("description"));
            assertEquals(Map.of("pattern", "module:.+"), item.get("x-key"));
            assertEquals(List.of("key", "confidence", "responsibility"), item.get("required"));
            assertEquals(false, item.get("additionalProperties"));
            var fields = (Map<String, Object>) item.get("properties");
            assertEquals(List.of("key", "confidence", "evidence", "responsibility"), List.copyOf(fields.keySet()));
            assertEquals("same", ((Map<String, Object>) fields.get("responsibility")).get("x-merge"));

            var note = (Map<String, Object>) ((Map<String, Object>) ((Map<String, Object>) type(ok("at-doc", "schema",
                    "finding", "--kind", "note"), 0).get("schema")).get("properties")).get("items");
            assertEquals(0L, note.get("maxItems"));
        }

        @Test
        void kindNeedsFindingAndAKnownKind() {
            fails(2, "--kind only with the type finding", "at-doc", "schema", "spec", "--kind", "note");
            fails(2, "--kind only with the type finding", "at-doc", "schema", "--kind", "note");
            fails(3, "Finding Kind 'gone'", "at-doc", "schema", "finding", "--kind", "gone");
        }

        @Test
        void markdownShowsOneSectionPerType() {
            var md = ok("at-doc", "schema", "adr", "--format", "md").stdout();

            assertTrue(md.startsWith("## adr · ADR\n\n**sources**\n\n- document.schema.json\n"), md);
            assertTrue(md.contains("| additionalProperties | false "), md);
        }
    }

    @Nested
    class Reanchor {

        private void draftWithStaleAnchor() throws IOException {
            document("spec", "SPEC-0004", "A4", "draft", "Tokens", """
                    evidence: [{name: loop, path: src/parser.c, lines: '1-2', hash: 'sha256:00'}, {path: src/parser.c}]
                    """, "See [the loop][loop].\n");
        }

        @Test
        @SuppressWarnings("unchecked")
        void rehashesTheAnchorsOfADraftAsANewRevision() throws IOException {
            draftWithStaleAnchor();
            var path = ws.resolve("docs/spec/SPEC-0004.md");
            Files.writeString(path, Files.readString(path).replace("See [the loop]", "Hand edit. See [the loop]"));

            var result = ok("at-spec", "reanchor", "SPEC-0004", "--revision", "1").jsonObject();

            assertEquals(2L, result.get("revision"));
            var anchors = (List<Map<String, Object>>) result.get("anchors");
            assertEquals(List.of(true, true), anchors.stream().map(a -> a.get("changed")).toList());
            assertTrue(String.valueOf(anchors.get(0).get("hash")).startsWith("sha256:"));
            assertEquals(List.of(), issues(ok("at-spec", "lint", "SPEC-0004").jsonObject()));
            var text = Files.readString(path);
            assertTrue(text.contains("Hand edit. See [the loop][loop]."), text);
            assertTrue(text.contains("[loop]: <../../src/parser.c#L1-L2>"), text);
        }

        @Test
        void anUnchangedAnchorKeepsItsHash() throws IOException {
            draftWithStaleAnchor();
            ok("at-spec", "reanchor", "SPEC-0004", "--revision", "1");

            var result = ok("at-spec", "reanchor", "SPEC-0004", "--revision", "2").jsonObject();

            assertEquals(3L, result.get("revision"));
            assertEquals(List.of(false, false), ((List<?>) result.get("anchors")).stream()
                    .map(a -> ((Map<?, ?>) a).get("changed")).toList());
        }

        @Test
        void refusesWhatIsNoDraftOfItsOwnOrHasAVanishedAnchor() throws IOException {
            draftWithStaleAnchor();
            document("brief", "BRIEF-0002", "C2", "draft", "Gone", "evidence: [{path: src/gone.c}]\n", "");

            fails(4, "revision 1, not 7", "at-spec", "reanchor", "SPEC-0004", "--revision", "7");
            fails(5, "SPEC-0001 is approved; only a draft", "at-spec", "reanchor", "SPEC-0001", "--revision", "1");
            fails(2, "at-doc reanchor BRIEF-0001", "at-spec", "reanchor", "BRIEF-0001", "--revision", "1");
            fails(2, "at-spec reanchor SPEC-0004", "at-doc", "reanchor", "SPEC-0004", "--revision", "1");
            fails(5, "src/gone.c", "at-doc", "reanchor", "BRIEF-0002", "--revision", "1");
            assertEquals(1L, ((Map<?, ?>) ok("at-doc", "show", "BRIEF-0002").jsonObject().get("frontmatter"))
                    .get("revision"));
        }
    }

    @Nested
    class Spec {

        @Test
        void listsAndShowsOnlySpecsAndAdrs() {
            assertEquals(List.of("ADR-0001", "SPEC-0001", "SPEC-0003"), handles("at-spec", "list"));
            assertEquals(List.of("ADR-0001"), handles("at-spec", "list", "--type", "adr"));
            assertEquals("SPEC-0001", ok("at-spec", "show", "SPEC-0001").jsonObject().get("handle"));
        }

        @Test
        void refusesDocumentsOfAtDocsContext() {
            fails(2, "at-doc show BRIEF-0001", "at-spec", "show", "BRIEF-0001");
            assertEquals(2, run("at-spec", "list", "--type", "brief").exit());
        }

        @Test
        void hasNoCommandsBeyondItsOwn() {
            assertEquals(2, run("at-spec", "find").exit());
            assertEquals(2, run("at-spec", "reindex").exit());
            assertEquals(2, run("at-spec", "validate", "SPEC-0001").exit());
            assertEquals(2, run("at-spec", "schema", "spec").exit());
        }
    }
}
