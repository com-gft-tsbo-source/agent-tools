package com.gft.tsbo.agenttools.common.domain.graph;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Writes a {@link Graph} as a Mermaid {@code flowchart LR} (The Task graph). Nodes get the ids {@code n0},
 * {@code n1}, … in the order they were added, so labels never have to be valid ids. All styling stands at the end,
 * one line per style class that occurs: {@code classDef} and {@code class} for nodes, {@code linkStyle} with the
 * positions of its edges for edges, each edge class after a {@code %%} comment naming it. A colour is thus changed
 * by hand in one line, or for good in the config ({@link #styles}).
 */
public final class Mermaid {

    /** The config key below {@code common} whose entries override a style class: {@code graph.styles.<class>}. */
    public static final String STYLES = "graph.styles";

    private Mermaid() {
    }

    /**
     * The styles to draw with: the built-in {@code defaults}, each overridden by {@code common.graph.styles.<class>}.
     *
     * @throws ToolException usage (exit 2) for a configured class the graph does not know, or a value that is not text
     */
    public static Map<String, String> styles(Map<String, String> defaults, Config config) {
        var styles = new LinkedHashMap<>(defaults);
        var configured = config.get(Config.COMMON, STYLES).orElse(Map.of());
        if (!(configured instanceof Map<?, ?> map)) {
            throw ToolException.usage("common." + STYLES + " must map style classes to Mermaid styles.");
        }
        for (var entry : map.entrySet()) {
            var name = String.valueOf(entry.getKey());
            if (!defaults.containsKey(name)) {
                throw ToolException.usage("common." + STYLES + "." + name + ": unknown style class; known are "
                        + String.join(", ", defaults.keySet()) + ".");
            }
            if (entry.getValue() instanceof Map<?, ?> || entry.getValue() instanceof List<?>) {
                throw ToolException.usage("common." + STYLES + "." + name + " must be a Mermaid style such as "
                        + "'fill:#eee,stroke:#333'.");
            }
            styles.put(name, String.valueOf(entry.getValue()));
        }
        return styles;
    }

    /** The graph as Mermaid text, styled by {@code styles} (class to Mermaid style), ending in a newline. */
    public static String write(Graph graph, Map<String, String> styles) {
        var ids = new HashMap<String, String>();
        for (var node : graph.nodes()) {
            ids.put(node.key(), "n" + ids.size());
        }
        var out = new StringBuilder("flowchart LR\n");
        var subgraphIndex = 0;
        for (var subgraph : graph.subgraphs().entrySet()) {
            var members = graph.nodes().stream().filter(n -> subgraph.getKey().equals(n.subgraph())).toList();
            if (members.isEmpty()) {
                continue;
            }
            out.append("  subgraph s").append(subgraphIndex++).append("[\"").append(escape(subgraph.getValue()))
                    .append("\"]\n");
            members.forEach(n -> out.append("    ").append(node(ids.get(n.key()), n)).append('\n'));
            out.append("  end\n");
        }
        graph.nodes().stream().filter(n -> n.subgraph() == null || !graph.subgraphs().containsKey(n.subgraph()))
                .forEach(n -> out.append("  ").append(node(ids.get(n.key()), n)).append('\n'));
        var edges = graph.edges();
        for (var edge : edges) {
            out.append("  ").append(ids.get(edge.from())).append(' ').append(arrow(edge)).append(' ')
                    .append(ids.get(edge.to())).append('\n');
        }
        writeStyles(graph, edges, ids, styles, out);
        return out.toString();
    }

    private static void writeStyles(Graph graph, List<Graph.Edge> edges, Map<String, String> ids,
                                    Map<String, String> styles, StringBuilder out) {
        var nodesByClass = new LinkedHashMap<String, List<String>>();
        var edgesByClass = new LinkedHashMap<String, List<Integer>>();
        styles.keySet().forEach(c -> {
            nodesByClass.put(c, new ArrayList<>());
            edgesByClass.put(c, new ArrayList<>());
        });
        for (var node : graph.nodes()) {
            node.classes().forEach(c -> nodesByClass.computeIfAbsent(c, k -> new ArrayList<>()).add(ids.get(node.key())));
        }
        for (var i = 0; i < edges.size(); i++) {
            edgesByClass.computeIfAbsent(edges.get(i).style(), k -> new ArrayList<>()).add(i);
        }
        nodesByClass.forEach((name, members) -> {
            if (!members.isEmpty() && styles.containsKey(name)) {
                var css = cssName(name);
                out.append("  classDef ").append(css).append(' ').append(styles.get(name)).append('\n');
                out.append("  class ").append(String.join(",", members)).append(' ').append(css).append('\n');
            }
        });
        edgesByClass.forEach((name, positions) -> {
            if (!positions.isEmpty() && styles.containsKey(name)) {
                out.append("  %% ").append(name).append('\n');
                out.append("  linkStyle ").append(String.join(",", new TreeSet<>(positions).stream()
                        .map(String::valueOf).toList())).append(' ').append(styles.get(name)).append('\n');
            }
        });
    }

    private static String node(String id, Graph.Node node) {
        var label = "\"" + escape(node.label()) + "\"";
        return id + switch (node.shape()) {
            case BOX -> "[" + label + "]";
            case SUBROUTINE -> "[[" + label + "]]";
            case HEXAGON -> "{{" + label + "}}";
            case ROUNDED -> "(" + label + ")";
            case PARALLELOGRAM -> "[/" + label + "/]";
            case TRAPEZOID -> "[/" + label + "\\]";
            case ASYMMETRIC -> ">" + label + "]";
        };
    }

    private static String arrow(Graph.Edge edge) {
        var arrow = switch (edge.line()) {
            case SOLID -> "-->";
            case THICK -> "==>";
            case DOTTED -> "-.->";
        };
        return edge.label() == null ? arrow : arrow + "|\"" + escape(edge.label()) + "\"|";
    }

    /** A label inside double quotes: quotes become entity codes, line breaks spaces. */
    static String escape(String text) {
        return text.replace("\"", "#quot;").replaceAll("\\s*\\R\\s*", " ");
    }

    /** A class name Mermaid accepts: hyphens become underscores ({@code in-progress} → {@code in_progress}). */
    static String cssName(String name) {
        return name.replace('-', '_');
    }
}
