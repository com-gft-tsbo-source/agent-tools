package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The Task graph: {@code at-task graph} as a Mermaid flowchart. */
class GraphCliTest {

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

    private void create(String body) {
        ok("create", "--body", body);
    }

    /** The graph as text, with {@code args} added to {@code graph --format text}. */
    private String graph(String... args) {
        var all = new java.util.ArrayList<>(java.util.List.of("graph", "--format", "text"));
        all.addAll(java.util.List.of(args));
        return ok(all.toArray(String[]::new)).stdout();
    }

    /** The Mermaid id of the node labelled exactly {@code label}. */
    private static String id(String graph, String label) {
        var m = Pattern.compile("(n\\d+)\\W{1,2}\"" + Pattern.quote(label) + "\"").matcher(graph);
        assertTrue(m.find(), () -> "no node \"" + label + "\" in\n" + graph);
        return m.group(1);
    }

    private static void hasEdge(String graph, String from, String arrow, String to) {
        var edge = id(graph, from) + " " + arrow + " " + id(graph, to);
        assertTrue(graph.contains("  " + edge + "\n"), () -> "no edge " + edge + " in\n" + graph);
    }

    /** Group a with T-0001 (ready), Group b with T-0002 (waiting for T-0001). */
    private void twoGroups() {
        ok("group", "create", "--key", "a", "--title", "A");
        ok("group", "create", "--key", "b", "--title", "B");
        ok("create", "--title", "One", "--group", "a");
        ok("create", "--title", "Two", "--group", "b", "--depends-on", "T-0001");
    }

    @Nested
    class WorkAndDependencies {

        @Test
        void drawsEveryEntryInItsGroupStyledByStateWithOneStyleLinePerClass() {
            twoGroups();

            assertEquals("""
                    flowchart LR
                      subgraph s0["a: A"]
                        n0["T-0001: One"]
                      end
                      subgraph s1["b: B"]
                        n1["T-0002: Two"]
                      end
                      n0 --> n1
                      classDef ready fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
                      class n0 ready
                      classDef waiting fill:#f3f4f6,stroke:#6b7280,color:#111827
                      class n1 waiting
                      %% depends-on
                      linkStyle 0 stroke:#374151,stroke-width:1.5px
                    """, graph());
        }

        @Test
        void anEntryOutsideTheFilterThatAnEdgeNeedsIsAStub() {
            twoGroups();

            var graph = graph("--filter", "handle = T-0002");

            hasEdge(graph, "T-0001", "-->", "T-0002: Two");
            assertTrue(graph.contains("class " + id(graph, "T-0001") + " stub\n"), graph);
            assertFalse(graph.contains("T-0001: One"), graph);
        }

        @Test
        void setsAndLoopsHaveTheirShapesAndStructuralEdges() {
            create("{\"type\": \"set\", \"title\": \"Items\", \"generator\": {\"list\": [\"x\"]}}");
            create("{\"type\": \"loop\", \"title\": \"Each\", \"for-each\": {\"set\": \"S-0001\"}, "
                    + "\"do\": [{\"title\": \"Item\"}]}");
            create("{\"title\": \"Reduce\", \"depends-on\": [\"L-0001\"], "
                    + "\"inputs\": [{\"from\": \"L-0001\", \"outputs\": \"all\"}]}");
            ok("ready"); // produces the Set and expands the Loop into T-0002

            var graph = graph("--inputs");

            assertTrue(graph.contains("[[\"S-0001: Items\"]]"), graph);
            assertTrue(graph.contains("{{\"L-0001: Each\"}}"), graph);
            hasEdge(graph, "L-0001: Each", "-->|\"for-each\"|", "S-0001: Items");
            hasEdge(graph, "T-0002: Item", "-->|\"derives-from\"|", "L-0001: Each");
            hasEdge(graph, "L-0001: Each", "-->", "T-0001: Reduce");
            hasEdge(graph, "L-0001: Each", "-.->", "T-0001: Reduce");
            assertTrue(graph.contains("class " + id(graph, "L-0001: Each") + " loop\n"), graph);
        }
    }

    @Nested
    class FilesInTheGraph {

        @Test
        void theFirstWriterInPlannedOrderOwnsAFileAndCoWritersAreNumbered() {
            for (var title : java.util.List.of("One", "Two", "Three")) {
                create("{\"title\": \"" + title + "\", \"outputs\": [{\"path\": \"src/a.c\"}]}");
            }

            var graph = graph("--outputs");

            hasEdge(graph, "T-0001: One", "==>", "src/a.c");
            hasEdge(graph, "T-0002: Two", "-->|\"2\"|", "src/a.c");
            hasEdge(graph, "T-0003: Three", "-->|\"3\"|", "src/a.c");
            assertTrue(graph.contains("class " + id(graph, "src/a.c") + " shared\n"), graph);
            assertFalse(graph().contains("src/a.c"), "files only with --outputs");
        }

        @Test
        void theOwnerIsFoundOverTheWholeTaskListAndDrawnAsAStub() {
            create("{\"title\": \"One\", \"outputs\": [{\"path\": \"src/a.c\"}]}");
            create("{\"title\": \"Two\", \"outputs\": [{\"path\": \"src/a.c\"}]}");

            var graph = graph("--outputs", "--filter", "handle = T-0002");

            hasEdge(graph, "T-0001", "==>", "src/a.c");
            hasEdge(graph, "T-0002: Two", "-->|\"2\"|", "src/a.c");
        }

        @Test
        void aGlobInputGivesADerivedDependencyNextToAnExplicitOne() {
            create("{\"title\": \"Write\", \"outputs\": [{\"path\": \"src/a.c\"}]}");
            create("{\"title\": \"Read\", \"depends-on\": [\"T-0001\"], \"inputs\": [{\"glob\": \"src/*.c\"}]}");

            var direct = graph();
            hasEdge(direct, "T-0001: Write", "-->", "T-0002: Read");
            hasEdge(direct, "T-0001: Write", "-.->", "T-0002: Read");
            assertTrue(direct.contains("%% derived\n  linkStyle 1 "), direct);

            var through = graph("--inputs");
            hasEdge(through, "T-0001: Write", "==>", "src/a.c");
            hasEdge(through, "src/a.c", "-.->", "src/*.c");
            hasEdge(through, "src/*.c", "-.->", "T-0002: Read");
            assertFalse(through.contains("%% derived"), through);
        }

        @Test
        void aDerivedDependencyAgainstPlannedOrderIsFlagged() {
            create("{\"title\": \"Read\", \"inputs\": [{\"glob\": \"src/b.c\"}]}");
            create("{\"title\": \"Write\", \"outputs\": [{\"path\": \"src/b.c\"}]}");

            var graph = graph();

            hasEdge(graph, "T-0002: Write", "-.->", "T-0001: Read");
            assertTrue(graph.contains("%% against-order\n  linkStyle 0 stroke:#dc2626"), graph);
            assertTrue(graph("--inputs").contains("%% against-order\n"), "the input edge is flagged");
        }
    }

    @Nested
    class DocumentsInTheGraph {

        private void document(String type, String handle, String status, String extra) throws IOException {
            String prefix = handle.substring(0, handle.lastIndexOf('-'));
            var path = ws.resolve("docs/" + type + "/" + handle + ".md");
            Files.createDirectories(path.getParent());
            Files.writeString(path, """
                    ---
                    id: %s-01JDXK3R5Q8MZ7T2V9W4C6B0AA
                    handle: %s
                    type: %s
                    title: Decision
                    status: %s
                    revision: 1
                    created: '2026-11-10T09:00:00Z'
                    updated: '2026-11-10T09:00:00Z'
                    author: human:tester
                    %s
                    ---
                    Body.
                    """.formatted(prefix, handle, type, status, extra));
        }

        @Test
        void anEnrichTargetIsADocumentNodeReadByAnIdInput() throws IOException {
            document("adr", "ADR-0001", "draft", "refs: []");
            create("{\"title\": \"Extend\", \"outputs\": [{\"id\": \"ADR-0001\", \"mode\": \"enrich\"}]}");
            create("{\"title\": \"Use\", \"inputs\": [{\"id\": \"ADR-0001\", \"min-status\": \"draft\"}]}");

            var graph = graph("--outputs", "--inputs");

            assertTrue(graph.contains("(\"ADR-0001: Decision\")"), graph);
            hasEdge(graph, "T-0001: Extend", "==>", "ADR-0001: Decision");
            hasEdge(graph, "ADR-0001: Decision", "-.->", "T-0002: Use");
            hasEdge(graph(), "T-0001: Extend", "-.->", "T-0002: Use");
        }

        @Test
        void aTypeOutputIsAPlaceholderUntilItsDocumentExists() throws IOException {
            create("{\"title\": \"Summarise\", \"outputs\": [{\"type\": \"finding\", \"kind\": \"note\"}]}");

            hasEdge(graph("--outputs"), "T-0001: Summarise", "==>", "new finding (note)");

            document("finding", "FINDING-0001", "draft", "refs:\n- {id: T-0001, rel: derives-from}\nkind: note");
            var graph = graph("--outputs");
            assertFalse(graph.contains("new finding"), graph);
            hasEdge(graph, "T-0001: Summarise", "==>", "FINDING-0001: Decision");
        }
    }

    @Nested
    class OutputAndStyles {

        @Test
        void markdownFencesTheGraphAndJsonCarriesIt() {
            twoGroups();

            var md = ok("graph", "--format", "md").stdout();
            assertTrue(md.startsWith("```mermaid\nflowchart LR\n") && md.endsWith("\n```\n"), md);
            var json = ok("graph").jsonObject();
            assertTrue(String.valueOf(json.get("mermaid")).startsWith("flowchart LR\n"), json.toString());
        }

        @Test
        void outputFieldsAreRefused() {
            var run = cli.run("at-task", "graph", "--format", "fields:handle");

            assertEquals(2, run.exit(), run.stderr());
        }

        @Test
        void theConfigOverridesAStyleAndAnUnknownClassIsAUsageError() throws IOException {
            twoGroups();
            var config = ws.resolve(".agent-tools/config.yaml");
            Files.writeString(config, "common:\n  graph:\n    styles:\n      ready: 'fill:#000'\n"
                    + "      approved: 'fill:#111'\n");

            var graph = graph();
            assertTrue(graph.contains("  classDef ready fill:#000\n"), graph);
            assertFalse(graph.contains("approved"), graph);

            Files.writeString(config, "common:\n  graph:\n    styles:\n      shiny: 'fill:#000'\n");
            var run = cli.run("at-task", "graph");
            assertEquals(2, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("common.graph.styles.shiny"), run.stderr());
        }
    }
}
