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
        }
    }
}
