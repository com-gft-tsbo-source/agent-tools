package com.gft.tsbo.agenttools.doc;

import com.gft.tsbo.agenttools.common.domain.document.History;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        FakeTaskModule.reset();
        FakeTaskModule.task("T-0013", "T-" + ULID + "13", "in-review");
        document("spec", "SPEC-0001", "A1", "approved", "Parser", """
                evidence: [{path: src/parser.c, lines: '10-20', hash: 'sha256:00'}]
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
        assertFalse(detail.matches("(?s).*[^.]\\.[.;](\\s.*|$)"), "a doubled period: " + detail);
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
        void filtersByRepeatedTypesAndAllAddsSuperseded() {
            assertEquals(List.of("SPEC-0001", "SPEC-0003"), handles("at-doc", "find", "--type", "spec"));
            assertEquals(List.of("ADR-0001", "SPEC-0001", "SPEC-0003"), handles("at-doc", "find", "--type", "spec",
                    "--type", "adr"));
            assertEquals(List.of("SPEC-0001", "SPEC-0002", "SPEC-0003"), handles("at-doc", "find", "--type", "spec",
                    "--all"));
            assertEquals(List.of("SPEC-0002", "SPEC-0003"), handles("at-doc", "find", "--type", "spec", "--all",
                    "--filter", "status = superseded or status = draft"));
            assertEquals(List.of(), handles("at-doc", "find", "--filter", "status = superseded"));
        }

        @Test
        void filterMatchesDotPathsAnyListElementAndGlobs() {
            assertEquals(List.of("SPEC-0001"), handles("at-doc", "find", "--filter", "evidence.path = src/parser.c"));
            assertEquals(List.of("BRIEF-0001"), handles("at-doc", "find", "--filter", "goals = 'faster builds'"));
            assertEquals(List.of("ADR-0001", "SPEC-0003"), handles("at-doc", "find", "--filter",
                    "refs.rel ~ '{depends-on,supersedes}'"));
            assertEquals(List.of("ADR-0001", "BRIEF-0001", "SPEC-0001"), handles("at-doc", "find", "--filter",
                    "refs.rel != supersedes"));
            assertEquals(List.of("SPEC-0001"), handles("at-doc", "find", "--filter", "title ~ Pars*",
                    "--filter", "status = approved"));
            assertEquals(List.of("ADR-0001", "SPEC-0001"), handles("at-doc", "find", "--filter",
                    "status >= review and not type = brief"));
        }

        @Test
        void filterTestsVirtualFieldsAndAges() {
            assertEquals(List.of("ADR-0001"), handles("at-doc", "find", "--filter", "path ~ 'docs/adr/*'"));
            assertEquals(List.of("ADR-0001", "BRIEF-0001", "SPEC-0001", "SPEC-0003"), handles("at-doc", "find",
                    "--filter", "mtime < 1h and ctime < 2026-11-11 and ftime > 2026-01-01"));
            assertEquals(List.of(), handles("at-doc", "find", "--filter", "ctime > 1h or updated > 2026-11-11"));
            fails(2, "ctime", "at-doc", "find", "--filter", "mtime = ctime");
        }

        @Test
        void aFieldNoTypeDeclaresIsAUsageError() {
            fails(2, "colour", "at-doc", "find", "--filter", "colour = blue");
            fails(2, "kind", "at-doc", "find", "--type", "spec", "--filter", "kind = migration");
            fails(2, "position 4", "at-doc", "find", "--filter", "no operator");
            fails(2, "drafty", "at-doc", "find", "--filter", "status = drafty");
            fails(2, "description", "at-doc", "find", "--filter", "description ~ '*'");
        }

        @Test
        void aWorkspaceTypeExtensionFieldCanBeFiltered() throws IOException {
            Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.writeString(ws.resolve(".agent-tools/types/brief.ext-team.schema.json"),
                    "{\"properties\": {\"team\": {\"type\": \"string\"}}}");
            assertEquals(List.of(), handles("at-doc", "find", "--filter", "team = parsers"));
            assertEquals(List.of("BRIEF-0001"), handles("at-doc", "find", "--filter", "not exists(team) and type = brief"));
        }

        @Test
        void theOldFilterFlagsAreGone() {
            fails(2, "--status", "at-doc", "find", "--status", "draft");
            fails(2, "--where", "at-doc", "list", "--where", "title=Lexer");
            fails(2, "--status", "at-spec", "list", "--status", "draft");
            assertEquals(List.of("ADR-0001", "SPEC-0001"), handles("at-spec", "list", "--filter",
                    "status = approved"));
            assertEquals(List.of("SPEC-0001", "SPEC-0003"), handles("at-spec", "list", "--type", "spec",
                    "--type", "adr", "--filter", "type = spec"));
        }

        @Test
        void helpListsTheTypesAndTheFieldsOfTheFilter() throws IOException {
            Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.writeString(ws.resolve(".agent-tools/types/brief.ext-team.schema.json"),
                    "{\"properties\": {\"team\": {\"type\": \"string\"}}}");
            var help = ok("at-doc", "find", "--help").stdout();
            assertTrue(help.contains("--type <type> ..."), help);
            assertTrue(help.contains("Values of --type:\n  adr, analysis, brief, finding,"), help);
            assertTrue(help.contains("Values of --filter:\n  Tests: field op value"), help);
            assertTrue(help.contains("Virtual Fields: path (text), mtime (timestamp, = updated)"), help);
            assertTrue(help.contains("status (draft|review|approved|superseded)"), help);
            assertTrue(help.contains("team (text)"), help);
            var spec = ok("at-spec", "list", "--help").stdout();
            assertTrue(spec.contains("--type <type> ..."), spec);
            assertTrue(spec.contains("Values of --type:\n  adr, spec\n"), spec);
            assertTrue(spec.contains("Fields of every type: id (text)"), spec);
            assertFalse(spec.contains("brief:"), spec);
        }

        @Test
        void followsReferencesOneStepEitherWay() {
            assertEquals(List.of("ADR-0001"), handles("at-doc", "find", "--ref-to", "SPEC-0001"));
            assertEquals(List.of("SPEC-0003"), handles("at-doc", "find", "--ref-to", "SPEC-0002", "--rel",
                    "supersedes"));
            assertEquals(List.of(), handles("at-doc", "find", "--ref-to", "SPEC-0002", "--rel", "depends-on"));
            assertEquals(List.of("SPEC-0002"), handles("at-doc", "find", "--ref-from", "SPEC-0003", "--all"));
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
        void jsonLinesGivesOneSummaryPerLineAlsoWhenAFieldIsAListOfObjects() {
            var lines = ok("at-doc", "find", "--type", "spec", "--fields", "refs", "--format", "jsonl").stdout()
                    .lines().toList();
            assertEquals(2, lines.size());
            lines.forEach(line -> assertTrue(line.startsWith("{\"id\":\"SPEC-") && line.contains("\"refs\":["), line));
        }

        @Test
        void markdownIsATableOfTheMatches() {
            var md = ok("at-doc", "find", "--type", "spec", "--format", "md").stdout();
            assertTrue(md.startsWith("| field | value |\n| ----- | ----- |\n| total | 2     |\n\n## documents\n\n"
                    + "| handle    | revision | type | status   | title  | refs        | labels |\n"), md);
            assertTrue(md.contains("| SPEC-0003 | 1        | spec | draft    | Lexer  | (SPEC-0002) |        |"), md);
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
    class ObjectFormats {

        @Test
        void findShowsTheChosenFieldsAsATable() {
            var run = ok("at-doc", "find", "--type", "spec", "--format", "fields:handle,status,mtime,refs.rel");

            assertEquals("""
                    | handle    | status   | mtime                | refs.rel   |
                    | --------- | -------- | -------------------- | ---------- |
                    | SPEC-0001 | approved | 2026-11-10T09:00:00Z |            |
                    | SPEC-0003 | draft    | 2026-11-10T09:00:00Z | supersedes |
                    """, run.stdout());
        }

        @Test
        void listsRenderAPrintTemplatePerDocumentAfterTheLimit() {
            assertEquals("ADR-0001 Use a hand-written parser\nSPEC-0001 Parser\nSPEC-0003 Lexer\n",
                    ok("at-spec", "list", "--format", "print:{{.handle}} {{.title}}").stdout());
            assertEquals("ADR-0001\n", ok("at-doc", "list", "--limit", "1", "--format", "print:{{.handle}}").stdout());
        }

        @Test
        void showGivesOneRowOrOneRenderingOverTheDocumentsOwnType() {
            assertEquals("""
                    | handle     | kind      | goals                         | path                     |
                    | ---------- | --------- | ----------------------------- | ------------------------ |
                    | BRIEF-0001 | migration | keep behaviour, faster builds | docs/brief/BRIEF-0001.md |
                    """, ok("at-doc", "show", "BRIEF-0001", "--format", "fields:handle,kind,goals,path").stdout());
            assertEquals("approved docs/spec/SPEC-0001.md\n",
                    ok("at-spec", "show", "SPEC-0001", "--format", "print:{{.status}} {{.path}}").stdout());
            fails(2, "'kind'", "at-spec", "show", "SPEC-0001", "--format", "fields:kind");
        }

        @Test
        void anUnknownFieldOrATemplateErrorIsAUsageError() {
            fails(2, "'titel'", "at-doc", "find", "--format", "fields:titel");
            fails(2, "ADR-0001", "at-doc", "find", "--format", "print:{{.titel}}");
            fails(2, "does not parse", "at-doc", "find", "--format", "print:{{.title");
        }

        @Test
        void fieldsInJsonTakeVirtualFieldsAndDotPathsAlsoInSpecList() {
            @SuppressWarnings("unchecked")
            var documents = (List<Map<String, Object>>) ok("at-spec", "list", "--type", "spec", "--fields",
                    "mtime,refs.rel").jsonObject().get("documents");

            assertEquals("2026-11-10T09:00:00Z", documents.get(1).get("mtime"));
            assertEquals(List.of("supersedes"), documents.get(1).get("refs.rel"));
            fails(2, "'nope'", "at-spec", "list", "--fields", "nope");
        }

        @Test
        void onlyTheReadingCommandsTakeThem() {
            assertTrue(ok("at-doc", "find", "--help").stdout().contains("--format fields:"));
            assertTrue(ok("at-spec", "show", "--help").stdout().contains("--format print:"));
            assertTrue(!ok("at-doc", "lint", "--help").stdout().contains("fields:"));
            fails(2, "takes no --format fields:", "at-doc", "lint", "--format", "fields:handle");
        }
    }

    @Nested
    class TimestampsWrittenBefore {

        @Test
        void areReadAndKeptUntilAToolWritesTheField() {
            assertEquals(List.of(), lintIssues("SPEC-0003"));

            ok("at-spec", "submit", "SPEC-0003", "--revision", "1");

            @SuppressWarnings("unchecked")
            var fm = (Map<String, Object>) ok("at-doc", "show", "SPEC-0003").jsonObject().get("frontmatter");
            assertEquals("2026-11-10T09:00:00Z", fm.get("created"));
            assertEquals("2026-11-10T09:00:00.000000000Z", fm.get("updated"));
        }

        @SuppressWarnings("unchecked")
        private List<Object> lintIssues(String handle) {
            var run = run("at-doc", "lint", handle);
            var issues = (List<Map<String, Object>>) run.jsonObject().get("issues");
            return issues.stream().filter(i -> "error".equals(i.get("severity")))
                    .map(i -> i.get("message")).toList();
        }
    }

    @Nested
    class Index {

        @Test
        void isRefreshedOnEveryCallAndRebuiltByReindex() throws IOException {
            ok("at-doc", "find");
            var path = ws.resolve("docs/spec/SPEC-0003.md");
            Files.writeString(path, Files.readString(path).replace("title: Lexer", "title: Tokenizer"));
            assertEquals(List.of("SPEC-0003"), handles("at-doc", "find", "--filter", "title = Tokenizer"));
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
                    | infos     | 0     |

                    ## issues

                    | severity | document  | message                                               |
                    | -------- | --------- | ----------------------------------------------------- |
                    | warning  | SPEC-0001 | stale-evidence: src/parser.c lines 10-20 has changed. |
                    """), md);
        }

        @Test
        void errorsExit5WithTheReport() throws IOException {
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
            assertEquals("", run.stderr());
            var report = run.jsonObject();
            assertEquals(6L, report.get("documents"));
            assertEquals(9L, report.get("errors"));
            assertEquals(1L, report.get("warnings"));
            var lines = lines(report);
            contains(lines, "error BRIEF-0002: frontmatter.colour is not a field of type 'brief'");
            contains(lines, "error BRIEF-0002: refs names SPEC-" + ULID + "ZZ, which is no Document");
            contains(lines, "error BRIEF-0002: refs names T-" + ULID + "A1, which is no Document in at-task's store.");
            contains(lines, "error BRIEF-0002: refs names SPEC-0099, which is no Document in the store.");
            assertTrue(lines.stream().noneMatch(l -> l.contains("refs names SPEC-0001")), "a Handle in id is valid");
            contains(lines, "error BRIEF-0002: refs names NOPE-0001, whose prefix is no Document Type's");
            contains(lines, "error BRIEF-0002: stale-evidence: src/parser.c lines 1-2 has changed.");
            contains(lines, "error BRIEF-0002: evidence points at the Document docs/spec/SPEC-0001.md");
            contains(lines, "error BRIEF-0002: stale-evidence: src/gone.c no longer exists.");
            contains(lines, "error BRIEF-0002: The body cites [spec], which no refs or evidence entry names.");
        }

        @Test
        void markdownShowsTheReportAlsoWithErrors() throws IOException {
            document("brief", "BRIEF-0002", "C2", "draft", "Broken", "", "");

            var run = run("at-doc", "lint", "BRIEF-0002", "--format", "md");

            assertEquals(5, run.exit(), run.stderr());
            assertEquals("", run.stderr());
            assertEquals("""
                    | field     | value |
                    | --------- | ----- |
                    | documents | 1     |
                    | errors    | 2     |
                    | warnings  | 0     |
                    | infos     | 0     |

                    ## issues

                    | severity | document   | message                                      |
                    | -------- | ---------- | -------------------------------------------- |
                    | error    | BRIEF-0002 | frontmatter.kind is required.                |
                    | error    | BRIEF-0002 | frontmatter.target-architecture is required. |

                    """, run.stdout());
        }

        @Test
        void filesThatCannotBeIndexedAreErrorsOfTheirPath() throws IOException {
            Files.writeString(ws.resolve("docs/spec/stray.md"), "# no frontmatter\n");
            var copy = Files.readString(ws.resolve("docs/adr/ADR-0001.md")).replace("B1", "B9");
            Files.writeString(ws.resolve("docs/adr/ADR-0001-copy.md"), copy);

            var run = run("at-doc", "lint");

            assertEquals(5, run.exit(), run.stderr());
            var lines = lines(run.jsonObject());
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

            var lines = lines(run("at-doc", "lint").jsonObject());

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
            assertEquals("", run.stderr());
            var lines = lines(run.jsonObject());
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

            var lines = lines(run("at-doc", "validate", "FINDING-0001").jsonObject());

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
                            + "Finding carries no items; its result is the body.", "items", false, "key", ""),
                    Map.of("name", "quality-check", "description", "Built-in Finding Kind 'quality-check': the "
                            + "result of a Quality-check Run, one item per issue. Errors send the Task back to "
                            + "Execute; notes let it go on and stay for the Review.", "items", true, "key", "")),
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
            fails(2, "BRIEF-0001 is a brief, which at-spec does not cover. Use at-doc reanchor BRIEF-0001.", "at-spec",
                    "reanchor", "BRIEF-0001", "--revision", "1");
            fails(5, "SPEC-0001 is approved; only a draft", "at-doc", "reanchor", "SPEC-0001", "--revision", "1");
            fails(5, "src/gone.c", "at-doc", "reanchor", "BRIEF-0002", "--revision", "1");
            assertEquals(1L, ((Map<?, ?>) ok("at-doc", "show", "BRIEF-0002").jsonObject().get("frontmatter"))
                    .get("revision"));
        }
    }

    @Nested
    class Create {

        @SuppressWarnings("unchecked")
        private Map<String, Object> frontmatter(String handle) {
            return (Map<String, Object>) ok("at-doc", "show", handle).jsonObject().get("frontmatter");
        }

        private void passesLintAndValidate(String handle) {
            assertEquals(List.of(), issues(ok("at-doc", "lint", handle).jsonObject()));
            assertEquals(List.of(), issues(ok("at-doc", "validate", handle).jsonObject()));
        }

        @Test
        void namesEveryBrokenRuleInOneSentence() {
            fails(5, "The new brief breaks the rules of its type: frontmatter.kind is required; "
                    + "frontmatter.target-architecture is required. Nothing was written; at-doc schema brief shows its "
                    + "fields.", "at-doc", "create", "--type", "brief", "--title", "B");
        }

        @Test
        void refusesBodyKeysItDoesNotTake() {
            fails(2, "body has no [bogus]; it takes [type, title, ref, refs, evidence, fields].", "at-doc", "create",
                    "--type", "spec", "--title", "B", "--body", "{\"bogus\": 1}");
            fails(2, "body has no [items]", "at-doc", "create", "--type", "finding", "--title", "F",
                    "--body", "{\"items\": []}");
            fails(2, "body has no [bogus]; it takes [task, verdict, title, reopen-to, ref, refs, evidence, fields].",
                    "at-review", "create", "--task", "T-0013", "--verdict", "approved", "--body", "{\"bogus\": 1}");
            assertEquals(List.of(), handles("at-doc", "find", "--filter", "title = B"));
        }

        @Test
        @SuppressWarnings("unchecked")
        void writesADraftAndReturnsThePath() {
            var result = ok("at-doc", "create", "--type", "analysis", "--title", "Parser of T-0013",
                    "--ref", "derives-from=T-0013").jsonObject();

            assertEquals("ANALYSIS-0001", result.get("handle"));
            assertEquals("docs/analysis/ANALYSIS-0001-parser-of-t-0013.md", result.get("path"));
            var fm = frontmatter("ANALYSIS-0001");
            assertEquals(result.get("id"), fm.get("id"));
            assertEquals("draft", fm.get("status"));
            assertEquals(1L, fm.get("revision"));
            assertTrue(String.valueOf(fm.get("author")).startsWith("human:"), String.valueOf(fm.get("author")));
            assertEquals(List.of(Map.of("id", "T-" + ULID + "13", "rel", "derives-from", "handle", "T-0013")),
                    fm.get("refs"));
            passesLintAndValidate("ANALYSIS-0001");
            assertEquals("ANALYSIS-0002", ok("at-doc", "create", "--type", "analysis", "--title", "Second")
                    .jsonObject().get("handle"));
        }

        @Test
        void markdownIsATableOfTheNewDocument() {
            var md = ok("at-doc", "create", "--type", "analysis", "--title", "Parser of T-0013", "--format", "md")
                    .stdout();

            assertTrue(md.startsWith("| field    | value"), md);
            assertTrue(md.contains("| handle   | ANALYSIS-0001 "), md);
            assertTrue(md.contains("| status   | draft "), md);
            assertTrue(md.contains("| path     | docs/analysis/ANALYSIS-0001-parser-of-t-0013.md |"), md);
        }

        @Test
        @SuppressWarnings("unchecked")
        void refsToStoredDocumentsAreNormalisedAndANamedOneCanBeCited() {
            var path = (String) ok("at-doc", "create", "--type", "analysis", "--title", "Parser analysis",
                    "--ref", "derives-from=SPEC-0001:parser", "--ref", "depends-on=ADR-0001").jsonObject()
                    .get("path");

            var refs = (List<Map<String, Object>>) frontmatter("ANALYSIS-0001").get("refs");
            assertEquals(List.of(Map.of("id", "SPEC-" + ULID + "A1", "rel", "derives-from", "handle", "SPEC-0001",
                    "name", "parser"), Map.of("id", "ADR-" + ULID + "B1", "rel", "depends-on", "handle", "ADR-0001")),
                    refs);
            assertEquals("docs/analysis/ANALYSIS-0001-parser-analysis.md", path);
            var body = String.valueOf(ok("at-doc", "show", "ANALYSIS-0001").jsonObject().get("body"));
            assertEquals("", History.description(body).strip(), "no skeleton");
            assertTrue(body.startsWith("## History\n\n- "), body);
            passesLintAndValidate("ANALYSIS-0001");
        }

        @Test
        @SuppressWarnings("unchecked")
        void theBodyCarriesEvidenceRefsAndStructuredFields() throws IOException {
            Files.writeString(ws.resolve("new.json"), """
                    {"type": "brief", "title": "Rewrite the parser",
                     "refs": [{"id": "SPEC-0001", "rel": "derives-from"}],
                     "evidence": [{"name": "loop", "path": "src/parser.c", "lines": "1-2"}],
                     "fields": {"kind": "creation", "target-architecture": "given", "goals": ["speed"]}}
                    """);

            ok("at-doc", "create", "--body", "@new.json", "--field", "kind=migration");

            var fm = frontmatter("BRIEF-0002");
            assertEquals("migration", fm.get("kind"));
            assertEquals(List.of("speed"), fm.get("goals"));
            var anchor = ((List<Map<String, Object>>) fm.get("evidence")).get(0);
            assertTrue(String.valueOf(anchor.get("hash")).startsWith("sha256:"), String.valueOf(anchor));
            var body = String.valueOf(ok("at-doc", "show", "BRIEF-0002").jsonObject().get("body"));
            assertTrue(body.startsWith("# Rewrite the parser\n\n## Purpose\n"), body);
            assertTrue(body.strip().endsWith("""
                    <!-- Link definitions generated from refs and evidence; do not edit. -->
                    [loop]: <../../src/parser.c#L1-L2> "src/parser.c lines 1-2\""""), "only the link definitions");
            passesLintAndValidate("BRIEF-0002");
        }

        @Test
        void anAnchorIntoAFileThatIsNotUtf8IsHashedAndChecked() throws IOException {
            Files.write(ws.resolve("src/gruss.c"), "/* Gr\u00fc\u00dfe */\r\nint a;\r\n"
                    .getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
            ok("at-doc", "create", "--type", "analysis", "--title", "Greeting", "--body",
                    "{\"evidence\": [{\"path\": \"src/gruss.c\", \"lines\": \"1\"}, {\"path\": \"src/gruss.c\"}]}");
            passesLintAndValidate("ANALYSIS-0001");

            Files.write(ws.resolve("src/gruss.c"), "/* Gr\u00fcsse */\nint a;\n"
                    .getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));

            var lint = run("at-doc", "lint", "ANALYSIS-0001");
            assertTrue(lint.stdout().contains("stale-evidence: src/gruss.c lines 1 has changed."), lint.stdout());
        }

        @Test
        void aWorkspaceSkeletonIsUsedAndOnlyTheTitleIsFilledIn() throws IOException {
            Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.writeString(ws.resolve(".agent-tools/types/analysis.body.md"), "Analysis: {{.title}} {{.kind}}\n");

            ok("at-doc", "create", "--type", "analysis", "--title", "Mine");

            assertEquals("Analysis: Mine {{.kind}}\n",
                    History.description(String.valueOf(ok("at-doc", "show", "ANALYSIS-0001").jsonObject().get("body"))));
        }

        @Test
        void refusesAnotherToolsTypeNamingIt() {
            fails(2, "at-doc does not cover task. at-task writes it.", "at-doc", "create", "--type", "task",
                    "--title", "Work");
            fails(2, "at-prompt-runner writes it", "at-doc", "create", "--type", "run", "--title", "Run");
            fails(2, "Unknown Document Type 'memo'", "at-doc", "create", "--type", "memo", "--title", "Memo");
        }

        @Test
        void refusesBrokenInputAndWritesNothing() {
            fails(5, "target-architecture", "at-doc", "create", "--type", "brief", "--title", "B", "--field",
                    "kind=creation");
            fails(5, "colour", "at-doc", "create", "--type", "analysis", "--title", "A", "--field", "colour=blue");
            fails(5, "SPEC-0099", "at-doc", "create", "--type", "analysis", "--title", "A", "--ref",
                    "depends-on=SPEC-0099");
            fails(5, "MEMO-0001", "at-doc", "create", "--type", "analysis", "--title", "A", "--ref",
                    "depends-on=MEMO-0001");
            fails(5, "praises", "at-doc", "create", "--type", "analysis", "--title", "A", "--ref", "praises=T-0013");
            fails(2, "--ref", "at-doc", "create", "--type", "analysis", "--title", "A", "--ref", "T-0013");
            fails(2, "status", "at-doc", "create", "--type", "analysis", "--title", "A", "--field",
                    "status=approved");
            assertEquals(List.of(), handles("at-doc", "find", "--type", "analysis"));
        }
    }

    @Nested
    class Import {

        /** A hand-written ADR in the form of architecture/adr: no id, no revision, a date as created. */
        private void adr(String file, String handle, String title, String refs, String body) throws IOException {
            write("incoming/adr/" + file, """
                    ---
                    %stype: adr
                    title: %s
                    status: approved
                    created: 2026-11-10
                    author: human:Thomas Brunko
                    refs: %s
                    ---

                    %s""".formatted(handle == null ? "" : "handle: " + handle + "\n", title, refs, body));
        }

        private void write(String relative, String text) throws IOException {
            var path = ws.resolve(relative);
            Files.createDirectories(path.getParent());
            Files.writeString(path, text);
        }

        @SuppressWarnings("unchecked")
        private List<Map<String, Object>> documents(Map<String, Object> result) {
            return (List<Map<String, Object>>) result.get("documents");
        }

        @SuppressWarnings("unchecked")
        private Map<String, Object> frontmatter(String handle) {
            return (Map<String, Object>) ok("at-doc", "show", handle).jsonObject().get("frontmatter");
        }

        private String body(String handle) {
            return String.valueOf(ok("at-doc", "show", handle).jsonObject().get("body"));
        }

        private void passesLintAndValidate(String... handles) {
            var lint = new java.util.ArrayList<>(List.of("lint"));
            lint.addAll(List.of(handles));
            assertEquals(List.of(), issues(ok("at-doc", lint.toArray(String[]::new)).jsonObject()));
            var validate = new java.util.ArrayList<>(List.of("validate"));
            validate.addAll(List.of(handles));
            assertEquals(List.of(), issues(ok("at-doc", validate.toArray(String[]::new)).jsonObject()));
        }

        private void sampleAdrs() throws IOException {
            adr("0002-cli.md", "ADR-0002", "The CLI is derived from OpenAPI", "[]", """
                    # The CLI is derived from OpenAPI

                    Details in [CLI conventions](../roadmap/tickets/005-cli-conventions.md).
                    """);
            adr("0005-several.md", "ADR-0005", "A Tool may expose several executables",
                    "[{id: ADR-0002, rel: depends-on}]", """
                    # A Tool may expose several executables

                    The dispatcher ([ADR 0002](0002-cli.md)) filters by tag.
                    """);
        }

        @Test
        void aDirectoryOfAdrsKeepsHandlesAndSourceFieldsAndGetsIdentityAndRevisionOne() throws IOException {
            sampleAdrs();

            var result = ok("at-spec", "import", "incoming/adr").jsonObject();

            assertEquals(2L, result.get("imported"));
            var listed = documents(result);
            assertEquals(List.of("incoming/adr/0002-cli.md", "incoming/adr/0005-several.md"),
                    listed.stream().map(d -> d.get("source")).toList());
            assertEquals(List.of("ADR-0002", "ADR-0005"), listed.stream().map(d -> d.get("handle")).toList());
            assertEquals(List.of("", ""), listed.stream().map(d -> d.get("renumbered")).toList());
            assertEquals("docs/adr/ADR-0002-the-cli-is-derived-from-openapi.md", listed.get(0).get("path"));
            var fm = frontmatter("ADR-0005");
            assertEquals(listed.get(1).get("id"), fm.get("id"));
            assertEquals(1L, fm.get("revision"));
            assertEquals("approved", fm.get("status"));
            assertEquals("human:Thomas Brunko", fm.get("author"));
            assertEquals("2026-11-10T00:00:00.000000000Z", fm.get("created"));
            assertEquals(List.of(Map.of("id", listed.get(0).get("id"), "rel", "depends-on", "handle", "ADR-0002")),
                    fm.get("refs"));
            assertTrue(body("ADR-0005").contains("([ADR 0002](ADR-0002-the-cli-is-derived-from-openapi.md))"),
                    body("ADR-0005"));
            assertTrue(body("ADR-0002").contains("(../../incoming/roadmap/tickets/005-cli-conventions.md)"),
                    body("ADR-0002"));
            assertTrue(Files.exists(ws.resolve("incoming/adr/0002-cli.md")), "the source stays");
            passesLintAndValidate("ADR-0002", "ADR-0005");
            assertEquals(List.of("ADR-0001", "ADR-0002", "ADR-0005"), handles("at-spec", "list", "--type", "adr"));
        }

        @Test
        void aTakenHandleIsRenumberedAndRefsAndLinksAmongTheSourceFollow() throws IOException {
            adr("a.md", "ADR-0001", "Hand-written lexer", "[]", "Lexer.\n");
            adr("b.md", "ADR-0003", "Token cache", "[{id: ADR-0001, rel: depends-on, name: lexer}]",
                    "Needs the [lexer][lexer], see [the file](a.md).\n");
            adr("c.md", null, "No handle yet", "[]", "New.\n");

            var listed = documents(ok("at-spec", "import", "incoming/adr").jsonObject());

            assertEquals(List.of("ADR-0004", "ADR-0003", "ADR-0005"), listed.stream().map(d -> d.get("handle"))
                    .toList());
            assertEquals(List.of("ADR-0001", "", ""), listed.stream().map(d -> d.get("renumbered")).toList());
            var ref = ((List<?>) frontmatter("ADR-0003").get("refs")).get(0);
            assertEquals(listed.get(0).get("id"), ((Map<?, ?>) ref).get("id"));
            assertTrue(body("ADR-0003").contains("[the file](ADR-0004-hand-written-lexer.md)"), body("ADR-0003"));
            assertTrue(body("ADR-0003").contains("[lexer]: <ADR-0004-hand-written-lexer.md> \"ADR-0004\""),
                    body("ADR-0003"));
            assertEquals("Use a hand-written parser", frontmatter("ADR-0001").get("title"));
            passesLintAndValidate("ADR-0003", "ADR-0004", "ADR-0005");
        }

        @Test
        void atDocImportsASingleFileOfItsOwnType() throws IOException {
            write("brief.md", """
                    ---
                    handle: BRIEF-0001
                    type: brief
                    title: Port the parser
                    status: draft
                    created: '2026-11-09T08:00:00Z'
                    author: human:tester
                    refs: [{id: SPEC-0001, rel: derives-from}]
                    kind: migration
                    target-architecture: given
                    goals: [same behaviour]
                    ---
                    Goals.
                    """);

            var listed = documents(ok("at-doc", "import", "brief.md").jsonObject());

            assertEquals("BRIEF-0002", listed.get(0).get("handle"));
            assertEquals("BRIEF-0001", listed.get(0).get("renumbered"));
            var fm = frontmatter("BRIEF-0002");
            assertEquals("2026-11-09T08:00:00.000000000Z", fm.get("created"));
            assertEquals("migration", fm.get("kind"));
            assertEquals(List.of(Map.of("id", "SPEC-" + ULID + "A1", "rel", "derives-from", "handle", "SPEC-0001")),
                    fm.get("refs"));
            passesLintAndValidate("BRIEF-0002");
        }

        @Test
        void aSourceHoldingAnotherExecutablesTypeIsRefusedAsAWholeNamingTheFiles() throws IOException {
            sampleAdrs();
            write("incoming/adr/brief.md", """
                    ---
                    type: brief
                    title: A brief
                    status: draft
                    created: 2026-11-10
                    author: human:tester
                    refs: []
                    ---
                    """);

            var run = run("at-spec", "import", "incoming/adr");

            assertEquals(2, run.exit(), run.stderr());
            var detail = String.valueOf(run.problem().get("detail"));
            assertTrue(detail.contains("at-spec imports only the types it covers"), detail);
            assertTrue(detail.contains("incoming/adr/brief.md (brief): use at-doc import"), detail);
            assertEquals(List.of("ADR-0001"), handles("at-spec", "list", "--type", "adr"));
            assertEquals(1L, ok("at-doc", "import", "incoming/adr/0002-cli.md").jsonObject().get("imported"),
                    "at-doc imports an ADR");
        }

        @Test
        @SuppressWarnings("unchecked")
        void violationsAreReportedPerFileAndNothingIsWritten() throws IOException {
            sampleAdrs();
            adr("0006-colour.md", "ADR-0006", "Colourful", "[]", "Colour.\n");
            var colour = ws.resolve("incoming/adr/0006-colour.md");
            Files.writeString(colour, Files.readString(colour).replace("refs: []", "refs: []\ncolour: blue"));
            write("incoming/adr/0007-identified.md", """
                    ---
                    id: ADR-01JDXK3R5Q8MZ7T2V9W4C6B0Z9
                    revision: 3
                    type: adr
                    title: Already a Document
                    status: draft
                    created: 2026-11-10
                    author: human:tester
                    refs: []
                    ---
                    """);
            write("incoming/adr/notes.md", "# Just notes\n");
            write("incoming/adr/untyped.md", "---\ntitle: No type\n---\n");
            write("incoming/adr/0008-dangling.md", """
                    ---
                    type: adr
                    title: Dangling
                    status: approved
                    created: 2026-11-10
                    author: human:tester
                    refs: [{id: SPEC-0042, rel: depends-on}]
                    ---
                    """);

            var run = run("at-spec", "import", "incoming/adr");

            assertEquals(5, run.exit(), run.stderr());
            var files = (List<Map<String, Object>>) run.problem().get("files");
            assertEquals(List.of("incoming/adr/0006-colour.md", "incoming/adr/0007-identified.md",
                    "incoming/adr/0008-dangling.md", "incoming/adr/notes.md", "incoming/adr/untyped.md"),
                    files.stream().map(f -> f.get("source")).toList());
            assertTrue(String.valueOf(files.get(0).get("violations")).contains("colour"), files.toString());
            assertEquals(2, ((List<?>) files.get(1).get("violations")).size(), files.toString());
            assertTrue(String.valueOf(files.get(2).get("violations")).contains("SPEC-0042"), files.toString());
            assertTrue(String.valueOf(files.get(4).get("violations")).contains("type"), files.toString());
            assertTrue(String.valueOf(run.problem().get("detail")).contains("Nothing was written"),
                    String.valueOf(run.problem()));
            assertEquals(List.of("ADR-0001"), handles("at-spec", "list", "--type", "adr"));
            assertTrue(Files.notExists(ws.resolve("docs/adr/ADR-0002-the-cli-is-derived-from-openapi.md")));
        }

        @Test
        void aMissingSourceIsNotFoundAndAnEmptyOneIsAUsageError() throws IOException {
            fails(3, "nowhere", "at-spec", "import", "nowhere");
            Files.createDirectories(ws.resolve("empty"));
            fails(2, "no Markdown files", "at-spec", "import", "empty");
        }

        @Test
        void markdownListsEachFileWithItsHandleAndPath() throws IOException {
            sampleAdrs();

            var md = ok("at-spec", "import", "incoming/adr", "--format", "md").stdout();

            assertTrue(md.startsWith("| field    | value        |\n| -------- | ------------ |\n"
                    + "| source   | incoming/adr |\n| imported | 2            |\n\n## documents\n\n| source "), md);
            assertTrue(md.contains("| incoming/adr/0002-cli.md     | ADR-0002 |            | ADR-"), md);
            assertTrue(md.contains("| docs/adr/ADR-0005-a-tool-may-expose-several-executables.md |"), md);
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
            fails(2, "BRIEF-0001 is a brief, which at-spec does not cover. Use at-doc show BRIEF-0001.", "at-spec",
                    "show", "BRIEF-0001");
            fails(2, "Use at-doc lint BRIEF-0001.", "at-spec", "lint", "BRIEF-0001");
            fails(2, "at-spec does not cover brief. Use at-doc list --type brief.", "at-spec", "list", "--type",
                    "brief");
            fails(2, "at-spec does not cover review-report. Use at-review list, or at-doc list --type review-report.",
                    "at-spec", "list", "--type", "review-report");
            fails(2, "Unknown Document Type 'memo'.", "at-spec", "list", "--type", "memo");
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
