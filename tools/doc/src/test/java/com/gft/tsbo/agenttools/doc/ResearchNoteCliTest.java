package com.gft.tsbo.agenttools.doc;

import com.gft.tsbo.agenttools.common.domain.document.History;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The built-in type {@code research-note} through {@code at-doc} end to end, in a scratch Workspace whose ticket
 * {@code at-roadmap} writes, so its {@code derives-from} ref resolves across stores.
 */
class ResearchNoteCliTest {

    private static final String SOURCES = """
            [{"url": "https://example.org/spec", "title": "The spec", "accessed": "2026-11-26"},
             {"path": "src/parser.c", "title": "The parser", "accessed": "2026-11-26"}]""";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness doc;
    private String ticketId;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        FakeTaskModule.reset();
        doc = harness(new DocModule());
        var roadmap = harness(new RoadmapModule());
        ok(roadmap, "at-roadmap", "create", "--title", "Parser", "--destination", "A new parser.");
        ticketId = (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind", "research",
                "--title", "How does the parser look ahead?", "--question", "How far does it look ahead?")
                .jsonObject().get("id");
    }

    private CliHarness harness(ToolModule module) {
        var harness = new CliHarness(module, ws, dir.resolve("home"));
        harness.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:researcher");
        return harness;
    }

    private static CliHarness.Run ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private CliHarness.Run ok(String... args) {
        return ok(doc, "at-doc", args);
    }

    private void refused(String fields, String... expected) throws IOException {
        Files.writeString(ws.resolve("note.json"), """
                {"type": "research-note", "title": "Lookahead", "fields": %s}""".formatted(fields));
        var run = doc.run("at-doc", "create", "--body", "@note.json");
        assertEquals(5, run.exit(), () -> run.stderr() + run.stdout());
        var detail = String.valueOf(run.problem().get("detail"));
        for (var part : expected) {
            assertTrue(detail.contains(part), detail);
        }
        assertFalse(Files.exists(ws.resolve("docs/research-note")) && listNotes() > 0, "nothing was written");
    }

    private long listNotes() throws IOException {
        try (var files = Files.list(ws.resolve("docs/research-note"))) {
            return files.count();
        }
    }

    private Map<String, Object> create(String... refs) throws IOException {
        Files.writeString(ws.resolve("note.json"), """
                {"type": "research-note", "title": "Lookahead of the parser",
                 "fields": {"question": "How far does the parser look ahead?", "sources": %s}}""".formatted(SOURCES));
        var args = new java.util.ArrayList<>(List.of("create", "--body", "@note.json"));
        for (var ref : refs) {
            args.add("--ref");
            args.add(ref);
        }
        return ok(args.toArray(String[]::new)).jsonObject();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> frontmatter(String handle) {
        return (Map<String, Object>) ok("show", handle).jsonObject().get("frontmatter");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> issues(String handle) {
        return (List<Map<String, Object>>) ok("lint", handle).jsonObject().get("issues");
    }

    @Nested
    class Create {

        @Test
        @SuppressWarnings("unchecked")
        void writesADraftWithItsSourcesAndARefToItsTicket() throws IOException {
            var result = create("derives-from=TICKET-0001");

            assertEquals("NOTE-0001", result.get("handle"));
            assertEquals("docs/research-note/NOTE-0001-lookahead-of-the-parser.md", result.get("path"));
            var fm = frontmatter("NOTE-0001");
            assertEquals("draft", fm.get("status"));
            assertEquals("agent:researcher", fm.get("author"));
            assertEquals("How far does the parser look ahead?", fm.get("question"));
            var sources = (List<Map<String, Object>>) fm.get("sources");
            assertEquals(List.of("https://example.org/spec", "src/parser.c"),
                    List.of(sources.get(0).get("url"), sources.get(1).get("path")));
            assertEquals(List.of(Map.of("id", ticketId, "rel", "derives-from", "handle", "TICKET-0001")),
                    fm.get("refs"));
            assertEquals(List.of(), issues("NOTE-0001"));
        }

        @Test
        void startsFromTheBodySkeleton() throws IOException {
            create();

            var body = History.description(String.valueOf(ok("show", "NOTE-0001").jsonObject().get("body")));
            assertTrue(body.startsWith("# Lookahead of the parser\n\n## Question\n"), body);
            assertTrue(body.contains("\n## Findings\n"), body);
            assertTrue(body.contains("(confidence: observed)"), body);
            assertTrue(body.endsWith("""
                    ## Sources

                    1. The spec, https://example.org/spec, accessed 2026-11-26
                    2. The parser, `src/parser.c`, accessed 2026-11-26
                    """), body);
        }

        @Test
        void needsNoTicket() throws IOException {
            create();

            assertEquals(List.of(), frontmatter("NOTE-0001").get("refs"));
            assertEquals(List.of(), issues("NOTE-0001"));
        }

        @Test
        void aRefToAMissingTicketIsRefused() throws IOException {
            Files.writeString(ws.resolve("note.json"), """
                    {"type": "research-note", "title": "Lookahead",
                     "fields": {"question": "Q?", "sources": %s}}""".formatted(SOURCES));

            var run = doc.run("at-doc", "create", "--body", "@note.json", "--ref", "derives-from=TICKET-0009");

            assertEquals(5, run.exit(), () -> run.stderr() + run.stdout());
            assertTrue(String.valueOf(run.problem().get("detail")).contains("TICKET-0009"),
                    String.valueOf(run.problem()));
        }

        @Test
        void markdownIsATableOfTheNewNote() throws IOException {
            Files.writeString(ws.resolve("note.json"), """
                    {"type": "research-note", "title": "Lookahead",
                     "fields": {"question": "Q?", "sources": %s}}""".formatted(SOURCES));

            var md = ok("create", "--body", "@note.json", "--format", "md").stdout();

            assertTrue(md.contains("| handle   | NOTE-0001 "), md);
            assertTrue(md.contains("| path     | docs/research-note/NOTE-0001-lookahead.md |"), md);
        }
    }

    @Nested
    class Refusals {

        @Test
        void aSourceWithNeitherUrlNorPath() throws IOException {
            refused("{\"question\": \"Q?\", \"sources\": [{\"title\": \"T\", \"accessed\": \"2026-11-26\"}]}",
                    "frontmatter.sources[0] matches none of its anyOf schemas: frontmatter.sources[0].url is "
                            + "required; frontmatter.sources[0].path is required");
        }

        @Test
        void aSourceWithoutTitleOrAccessed() throws IOException {
            refused("{\"question\": \"Q?\", \"sources\": [{\"url\": \"https://x\", \"accessed\": \"2026-11-26\"}]}",
                    "frontmatter.sources[0].title is required");
            refused("{\"question\": \"Q?\", \"sources\": [{\"url\": \"https://x\", \"title\": \"T\"}]}",
                    "frontmatter.sources[0].accessed is required");
        }

        @Test
        void anUnknownFieldInASource() throws IOException {
            refused("{\"question\": \"Q?\", \"sources\": [{\"url\": \"https://x\", \"title\": \"T\", "
                    + "\"acessed\": \"2026-11-26\"}]}", "frontmatter.sources[0] has no [acessed]");
        }

        @Test
        void withoutQuestion() throws IOException {
            refused("{\"sources\": " + SOURCES + "}", "frontmatter.question is required");
        }
    }

    @Nested
    class SourcesAfterCreate {

        private static final String URL = """
                {"url": "https://example.org/spec", "title": "The spec", "accessed": "2026-11-26"}""";
        private static final String PATH = """
                {"path": "src/parser.c", "title": "The parser", "accessed": "2026-11-27"}""";

        private Path path;

        @BeforeEach
        void createWithTheQuestionAlone() throws IOException {
            Files.writeString(ws.resolve("note.json"), """
                    {"type": "research-note", "title": "Lookahead",
                     "fields": {"question": "How far does the parser look ahead?"}}""");
            path = ws.resolve((String) ok("create", "--body", "@note.json").jsonObject().get("path"));
        }

        private String body() {
            return History.description(String.valueOf(ok("show", "NOTE-0001").jsonObject().get("body")));
        }

        private long add(String source, long revision) throws IOException {
            Files.writeString(ws.resolve("source.json"), source);
            return (long) ok("item", "add", "NOTE-0001", "sources", "--body", "@source.json", "--revision",
                    String.valueOf(revision)).jsonObject().get("number");
        }

        @Test
        void theSourcesStayBeforeTheHistory() throws IOException {
            add(URL, 1);

            var raw = String.valueOf(ok("show", "NOTE-0001").jsonObject().get("body"));
            assertTrue(raw.indexOf("## Sources\n") < raw.indexOf("## History\n"), raw);
            assertEquals(2, History.parsed(raw).size(), raw);
        }

        @Test
        void aMissingHeadingGoesBeforeTheHistory() throws IOException {
            var text = Files.readString(path);
            Files.writeString(path, text.replace("## Sources\n", ""));
            add(URL, 1);

            var raw = String.valueOf(ok("show", "NOTE-0001").jsonObject().get("body"));
            assertTrue(raw.contains("\n\n## Sources\n\n1. The spec, https://example.org/spec, accessed 2026-11-26\n\n"
                    + "## History\n"), raw);
        }

        @Test
        void aDraftWithoutSourcesIsCleanAndItsSourcesEmpty() {
            assertTrue(body().endsWith("## Findings\n\n" + body().split("## Findings\n\n")[1].split("## Sources")[0]
                    + "## Sources\n"), body());
            assertEquals(List.of(), issues("NOTE-0001"));
            var empty = ok("revise", "NOTE-0001", "--revision", "1");
            assertEquals(false, empty.jsonObject().get("changed"));
        }

        @Test
        void anEmptySourcesListIsAcceptedInADraft() throws IOException {
            Files.writeString(ws.resolve("note.json"), """
                    {"type": "research-note", "title": "Other", "fields": {"question": "Q?", "sources": []}}""");
            ok("create", "--body", "@note.json");
            assertEquals(List.of(), issues("NOTE-0002"));
        }

        @Test
        void submitWithoutSourcesIsRefused() throws IOException {
            var before = Files.readString(path);

            var run = doc.run("at-doc", "submit", "NOTE-0001", "--revision", "1");

            assertEquals(5, run.exit(), () -> run.stderr() + run.stdout());
            assertEquals(List.of("frontmatter.sources is required."), run.problem().get("violations"));
            assertEquals(before, Files.readString(path));
        }

        @Test
        void addPrintsTheNumbersAndGeneratesTheSources() throws IOException {
            assertEquals(1L, add(URL, 1));
            assertEquals(2L, add(PATH, 2));

            assertTrue(body().endsWith("""
                    ## Sources

                    1. The spec, https://example.org/spec, accessed 2026-11-26
                    2. The parser, `src/parser.c`, accessed 2026-11-27
                    """), body());
            assertEquals(List.of(), issues("NOTE-0001"));
        }

        @Test
        void replaceKeepsTheNumberAndRewritesItsLine() throws IOException {
            add(URL, 1);
            add(PATH, 2);
            Files.writeString(ws.resolve("source.json"), """
                    {"url": "https://example.org/spec2", "path": "spec.md", "title": "Spec 2", "accessed": "2026-11-28"}""");

            var number = ok("item", "replace", "NOTE-0001", "sources", "1", "--body", "@source.json", "--revision", "3")
                    .jsonObject().get("number");

            assertEquals(1L, number);
            assertTrue(body().contains("""
                    1. Spec 2, https://example.org/spec2, `spec.md`, accessed 2026-11-28
                    2. The parser, `src/parser.c`, accessed 2026-11-27
                    """), body());
        }

        @Test
        void reviseRestoresTheGeneratedListAndKeepsTheCitations() throws IOException {
            add(URL, 1);
            Files.writeString(path, Files.readString(path)
                    .replace("## Findings\n", "## Findings\n\n- It looks one token ahead. [1]\n")
                    .replace("1. The spec, https://example.org/spec, accessed 2026-11-26", "1. Edited by hand"));

            ok("revise", "NOTE-0001", "--revision", "2");

            var body = body();
            assertTrue(body.contains("- It looks one token ahead. [1]\n"), body);
            assertTrue(body.endsWith("## Sources\n\n1. The spec, https://example.org/spec, accessed 2026-11-26\n"),
                    body);
        }

        @Test
        void aMissingHeadingIsAppended() throws IOException {
            Files.writeString(path, Files.readString(path).replace("## Sources\n", ""));

            add(URL, 1);

            assertTrue(body().endsWith("\n\n## Sources\n\n1. The spec, https://example.org/spec, accessed 2026-11-26\n"),
                    body());
        }

        @Test
        void aSectionAfterTheSourcesStays() throws IOException {
            Files.writeString(path, Files.readString(path).replace("## Sources\n", "## Sources\n\nold\n\n## Notes\n\nKept.\n"));

            add(URL, 1);

            assertTrue(body().contains("## Sources\n\n1. The spec, https://example.org/spec, accessed 2026-11-26\n\n"
                    + "## Notes\n\nKept.\n"), body());
        }

        @Test
        void submitWithSourcesSucceeds() throws IOException {
            add(URL, 1);

            ok("submit", "NOTE-0001", "--revision", "2");

            assertEquals("review", frontmatter("NOTE-0001").get("status"));
            assertEquals(List.of(), issues("NOTE-0001"));
        }
    }

    @Nested
    class Lifecycle {

        @Test
        void aFilledInNoteIsRevisedAndSubmitted() throws IOException {
            var path = ws.resolve((String) create("derives-from=TICKET-0001").get("path"));
            var text = Files.readString(path).replace("## Findings\n", """
                    ## Findings

                    - The parser looks one token ahead. [1] [2] (confidence: observed)
                    """);
            Files.writeString(path, text);

            ok("revise", "NOTE-0001", "--revision", "1");
            ok("submit", "NOTE-0001", "--revision", "2");

            var fm = frontmatter("NOTE-0001");
            assertEquals("review", fm.get("status"));
            assertEquals("agent:researcher", ((Map<?, ?>) fm.get("submitted")).get("by"));
            assertEquals(List.of(), issues("NOTE-0001"));
        }

        @Test
        void aHandEditDroppingEveryUrlAndPathIsRefused() throws IOException {
            var path = ws.resolve((String) create().get("path"));
            var text = Files.readString(path);
            var edited = text.replaceFirst("(?ms)^sources:.*?(?=^\\S)", """
                    sources:
                      - title: The spec
                        accessed: '2026-11-26'
                    """);
            assertFalse(edited.equals(text), text);
            Files.writeString(path, edited);

            var run = doc.run("at-doc", "revise", "NOTE-0001", "--revision", "1");

            assertEquals(5, run.exit(), () -> run.stderr() + run.stdout());
            assertEquals(List.of("frontmatter.sources[0] matches none of its anyOf schemas: frontmatter.sources[0].url "
                    + "is required; frontmatter.sources[0].path is required."), run.problem().get("violations"));
            assertEquals(1L, frontmatter("NOTE-0001").get("revision"));
        }

        @Test
        void showReadsAsMarkdown() throws IOException {
            create("derives-from=TICKET-0001");

            var md = ok("show", "NOTE-0001", "--format", "md").stdout();

            assertTrue(md.contains("NOTE-0001"), md);
            assertTrue(md.contains("How far does the parser look ahead?"), md);
            assertTrue(md.contains("https://example.org/spec"), md);
            assertTrue(md.contains("## Findings"), md);
        }
    }
}
