package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Operations;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What {@code at-migrate preflight-pins} needs of the Task List (Reference-native Preflight Pins items 13 to 16): the
 * Tasks as stored, what the legacy stale check reads, the Task as the migration would write it with the new stale
 * check on it, and the one write per Task through the Task List's edit step (revision check, History line
 * {@code migrate}, {@link com.gft.tsbo.agenttools.task.domain.TaskStatus#settle}). The legacy reader, the mapping and
 * the guard are the migration's; this class decides nothing about the legacy field.
 */
public final class PinMigration {

    private final TaskListContext context;
    private final PreflightPins pins;

    PinMigration(TaskListContext context) {
        this.context = context;
        this.pins = new PreflightPins(context);
    }

    /**
     * A Task as stored.
     *
     * @param frontmatter its frontmatter as parsed
     * @param body        its body, the History included
     * @param text        its file as it is on disk
     */
    public record StoredTask(String id, String handle, long revision, String path, Map<String, Object> frontmatter,
                             String body, String text) {
    }

    /**
     * The Task as the migration's write would store it, before the store's own fields ({@code revision},
     * {@code updated}, {@code content-revision}) are raised.
     *
     * @param text  the file it would write
     * @param stale what the new stale check finds on it
     */
    public record Preview(Map<String, Object> frontmatter, String body, String text, List<String> stale) {
    }

    /** Every Task of the Task List, by Handle. */
    public List<StoredTask> tasks() {
        return context.entries().stream().filter(Entry::isTask)
                .sorted(Comparator.comparing(e -> e.handle().toString()))
                .map(e -> task(e.id())).toList();
    }

    /** The Task as stored now. */
    public StoredTask task(String id) {
        var stored = context.tasks().read(id);
        var path = context.workspace().root().resolve(stored.entry().path());
        return new StoredTask(stored.entry().id().toString(), stored.entry().handle().toString(), stored.revision(),
                stored.entry().path(), stored.document().frontmatter(), stored.document().body(),
                context.files().read(path).orElse(""));
    }

    /** The Task's rendered inputs, its stored ones when it no longer renders. */
    public List<Map<String, Object>> inputs(String id) {
        var stored = context.tasks().read(id).document();
        try {
            return context.render(stored.frontmatter(), stored.body(), context.order()).maps("inputs");
        } catch (RenderException e) {
            return Entry.maps(stored.frontmatter().get("inputs"));
        }
    }

    /** The Handles of the Documents and tickets (by their frontmatter) the glob matches. */
    public List<String> handlesMatching(String glob) {
        return context.handlesMatching(glob);
    }

    /** Each ref as its owner resolves it now. */
    public Map<String, Resolution> resolve(List<String> refs) {
        return context.tasks().references().resolve(refs);
    }

    /** The executable owning the ref's type; empty when unknown. */
    public String owner(String ref) {
        return context.tasks().types().typeOf(ref).map(DocumentType::owner).orElse("");
    }

    /** The Detail tickets naming the Task, in any status. */
    public List<String> details(String task) {
        return context.tickets().details(task);
    }

    /** A ticket's body, its History included. */
    public String ticketBody(String ticket) {
        return context.tickets().body(ticket);
    }

    /**
     * The Task as the migration would write it, and what the new stale check finds on that.
     *
     * @param refs       the Task's refs as written
     * @param validation the Preflight Validation Record, {@code null} for none
     * @param message    the History message
     */
    public Preview preview(String id, List<Object> refs, Map<String, Object> validation, String message) {
        var e = context.entry(id);
        var stored = context.tasks().read(id);
        var edited = context.edited(e, Operations.MIGRATE, List.of(), message, edit(refs, validation), null, false)
                .apply(stored.document());
        var written = context.tasks().asWritten(new Stored(stored.entry(), edited)).document();
        var index = stored.entry();
        var shown = new Entry(new DocumentIndex.Entry(index.id(), index.handle(), index.type(), index.path(),
                written.frontmatter(), index.size(), index.modified(), index.written()));
        return new Preview(written.frontmatter(), written.body(), context.codec().format(written),
                pins.stale(shown));
    }

    /**
     * Writes the Task under its revision check; returns the revision written.
     *
     * @see #preview
     */
    public long write(String id, long revision, List<Object> refs, Map<String, Object> validation, String message) {
        var e = context.entry(id);
        context.change(e, revision, Operations.MIGRATE, message, edit(refs, validation), null, false);
        return context.tasks().read(id).revision();
    }

    /** What the new stale check finds on the Task as stored. */
    public List<String> stale(String id) {
        return pins.stale(context.entry(id));
    }

    /** Rebuilds the Task List's index from the files. */
    public void reindex() {
        context.tasks().reindex();
    }

    private static Consumer<Map<String, Object>> edit(List<Object> refs, Map<String, Object> validation) {
        return fm -> {
            fm.put("refs", refs);
            fm.remove(Preflight.PIN);
            if (validation != null) {
                fm.put(Preflight.VALIDATION, validation);
            }
        };
    }
}
