package com.gft.tsbo.agenttools.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Markdown of {@code list} and {@code find} of {@code at-doc}, {@code at-spec} and {@code at-review} (Prettify
 * the md lists): its columns, the slash columns and the marked refs, also to tickets {@code at-roadmap} writes and
 * Tasks the fake {@code at-task} knows.
 */
class MarkdownListCliTest {

    private static final String ULID = "01JDXK3R5Q8MZ7T2V9W4C6B0";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness doc;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        FakeTaskModule.reset();
        FakeTaskModule.task("T-0013", "T-" + ULID + "13", "in-review");
        FakeTaskModule.task("T-0014", "T-" + ULID + "14", "done");
        doc = harness(new DocModule());
        var roadmap = harness(new RoadmapModule());
        ok(roadmap, "at-roadmap", "create", "--title", "Parser", "--destination", "A new parser.");
        var open = ticket(roadmap, "Lookahead");
        var withdrawn = ticket(roadmap, "Old lexer");
        ok(roadmap, "at-roadmap", "ticket", "withdraw", "TICKET-0002", "--revision", "1", "--reason", "Obsolete.");

        document("adr", "ADR-0001", "B1", "approved", "Use a parser", """
                refs: [{id: %s, rel: depends-on, handle: TICKET-0001}, {id: %s, rel: depends-on, handle: TICKET-0002}]
                """.formatted(open, withdrawn));
        document("adr", "ADR-0002", "B2", "superseded", "Use regexes", "");
        document("adr", "ADR-0003", "B3", "draft", "Use a hand-written parser", """
                refs: [{id: ADR-%sB2, rel: supersedes, handle: ADR-0002}, {id: %s, rel: derives-from},
                       {id: SPEC-%sZ9, rel: depends-on, handle: SPEC-0009}]
                """.formatted(ULID, open, ULID));
        document("brief", "BRIEF-0001", "C1", "draft", "Migrate the parser", """
                kind: migration
                target-architecture: given
                goals: [keep behaviour]
                """);
        document("spec", "SPEC-0001", "A1", "approved", "Parser", "");
        document("review-report", "REVIEW-0001", "R1", "approved", "Review one", """
                verdict: approved
                refs: [{id: T-%s13, rel: reviews, handle: T-0013}]
                """.formatted(ULID));
        document("review-report", "REVIEW-0002", "R2", "approved", "Review two", """
                verdict: approved
                refs: [{id: T-%s14, rel: reviews, handle: T-0014}]
                """.formatted(ULID));
        document("review-report", "REVIEW-0003", "R3", "draft", "Review three", """
                verdict: approved
                refs: [{id: T-%s99, rel: reviews, handle: T-0099}]
                """.formatted(ULID));
    }

    private CliHarness harness(ToolModule module) {
        var harness = new CliHarness(module, ws, dir.resolve("home"));
        harness.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        return harness;
    }

    private static CliHarness.Run ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private String md(String executable, String... args) {
        var all = new java.util.ArrayList<>(List.of(args));
        all.addAll(List.of("--format", "md"));
        return ok(doc, executable, all.toArray(String[]::new)).stdout();
    }

    private static String ticket(CliHarness roadmap, String title) {
        return (String) ok(roadmap, "at-roadmap", "ticket", "create", "--map", "MAP-0001", "--kind", "research",
                "--title", title, "--question", title + "?").jsonObject().get("id");
    }

    private void document(String type, String handle, String tail, String status, String title, String extra)
            throws IOException {
        String prefix = handle.substring(0, handle.lastIndexOf('-'));
        var text = """
                ---
                id: %s-%s%s
                handle: %s
                type: %s
                title: %s
                status: %s
                revision: 2
                created: '2026-11-10T09:00:00Z'
                updated: '2026-11-10T09:00:00Z'
                author: human:tester
                %s%s---
                Body.
                """.formatted(prefix, ULID, tail, handle, type, title, status,
                extra.contains("refs:") ? "" : "refs: []\n", extra);
        var path = ws.resolve("docs").resolve(type).resolve(handle + ".md");
        Files.createDirectories(path.getParent());
        Files.writeString(path, text);
    }

    @Test
    void atDocListStartsWithTheTotalAndShowsTheColumnsWithTheKindsSlashed() {
        assertEquals("""
                | field | value |
                | ----- | ----- |
                | total | 7     |

                ## documents

                | handle      | revision | type/kind               | status   | title                     | refs                      | labels |
                | ----------- | -------- | ----------------------- | -------- | ------------------------- | ------------------------- | ------ |
                | ADR-0001    | 2        |           adr/          | approved | Use a parser              | TICKET-0001 [TICKET-0002] |        |
                | ADR-0003    | 2        |           adr/          | draft    | Use a hand-written parser | (ADR-0002) /SPEC-0009/    |        |
                | BRIEF-0001  | 2        |         brief/migration | draft    | Migrate the parser        |                           |        |
                | REVIEW-0001 | 2        | review-report/          | approved | Review one                | T-0013                    |        |
                | REVIEW-0002 | 2        | review-report/          | approved | Review two                | (T-0014)                  |        |
                | REVIEW-0003 | 2        | review-report/          | draft    | Review three              | /T-0099/                  |        |
                | SPEC-0001   | 2        |          spec/          | approved | Parser                    |                           |        |

                """, md("at-doc", "list"));
    }

    @Test
    void atDocFindShowsTheSameAsList() {
        assertEquals(md("at-doc", "list"), md("at-doc", "find"));
    }

    @Test
    void atSpecListHasNoKindsAndSoNoSlash() {
        var md = md("at-spec", "list");
        assertTrue(md.contains("| handle    | revision | type | status   | title                     | refs       "), md);
        assertTrue(md.contains("| SPEC-0001 | 2        | spec | approved | Parser                    |            "), md);
    }

    @Test
    void atReviewListShowsTheReviewedTasksAcrossStores() {
        var md = md("at-review", "list");
        assertTrue(md.startsWith("| field | value |\n| ----- | ----- |\n| total | 3     |\n\n## documents\n\n"), md);
        assertTrue(md.contains("| REVIEW-0001 | 2        | review-report | approved | Review one   | T-0013   |"), md);
        assertTrue(md.contains("| REVIEW-0002 | 2        | review-report | approved | Review two   | (T-0014) |"), md);
        assertTrue(md.contains("| REVIEW-0003 | 2        | review-report | draft    | Review three | /T-0099/ |"), md);
    }

    @Test
    void fieldsFollowTheDefaultColumnsAsPlainValues() {
        var md = md("at-spec", "list", "--type", "spec", "--fields", "path,title");
        assertTrue(md.contains("| title  | refs | labels | path                   |\n"), md);
        assertTrue(md.contains("| Parser |      |        | docs/spec/SPEC-0001.md |\n"), md);
    }

    @Test
    @SuppressWarnings("unchecked")
    void theJsonStaysAsItWas() {
        var listed = ok(doc, "at-doc", "list").jsonObject();
        var first = ((List<Map<String, Object>>) listed.get("documents")).get(0);
        assertEquals(List.of("id", "handle", "type", "title", "status", "path"), List.copyOf(first.keySet()));
        assertEquals(List.of("total", "documents"), List.copyOf(listed.keySet()));
    }
}
