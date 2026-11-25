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

/**
 * Refs across stores (Detailing references across stores): {@code at-doc resolve}, refs written with their Handle,
 * {@code lint} through the owners and {@code reindex} filling Handles into the index. {@code at-task} is
 * {@link FakeTaskModule}, {@code at-prompt-runner} the real Stub Owner.
 */
class ReferencesCliTest {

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
        FakeTaskModule.task(T1, T1_ID, "in-progress");
    }

    private CliHarness.Run run(String... args) {
        return cli.run("at-doc", args);
    }

    private Map<String, Object> ok(String... args) {
        var run = run(args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private String create(String title, String... refs) {
        var args = new java.util.ArrayList<>(List.of("create", "--type", "analysis", "--title", title));
        for (var ref : refs) {
            args.add("--ref");
            args.add(ref);
        }
        return (String) ok(args.toArray(String[]::new)).get("handle");
    }

    private Path file(String handle) {
        return ws.resolve((String) ok("show", handle).get("path"));
    }

    @SuppressWarnings("unchecked")
    private Object refs(String handle) {
        return ((Map<String, Object>) ok("show", handle).get("frontmatter")).get("refs");
    }

    private void editRefs(String handle, String refs) throws IOException {
        var path = file(handle);
        var text = Files.readString(path);
        assertTrue(text.contains("refs: []"), text);
        Files.writeString(path, text.replace("refs: []", refs));
    }

    @Nested
    class Resolve {

        @Test
        void answersFromTheStoreAloneInTheOrderGiven() {
            var created = ok("create", "--type", "spec", "--title", "Parser");
            var spec = (String) created.get("handle");
            var id = (String) created.get("id");

            var results = ok("resolve", spec, T1, "SPEC-0009", id).get("results");

            assertEquals(List.of(
                    Map.of("ref", spec, "id", id, "handle", spec, "type", "spec", "title", "Parser",
                            "status", "draft", "revision", 1L, "content-revision", 1L),
                    Map.of("ref", T1, "missing", true),
                    Map.of("ref", "SPEC-0009", "missing", true),
                    Map.of("ref", id, "id", id, "handle", spec, "type", "spec", "title", "Parser",
                            "status", "draft", "revision", 1L, "content-revision", 1L)), results);
        }

        @Test
        void readsAsATableInMarkdown() {
            ok("create", "--type", "spec", "--title", "Parser");

            var md = run("resolve", "SPEC-0001", "SPEC-0009", "--format", "md").stdout();

            assertTrue(md.startsWith("| ref       | id "), md);
            assertTrue(md.contains("| SPEC-0009 |"), md);
            assertTrue(md.lines().findFirst().orElseThrow().endsWith("| missing |"), md);
        }
    }

    @Nested
    class Writing {

        @Test
        void aRefToAnotherToolsDocumentIsWrittenWithItsIdAndHandle() {
            var analysis = create("Parser of T-0001", "derives-from=" + T1, "depends-on=RUN-0003");

            assertEquals(List.of(Map.of("id", T1_ID, "rel", "derives-from", "handle", T1),
                    Map.of("id", "RUN-0003", "rel", "depends-on")), refs(analysis));
        }

        @Test
        void aRefToATaskItsOwnerDoesNotKnowIsRefused() {
            var run = run("create", "--type", "analysis", "--title", "A", "--ref", "derives-from=T-0009");

            assertEquals(5, run.exit(), run.stderr());
            assertEquals("The refs do not resolve: T-0009 is no Document in at-task's store. Nothing was written.",
                    run.problem().get("detail"));
            assertEquals(List.of(), ok("find").get("documents"));
        }

        @Test
        void aHandleRefIsNormalisedOnAWriteThatHappensAnyway() throws IOException {
            var analysis = create("Parser");
            editRefs(analysis, "refs:\n- {id: T-0001, rel: derives-from}");
            ok("revise", analysis, "--revision", "1");

            assertEquals(List.of(Map.of("id", T1_ID, "rel", "derives-from", "handle", T1)), refs(analysis));
        }
    }

    @Nested
    class Lint {

        @Test
        void aMissingTaskIsAnErrorARunAnInfoAndAHandleRefIsClean() throws IOException {
            var analysis = create("Parser");
            editRefs(analysis, """
                    refs:
                    - {id: T-0001, rel: derives-from}
                    - {id: T-0009, rel: depends-on}
                    - {id: RUN-0003, rel: depends-on}""");

            var run = run("lint");

            assertEquals(5, run.exit(), run.stderr());
            assertEquals("", run.stderr());
            var report = run.jsonObject();
            assertEquals(1L, report.get("errors"));
            assertEquals(0L, report.get("warnings"));
            assertEquals(1L, report.get("infos"));
            assertEquals(List.of(
                    Map.of("severity", "error", "document", analysis,
                            "message", "refs names T-0009, which is no Document in at-task's store."),
                    Map.of("severity", "info", "document", analysis,
                            "message", "refs names RUN-0003, resolved by a Stub Owner (at-prompt-runner).")),
                    report.get("issues"));
        }

        @Test
        void anInfoAloneDoesNotFail() throws IOException {
            var analysis = create("Parser");
            editRefs(analysis, "refs:\n- {id: RUN-0003, rel: depends-on}");

            var result = ok("lint");

            assertEquals(0L, result.get("errors"));
            assertEquals(1L, result.get("infos"));
        }

        @Test
        void aHandleThatNoLongerNamesItsTargetIsAWarning() throws IOException {
            var analysis = create("Parser");
            editRefs(analysis, "refs:\n- {id: " + T1_ID + ", rel: derives-from, handle: T-0002}");

            var result = ok("lint");

            assertEquals(List.of(Map.of("severity", "warning", "document", analysis, "message",
                    "refs names " + T1_ID + " with the handle T-0002, but its Handle is T-0001.")),
                    result.get("issues"));
        }
    }

    @Nested
    class Reindex {

        @Test
        @SuppressWarnings("unchecked")
        void fillsAMissingHandleIntoTheIndexAndLeavesTheFile() throws IOException {
            var analysis = create("Parser");
            editRefs(analysis, "refs:\n- {id: " + T1_ID + ", rel: derives-from}");
            var text = Files.readString(file(analysis));

            ok("reindex");

            assertEquals(text, Files.readString(file(analysis)));
            var index = Files.readString(ws.resolve(".agent-tools/index/documents.json"));
            assertTrue(index.contains("\"handle\": \"T-0001\""), index);
        }
    }
}
