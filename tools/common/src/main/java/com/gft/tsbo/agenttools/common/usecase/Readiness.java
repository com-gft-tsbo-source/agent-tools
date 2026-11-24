package com.gft.tsbo.agenttools.common.usecase;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Whether a Document's blocking edges are all closed, and whether a new edge would close a cycle (Detailing
 * Readiness in common). It works over the caller's own type and names no Tool's types or states; each Tool adds
 * its own rules and words on top. Nodes are looked up in a map by Document ID and by Handle.
 *
 * @param <T> the Tool's view of a Document
 */
public final class Readiness<T> {

    /**
     * A blocking target that is not closed.
     *
     * @param ref    the ref as the node holds it
     * @param target the node it names; empty when not found
     */
    public record OpenTarget<T>(String ref, Optional<T> target) {
    }

    private final Function<T, String> id;
    private final Function<T, List<String>> blockingRefs;
    private final Predicate<T> closed;

    /**
     * @param id           a node's Document ID
     * @param blockingRefs the refs (Document IDs or Handles) a node is blocked by, in order
     * @param closed       whether a node no longer blocks the nodes depending on it
     */
    public Readiness(Function<T, String> id, Function<T, List<String>> blockingRefs, Predicate<T> closed) {
        this.id = Objects.requireNonNull(id);
        this.blockingRefs = Objects.requireNonNull(blockingRefs);
        this.closed = Objects.requireNonNull(closed);
    }

    /** A node is closed when its status is one of the closing statuses of its type. */
    public static <T> Readiness<T> byStatus(Function<T, String> id, Function<T, List<String>> blockingRefs,
            Function<T, String> type, Function<T, String> status, Map<String, Set<String>> closing) {
        var copy = Map.copyOf(closing);
        return new Readiness<>(id, blockingRefs,
                node -> copy.getOrDefault(type.apply(node), Set.of()).contains(status.apply(node)));
    }

    /** The node's blocking targets that are not closed, in the order of its refs; a target not found is open. */
    public List<OpenTarget<T>> open(T node, Map<String, T> nodes) {
        var open = new ArrayList<OpenTarget<T>>();
        for (var ref : blockingRefs.apply(node)) {
            var target = Optional.ofNullable(nodes.get(ref));
            if (target.isEmpty() || !closed.test(target.get())) {
                open.add(new OpenTarget<>(ref, target));
            }
        }
        return open;
    }

    /** Whether every blocking target of the node is closed. */
    public boolean ready(T node, Map<String, T> nodes) {
        return open(node, nodes).isEmpty();
    }

    /**
     * Whether an edge making {@code from} blocked by {@code to} would close a cycle: {@code to} is {@code from}, or
     * already depends on it, directly or transitively. A ref not found ends its path.
     */
    public boolean closesCycle(T from, T to, Map<String, T> nodes) {
        String target = id.apply(from);
        if (id.apply(to).equals(target)) {
            return true;
        }
        var seen = new HashSet<String>();
        var stack = new ArrayList<>(blockingRefs.apply(to));
        while (!stack.isEmpty()) {
            var node = nodes.get(stack.remove(stack.size() - 1));
            if (node == null || !seen.add(id.apply(node))) {
                continue;
            }
            if (id.apply(node).equals(target)) {
                return true;
            }
            stack.addAll(blockingRefs.apply(node));
        }
        return false;
    }
}
