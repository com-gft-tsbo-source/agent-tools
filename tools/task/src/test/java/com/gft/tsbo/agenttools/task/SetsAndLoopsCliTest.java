package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.testing.Bash;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Sets and iteration end to end: Sets, Loops, Instance Tasks, Update Tasks and reduce Tasks. */
class SetsAndLoopsCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    private Map<String, Object> create(String body) {
        return json("create", "--body", body);
    }

    /** Starts and finishes Tasks with next until {@code next} stops; returns the Handles in the order handed out. */
    private List<String> workOff(int max) {
        var handled = new java.util.ArrayList<String>();
        for (int i = 0; i < max; i++) {
            var run = cli.run("at-task", "next", "--claim");
            if (run.exit() != 0) {
                break;
            }
            String handle = String.valueOf(run.jsonObject().get("handle"));
            handled.add(handle);
            ok("finish", handle);
        }
        return handled;
    }

    /** All Tasks in Planned Order, across their Groups. */
    private List<?> list() {
        var groups = (List<?>) ok("list", "--all").jsonObject().get("groups");
        return groups.stream().flatMap(g -> ((List<?>) ((Map<?, ?>) g).get("tasks")).stream()).toList();
    }

    @Test
    void aPositionalSetFromFindAndABatchedFilteredLoopWithANestedLoopOverADynamicSet() throws IOException {
        Bash.required();
        Files.createDirectories(ws.resolve("src"));
        for (var name : List.of("a.py", "b.py", "c.py", "notes.txt")) {
            Files.writeString(ws.resolve("src").resolve(name), name);
        }
        assertEquals("S-0001", create("{\"type\": \"set\", \"title\": \"Sources\", \"generator\": "
                + "{\"command\": \"find src -type f -print0 | sort -z\"}, \"separator\": \"null\"}").get("handle"));
        assertEquals("S-0002", create("{\"type\": \"set\", \"title\": \"Per file\", \"mode\": \"dynamic\", "
                + "\"generator\": {\"template\": \"{{ range .files }}{{ .value }}\\n{{ end }}\"}}").get("handle"));
        create("{\"type\": \"loop\", \"title\": \"Analyse\", "
                + "\"for-each\": {\"set\": \"S-0001\", \"batch\": 2, \"batch-as\": \"files\", \"index-as\": \"b\", "
                + "\"filter\": \"{{ hasSuffix \\\".py\\\" .item.value }}\"}, "
                + "\"do\": [{\"title\": \"Batch\", \"display\": \"Batch {{ .b }}/{{ .loop.count }}: "
                + "{{ range .files }}{{ .value }} {{ end }}\"}, "
                + "{\"type\": \"loop\", \"title\": \"Each file\", \"for-each\": {\"set\": \"S-0002\", \"as\": \"f\"}, "
                + "\"do\": [{\"title\": \"File\", \"display\": \"{{ .f.value }} of batch {{ .b }}\"}]}]}");

        var first = json("next");
        assertEquals("Batch 0/2: src/a.py src/b.py ", first.get("display"));
        var done = workOff(20);
        // Round 0: batch task, then the nested Loop's two files; round 1: batch task, then one file.
        assertEquals(5, done.size(), done.toString());
        var displays = list().stream().map(e -> ((Map<?, ?>) e).get("display")).filter(d -> d != null).toList();
        assertTrue(displays.containsAll(List.of("Batch 1/2: src/c.py ", "src/a.py of batch 0", "src/c.py of batch 1")),
                displays.toString());
        assertEquals(11, cli.run("at-task", "next").exit());
        assertTrue(Files.exists(ws.resolve("tasks/S-0001-sources.items.1.jsonl")));
    }

    /** The message of an entry's only History line of the operation. */
    private String line(String handle, String operation) {
        var lines = ((List<?>) json("show", handle).get("history")).stream().map(String::valueOf)
                .filter(l -> l.contains(" " + operation + " — ")).toList();
        assertEquals(1, lines.size(), lines.toString());
        return lines.get(0).substring(lines.get(0).indexOf(" — ") + 3);
    }

    /** A Loop with one step over the values a, b and c. */
    private void loopOverThree(String forEach) {
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"a\", \"b\", \"c\"]}}");
        create("{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"" + forEach + "}, "
                + "\"do\": [{\"title\": \"Item\"}]}");
        json("next");
    }

    @Test
    void aLoopsHistoryHasItsFilterCommandAndTheItemsKeptAndSkipped() {
        Bash.required();
        loopOverThree(", \"filter\": {\"command\": \"test {{ .item.value }} != b\"}");
        assertEquals("expanded 2 rounds of S-0001 snapshot 1 (3 items, 2 kept, 1 skipped) into 2 instances; "
                + "filter command test {{ .item.value }} != b", line("L-0001", "expand lifecycle"));
    }

    @Test
    void aLoopsHistoryHasNoCommandForATemplateFilter() {
        loopOverThree(", \"filter\": \"{{ eq .item.value \\\"b\\\" }}\"");
        assertEquals("expanded 1 rounds of S-0001 snapshot 1 (3 items, 1 kept, 2 skipped) into 1 instances",
                line("L-0001", "expand lifecycle"));
    }

    @Test
    void aLoopsHistoryHasNoCommandWithoutAFilter() {
        loopOverThree("");
        assertEquals("expanded 3 rounds of S-0001 snapshot 1 (3 items, 3 kept, 0 skipped) into 3 instances",
                line("L-0001", "expand lifecycle"));
    }

    @Test
    void aSetsHistoryHasItsCommandExitCodeAndOutputHash() {
        Bash.required();
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"command\": \"echo a\"}}");
        cli.run("at-task", "next");
        assertEquals("produced snapshot 1: 1 items via command echo a, exit 0, "
                + "sha256:11b5c05c3be8c6a412ebe654cd0dd033a61512a15bf51b03189c83f6d16217ec", line("S-0001", "produce content"));
    }

    @Test
    void anUpdateTaskChangesOnlyLoopsExpandedAfterIt() {
        json("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", \"vars\": {\"items\": \"a\\nb\"}}");
        create("{\"type\": \"set\", \"title\": \"Items\", \"group\": \"g\", "
                + "\"generator\": {\"template\": \"{{ .vars.items }}\"}}");
        create("{\"type\": \"loop\", \"title\": \"First\", \"group\": \"g\", \"for-each\": {\"set\": \"S-0001\"}, "
                + "\"do\": [{\"title\": \"One\", \"display\": \"first {{ .item.value }}\"}]}");
        create("{\"title\": \"Refresh\", \"group\": \"g\", \"update\": \"S-0001\", \"depends-on\": [\"L-0001\"]}");
        create("{\"type\": \"loop\", \"title\": \"Second\", \"group\": \"g\", \"for-each\": {\"set\": \"S-0001\"}, "
                + "\"depends-on\": [\"T-0001\"], \"do\": [{\"title\": \"Two\", \"display\": \"second {{ .item.value }}\"}]}");

        assertEquals(List.of("T-0002", "T-0003"), workOff(2));
        ok("group", "update", "g", "--revision", "1", "--body", "{\"vars\": {\"items\": \"a\\nb\\nc\"}}");
        var second = workOff(10);
        assertEquals(3, second.size(), second.toString());
        assertEquals("done", json("show", "T-0001").get("status"));
        var firsts = list().stream().map(e -> ((Map<?, ?>) e).get("display"))
                .filter(d -> String.valueOf(d).startsWith("first")).toList();
        assertEquals(List.of("first a", "first b"), firsts);
    }

    @Test
    void anInstanceTaskIsWrittenWithItsKeysInOrder() throws IOException {
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"x\"]}}");
        String loop = (String) create("{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"}, "
                + "\"do\": [{\"title\": \"First\"}, {\"title\": \"Second\"}]}").get("id");
        json("next");
        String first = (String) json("show", "T-0001").get("id");
        String second = Files.readString(ws.resolve("tasks/T-0002-second.md"));

        assertTrue(second.contains("refs:\n  - id: " + loop + "\n    rel: derives-from\n    handle: L-0001\n  - id: "
                + first + "\n    rel: depends-on\n    handle: T-0001\n"), second);
        assertTrue(second.contains("iteration:\n  loop: L-0001\n  round: 0\n  vars:\n"), second);
        assertTrue(second.contains("\n    loop:\n      count: 1\n      index: 0\n"), second);
    }

    @Test
    void aReduceTaskWaitsForAllInstancesAndSeesTheirOutputs() throws IOException {
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"x\", \"y\"]}}");
        create("{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"}, "
                + "\"do\": [{\"title\": \"Item\"}]}");
        create("{\"title\": \"Reduce\", \"depends-on\": [\"L-0001\"], "
                + "\"inputs\": [{\"from\": \"L-0001\", \"outputs\": \"all\", \"name\": \"findings\"}], "
                + "\"description\": \"{{ range .inputs.findings.documents }}{{ .handle }} {{ end }}\"}");
        var first = json("next", "--claim");
        assertEquals("T-0002", first.get("handle"));
        assertEquals("waiting", json("show", "T-0001").get("state"));
        finding("FINDING-0001", "N1", "T-0002");
        ok("finish", "T-0002");
        assertEquals("T-0003", json("next", "--claim").get("handle"));
        finding("FINDING-0002", "N2", String.valueOf(json("show", "T-0003").get("id")));
        ok("finish", "T-0003");
        assertEquals("done", json("show", "L-0001").get("state"));
        assertEquals("T-0001", json("next").get("handle"));
        assertEquals("FINDING-0001 FINDING-0002 \n", json("show", "T-0001").get("description"));
    }

    /** A Finding deriving from an Instance, by its Handle or Document ID. */
    private void finding(String handle, String tail, String instance) throws IOException {
        var path = ws.resolve("docs/finding/" + handle + ".md");
        Files.createDirectories(path.getParent());
        Files.writeString(path, """
                ---
                id: FINDING-01JDXK3R5Q8MZ7T2V9W4C6B0%s
                handle: %s
                type: finding
                title: %s
                status: draft
                revision: 1
                created: '2026-11-10T09:00:00Z'
                updated: '2026-11-10T09:00:00Z'
                author: agent:analyst
                refs:
                - {id: %s, rel: derives-from}
                kind: note
                ---
                Body.
                """.formatted(tail, handle, handle, instance));
    }

    @Test
    void aFailingGeneratorStopsTheLineAndRaisesABlockerAboveTheLimit() {
        create("{\"type\": \"set\", \"title\": \"Broken\", \"generator\": {\"template\": \"{{ .vars.nope }}\"}}");
        create("{\"title\": \"After\"}");
        var stop = cli.run("at-task", "next");
        assertEquals(10, stop.exit(), stop.stderr());
        assertEquals("S-0001", ((Map<?, ?>) stop.events().get(0).get("data")).get("failed"));
        cli.run("at-task", "next");
        cli.run("at-task", "next");
        assertEquals("blocked", json("show", "S-0001").get("state"));
    }

    @Test
    void redoReopensTransitivelyAndDryRunChangesNothing() {
        ok("create", "--title", "One");
        ok("create", "--title", "Two", "--depends-on", "T-0001");
        ok("create", "--title", "Unrelated");
        assertEquals(3, workOff(3).size());
        var preview = json("redo", "--entry", "T-0001", "--dry-run");
        assertEquals(List.of("T-0001", "T-0002"), preview.get("reopened"));
        assertEquals("done", json("show", "T-0002").get("status"));
        json("redo", "--entry", "T-0001");
        assertEquals("open", json("show", "T-0002").get("status"));
        assertEquals("done", json("show", "T-0003").get("status"));
        assertTrue(json("show", "T-0001").get("history").toString().contains("reopened: redo T-0001"));
    }

    @Test
    void redoingASetCancelsTheInstancesAndExpandsTheLoopAgain() throws IOException {
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"x\", \"y\"]}}");
        create("{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"}, "
                + "\"do\": [{\"title\": \"Item\"}]}");
        assertEquals(List.of("T-0001", "T-0002"), workOff(5));
        var redo = json("redo", "--entry", "S-0001");
        assertEquals(List.of("T-0001", "T-0002"), redo.get("cancelled"));
        assertEquals(List.of("S-0001", "L-0001"), redo.get("reset"));
        assertEquals(List.of("T-0003", "T-0004"), workOff(5));
        assertTrue(Files.exists(ws.resolve("tasks/S-0001-items.items.2.jsonl")));
        assertEquals("done", json("show", "L-0001").get("state"));

        String incremental = Files.readString(ws.resolve(".agent-tools/index/tasks.json"));
        ok("reindex");
        assertEquals(withoutWrittenState(incremental),
                withoutWrittenState(Files.readString(ws.resolve(".agent-tools/index/tasks.json"))));
    }

    @Test
    void loopStepsAreCheckedRecursivelyOnCreate() {
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"x\"]}}");
        for (var step : List.of("{\"type\": \"bogus\"}", "{\"title\": \"T\", \"colour\": \"red\"}",
                "{\"type\": \"loop\", \"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"type\": \"set\"}]}")) {
            var run = cli.run("at-task", "create", "--body", "{\"type\": \"loop\", \"title\": \"L\", "
                    + "\"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"title\": \"ok\"}, " + step + "]}");
            assertEquals(5, run.exit(), step + "\n" + run.stderr());
        }
        assertEquals(1L, ((Map<?, ?>) json("progress").get("states")).values().stream()
                .mapToLong(v -> (Long) v).sum());
    }

    @Test
    void redoOfAnInstanceReopensWhatDependsOnItsLoop() {
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"x\"]}}");
        create("{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"}, "
                + "\"do\": [{\"title\": \"Item\"}]}");
        create("{\"title\": \"Reduce\", \"inputs\": [{\"from\": \"L-0001\", \"outputs\": \"all\"}]}");
        assertEquals(List.of("T-0002", "T-0001"), workOff(5));
        var redo = json("redo", "--entry", "T-0002");
        assertEquals(List.of("T-0002", "T-0001"), redo.get("reopened"));
    }

    @Test
    void anOutputsOfSetWaitsForItsLoop() {
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"x\", \"y\"]}}");
        create("{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"}, "
                + "\"do\": [{\"title\": \"Item\"}]}");
        create("{\"type\": \"set\", \"title\": \"Results\", \"generator\": {\"outputs-of\": \"L-0001\"}}");
        ok("next", "--claim");
        assertEquals("open", json("show", "S-0002").get("status"));
        ok("finish", "T-0001");
        workOff(5);
        assertEquals("done", json("show", "S-0002").get("status"));
    }

    @Test
    void aLoopStepCannotBeAStaticSet() {
        create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"x\"]}}");
        var run = cli.run("at-task", "create", "--body", "{\"type\": \"loop\", \"title\": \"L\", "
                + "\"for-each\": {\"set\": \"S-0001\"}, \"do\": [{\"type\": \"set\", \"mode\": \"static\", "
                + "\"generator\": {\"list\": [1]}}]}");
        assertEquals(5, run.exit(), run.stderr());
    }

    /** The index without the written state, which a reindex drops (Supersede chains and the written state). */
    @SuppressWarnings("unchecked")
    private static Object withoutWrittenState(String index) {
        var tree = (Map<String, Object>) new GsonJsonCodec().parse(index);
        ((List<Map<String, Object>>) tree.get("documents")).forEach(d -> d.remove("written"));
        return tree;
    }
}
