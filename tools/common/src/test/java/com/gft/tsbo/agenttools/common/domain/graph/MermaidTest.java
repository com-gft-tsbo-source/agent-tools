package com.gft.tsbo.agenttools.common.domain.graph;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.graph.Graph.Line;
import com.gft.tsbo.agenttools.common.domain.graph.Graph.Shape;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MermaidTest {

    private static final Map<String, String> STYLES = styles();

    private static Map<String, String> styles() {
        var styles = new LinkedHashMap<String, String>();
        styles.put("done", "fill:#cfc");
        styles.put("in-progress", "fill:#ffc");
        styles.put("unused", "fill:#000");
        styles.put("solid", "stroke:#333");
        styles.put("light", "stroke:#999,stroke-dasharray:3 3");
        return styles;
    }

    @Nested
    class Write {

        @Test
        void writesSubgraphsNodesEdgesAndOneStyleLinePerOccurringClass() {
            var graph = new Graph();
            graph.subgraph("p2", "P2 work");
            graph.node("T-1", "T-1: First", Shape.BOX, "done", "p2");
            graph.node("T-2", "T-2: Second", Shape.HEXAGON, "in-progress", "p2");
            graph.node("a.txt", "a.txt", Shape.PARALLELOGRAM, null, null);
            graph.edge("T-1", "T-2", Line.SOLID, null, "solid");
            graph.edge("T-2", "a.txt", Line.THICK, null, "solid");
            graph.edge("a.txt", "T-1", Line.DOTTED, "2", "light");

            assertEquals("""
                    flowchart LR
                      subgraph s0["P2 work"]
                        n0["T-1: First"]
                        n1{{"T-2: Second"}}
                      end
                      n2[/"a.txt"/]
                      n0 --> n1
                      n1 ==> n2
                      n2 -.->|"2"| n0
                      classDef done fill:#cfc
                      class n0 done
                      classDef in_progress fill:#ffc
                      class n1 in_progress
                      %% solid
                      linkStyle 0,1 stroke:#333
                      %% light
                      linkStyle 2 stroke:#999,stroke-dasharray:3 3
                    """, Mermaid.write(graph, STYLES));
        }

        @Test
        void keepsTheFirstNodeOfAKeyAndOneOfEqualEdges() {
            var graph = new Graph();
            graph.node("a", "A", Shape.BOX, null, null);
            graph.node("a", "other", Shape.ROUNDED, null, null);
            graph.node("b", "B", Shape.SUBROUTINE, null, null);
            graph.edge("a", "b", Line.SOLID, null, "solid");
            graph.edge("a", "b", Line.SOLID, null, "solid");

            var text = Mermaid.write(graph, STYLES);

            assertTrue(text.contains("n0[\"A\"]\n  n1[[\"B\"]]\n  n0 --> n1\n  %% solid"), text);
        }

        @Test
        void escapesQuotesAndLineBreaksInLabels() {
            var graph = new Graph();
            graph.node("a", "Say \"hi\"\n  twice", Shape.TRAPEZOID, null, null);
            graph.node("b", "B", Shape.ASYMMETRIC, null, null);
            graph.node("c", "C", Shape.ROUNDED, null, null);

            var text = Mermaid.write(graph, STYLES);

            assertTrue(text.contains("n0[/\"Say #quot;hi#quot; twice\"\\]"), text);
            assertTrue(text.contains("n1>\"B\"]"), text);
            assertTrue(text.contains("n2(\"C\")"), text);
        }

        @Test
        void aNodeMayCarrySeveralClasses() {
            var graph = new Graph();
            graph.node("a", "A", Shape.BOX, "done", null);
            graph.addClass("a", "in-progress");

            var text = Mermaid.write(graph, STYLES);

            assertTrue(text.contains("class n0 done\n"), text);
            assertTrue(text.contains("class n0 in_progress\n"), text);
        }

        @Test
        void anEdgeNeedsBothNodes() {
            var graph = new Graph();
            graph.node("a", "A", Shape.BOX, null, null);

            assertThrows(IllegalArgumentException.class, () -> graph.edge("a", "b", Line.SOLID, null, "solid"));
        }
    }

    @Nested
    class Styles {

        @Test
        void theConfigOverridesADefault() {
            var config = Config.layered(List.of(Map.of("common", Map.of("graph", Map.of("styles",
                    Map.of("done", "fill:#0f0"))))));

            var styles = Mermaid.styles(STYLES, config);

            assertEquals("fill:#0f0", styles.get("done"));
            assertEquals("fill:#ffc", styles.get("in-progress"));
        }

        @Test
        void anUnknownClassIsAUsageError() {
            var config = Config.layered(List.of(Map.of("common", Map.of("graph", Map.of("styles",
                    Map.of("colourful", "fill:#0f0"))))));

            var e = assertThrows(ToolException.class, () -> Mermaid.styles(STYLES, config));

            assertEquals(ExitCode.USAGE, e.problem().exit());
            assertTrue(e.problem().detail().contains("common.graph.styles.colourful"), e.problem().detail());
        }

        @Test
        void withoutConfigTheDefaultsStay() {
            assertEquals(STYLES, Mermaid.styles(STYLES, Config.empty()));
        }
    }
}
