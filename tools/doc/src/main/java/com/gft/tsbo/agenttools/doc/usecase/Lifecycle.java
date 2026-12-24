package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.HistoryLine;
import com.gft.tsbo.agenttools.doc.domain.Operations;
import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue.Severity;
import com.gft.tsbo.agenttools.common.domain.document.Revisions;
import com.gft.tsbo.agenttools.common.domain.document.Scope;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * The lifecycle of a Document written by an Executable of the doc Tool, each only for its own types (Document
 * lifecycle details; Supersede chains and the written state): {@code revise}, {@code submit}, {@code approve},
 * {@code rework} and {@code supersede}. Each names the revision it expects and folds pending hand edits in; a hand
 * edit of a Tool field refuses it.
 */
public final class Lifecycle {

    /** Fields a successor does not copy from its predecessor: the Tool sets them anew. */
    private static final Set<String> NOT_COPIED = Set.of("title", "updated", "run", "refs", "evidence");

    private final DocumentStore store;
    private final Checks checks;
    private final Path documents;
    private final String author;
    private final String run;
    private final Clock clock;

    /**
     * @param documents the store's root, {@code <ws>/docs}; a successor goes to {@code <documents>/<type>/}
     * @param author    who the transitions and a successor record
     * @param run       the Run that writes, named in the History lines, or {@code null}
     */
    public Lifecycle(DocumentStore store, Checks checks, Path documents, String author, String run, Clock clock) {
        this.store = store;
        this.checks = checks;
        this.documents = documents;
        this.author = author;
        this.run = run;
        this.clock = clock;
    }

    /**
     * {@code {handle, id, type, status, revision, path, changed}}: records the hand edits of a draft as a new
     * revision; without one nothing changes. After a reindex the Tool cannot tell and writes.
     *
     * @throws ToolException usage (exit 2) for another Executable's type, conflict (exit 4) on a stale revision,
     *                       rejected (exit 5) for a frozen Document, a hand edit of a Tool field or broken rules
     */
    public Map<String, Object> revise(Scope scope, String idOrHandle, long revision) {
        var stored = Writes.writable(store, scope, idOrHandle, "revise");
        Writes.requireOpenDraft(store.index(), stored, "revised");
        Revisions.require(stored.entry().handle(), stored.revision(), revision);
        if (store.handEdit(stored).filter(edit -> !edit.edited()).isPresent()) {
            return view(stored, "changed", false);
        }
        return view(store.update(handle(stored), revision, document -> document,
                line(Operations.REVISE, "revised")), "changed", true);
    }

    /**
     * {@code {handle, id, type, status, revision, path}}: draft to review, recorded in {@code submitted}.
     *
     * @throws ToolException as {@link #revise}, and rejected (exit 5) on the errors {@code lint} reports
     */
    public Map<String, Object> submit(Scope scope, String idOrHandle, long revision) {
        var stored = Writes.writable(store, scope, idOrHandle, "submit");
        Writes.requireStatus(stored, "submit", "draft");
        Revisions.require(stored.entry().handle(), stored.revision(), revision);
        requireClean(stored, "submitted");
        return view(store.update(handle(stored), revision, transition("review", "submitted", revision + 1),
                line(Operations.SUBMIT, "submitted")));
    }

    /**
     * {@code {handle, id, type, status, revision, path, superseded}}: draft or review to approved, recorded in
     * {@code approved}. Every Document behind it in its {@code supersedes} chain that is not superseded yet becomes
     * {@code superseded}, naming its direct successor; {@code superseded} lists their Handles.
     *
     * @throws ToolException as {@link #submit}, and rejected (exit 5) for a hand edit of a Tool field in a
     *                       predecessor; nothing is written then
     */
    public Map<String, Object> approve(Scope scope, String idOrHandle, long revision) {
        var stored = Writes.writable(store, scope, idOrHandle, "approve");
        Writes.requireStatus(stored, "approve", "draft", "review");
        Revisions.require(stored.entry().handle(), stored.revision(), revision);
        var flips = flips(stored);
        for (var flip : flips) {
            Writes.refuseToolFieldEdits(store, flip.predecessor(), ", which " + handle(stored) + " supersedes,");
        }
        requireClean(stored, "approved");
        var approved = store.update(handle(stored), revision, transition("approved", "approved", revision + 1),
                line(Operations.APPROVE, "approved"));
        var superseded = new ArrayList<String>();
        for (var flip : flips) {
            var predecessor = flip.predecessor();
            long next = predecessor.revision() + 1;
            store.update(handle(predecessor), predecessor.revision(), document -> {
                var fm = new LinkedHashMap<>(document.frontmatter());
                var record = record(next);
                record.put("successor", flip.successor().id().toString());
                fm.put("status", "superseded");
                fm.put("superseded", record);
                return new Document(fm, document.body());
            }, line(Operations.SUPERSEDED, "superseded by " + handle(stored)));
            superseded.add(handle(predecessor));
        }
        return view(approved, "superseded", superseded);
    }

    /**
     * {@code {handle, id, type, status, revision, path}}: review back to draft, recorded in {@code reworked}.
     *
     * @throws ToolException as {@link #revise}
     */
    public Map<String, Object> rework(Scope scope, String idOrHandle, long revision) {
        var stored = Writes.writable(store, scope, idOrHandle, "rework");
        Writes.requireStatus(stored, "rework", "review");
        Revisions.require(stored.entry().handle(), stored.revision(), revision);
        return view(store.update(handle(stored), revision, transition("draft", "reworked", revision + 1),
                line(Operations.REWORK, "reworked")));
    }

    /**
     * {@code {handle, id, type, status, revision, path, supersedes}}: a new draft under a new Handle that copies
     * title, refs, evidence, the type's own fields and the body, plus a {@code supersedes} ref to the Document,
     * which stays as it is until the new one is approved. {@code supersedes} is the Document's Handle.
     *
     * @throws ToolException as {@link #revise}, and rejected (exit 5) for a superseded Document, one that has an
     *                       open successor already, or a copy that breaks the rules, e.g. an Evidence Anchor whose
     *                       hash no longer matches
     */
    public Map<String, Object> supersede(Scope scope, String idOrHandle, long revision) {
        var stored = Writes.writable(store, scope, idOrHandle, "supersede");
        Writes.requireStatus(stored, "supersede", "draft", "review", "approved");
        Revisions.require(stored.entry().handle(), stored.revision(), revision);
        var open = Writes.openSuccessor(store.index(), stored.entry());
        if (open.isPresent()) {
            throw new ToolException(Problem.rejected(handle(stored) + " already has the open successor "
                    + open.get().handle() + "; approve or supersede that one instead."));
        }
        var fm = stored.document().frontmatter();
        var refs = new ArrayList<Map<String, Object>>();
        if (fm.get("refs") instanceof List<?> given) {
            for (var raw : given) {
                if (raw instanceof Map<?, ?> ref && !"supersedes".equals(ref.get("rel"))) {
                    var copy = new LinkedHashMap<String, Object>();
                    ref.forEach((k, v) -> copy.put(String.valueOf(k), v));
                    refs.add(copy);
                }
            }
        }
        var supersedes = new LinkedHashMap<String, Object>();
        supersedes.put("id", stored.entry().id().toString());
        supersedes.put("rel", "supersedes");
        refs.add(supersedes);
        var fields = new LinkedHashMap<String, Object>();
        fm.forEach((key, value) -> {
            if (!DocumentPolicy.TOOL_FIELDS.contains(key) && !NOT_COPIED.contains(key)) {
                fields.put(key, value);
            }
        });
        if (fm.get("evidence") != null) {
            fields.put("evidence", fm.get("evidence"));
        }
        var type = stored.entry().type();
        Stored created;
        try {
            created = store.createKeepingPins(new NewDocument(type, String.valueOf(fm.get("title")), "draft", author,
                    null, refs, fields, Writes.created(History.description(stored.document().body()), clock, author, run,
                            Operations.SUPERSEDE, "created as the successor of " + handle(stored)),
                    documents.resolve(type)));
        } catch (ToolException e) {
            if (!(e.problem().extensions().get("violations") instanceof List<?> violations)) {
                throw e;
            }
            throw new ToolException(Problem.rejected("The successor of " + handle(stored) + " breaks the rules of "
                    + "its type: " + Writes.joined(violations, "; ") + ". Nothing was written.").with("violations", violations));
        }
        return view(created, "supersedes", handle(stored));
    }

    /** A predecessor to flip and the Document directly after it in the chain. */
    private record Flip(Stored predecessor, Entry successor) {
    }

    /** The Documents behind {@code stored} in its chain that are not superseded yet, nearest first. */
    private List<Flip> flips(Stored stored) {
        var index = store.index();
        var flips = new ArrayList<Flip>();
        var seen = new HashSet<Object>();
        var queue = new ArrayDeque<Entry>();
        queue.add(stored.entry());
        seen.add(stored.entry().id());
        while (!queue.isEmpty()) {
            var successor = queue.poll();
            for (var predecessor : Writes.predecessors(index, successor)) {
                if (seen.add(predecessor.id()) && !"superseded".equals(predecessor.frontmatter().get("status"))) {
                    flips.add(new Flip(store.read(predecessor.id().toString()), successor));
                    queue.add(predecessor);
                }
            }
        }
        return flips;
    }

    /**
     * @throws ToolException rejected (exit 5) with the errors {@code lint} reports for the Document as the write
     *                       stores it, so a hand edit the write folds in or a hash it fills is no error
     */
    private void requireClean(Stored stored, String done) {
        var errors = checks.issues(store.asWritten(stored), store.index()).stream().filter(i -> i.severity() == Severity.ERROR)
                .map(DocumentIssue::message).toList();
        if (!errors.isEmpty()) {
            throw new ToolException(Problem.rejected(handle(stored) + " cannot be " + done + "; lint reports: "
                    + Writes.joined(errors, "; ") + ". Nothing was written.").with("issues", errors));
        }
    }

    /** The History line of a write by this Run. */
    private HistoryLine line(String operation, String text) {
        return new HistoryLine(author, run, operation, text);
    }

    private UnaryOperator<Document> transition(String status, String field, long revision) {
        return document -> {
            var fm = new LinkedHashMap<>(document.frontmatter());
            fm.put("status", status);
            fm.put(field, record(revision));
            return new Document(fm, document.body());
        };
    }

    /** A transition field: {@code {by, at, revision}}. */
    private LinkedHashMap<String, Object> record(long revision) {
        var record = new LinkedHashMap<String, Object>();
        record.put("by", author);
        record.put("at", Timestamps.format(clock.instant()));
        record.put("revision", revision);
        return record;
    }

    private static String handle(Stored stored) {
        return stored.entry().handle().toString();
    }

    /** The response of a write, with {@code stale-pins} when the Document has one. */
    private Map<String, Object> view(Stored stored) {
        var fm = stored.document().frontmatter();
        var view = new LinkedHashMap<String, Object>();
        view.put("handle", handle(stored));
        view.put("id", stored.entry().id().toString());
        view.put("type", stored.entry().type());
        view.put("status", fm.get("status"));
        view.put("revision", stored.revision());
        view.put("path", stored.entry().path());
        store.putStalePins(stored, view);
        return view;
    }

    private Map<String, Object> view(Stored stored, String key, Object value) {
        var view = view(stored);
        view.put(key, value);
        return view;
    }
}
