package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.History;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.port.Shell;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.Rendered;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * What the parts of the {@link TaskList} share: the stores, the settings, entry lookup, rendering and the
 * edit-with-History step.
 */
record TaskListContext(Workspace workspace, DocumentStore tasks, DocumentStore documents, TextFiles files,
                       Clock clock, TaskList.Settings settings, TemplateSearchPath searchPath, DocumentCodec codec,
                       JsonCodec json, Shell shell) {

    List<Entry> entries() {
        return tasks.index().entries().stream().map(Entry::new).toList();
    }

    PlannedOrder order() {
        return new PlannedOrder(entries());
    }

    Map<String, Entry> byIdOrHandle(List<Entry> entries) {
        var map = new HashMap<String, Entry>();
        entries.forEach(e -> {
            map.put(e.id(), e);
            map.put(e.handle().toString(), e);
        });
        return map;
    }

    Entry entry(String ref) {
        return tasks.index().find(ref).map(Entry::new)
                .orElseThrow(() -> new ToolException(Problem.notFound("No Task or Group " + ref + ".")));
    }

    Entry task(String ref) {
        var entry = entry(ref);
        if (!entry.isTask()) {
            throw new ToolException(Problem.usage(ref + " is a " + entry.index().type() + ", not a Task."));
        }
        return entry;
    }

    /** A Set's item snapshots {@code <file>.items.<n>.jsonl}, next to its file. */
    List<Path> snapshots(Entry set) {
        var base = workspace.root().resolve(set.index().path());
        String prefix = base.getFileName().toString().replaceFirst("\\.md$", "") + ".items.";
        return files.list(base.getParent()).stream()
                .filter(p -> p.getFileName().toString().startsWith(prefix)).toList();
    }

    Entry group(String ref) {
        var byKey = order().group(ref);
        if (byKey.isPresent()) {
            return byKey.get();
        }
        var entry = entry(ref);
        if (!entry.isGroup()) {
            throw new ToolException(Problem.usage(ref + " is a " + entry.index().type() + ", not a Group."));
        }
        return entry;
    }

    String now() {
        return clock.instant().toString();
    }

    RenderTask renderer() {
        Map<String, Object> briefVars = documents.index().entries().stream()
                .filter(e -> "brief".equals(e.type()) && "approved".equals(e.frontmatter().get("status")))
                .reduce((a, b) -> b)
                .map(e -> Entry.map(e.frontmatter().get("vars")))
                .orElse(Map.of());
        return new RenderTask(settings.configVars(), briefVars);
    }

    Rendered render(Map<String, Object> fm, String body, PlannedOrder order) {
        var group = order.group(fm.get("group") == null ? Entry.DEFAULT_GROUP : String.valueOf(fm.get("group")));
        return renderer().render(fm, body, group.orElse(null), this::inputData);
    }

    /** Renders, turning a failure into a usage error. */
    Rendered testRender(Map<String, Object> fm, String body, PlannedOrder order) {
        try {
            return render(fm, body, order);
        } catch (RenderException e) {
            throw ToolException.usage("The Task does not render: " + e.getMessage());
        }
    }

    /** {@code inputs.<name>} for the body: the input Document (title, status, path, body) or the matched files. */
    Map<String, Object> inputData(List<Map<String, Object>> inputs) {
        var data = new LinkedHashMap<String, Object>();
        for (int i = 0; i < inputs.size(); i++) {
            var input = inputs.get(i);
            String name = input.get("name") instanceof String n ? n : "input" + (i + 1);
            var item = new LinkedHashMap<String, Object>();
            if (input.get("from") instanceof String from) {
                var loop = tasks.index().find(from).map(Entry::new);
                item.put("from", from);
                item.put("documents", loop.map(l -> outputsOf(l, order())).orElse(List.of()));
            } else if (input.get("glob") instanceof String glob) {
                item.put("glob", glob);
                item.put("files", files.glob(workspace.root(), glob).stream().map(workspace::relativize).toList());
            } else if (input.get("id") instanceof String id) {
                var doc = documents.index().find(id);
                item.put("id", doc.map(e -> e.id().toString()).orElse(id));
                item.put("handle", doc.map(e -> e.handle().toString()).orElse(id));
                item.put("title", doc.map(e -> e.frontmatter().get("title")).orElse(""));
                item.put("status", doc.map(e -> e.frontmatter().get("status")).orElse(""));
                item.put("path", doc.map(DocumentIndex.Entry::path).orElse(""));
                item.put("body", doc.map(e -> documents.read(e.id().toString()).document().body()).orElse(""));
            }
            data.put(name, item);
        }
        return data;
    }

    /**
     * Changes a Task or Group with a revision check and a History line.
     *
     * @param description a new description (the History is kept), or {@code null}
     * @param testRender  render the result first; a failure is a usage error
     * @return the ID of the changed entry
     */
    String change(Entry e, long revision, String history, Consumer<Map<String, Object>> edit, String description,
            boolean testRender) {
        var stored = tasks.update(e.id(), revision, edited(e, history, edit, description, testRender));
        return stored.entry().id().toString();
    }

    /**
     * The Documents the instances of a Loop produced (deriving from an instance), nested Loops included, as
     * {@code {id, handle, type, title, status, path}}; in Planned Order of the instances.
     */
    List<Map<String, Object>> outputsOf(Entry loop, PlannedOrder order) {
        var out = new ArrayList<Map<String, Object>>();
        for (var instance : order.instancesOf(loop)) {
            if (instance.state() == TaskState.CANCELLED) {
                continue; // a redo replaced it
            }
            if (instance.isLoop()) {
                out.addAll(outputsOf(instance, order));
                continue;
            }
            for (var doc : documents.index().entries()) {
                if (new Entry(doc).derivesFrom(instance)) {
                    var item = new LinkedHashMap<String, Object>();
                    item.put("id", doc.id().toString());
                    item.put("handle", doc.handle().toString());
                    item.put("type", doc.type());
                    item.put("title", doc.frontmatter().get("title"));
                    item.put("status", doc.frontmatter().get("status"));
                    item.put("path", doc.path());
                    out.add(item);
                }
            }
        }
        return out;
    }

    /** {@code blockers} plus a new one with the next local id ({@code B1}, {@code B2}, …). */
    List<Map<String, Object>> withBlocker(List<Map<String, Object>> blockers, String raisedBy, String question) {
        var list = new ArrayList<>(blockers);
        var blocker = new LinkedHashMap<String, Object>();
        blocker.put("id", "B" + (list.size() + 1));
        blocker.put("question", question);
        blocker.put("raised-by", raisedBy);
        blocker.put("raised", now());
        list.add(blocker);
        return list;
    }

    UnaryOperator<Document> edited(Entry e, String history, Consumer<Map<String, Object>> edit, String description,
            boolean testRender) {
        return doc -> {
            var fm = new LinkedHashMap<>(doc.frontmatter());
            edit.accept(fm);
            String body = doc.body();
            if (description != null) {
                body = History.withDescription(body, description);
            }
            if (testRender && e.isTask()) {
                testRender(fm, body, order());
            }
            String run = fm.get("run") instanceof String r ? r : null;
            return new Document(fm, History.append(body, now(), settings.author(), run, history));
        };
    }
}
