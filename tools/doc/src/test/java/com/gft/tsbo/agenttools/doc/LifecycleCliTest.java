package com.gft.tsbo.agenttools.doc;

import com.gft.tsbo.agenttools.common.domain.document.History;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.Timestamps;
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

/**
 * The write and lifecycle commands of {@code at-doc} and {@code at-spec} end to end, in a scratch Workspace:
 * {@code revise}, {@code submit}, {@code approve}, {@code rework}, {@code supersede} and the written state that
 * tells hand edits apart (Document lifecycle details; Supersede chains and the written state).
 */
class LifecycleCliTest {

    private static final String NOW = Timestamps.format(CliHarness.NOW);

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        FakeTaskModule.reset();
        FakeTaskModule.task("T-0013", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5M", "in-progress");
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.createDirectories(ws.resolve("src"));
        Files.writeString(ws.resolve("src/parser.c"), "int a;\n".repeat(30));
        cli = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
    }

    private CliHarness.Run run(String executable, String... args) {
        return cli.run(executable, args);
    }

    private Map<String, Object> ok(String executable, String... args) {
        var run = run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private void fails(int exit, String expected, String executable, String... args) {
        var run = run(executable, args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        var detail = String.valueOf(run.problem().get("detail"));
        assertTrue(detail.contains(expected), detail);
        assertFalse(detail.matches("(?s).*[^.]\\.[.;](\\s.*|$)"), "a doubled period: " + detail);
    }

    private String adr(String title) {
        return (String) ok("at-spec", "create", "--type", "adr", "--title", title).get("handle");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fm(String handle) {
        return (Map<String, Object>) ok("at-doc", "show", handle).get("frontmatter");
    }

    private Path file(String handle) {
        return ws.resolve((String) ok("at-doc", "show", handle).get("path"));
    }

    private void edit(String handle, String from, String to) throws IOException {
        var path = file(handle);
        var text = Files.readString(path);
        assertTrue(text.contains(from), text);
        Files.writeString(path, text.replace(from, to));
    }

    /** Adds an Evidence Anchor to {@code src/parser.c} by hand, without a hash. */
    private void addAnchor(String handle, String lines) throws IOException {
        var path = file(handle);
        Files.writeString(path, Files.readString(path).replaceFirst("\n---\n",
                "\nevidence:\n  - path: src/parser.c\n" + lines + "---\n"));
    }

    @SuppressWarnings("unchecked")
    private List<String> lint(String handle) {
        var run = run("at-doc", "lint", handle);
        var issues = (List<Map<String, Object>>) run.jsonObject().get("issues");
        return issues.stream().map(i -> i.get("severity") + ": " + i.get("message"))
                .toList();
    }

    private void passesLintAndValidate(String handle) {
        assertEquals(List.of(), lint(handle));
        ok("at-doc", "validate", handle);
    }

    private static Map<String, Object> transition(long revision) {
        return Map.of("by", "agent:coder", "at", NOW, "revision", revision);
    }

    @Nested
    class Create {

        @Test
        void atSpecCreatesAnAdrAndASpecWithTheirSkeletons() throws IOException {
            var result = ok("at-spec", "create", "--type", "adr", "--title", "Use records");

            assertEquals("ADR-0001", result.get("handle"));
            assertEquals("docs/adr/ADR-0001-use-records.md", result.get("path"));
            var text = History.description(Files.readString(file("ADR-0001")));
            assertTrue(text.contains("---\n# Use records\n\n"), text);
            assertTrue(text.endsWith("## Considered Options\n\n## Consequences\n"), text);
            assertEquals("agent:coder", fm("ADR-0001").get("author"));
            passesLintAndValidate("ADR-0001");

            ok("at-spec", "create", "--type", "spec", "--title", "Parser");
            assertTrue(History.description(Files.readString(file("SPEC-0001"))).endsWith("---\n# Parser\n\n## Purpose\n\n## Scope\n\n"
                    + "## Interface\n\n## Behaviour\n\n## Acceptance criteria\n"));
            passesLintAndValidate("SPEC-0001");
        }

        @Test
        void aFrontendRefusesTypesOutsideItsSubsetAndAtDocOnlyOtherTools() {
            fails(2, "at-spec does not cover analysis. Use at-doc create --type analysis.", "at-spec", "create",
                    "--type", "analysis", "--title", "A");
            fails(2, "at-spec does not cover review-report. Use at-review create, or at-doc create --type "
                    + "review-report.", "at-spec", "create", "--type", "review-report", "--title", "R");
            fails(2, "at-spec does not cover task. at-task writes it.", "at-spec", "create", "--type", "task",
                    "--title", "T");
            fails(2, "at-doc does not cover task. at-task writes it.", "at-doc", "create", "--type", "task",
                    "--title", "T");
            assertEquals("ADR-0001", ok("at-doc", "create", "--type", "adr", "--title", "A").get("handle"));
            assertEquals("SPEC-0001", ok("at-doc", "create", "--type", "spec", "--title", "S").get("handle"));
        }
    }

    @Nested
    class Lifecycle {

        @Test
        void anAdrGoesThroughTheWholeLifecycle() throws IOException {
            var adr = adr("Use records");

            var unchanged = ok("at-spec", "revise", adr, "--revision", "1");
            assertEquals(false, unchanged.get("changed"));
            assertEquals(1L, unchanged.get("revision"));

            edit(adr, "## Considered Options", "Records are values.\n\n## Considered Options");
            var revised = ok("at-spec", "revise", adr, "--revision", "1");
            assertEquals(true, revised.get("changed"));
            assertEquals(2L, revised.get("revision"));
            assertEquals(List.of("handle", "id", "type", "status", "revision", "path", "changed"),
                    List.copyOf(revised.keySet()));

            assertEquals("review", ok("at-spec", "submit", adr, "--revision", "2").get("status"));
            assertEquals(transition(3), fm(adr).get("submitted"));
            assertEquals("draft", ok("at-spec", "rework", adr, "--revision", "3").get("status"));
            assertEquals(transition(4), fm(adr).get("reworked"));
            ok("at-spec", "submit", adr, "--revision", "4");
            assertEquals(transition(5), fm(adr).get("submitted"));
            var approved = ok("at-spec", "approve", adr, "--revision", "5");

            assertEquals("approved", approved.get("status"));
            assertEquals(List.of(), approved.get("superseded"));
            var fm = fm(adr);
            assertEquals(6L, fm.get("revision"));
            assertEquals(transition(6), fm.get("approved"));
            assertEquals("agent:coder", fm.get("author"));
            assertTrue(Files.readString(file(adr)).contains("Records are values."));
            passesLintAndValidate(adr);
        }

        @Test
        void approveWorksStraightFromDraft() {
            var adr = adr("Use records");

            ok("at-spec", "approve", adr, "--revision", "1");

            var fm = fm(adr);
            assertEquals("approved", fm.get("status"));
            assertEquals(transition(2), fm.get("approved"));
            assertNull(fm.get("submitted"));
        }

        @Test
        void eachTransitionStartsOnlyFromItsStatus() {
            var adr = adr("Use records");
            fails(5, "is draft", "at-spec", "rework", adr, "--revision", "1");
            ok("at-spec", "approve", adr, "--revision", "1");
            fails(5, "is approved", "at-spec", "submit", adr, "--revision", "2");
            fails(5, "is approved", "at-spec", "approve", adr, "--revision", "2");
            fails(5, "is approved", "at-spec", "revise", adr, "--revision", "2");
        }

        @Test
        void aStaleRevisionIsAConflict() {
            var adr = adr("Use records");
            fails(4, "revision 1, not 7", "at-spec", "revise", adr, "--revision", "7");
            fails(4, "revision 1, not 7", "at-spec", "submit", adr, "--revision", "7");
            fails(4, "revision 1, not 7", "at-spec", "approve", adr, "--revision", "7");
            fails(4, "revision 1, not 7", "at-spec", "supersede", adr, "--revision", "7");
            ok("at-spec", "submit", adr, "--revision", "1");
            fails(4, "revision 2, not 1", "at-spec", "rework", adr, "--revision", "1");
        }

        @Test
        void submitAndApproveAreRefusedOnStaleEvidence() throws IOException {
            var adr = (String) ok("at-spec", "create", "--body", "{\"type\": \"adr\", \"title\": \"Parse by hand\", "
                    + "\"evidence\": [{\"path\": \"src/parser.c\", \"lines\": \"1-2\"}]}").get("handle");
            Files.writeString(ws.resolve("src/parser.c"), "long b;\n".repeat(30));

            fails(5, "stale-evidence", "at-spec", "submit", adr, "--revision", "1");
            fails(5, "stale-evidence", "at-spec", "approve", adr, "--revision", "1");
            assertEquals("draft", fm(adr).get("status"));

            ok("at-spec", "reanchor", adr, "--revision", "1");
            ok("at-spec", "submit", adr, "--revision", "2");
        }

        @Test
        void aHandAddedAnchorWithoutAHashIsFilledBySubmitAndApprove() throws IOException {
            var submitted = adr("Parse by hand");
            var approved = adr("Lex by hand");
            for (var handle : List.of(submitted, approved)) {
                addAnchor(handle, "    lines: 1-2\n");
                assertEquals(List.of(), lint(handle));
            }

            assertEquals("review", ok("at-spec", "submit", submitted, "--revision", "1").get("status"));
            assertEquals("approved", ok("at-spec", "approve", approved, "--revision", "1").get("status"));
            for (var handle : List.of(submitted, approved)) {
                @SuppressWarnings("unchecked")
                var anchor = ((List<Map<String, Object>>) fm(handle).get("evidence")).get(0);
                assertTrue(String.valueOf(anchor.get("hash")).startsWith("sha256:"), anchor.toString());
            }
        }

        @Test
        void anAnchorWithoutAHashToAMissingFileIsStillRefused() throws IOException {
            var adr = adr("Parse by hand");
            addAnchor(adr, "");
            Files.delete(ws.resolve("src/parser.c"));

            assertEquals(List.of("error: stale-evidence: src/parser.c no longer exists."), lint(adr));
            fails(5, "src/parser.c no longer exists", "at-spec", "submit", adr, "--revision", "1");
        }

        @Test
        void aNumericLinesIsLintedAsTheWriteHashedIt() throws IOException {
            var adr = adr("Parse by hand");
            addAnchor(adr, "    lines: 3\n");
            ok("at-spec", "revise", adr, "--revision", "1");
            var text = Files.readString(file(adr));
            Files.writeString(file(adr), text.replaceFirst("lines: ['\"]?3['\"]?\n", "lines: 3\n"));

            assertEquals(List.of("error: frontmatter.evidence[0].lines must be a string, not 3."), lint(adr));
            ok("at-spec", "submit", adr, "--revision", "2");
            assertEquals(List.of(), lint(adr));
        }

        @Test
        void anAnalysisIsCreatedAndSubmittedWithAtDoc() {
            var analysis = (String) ok("at-doc", "create", "--type", "analysis", "--title", "Parser",
                    "--ref", "derives-from=T-0013").get("handle");

            assertEquals("review", ok("at-doc", "submit", analysis, "--revision", "1").get("status"));
            passesLintAndValidate(analysis);
        }

        @Test
        void atSpecRefusesAtDocsDocumentsAndAtDocWritesSpecsAndAdrs() {
            var adr = adr("Use records");
            var analysis = (String) ok("at-doc", "create", "--type", "analysis", "--title", "Parser")
                    .get("handle");

            for (var command : List.of("revise", "submit", "approve", "rework", "supersede")) {
                fails(2, analysis + " is an analysis, which at-spec does not cover. Use at-doc " + command + " "
                        + analysis + ".", "at-spec", command, analysis, "--revision", "1");
            }
            ok("at-doc", "revise", adr, "--revision", "1");
            assertEquals("review", ok("at-doc", "submit", adr, "--revision", "1").get("status"));
            assertEquals("draft", ok("at-doc", "rework", adr, "--revision", "2").get("status"));
            ok("at-doc", "approve", adr, "--revision", "3");
            assertEquals("approved", fm(adr).get("status"));
            var successor = (String) ok("at-doc", "supersede", adr, "--revision", "4").get("handle");
            ok("at-spec", "approve", successor, "--revision", "1");
            assertEquals("superseded", fm(adr).get("status"));
        }

        @Test
        void anAgentWritesASpecThroughAtDocAndTheHumanApprovesItWithAtSpec() {
            var spec = (String) ok("at-doc", "create", "--type", "spec", "--title", "Parser").get("handle");

            assertEquals("review", ok("at-doc", "submit", spec, "--revision", "1").get("status"));
            cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
            ok("at-spec", "approve", spec, "--revision", "2");
            assertEquals("approved", fm(spec).get("status"));
        }

        @Test
        void markdownIsATableOfTheDocument() {
            var adr = adr("Use records");
            for (var command : List.of("revise", "submit", "rework", "approve")) {
                var revision = String.valueOf(fm(adr).get("revision"));
                var md = run("at-spec", command, adr, "--revision", revision, "--format", "md").stdout();
                assertTrue(md.startsWith("| field "), md);
                assertTrue(md.contains("| handle ") && md.contains("| status "), md);
            }
            var md = run("at-spec", "supersede", adr, "--revision", "4", "--format", "md").stdout();
            assertTrue(md.contains("| supersedes | ADR-0001 "), md);
        }
    }

    @Nested
    class HandEdits {

        @Test
        void aHandEditOfStatusIsRefusedByTheNextWriteAndLinted() throws IOException {
            var adr = adr("Use records");
            edit(adr, "status: draft", "status: approved");

            fails(5, "status", "at-spec", "revise", adr, "--revision", "1");
            fails(5, "status", "at-spec", "submit", adr, "--revision", "1");
            fails(5, "status", "at-spec", "supersede", adr, "--revision", "1");
            assertTrue(lint(adr).stream().anyMatch(l -> l.startsWith("error:") && l.contains("status")),
                    String.valueOf(lint(adr)));

            edit(adr, "status: approved", "status: draft");
            ok("at-spec", "submit", adr, "--revision", "1");
        }

        @Test
        void aHandEditOfAnApprovedDocumentIsALintError() throws IOException {
            var adr = adr("Use records");
            ok("at-spec", "approve", adr, "--revision", "1");
            passesLintAndValidate(adr);

            edit(adr, "## Consequences", "Changed after approval.\n\n## Consequences");

            var issues = lint(adr);
            assertTrue(issues.stream().anyMatch(l -> l.startsWith("error:") && l.contains("hand edit")),
                    String.valueOf(issues));
        }

        @Test
        void aHandEditOfAReviewBlocksApproveUntilRework() throws IOException {
            var adr = adr("Use records");
            ok("at-spec", "submit", adr, "--revision", "1");
            edit(adr, "## Consequences", "Late idea.\n\n## Consequences");

            fails(5, "hand edit", "at-spec", "approve", adr, "--revision", "2");
            fails(5, "is review", "at-spec", "revise", adr, "--revision", "2");

            ok("at-spec", "rework", adr, "--revision", "2");
            assertTrue(Files.readString(file(adr)).contains("Late idea."));
            passesLintAndValidate(adr);
        }

        @Test
        void theWrittenStateSurvivesARefreshButNotAReindex() throws IOException {
            var adr = adr("Use records");
            edit(adr, "author: agent:coder", "author: human:someone");
            ok("at-doc", "list");

            fails(5, "author", "at-spec", "revise", adr, "--revision", "1");

            ok("at-doc", "reindex");
            var revised = ok("at-spec", "revise", adr, "--revision", "1");
            assertEquals(true, revised.get("changed"));
            assertEquals(false, ok("at-spec", "revise", adr, "--revision", "2").get("changed"));
        }
    }

    @Nested
    class Supersede {

        @Test
        @SuppressWarnings("unchecked")
        void anApprovedDocumentGetsOneOpenSuccessorAndFlipsWhenItIsApproved() throws IOException {
            var old = adr("Use records");
            edit(old, "## Considered Options", "Records are values.\n\n## Considered Options");
            ok("at-spec", "approve", old, "--revision", "1");
            var oldId = fm(old).get("id");

            var result = ok("at-spec", "supersede", old, "--revision", "2");

            var successor = (String) result.get("handle");
            assertEquals("ADR-0002", successor);
            assertEquals("draft", result.get("status"));
            assertEquals(old, result.get("supersedes"));
            var fm = fm(successor);
            assertEquals("Use records", fm.get("title"));
            assertEquals(List.of(Map.of("id", oldId, "rel", "supersedes", "handle", old)), fm.get("refs"));
            assertTrue(Files.readString(file(successor)).contains("Records are values."));
            assertTrue(Files.readString(file(successor)).contains("refs:\n  - id: " + oldId + "\n    rel: supersedes\n"),
                    Files.readString(file(successor)));
            fails(5, successor, "at-spec", "supersede", old, "--revision", "2");
            assertEquals("approved", fm(old).get("status"));
            passesLintAndValidate(successor);

            var approved = ok("at-spec", "approve", successor, "--revision", "1");

            assertEquals(List.of(old), approved.get("superseded"));
            var flipped = fm(old);
            assertEquals("superseded", flipped.get("status"));
            assertEquals(3L, flipped.get("revision"));
            var superseded = (Map<String, Object>) flipped.get("superseded");
            assertEquals(fm(successor).get("id"), superseded.get("successor"));
            assertEquals(3L, superseded.get("revision"));
            assertEquals("agent:coder", superseded.get("by"));
            fails(5, "superseded", "at-spec", "supersede", old, "--revision", "3");
            passesLintAndValidate(old);
            passesLintAndValidate(successor);
        }

        @Test
        void aDraftPredecessorIsFrozenWhileItsSuccessorIsOpen() throws IOException {
            var old = adr("Use records");
            var successor = (String) ok("at-spec", "supersede", old, "--revision", "1").get("handle");

            fails(5, successor, "at-spec", "revise", old, "--revision", "1");
            fails(5, successor, "at-spec", "reanchor", old, "--revision", "1");
            edit(old, "## Consequences", "Edited while frozen.\n\n## Consequences");
            assertTrue(lint(old).stream().anyMatch(l -> l.startsWith("error:") && l.contains("hand edit")));

            ok("at-spec", "approve", successor, "--revision", "1");

            var fm = fm(old);
            assertEquals("superseded", fm.get("status"));
            assertTrue(Files.readString(file(old)).contains("Edited while frozen."));
        }

        @Test
        @SuppressWarnings("unchecked")
        void approvingTheEndOfAChainFlipsEveryDocumentBehindIt() {
            var a = adr("Use records");
            ok("at-spec", "approve", a, "--revision", "1");
            var b = (String) ok("at-spec", "supersede", a, "--revision", "2").get("handle");
            var c = (String) ok("at-spec", "supersede", b, "--revision", "1").get("handle");

            fails(5, b, "at-spec", "supersede", a, "--revision", "2");
            assertEquals(List.of(Map.of("id", fm(b).get("id"), "rel", "supersedes", "handle", b)), fm(c).get("refs"));

            var approved = ok("at-spec", "approve", c, "--revision", "1");

            assertEquals(List.of(b, a), approved.get("superseded"));
            assertEquals(fm(b).get("id"), ((Map<String, Object>) fm(a).get("superseded")).get("successor"));
            assertEquals(fm(c).get("id"), ((Map<String, Object>) fm(b).get("superseded")).get("successor"));
            for (var handle : List.of(a, b, c)) {
                passesLintAndValidate(handle);
            }
        }

        @Test
        void aStaleAnchorIsCopiedWithItsHashAndRejectsTheSuccessor() throws IOException {
            var old = (String) ok("at-spec", "create", "--body", "{\"type\": \"adr\", \"title\": \"Parse by hand\", "
                    + "\"evidence\": [{\"path\": \"src/parser.c\", \"lines\": \"1-2\"}]}").get("handle");
            ok("at-spec", "approve", old, "--revision", "1");
            Files.writeString(ws.resolve("src/parser.c"), "long b;\n".repeat(30));

            fails(5, "The successor of " + old + " breaks the rules of its type: frontmatter.evidence[0]: the hash "
                    + "does not match src/parser.c", "at-spec", "supersede", old, "--revision", "2");
            assertEquals(1L, ok("at-spec", "list").get("total"));
        }

        @Test
        void aToolFieldEditInAPredecessorRefusesTheApproveAndWritesNothing() throws IOException {
            var a = adr("Use records");
            var b = (String) ok("at-spec", "supersede", a, "--revision", "1").get("handle");
            var c = (String) ok("at-spec", "supersede", b, "--revision", "1").get("handle");
            edit(a, "status: draft", "status: review");

            fails(5, a, "at-spec", "approve", c, "--revision", "1");

            assertEquals("draft", fm(c).get("status"));
            assertEquals(1L, fm(c).get("revision"));
            assertEquals("draft", fm(b).get("status"));
            assertFalse(fm(b).containsKey("superseded"));
        }
    }

    @Nested
    class FixedWidthTimestamps {

        @Test
        void writtenTimestampsHaveNineFractionalDigits() {
            var adr = adr("Use records");
            assertEquals("2026-11-10T09:00:00.000000000Z", fm(adr).get("created"));
            assertEquals("2026-11-10T09:00:00.000000000Z", fm(adr).get("updated"));

            ok("at-spec", "submit", adr, "--revision", "1");

            assertEquals("2026-11-10T09:00:00.000000000Z", ((Map<?, ?>) fm(adr).get("submitted")).get("at"));
        }
    }
}
