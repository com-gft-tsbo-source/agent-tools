package com.gft.tsbo.agenttools.common.domain.graph;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A directed graph to draw ({@link Mermaid}): nodes with a label, a shape and style classes, optionally inside a
 * subgraph, and edges with a line, an optional label and one style class. Nodes are keyed by the caller's key
 * (a Handle, a path); adding a node twice keeps the first, adding the same edge twice keeps one.
 */
public final class Graph {

    /** How a node is drawn. */
    public enum Shape { BOX, SUBROUTINE, HEXAGON, ROUNDED, PARALLELOGRAM, TRAPEZOID, ASYMMETRIC }

    /** How an edge is drawn: {@code -->}, {@code ==>} or {@code -.->}. */
    public enum Line { SOLID, THICK, DOTTED }

    /** One node; {@code subgraph} is the key of its subgraph or {@code null}. */
    public record Node(String key, String label, Shape shape, Set<String> classes, String subgraph) {
    }

    /** One edge; {@code label} may be {@code null}, {@code style} is its style class. */
    public record Edge(String from, String to, Line line, String label, String style) {
    }

    private final Map<String, String> subgraphs = new LinkedHashMap<>();
    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final Set<Edge> edges = new LinkedHashSet<>();

    /** Declares a subgraph; the first label given for a key wins. */
    public void subgraph(String key, String label) {
        subgraphs.putIfAbsent(key, label);
    }

    /** Adds a node unless one with the key exists. */
    public void node(String key, String label, Shape shape, String styleClass, String subgraph) {
        var classes = new LinkedHashSet<String>();
        if (styleClass != null) {
            classes.add(styleClass);
        }
        nodes.putIfAbsent(key, new Node(key, label, shape, classes, subgraph));
    }

    /** Adds a style class to an existing node. */
    public void addClass(String key, String styleClass) {
        nodes.get(key).classes().add(styleClass);
    }

    public boolean has(String key) {
        return nodes.containsKey(key);
    }

    public Optional<Node> find(String key) {
        return Optional.ofNullable(nodes.get(key));
    }

    /** Adds an edge between two existing nodes. */
    public void edge(String from, String to, Line line, String label, String style) {
        if (!nodes.containsKey(from) || !nodes.containsKey(to)) {
            throw new IllegalArgumentException("Edge " + from + " -> " + to + " names a node not in the graph.");
        }
        edges.add(new Edge(from, to, line, label, style));
    }

    public Map<String, String> subgraphs() {
        return subgraphs;
    }

    public List<Node> nodes() {
        return List.copyOf(nodes.values());
    }

    public List<Edge> edges() {
        return new ArrayList<>(edges);
    }
}
