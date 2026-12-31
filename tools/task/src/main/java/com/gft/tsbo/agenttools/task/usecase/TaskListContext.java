package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.DocumentFormatException;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.History.Operation;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.Lease;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.task.domain.Dialogue;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Interaction;
import com.gft.tsbo.agenttools.task.domain.InteractionMode;
import com.gft.tsbo.agenttools.task.domain.ObservedInputs;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.TaskBody;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.domain.TaskStatus;
import com.gft.tsbo.agenttools.task.port.Documents;
import com.gft.tsbo.agenttools.task.port.Shell;
import com.gft.tsbo.agenttools.task.port.Tickets;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.Rendered;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * What the parts of the {@link TaskList} share: the stores, the settings, entry lookup, rendering and the
 * edit-with-History step.
 */
record TaskListContext(Workspace workspace, DocumentStore tasks, Documents documents, Tickets tickets,
                       TextFiles files, Clock clock, TaskList.Settings settings, TemplateSearchPath searchPath,
                       DocumentCodec codec, JsonCodec json, Shell shell) {

    /** A Task is claimed as in-progress, with its start in {@code started}. */
    static final Lease LEASE = new Lease(new Lease.Fields(TaskState.IN_PROGRESS.text(), TaskState.OPEN.text(),
            "started"));

    /** The Lease of a claimed review, whose Task stays in-review (The loop of at-prompt-runner item 3). */
    private static final Lease REVIEW_LEASE = new Lease(new Lease.Fields(TaskState.IN_REVIEW.text(),
            TaskState.IN_REVIEW.text(), "started"));

    /** The Lease a Run holds, or would take, on the Task as it is: of its review while in review, else of a Stage. */
    static Lease leaseOf(Entry task) {
        return task.state() == TaskState.IN_REVIEW ? REVIEW_LEASE : LEASE;
    }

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
        return Timestamps.format(clock.instant());
    }

    /** The Interaction Mode that applies to a Task or Group; {@code null} for a Set or Loop, which has none. */
    Interaction interaction(Entry e, Map<String, Entry> byId, PlannedOrder order) {
        var config = settings.interactionMode();
        return e.isGroup() ? Interaction.ofGroup(e, config)
                : e.isTask() ? Interaction.ofTask(e, order, byId, config) : null;
    }

    /** Whether the human takes part in the next step of a Task, by the mode that applies now. */
    boolean withHuman(Entry task) {
        var entries = entries();
        return interaction(task, byIdOrHandle(entries), new PlannedOrder(entries)).human();
    }

    /**
     * Whether the next step of the Task is a review an Agent does: it is in review, no Quality check is pending on it,
     * and an Agent's approving Review Report is what its review needs next (Interaction Modes in the Tools items 11
     * and 14).
     */
    boolean agentReviews(Entry t, Map<String, Entry> byId, PlannedOrder order) {
        if (!t.isTask() || t.state() != TaskState.IN_REVIEW || t.pendingManualCheck()) {
            return false;
        }
        try {
            String review = review(t, byId, order);
            return review.equals("agent") || review.equals("agent+human") && t.string("agent-approval").isEmpty();
        } catch (RenderException e) {
            return false;
        }
    }

    /**
     * Who reviews the Task: without the human an Agent, whatever {@code review} stores (Interaction Modes in the Tools
     * item 7).
     */
    String review(Entry t, Map<String, Entry> byId, PlannedOrder order) {
        return interaction(t, byId, order).human() ? render(t.fm(), "", order).review() : "agent";
    }

    RenderTask renderer() {
        return new RenderTask(settings.configVars(), documents::briefVars);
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
                var doc = documents.find(id);
                item.put("id", doc.map(Documents.Item::id).orElse(id));
                item.put("handle", doc.map(Documents.Item::handle).orElse(id));
                item.put("title", doc.map(Documents.Item::title).orElse(""));
                item.put("status", doc.map(Documents.Item::status).orElse(""));
                item.put("path", doc.map(Documents.Item::path).orElse(""));
                item.put("body", doc.map(d -> documents.read(d.id()).body()).orElse(""));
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
    String change(Entry e, long revision, Operation operation, String history, Consumer<Map<String, Object>> edit,
            String description, boolean testRender) {
        return change(e, revision, operation, List.of(), history, edit, description, testRender);
    }

    /** @param fields the keys the change sets, named in its History line */
    String change(Entry e, long revision, Operation operation, List<String> fields, String history,
            Consumer<Map<String, Object>> edit, String description, boolean testRender) {
        var stored = tasks.update(e.id(), revision, edited(e, operation, fields, history, edit, description,
                testRender));
        return stored.entry().id().toString();
    }

    /** A transition that also changes the body above the History, e.g. the Dialogue section. */
    String change(Entry e, long revision, Operation operation, String history, Consumer<Map<String, Object>> edit,
            UnaryOperator<String> body) {
        var stored = tasks.update(e.id(), revision, edited(e, operation, List.of(), history, edit, null, false,
                body));
        return stored.entry().id().toString();
    }

    /**
     * A change that takes a Task out of {@code awaiting-human} without {@code resume} ({@code cancel}, {@code redo}):
     * its open Dialogue entry stays as a record, abandoned with the History message, which says so (Drafts and
     * Consult Levels item 15). Any other entry changes as {@link #change(Entry, long, Operation, String, Consumer,
     * String, boolean)} does.
     */
    String leaving(Entry e, long revision, Operation operation, String history, Consumer<Map<String, Object>> edit) {
        var open = e.state() == TaskState.AWAITING_HUMAN ? Dialogue.open(tasks.read(e.id()).document().body())
                : Optional.<Dialogue.Item>empty();
        if (open.isEmpty()) {
            return change(e, revision, operation, history, edit, null, false);
        }
        return change(e, revision, operation, history + "; Dialogue " + open.get().name() + " abandoned", edit,
                body -> Dialogue.abandoned(body, history));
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
            for (var doc : documents.derivingFrom(instance.id(), instance.handle().toString())) {
                var item = new LinkedHashMap<String, Object>();
                item.put("id", doc.id());
                item.put("handle", doc.handle());
                item.put("type", doc.type());
                item.put("title", doc.title());
                item.put("status", doc.status());
                item.put("path", doc.path());
                out.add(item);
            }
        }
        return out;
    }

    /**
     * The Handles of the Markdown files a glob matches whose frontmatter carries {@code id}, {@code handle} and
     * {@code type}; which of them are Documents or tickets the resolution tells.
     */
    List<String> handlesMatching(String glob) {
        var handles = new ArrayList<String>();
        for (var path : files.glob(workspace.root(), glob)) {
            if (!path.getFileName().toString().endsWith(".md")) {
                continue;
            }
            Map<String, Object> fm;
            try {
                fm = codec.parse(files.read(path).orElse("")).frontmatter();
            } catch (DocumentFormatException e) {
                continue;
            }
            if (fm.get("id") != null && fm.get("type") != null && fm.get("handle") instanceof String handle) {
                handles.add(handle);
            }
        }
        return handles;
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

    /**
     * Writes a status that has no Stage: through {@link TaskStatus} for a Task, the status alone for a Set or Loop,
     * which never gets a {@code stage}.
     */
    static void put(Entry e, Map<String, Object> fm, TaskStatus status) {
        if (e.isTask()) {
            status.write(fm);
        } else {
            fm.put("status", status.status().text());
        }
    }

    /**
     * The edit of a Task or Group with its History line. A Task's frontmatter passes {@link TaskStatus#settle} last,
     * in the same write: it gives a claim or release of the Lease its Stage and repairs a file off the rule (Task
     * status and Stage as one value items 1 and 3).
     */
    UnaryOperator<Document> edited(Entry e, Operation operation, List<String> fields, String history,
            Consumer<Map<String, Object>> edit, String description, boolean testRender) {
        return edited(e, operation, fields, history, edit, description, testRender, UnaryOperator.identity());
    }

    /**
     * @param description a new description, written above the Clarifications, the Dialogue and the History, which are
     *                    kept; or {@code null}
     * @param bodyEdit    a change of the body before its History line is appended
     */
    UnaryOperator<Document> edited(Entry e, Operation operation, List<String> fields, String history,
            Consumer<Map<String, Object>> edit, String description, boolean testRender,
            UnaryOperator<String> bodyEdit) {
        return doc -> {
            var fm = new LinkedHashMap<>(doc.frontmatter());
            edit.accept(fm);
            if (e.isTask()) {
                TaskStatus.settle(doc.frontmatter(), fm);
                if (!TaskState.IN_PROGRESS.text().equals(fm.get("status"))) {
                    fm.remove(InteractionMode.RUN_FIELD); // the Run ended, in whatever way
                    fm.remove(ObservedInputs.FIELD);
                }
            }
            String body = bodyEdit.apply(doc.body());
            if (description != null) {
                body = TaskBody.withDescription(body, description);
            }
            if (testRender && e.isTask()) {
                testRender(fm, body, order());
            }
            // A transition that ends a Run removes run; its line still names that Run.
            String run = fm.get("run") instanceof String r ? r
                    : doc.frontmatter().get("run") instanceof String ended ? ended : null;
            String from = doc.frontmatter().get("status") instanceof String s ? s : null;
            String to = fm.get("status") instanceof String s ? s : null;
            long revision = ((Number) doc.frontmatter().get("revision")).longValue() + 1; // what the store writes
            return new Document(fm, History.append(body, now(), revision, settings.author(), run, from, to,
                    operation, fields, history));
        };
    }
}
