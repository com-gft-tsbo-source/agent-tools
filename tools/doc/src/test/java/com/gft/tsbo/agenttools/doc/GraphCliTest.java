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
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The Document graph: {@code at-doc graph} as a Mermaid flowchart. */
class GraphCliTest {

    private static final String ULID = "01M75ED9X4K2H7QW3N8R5T6Y";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new DocModule(), ws, dir.resolve("home"));
    }

    /** A Document file written by hand, as a hand-written import would leave it; {@code refs} is YAML. */
    private void document(String type, String handle, String tail, String status, String title, String refs)
            throws IOException {
        var prefix = handle.substring(0, handle.lastIndexOf('-'));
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
                refs: %s
                ---
                Body.
                """.formatted(prefix, ULID, tail, handle, type, title, status, refs);
        var path = ws.resolve("docs").resolve(type).resolve(handle + ".md");
        Files.createDirectories(path.getParent());
        Files.writeString(path, text);
    }

    private static String id(String tail, String prefix) {
        return prefix + "-" + ULID + tail;
    }

    /** SPEC-0001 approved; ADR-0001 draft depends-on it (by Handle); SPEC-0002 implements ADR-0001 (by ID). */
    private void specsAndAdrs() throws IOException {
        document("spec", "SPEC-0001", "A1", "approved", "Parser", "[]");
        document("adr", "ADR-0001", "B1", "draft", "Use records", "[{id: SPEC-0001, rel: depends-on}]");
        document("spec", "SPEC-0002", "A2", "review", "Lexer", "[{id: " + id("B1", "ADR") + ", rel: implements}]");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-doc", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    /** The graph as text, with {@code args} added to {@code graph --format text}. */
    private String graph(String... args) {
        var all = new ArrayList<>(List.of("graph", "--format", "text"));
        all.addAll(List.of(args));
        return ok(all.toArray(String[]::new)).stdout();
    }

    /** The Mermaid id of the node labelled exactly {@code label}. */
    private static String node(String graph, String label) {
        var m = Pattern.compile("(n\\d+)\\W{1,2}\"" + Pattern.quote(label) + "\"").matcher(graph);
        assertTrue(m.find(), () -> "no node \"" + label + "\" in\n" + graph);
        return m.group(1);
    }

    private static void hasEdge(String graph, String from, String arrow, String to) {
        var edge = node(graph, from) + " " + arrow + " " + node(graph, to);
        assertTrue(graph.contains("  " + edge + "\n"), () -> "no edge " + edge + " in\n" + graph);
    }

    private static boolean hasClass(String graph, String label, String styleClass) {
        var id = node(graph, label);
        return Pattern.compile("  class (\\S+,)*" + id + "(,\\S+)* " + styleClass + "\n").matcher(graph).find();
    }

    @Nested
    class DocumentsAndRefs {

        @Test
        void drawsEveryDocumentInItsTypeStyledByStatusWithOneEdgePerRef() throws IOException {
            specsAndAdrs();

            assertEquals("""
                    flowchart LR
                      subgraph s0["adr"]
                        n0["ADR-0001: Use records"]
                      end
                      subgraph s1["spec"]
                        n1["SPEC-0001: Parser"]
                        n2["SPEC-0002: Lexer"]
                      end
                      n0 -->|"depends-on"| n1
                      n2 -->|"implements"| n0
                      classDef draft fill:#f3f4f6,stroke:#6b7280,color:#111827
                      class n0 draft
                      classDef review fill:#ede9fe,stroke:#7c3aed,color:#4c1d95
                      class n2 review
                      classDef approved fill:#dcfce7,stroke:#16a34a,color:#14532d
                      class n1 approved
                      %% depends-on
                      linkStyle 0 stroke:#374151,stroke-width:1.5px
                      %% implements
                      linkStyle 1 stroke:#2563eb,stroke-width:1.5px
                    """, graph());
        }

        @Test
        void typesRepeatAndATargetOutsideTheSelectionIsAStub() throws IOException {
            specsAndAdrs();
            document("brief", "BRIEF-0001", "C1", "draft", "Migrate", "[{id: SPEC-0001, rel: derives-from}]");

            var graph = graph("--type", "adr", "--type", "brief");

            hasEdge(graph, "ADR-0001: Use records", "-->|\"depends-on\"|", "SPEC-0001");
            hasEdge(graph, "BRIEF-0001: Migrate", "-->|\"derives-from\"|", "SPEC-0001");
            assertTrue(hasClass(graph, "SPEC-0001", "stub"), graph);
            assertTrue(graph.contains("subgraph s2[\"spec\"]\n    " + node(graph, "SPEC-0001")), graph);
            assertFalse(graph.contains("Lexer"), graph);
        }

        @Test
        void theFilterSelectsAndRefsIntoTheSelectionFromOutsideAreNotDrawn() throws IOException {
            specsAndAdrs();

            var graph = graph("--filter", "status = approved");

            assertTrue(graph.contains("\"SPEC-0001: Parser\""), graph);
            assertFalse(graph.contains("ADR-0001"), graph);
            assertFalse(graph.contains("-->"), graph);
        }

        @Test
        void aRefByHandleAndOneByIdReachTheSameNode() throws IOException {
            specsAndAdrs();
            document("adr", "ADR-0002", "B2", "draft", "Use sealed types",
                    "[{id: " + id("A1", "SPEC") + ", rel: depends-on}]");

            var graph = graph("--type", "adr", "--type", "spec");

            assertEquals(1, graph.split("SPEC-0001: Parser", -1).length - 1, graph);
            hasEdge(graph, "ADR-0002: Use sealed types", "-->|\"depends-on\"|", "SPEC-0001: Parser");
        }
    }

    @Nested
    class Supersede {

        private void chain() throws IOException {
            document("adr", "ADR-0001", "B1", "superseded", "Use classes", "[]");
            document("adr", "ADR-0002", "B2", "approved", "Use records", "[{id: " + id("B1", "ADR")
                    + ", rel: supersedes}]");
        }

        @Test
        void theSupersededDocumentIsAStubWithoutAllAndTheEdgeIsThick() throws IOException {
            chain();

            var graph = graph();

            hasEdge(graph, "ADR-0002: Use records", "==>|\"supersedes\"|", id("B1", "ADR"));
            assertTrue(hasClass(graph, id("B1", "ADR"), "stub"), graph);
            assertFalse(graph.contains("Use classes"), graph);
        }

        @Test
        void withAllItIsDrawnAndStyledSuperseded() throws IOException {
            chain();

            var graph = graph("--all");

            hasEdge(graph, "ADR-0002: Use records", "==>|\"supersedes\"|", "ADR-0001: Use classes");
            assertTrue(hasClass(graph, "ADR-0001: Use classes", "superseded"), graph);
            assertTrue(graph.contains("%% supersedes\n"), graph);
        }
    }

    @Nested
    class OtherTargets {

        @Test
        void aTaskIsAStubInATaskSubgraphLabelledAsTheRefStoresIt() throws IOException {
            document("review-report", "REVIEW-0001", "R1", "approved", "Review one",
                    "[{id: T-" + ULID + "T1, rel: reviews}]");
            document("review-report", "REVIEW-0002", "R2", "approved", "Review two", "[{id: T-0013, rel: reviews}]");

            var graph = graph();

            hasEdge(graph, "REVIEW-0001: Review one", "-->|\"reviews\"|", "T-" + ULID + "T1");
            hasEdge(graph, "REVIEW-0002: Review two", "-->|\"reviews\"|", "T-0013");
            assertTrue(graph.contains("subgraph s1[\"task\"]\n    " + node(graph, "T-" + ULID + "T1")), graph);
            assertTrue(hasClass(graph, "T-0013", "stub"), graph);
            assertFalse(hasClass(graph, "T-0013", "missing"), graph);
        }

        @Test
        void aStoredTargetThatIsNotInTheStoreIsMissing() throws IOException {
            document("adr", "ADR-0001", "B1", "draft", "Use records", "[{id: SPEC-0009, rel: depends-on}]");

            var graph = graph();

            assertTrue(hasClass(graph, "SPEC-0009", "stub"), graph);
            assertTrue(hasClass(graph, "SPEC-0009", "missing"), graph);
        }

        @Test
        void aRelOfATypeExtensionHasTheClassRel() throws IOException {
            Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.writeString(ws.resolve(".agent-tools/types/adr.ext-team.schema.json"),
                    "{\"x-rels\": {\"informs\": {\"description\": \"Informs a spec.\", \"targets\": [\"spec\"]}}}");
            specsAndAdrs();
            document("adr", "ADR-0002", "B2", "draft", "Use sealed types", "[{id: SPEC-0001, rel: informs}]");

            var graph = graph();

            hasEdge(graph, "ADR-0002: Use sealed types", "-->|\"informs\"|", "SPEC-0001: Parser");
            assertTrue(graph.contains("%% rel\n"), graph);
        }
    }

    @Nested
    class Output {

        @Test
        void mdIsFencedAndJsonIsTheObject() throws IOException {
            specsAndAdrs();

            var md = ok("graph", "--format", "md").stdout();
            assertTrue(md.startsWith("```mermaid\nflowchart LR\n"), md);
            assertTrue(md.endsWith("```\n"), md);
            var json = ok("graph", "--format", "json").jsonObject();
            assertTrue(String.valueOf(json.get("mermaid")).startsWith("flowchart LR\n"), json.toString());
        }

        @Test
        void fieldsAreRefused() throws IOException {
            specsAndAdrs();

            assertEquals(2, cli.run("at-doc", "graph", "--format", "fields:handle").exit());
        }

        @Test
        void atSpecHasNoGraph() {
            assertEquals(2, cli.run("at-spec", "graph").exit());
        }

        @Test
        void theConfigOverridesClassesOfEitherGraphAndAnUnknownClassIsAUsageError() throws IOException {
            specsAndAdrs();
            var config = ws.resolve(".agent-tools/config.yaml");
            Files.writeString(config, "common:\n  graph:\n    styles:\n      approved: 'fill:#000'\n"
                    + "      ready: 'fill:#111'\n");

            assertTrue(graph().contains("  classDef approved fill:#000\n"));

            Files.writeString(config, "common:\n  graph:\n    styles:\n      shiny: 'fill:#000'\n");
            var run = cli.run("at-doc", "graph");
            assertEquals(2, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("common.graph.styles.shiny"), run.stderr());
        }
    }
}
