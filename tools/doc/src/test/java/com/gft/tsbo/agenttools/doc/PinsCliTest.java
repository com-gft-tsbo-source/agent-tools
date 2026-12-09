package com.gft.tsbo.agenttools.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins (Pinning what a ref was read at; Detailing pins in common): stamped on write or given as {@code @n}, never
 * renewed by a write, reported as {@code stale-pins} and by {@code lint}, refused when invalid, kept by
 * {@code supersede} and only explicit on {@code import}. {@code at-task} is {@link FakeTaskModule}.
 */
class PinsCliTest {

    private static final String T1 = "T-0001";
    private static final String T1_ID = "T-01M7MWR2BA5AAF4ZFV9R4MQZ5K";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        FakeTaskModule.reset();
        FakeTaskModule.task(T1, T1_ID, "in-review");
    }

    private CliHarness.Run run(String... args) {
        return cli.run("at-doc", args);
    }

    private Map<String, Object> ok(String... args) {
        var run = run(args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> create(String type, String title, String... refs) {
        var args = new ArrayList<>(List.of("create", "--type", type, "--title", title));
        for (var ref : refs) {
            args.add("--ref");
            args.add(ref);
        }
        return ok(args.toArray(String[]::new));
    }

    private Path file(String handle) {
        return ws.resolve((String) ok("show", handle).get("path"));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> refs(String handle) {
        return (List<Map<String, Object>>) ((Map<String, Object>) ok("show", handle).get("frontmatter")).get("refs");
    }

    private long revision(String handle) {
        return ((Number) ((Map<?, ?>) ok("show", handle).get("frontmatter")).get("revision")).longValue();
    }

    /** A hand edit of the body, recorded with {@code revise}: a content write. */
    private Map<String, Object> editAndRevise(String handle) throws IOException {
        var path = file(handle);
        Files.writeString(path, Files.readString(path) + "\nMore.\n");
        return ok("revise", handle, "--revision", String.valueOf(revision(handle)));
    }

    private static Map<String, Object> stale(String ref, long pinned, long current) {
        return Map.of("ref", ref, "pinned", pinned, "current", current);
    }

    @Nested
    class Create {

        @Test
        void stampsARefToADraftAndTakesAPinWithANameFromTheArgument() throws IOException {
            create("spec", "Parser");
            editAndRevise("SPEC-0001");

            var stamped = create("analysis", "Stamped", "derives-from=SPEC-0001");
            var pinned = create("analysis", "Pinned", "derives-from=SPEC-0001@1:spec");

            assertEquals(2L, refs("ANALYSIS-0001").get(0).get("revision"));
            assertFalse(stamped.containsKey("stale-pins"));
            var ref = refs("ANALYSIS-0002").get(0);
            assertEquals(1L, ref.get("revision"));
            assertEquals("spec", ref.get("name"));
            assertEquals(List.of(stale("derives-from=SPEC-0001", 1, 2)), pinned.get("stale-pins"));
        }

        @Test
        void showsStalePinsInMarkdown() throws IOException {
            create("spec", "Parser");
            editAndRevise("SPEC-0001");

            var md = run("create", "--type", "analysis", "--title", "Pinned", "--ref", "derives-from=SPEC-0001@1",
                    "--format", "md");

            assertEquals(0, md.exit(), md.stderr());
            assertTrue(md.stdout().contains("stale-pins"), md.stdout());
            assertTrue(md.stdout().contains("derives-from=SPEC-0001"), md.stdout());
        }

        @Test
        void refusesAnInvalidPinAndAMalformedOne() {
            create("spec", "Parser");

            var above = run("create", "--type", "analysis", "--title", "Above", "--ref", "derives-from=SPEC-0001@9");
            var task = run("create", "--type", "analysis", "--title", "Task", "--ref", "depends-on=T-0001@1");
            var malformed = run("create", "--type", "analysis", "--title", "Bad", "--ref", "derives-from=SPEC-0001@x");

            assertEquals(5, above.exit(), above.stderr());
            assertTrue(above.stderr().contains("derives-from=SPEC-0001@9, above the target's revision 1"),
                    above.stderr());
            assertEquals(5, task.exit(), task.stderr());
            assertTrue(task.stderr().contains("only a reviews ref pins a target without a content revision"),
                    task.stderr());
            assertEquals(2, malformed.exit(), malformed.stderr());
        }

        @Test
        void pinsAReviewsRefToTheTask() {
            ok("create", "--type", "review-report", "--title", "Review", "--ref", "reviews=T-0001", "--field",
                    "verdict=approved");

            assertEquals(1L, refs("REVIEW-0001").get(0).get("revision"));
        }
    }

    @Nested
    class Writes {

        @Test
        void reviseNeverRenewsAPinAndReportsItStaleAndATransitionDoesNotMoveIt() throws IOException {
            var spec = create("spec", "Parser");
            create("analysis", "Derived", "derives-from=SPEC-0001");
            editAndRevise("SPEC-0001");
            ok("submit", "SPEC-0001", "--revision", "2");

            var revised = editAndRevise("ANALYSIS-0001");

            assertEquals(1L, refs("ANALYSIS-0001").get(0).get("revision"));
            assertEquals(List.of(stale("derives-from=SPEC-0001", 1, 2)), revised.get("stale-pins"));
            assertEquals(Map.of("ref", "SPEC-0001", "id", spec.get("id"), "handle", "SPEC-0001",
                    "type", "spec", "title", "Parser", "status", "review", "revision", 3L, "content-revision", 2L),
                    ((List<?>) ok("resolve", "SPEC-0001").get("results")).get(0));
        }

        @Test
        void aPinEditedByHandIsRenewed() throws IOException {
            create("spec", "Parser");
            create("analysis", "Derived", "derives-from=SPEC-0001");
            editAndRevise("SPEC-0001");
            var path = file("ANALYSIS-0001");
            Files.writeString(path, Files.readString(path)
                    .replaceFirst("(?m)^(\\s*- id: )SPEC-[0-9A-Z]+", "$1SPEC-0001@2"));

            var revised = ok("revise", "ANALYSIS-0001", "--revision", "1");

            assertFalse(revised.containsKey("stale-pins"), revised.toString());
            assertEquals(2L, refs("ANALYSIS-0001").get(0).get("revision"));
        }

        @Test
        void aHandEditOfTheContentRevisionIsRefused() throws IOException {
            create("spec", "Parser");
            var path = file("SPEC-0001");
            Files.writeString(path, Files.readString(path).replace("content-revision: 1", "content-revision: 7"));

            var run = run("revise", "SPEC-0001", "--revision", "1");

            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("content-revision"), run.stderr());
        }

        @Test
        void supersedeKeepsThePinsOfTheRefsItCopies() throws IOException {
            create("spec", "Parser");
            create("analysis", "Derived", "derives-from=SPEC-0001");
            editAndRevise("SPEC-0001");

            var successor = ok("supersede", "ANALYSIS-0001", "--revision", "1");

            var handle = (String) successor.get("handle");
            assertEquals(1L, refs(handle).get(0).get("revision"));
            assertEquals(List.of(stale("derives-from=SPEC-0001", 1, 2)), successor.get("stale-pins"));
        }
    }

    @Nested
    class Lint {

        @Test
        void warnsAboutAStalePinOfAnOpenDocumentOnly() throws IOException {
            create("spec", "Parser");
            create("analysis", "Open", "derives-from=SPEC-0001");
            create("analysis", "Frozen", "derives-from=SPEC-0001");
            ok("approve", "ANALYSIS-0002", "--revision", "1");
            editAndRevise("SPEC-0001");

            var open = ok("lint", "ANALYSIS-0001");
            var frozen = ok("lint", "ANALYSIS-0002");

            assertEquals(List.of(Map.of("severity", "warning", "document", "ANALYSIS-0001", "message",
                    "stale-pin: derives-from=SPEC-0001 is pinned at 1, but its content revision is 2.")),
                    open.get("issues"));
            assertEquals(List.of(), frozen.get("issues"));
        }
    }

    @Nested
    class Import {

        private void write(String name, String refs) throws IOException {
            var path = ws.resolve("incoming").resolve(name);
            Files.createDirectories(path.getParent());
            Files.writeString(path, """
                    ---
                    type: analysis
                    title: %s
                    status: draft
                    created: 2026-11-10
                    author: human:tester
                    refs: %s
                    ---

                    Body.
                    """.formatted(name, refs));
        }

        @Test
        void keepsOnlyTheExplicitPins() throws IOException {
            create("spec", "Parser");
            write("plain.md", "[{id: SPEC-0001, rel: derives-from}]");
            write("pinned.md", "[{id: SPEC-0001@1, rel: derives-from}]");

            ok("import", "incoming");

            var byTitle = new java.util.HashMap<String, Map<String, Object>>();
            for (var handle : List.of("ANALYSIS-0001", "ANALYSIS-0002")) {
                byTitle.put((String) ((Map<?, ?>) ok("show", handle).get("frontmatter")).get("title"),
                        refs(handle).get(0));
            }
            assertFalse(byTitle.get("plain.md").containsKey("revision"));
            assertEquals(1L, byTitle.get("pinned.md").get("revision"));
        }

        @Test
        void refusesAPinOnAFileOfTheSameImport() throws IOException {
            write("first.md", "[]");
            Files.writeString(ws.resolve("incoming/first.md"), Files.readString(ws.resolve("incoming/first.md"))
                    .replace("type: analysis", "handle: ANALYSIS-0007\ntype: analysis"));
            write("second.md", "[{id: ANALYSIS-0007@1, rel: derives-from}]");

            var run = run("import", "incoming");

            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("the same import writes the target"), run.stderr());
        }
    }

    /**
     * Pins of other Pin Contexts and {@code via} (Reference-native Preflight Pins): kept by every write of
     * {@code at-doc}, never stamped or reported; the tool-owned rels of a Task are refused.
     */
    @Nested
    class PinsInRefs {

        private static final String PINNED = """
                refs:
                  - id: SPEC-0001
                    rel: selects
                    via:
                      - SPEC-0001
                      - docs/spec/**
                    pins:
                      preflight:
                        revision: 1
                """;

        @Test
        void everyWriteKeepsPinsAndViaAndNeverReportsThem() throws IOException {
            Files.writeString(Files.createDirectories(ws.resolve(".agent-tools/types"))
                    .resolve("analysis.ext-selection.schema.json"), """
                    {"x-rels": {"selects": {"description": "selected", "via": true}}}
                    """);
            create("spec", "Parser");
            create("analysis", "Selection");
            var path = file("ANALYSIS-0001");
            var text = Files.readString(path);
            assertTrue(text.contains("refs: []\n"), text);
            Files.writeString(path, text.replace("refs: []\n", PINNED));

            var revised = ok("revise", "ANALYSIS-0001", "--revision", "1");
            ok("submit", "ANALYSIS-0001", "--revision", "2");
            ok("approve", "ANALYSIS-0001", "--revision", "3");

            assertFalse(revised.containsKey("stale-pins"), revised.toString());
            var ref = refs("ANALYSIS-0001").get(0);
            assertEquals(Map.of("preflight", Map.of("revision", 1L)), ref.get("pins"));
            assertEquals(List.of("SPEC-0001", "docs/spec/**"), ref.get("via"));
            assertEquals("SPEC-0001", ref.get("handle"));
            // the ordinary Pin, stamped on the new ref to a draft, stands beside them
            assertEquals(1L, ref.get("revision"), ref.toString());
            assertTrue(Files.readString(path).contains("        revision: 1\n"), Files.readString(path));
        }

        @Test
        void aContextPinAboveTheTargetsRevisionIsRefusedWithExit5() throws IOException {
            Files.writeString(Files.createDirectories(ws.resolve(".agent-tools/types"))
                    .resolve("analysis.ext-selection.schema.json"), """
                    {"x-rels": {"selects": {"description": "selected", "via": true}}}
                    """);
            create("spec", "Parser");
            create("analysis", "Selection");
            var path = file("ANALYSIS-0001");
            Files.writeString(path, Files.readString(path).replace("refs: []\n",
                    PINNED.replace("revision: 1", "revision: 5")));

            var run = run("revise", "ANALYSIS-0001", "--revision", "1");

            assertEquals(5, run.exit(), run.stderr() + run.stdout());
            assertTrue(String.valueOf(run.problem()).contains("in pins.preflight, above the target's revision 1"),
                    run.stderr());
            var lint = run("lint", "ANALYSIS-0001");
            assertEquals(5, lint.exit(), lint.stdout());
            assertTrue(lint.stdout().contains("in pins.preflight, above the target's revision 1"), lint.stdout());
        }

        @Test
        void theToolOwnedRelsOfATaskAreRefused() {
            create("spec", "Parser");
            for (var rel : List.of("input", "detailed-by")) {
                var run = run("create", "--type", "analysis", "--title", "Own", "--ref", rel + "=SPEC-0001");
                assertEquals(5, run.exit(), run.stderr() + run.stdout());
                assertTrue(String.valueOf(run.problem()).contains("rel '" + rel + "' is neither built in nor "
                        + "declared for type 'analysis'"), run.stderr());
            }
        }

        @Test
        void validateReportsViaOnARelWithoutItAndAContextOutsidePreflight() throws IOException {
            create("spec", "Parser");
            create("analysis", "Selection");
            var path = file("ANALYSIS-0001");
            Files.writeString(path, Files.readString(path).replace("refs: []\n",
                    PINNED.replace("rel: selects", "rel: derives-from").replace("preflight:", "review:")));

            var run = run("validate", "ANALYSIS-0001", "--format", "md");

            assertEquals(5, run.exit(), run.stdout());
            assertTrue(run.stdout().contains("via is allowed only on a ref whose rel declares via, not on "
                    + "'derives-from'"), run.stdout());
            assertTrue(run.stdout().contains("pins has no [review]; it takes [preflight]"), run.stdout());
        }
    }
}
