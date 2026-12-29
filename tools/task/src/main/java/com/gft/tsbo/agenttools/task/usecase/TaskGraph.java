package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.filter.Glob;
import com.gft.tsbo.agenttools.common.domain.graph.Graph;
import com.gft.tsbo.agenttools.common.domain.graph.Graph.Line;
import com.gft.tsbo.agenttools.common.domain.graph.Graph.Shape;
import com.gft.tsbo.agenttools.common.domain.graph.Mermaid;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.port.Documents;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Task graph ({@code at-task graph}, The Task graph): the selected Tasks, Sets and Loops in their Group
 * subgraphs, their dependencies and, on request, the files and Documents they write and read. Node keys are the
 * entries' Document IDs, {@code file:<path>}, {@code doc:<id>}, {@code glob:<glob>} and {@code new:<id>:<type>}.
 */
final class TaskGraph {

    /** The Task graph's own style classes with their built-in styles; {@code stub} and {@code depends-on} are shared. */
    static final Map<String, String> CLASSES = Collections.unmodifiableMap(classes());

    private final TaskListContext context;
    private final ReadModel read;

    TaskGraph(TaskListContext context, ReadModel read) {
        this.context = context;
        this.read = read;
    }

    private static Map<String, String> classes() {
        var styles = new LinkedHashMap<String, String>();
        // nodes
        styles.put("draft", "fill:#ffffff,stroke:#6b7280,color:#111827,stroke-dasharray:4 2");
        styles.put("ready", "fill:#dbeafe,stroke:#2563eb,color:#1e3a8a");
        styles.put("waiting", "fill:#f3f4f6,stroke:#6b7280,color:#111827");
        styles.put("blocked", "fill:#fee2e2,stroke:#dc2626,color:#7f1d1d");
        styles.put("in-progress", "fill:#fef3c7,stroke:#d97706,color:#78350f");
        styles.put("awaiting-approval", "fill:#fef3c7,stroke:#d97706,color:#78350f,stroke-dasharray:4 2");
        styles.put("in-review", "fill:#ede9fe,stroke:#7c3aed,color:#4c1d95");
        styles.put("done", "fill:#dcfce7,stroke:#16a34a,color:#14532d");
        styles.put("cancelled", "fill:#f3f4f6,stroke:#9ca3af,color:#6b7280,stroke-dasharray:4 2");
        styles.put("set", "stroke-width:3px");
        styles.put("loop", "stroke-width:3px");
        styles.put("file", "fill:#f9fafb,stroke:#6b7280,color:#111827");
        styles.put("document", "fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e");
        styles.put("placeholder", "fill:#ffffff,stroke:#0284c7,color:#0c4a6e,stroke-dasharray:4 2");
        styles.put("shared", "fill:#ffedd5,stroke:#ea580c,stroke-width:2px");
        // edges
        styles.put("owns", "stroke:#374151,stroke-width:3px");
        styles.put("writes", "stroke:#374151,stroke-width:1.5px");
        styles.put("reads", "stroke:#9ca3af,stroke-width:1px");
        styles.put("derived", "stroke:#9ca3af,stroke-width:1px");
        styles.put("against-order", "stroke:#dc2626,stroke-width:2px");
        styles.put("structural", "stroke:#9ca3af,stroke-width:1px");
        return styles;
    }

    /** {@code {mermaid}}: the graph of the entries matching {@code expressions}, styled by {@code styles}. */
    Map<String, Object> graph(List<String> expressions, boolean inputs, boolean outputs, Map<String, String> styles) {
        var filter = read.filter(expressions, ReadModel.LISTED);
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        var drawing = new Drawing(order, byId);
        var selected = new ArrayList<Entry>();
        for (var e : order.tasks()) {
            var state = read.derived(e, byId, order);
            if (filter.matches(read.fields(e, byId, order, () -> state))) {
                selected.add(e);
                drawing.work(e, state);
            }
        }
        for (var e : selected) {
            drawing.dependencies(e);
            if (outputs) {
                drawing.outputs(e);
            }
            drawing.reads(e, inputs);
        }
        return Map.of("mermaid", Mermaid.write(drawing.graph, styles));
    }

    /** One drawing: the graph and what it knows about the whole Task List. */
    private final class Drawing {

        final Graph graph = new Graph();
        final PlannedOrder order;
        final Map<String, Entry> byId;
        final Map<String, Integer> position = new HashMap<>();
        final Map<String, RenderTask.Rendered> rendered = new HashMap<>();
        /** The writers of every file and Document, in Planned Order, over the whole Task List. */
        final Map<String, List<Entry>> writers = new LinkedHashMap<>();

        Drawing(PlannedOrder order, Map<String, Entry> byId) {
            this.order = order;
            this.byId = byId;
            order.tasks().forEach(e -> position.put(e.id(), position.size()));
            for (var e : order.tasks()) {
                for (var output : fields(e, "outputs")) {
                    writtenKeys(e, output).forEach(key -> writers.computeIfAbsent(key, k -> new ArrayList<>()).add(e));
                }
            }
        }

        /** A selected entry: labelled with its Handle and title, styled by its derived state. */
        void work(Entry e, String state) {
            var group = e.group();
            graph.subgraph(group, order.group(group).map(g -> group + ": " + g.title()).orElse(group));
            graph.node(e.id(), e.handle() + ": " + title(e), shape(e), state, group);
            if (e.isSet() || e.isLoop()) {
                graph.addClass(e.id(), e.index().type());
            }
        }

        /** An entry the graph needs: its node if drawn, else a stub with its Handle only. */
        String entry(Entry e) {
            if (!graph.has(e.id())) {
                graph.node(e.id(), e.handle().toString(), shape(e), "stub", e.group());
                graph.subgraph(e.group(), order.group(e.group()).map(g -> e.group() + ": " + g.title())
                        .orElse(e.group()));
            }
            return e.id();
        }

        void dependencies(Entry e) {
            for (var dep : e.dependsOn()) {
                var target = byId.get(dep);
                if (target != null) {
                    graph.edge(entry(target), e.id(), Line.SOLID, null, "depends-on");
                }
            }
            if (Entry.map(e.fm().get("for-each")).get("set") instanceof String set && byId.containsKey(set)) {
                graph.edge(e.id(), entry(byId.get(set)), Line.SOLID, "for-each", "structural");
            }
            var generator = Entry.map(e.fm().get("generator"));
            for (var key : List.of("task", "outputs-of")) {
                if (generator.get(key) instanceof String source && byId.containsKey(source)) {
                    graph.edge(entry(byId.get(source)), e.id(), Line.SOLID, "generates", "structural");
                }
            }
            if (e.string("update").map(byId::get).orElse(null) instanceof Entry target) {
                graph.edge(e.id(), entry(target), Line.SOLID, "updates", "structural");
            }
            for (var ref : Entry.maps(e.fm().get("refs"))) {
                if ("derives-from".equals(ref.get("rel"))
                        && byId.get(String.valueOf(ref.get("id"))) instanceof Entry loop && loop.isLoop()) {
                    graph.edge(e.id(), entry(loop), Line.SOLID, "derives-from", "structural");
                }
            }
        }

        /** Every output of a selected entry, with its writer edge. */
        void outputs(Entry e) {
            for (var output : fields(e, "outputs")) {
                var keys = writtenKeys(e, output);
                if (keys.isEmpty() && output.get("type") instanceof String type) {
                    var kind = output.get("kind") instanceof String k ? k : null;
                    var key = "new:" + e.id() + ":" + type + (kind == null ? "" : ":" + kind);
                    graph.node(key, "new " + type + (kind == null ? "" : " (" + kind + ")"), Shape.ROUNDED,
                            "placeholder", null);
                    graph.edge(e.id(), key, Line.THICK, null, "owns");
                }
                keys.forEach(key -> written(key, e));
            }
        }

        /**
         * What a selected Task reads: with {@code inputs} the input edges; without, a direct edge from every writer
         * of what it reads (a derived dependency).
         */
        void reads(Entry reader, boolean inputs) {
            for (var input : fields(reader, "inputs")) {
                if (input.get("from") instanceof String from && byId.get(from) instanceof Entry loop) {
                    if (inputs) {
                        graph.edge(entry(loop), reader.id(), Line.DOTTED, null, "reads");
                    }
                    continue;
                }
                var read = readKeys(input);
                var against = read.stream().flatMap(k -> writers.get(k).stream())
                        .anyMatch(w -> !w.id().equals(reader.id()) && before(reader, w));
                if (inputs) {
                    var source = inputNode(input);
                    if (source == null) {
                        continue;
                    }
                    for (var key : read) {
                        writers.get(key).forEach(w -> written(key, w));
                        if (!key.equals(source)) {
                            graph.edge(key, source, Line.DOTTED, null, "reads");
                        }
                    }
                    graph.edge(source, reader.id(), Line.DOTTED, null, against ? "against-order" : "reads");
                } else {
                    for (var key : read) {
                        for (var w : writers.get(key)) {
                            if (!w.id().equals(reader.id())) {
                                graph.edge(entry(w), reader.id(), Line.DOTTED, null,
                                        before(reader, w) ? "against-order" : "derived");
                            }
                        }
                    }
                }
            }
        }

        /** The node an input is drawn as: a Document or a glob; {@code null} for a shape the graph does not know. */
        private String inputNode(Map<String, Object> input) {
            if (input.get("glob") instanceof String glob) {
                var key = "glob:" + glob;
                graph.node(key, glob, Shape.ASYMMETRIC, "file", null);
                return key;
            }
            if (input.get("id") instanceof String id) {
                return document(id);
            }
            return null;
        }

        /** The written files and Documents an input reads: a glob's matching paths, an id's Document. */
        private List<String> readKeys(Map<String, Object> input) {
            if (input.get("glob") instanceof String glob) {
                var pattern = Glob.of(glob);
                return writers.keySet().stream()
                        .filter(k -> k.startsWith("file:") && pattern.matches(k.substring("file:".length())))
                        .toList();
            }
            if (input.get("id") instanceof String id && writers.containsKey(documentKey(id))) {
                return List.of(documentKey(id));
            }
            return List.of();
        }

        /**
         * The writer edge of {@code writer} to the output {@code key}: thick for its owner, numbered otherwise. A drawn
         * output always shows its owner, as a stub when it is not selected.
         */
        private void written(String key, Entry writer) {
            var all = writers.get(key);
            if (key.startsWith("file:")) {
                graph.node(key, key.substring("file:".length()), Shape.PARALLELOGRAM, "file", null);
            } else {
                document(key.substring("doc:".length()));
            }
            var number = all.indexOf(writer) + 1;
            if (number == 1) {
                graph.edge(entry(writer), key, Line.THICK, null, "owns");
            } else {
                written(key, all.get(0));
                graph.edge(entry(writer), key, Line.SOLID, String.valueOf(number), "writes");
            }
            if (all.size() > 1) {
                graph.addClass(key, "shared");
            }
        }

        /** The keys of the files and Documents an output names; a {@code type} output's existing Documents. */
        private Set<String> writtenKeys(Entry e, Map<String, Object> output) {
            var keys = new LinkedHashSet<String>();
            if (output.get("path") instanceof String path) {
                keys.add("file:" + path);
            } else if (output.get("id") instanceof String id) {
                keys.add(documentKey(id));
            } else if (output.get("type") instanceof String type) {
                var kind = output.get("kind");
                context.documents().derivingFrom(e.id(), e.handle().toString()).stream()
                        .filter(d -> type.equals(d.type()) && (kind == null || kind.equals(d.kind())))
                        .forEach(d -> keys.add("doc:" + d.id()));
            }
            return keys;
        }

        private String documentKey(String ref) {
            return "doc:" + context.documents().find(ref).map(Documents.Item::id).orElse(ref);
        }

        /** The node of a Document by ID or Handle, labelled with its Handle and title when at-doc knows it. */
        private String document(String ref) {
            var key = documentKey(ref);
            var label = context.documents().find(ref).map(d -> d.handle() + ": " + d.title()).orElse(ref);
            graph.node(key, label, Shape.ROUNDED, "document", null);
            return key;
        }

        private boolean before(Entry reader, Entry writer) {
            return position.get(reader.id()) < position.get(writer.id());
        }

        /** A rendered list of mappings; the raw one when the entry does not render. */
        private List<Map<String, Object>> fields(Entry e, String field) {
            var r = rendered(e);
            return r == null ? Entry.maps(e.fm().get(field)) : r.maps(field);
        }

        private String title(Entry e) {
            var r = rendered(e);
            return r != null && r.fields().get("title") instanceof String t ? t : e.title();
        }

        /** The entry rendered once per drawing; {@code null} when it does not render. */
        private RenderTask.Rendered rendered(Entry e) {
            if (!rendered.containsKey(e.id())) {
                try {
                    rendered.put(e.id(), context.render(e.fm(), "", order));
                } catch (RenderException ex) {
                    rendered.put(e.id(), null);
                }
            }
            return rendered.get(e.id());
        }

        private static Shape shape(Entry e) {
            return e.isSet() ? Shape.SUBROUTINE : e.isLoop() ? Shape.HEXAGON : Shape.BOX;
        }
    }
}
