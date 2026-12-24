package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.usecase.DocumentStore.HistoryLine;
import com.gft.tsbo.agenttools.doc.domain.Operations;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.document.Revisions;
import com.gft.tsbo.agenttools.common.domain.document.Scope;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code item add} and {@code item replace}: one item of a list of objects among a draft's own fields, addressed by its
 * position counted from 1, the number the body cites it by (Sources after create). There is no remove, so numbers
 * never shift: an item that goes is a hand edit, then {@code revise}.
 */
public final class Items {

    private final DocumentStore store;
    private final String author;
    private final String run;

    /** @param run the Run that writes, named in the History line, or {@code null} */
    public Items(DocumentStore store, String author, String run) {
        this.store = store;
        this.author = author;
        this.run = run;
    }

    /**
     * {@code {handle, id, type, title, status, revision, path, field, number}}: {@code item} appended to
     * {@code field}, its number the list's new length.
     *
     * @throws ToolException as {@link Lifecycle#revise}, and rejected (exit 5) for a field that is not a list of
     *                       objects among the type's own fields or an item that breaks the type's schema
     */
    public Map<String, Object> add(Scope scope, String idOrHandle, String field, long revision, Object item) {
        var stored = writable(scope, idOrHandle, field, revision, "item add");
        var items = items(stored, field);
        items.add(item);
        return write(stored, field, revision, items, items.size(), Operations.ITEM_ADD);
    }

    /**
     * As {@link #add}, the item at {@code number} replaced.
     *
     * @throws ToolException as {@link #add}, and rejected (exit 5) for a number the list does not have
     */
    public Map<String, Object> replace(Scope scope, String idOrHandle, String field, long number, long revision,
            Object item) {
        var stored = writable(scope, idOrHandle, field, revision, "item replace");
        var items = items(stored, field);
        if (number < 1 || number > items.size()) {
            throw new ToolException(Problem.rejected(handle(stored) + "'s " + field + " has "
                    + (items.isEmpty() ? "no items" : "the items 1 to " + items.size()) + ", not " + number
                    + ". Nothing was written."));
        }
        items.set((int) number - 1, item);
        return write(stored, field, revision, items, number, Operations.ITEM_REPLACE);
    }

    private Stored writable(Scope scope, String idOrHandle, String field, long revision, String command) {
        var stored = Writes.writable(store, scope, idOrHandle, command);
        Writes.requireOpenDraft(store.index(), stored, "changed");
        Revisions.require(stored.entry().handle(), stored.revision(), revision);
        var typeName = stored.entry().type();
        var type = store.types().type(typeName).orElseThrow();
        var schema = type.schema().properties().get(field);
        if (!objectList(schema) || store.types().isCommonField(field)) {
            var lists = type.schema().properties().entrySet().stream()
                    .filter(e -> objectList(e.getValue()) && !store.types().isCommonField(e.getKey()))
                    .map(Map.Entry::getKey).toList();
            throw new ToolException(Problem.rejected("'" + field + "' is not a list of objects of type '" + typeName
                    + "'; " + (lists.isEmpty() ? "it has none" : "it has " + lists) + ". Nothing was written."));
        }
        return stored;
    }

    /** A list whose items are objects: an item is a request body, which is always a JSON object. */
    private static boolean objectList(Schema schema) {
        return schema != null && schema.isArray() && schema.items() != null && schema.items().isObject();
    }

    private static List<Object> items(Stored stored, String field) {
        return stored.document().frontmatter().get(field) instanceof List<?> given
                ? new ArrayList<>(given) : new ArrayList<>();
    }

    private Map<String, Object> write(Stored stored, String field, long revision, List<Object> items, long number,
            String operation) {
        Stored written;
        try {
            written = store.update(handle(stored), revision, document -> {
                var fm = new LinkedHashMap<>(document.frontmatter());
                fm.put(field, items);
                return new Document(fm, document.body());
            }, new HistoryLine(author, run, operation, field + " item " + number));
        } catch (ToolException e) {
            if (!(e.problem().extensions().get("violations") instanceof List<?> violations)) {
                throw e;
            }
            throw new ToolException(Problem.rejected("The item breaks the rules of " + handle(stored) + "'s type: "
                    + Writes.joined(violations, "; ") + ". Nothing was written.").with("violations", violations));
        }
        var fm = written.document().frontmatter();
        var view = new LinkedHashMap<String, Object>();
        view.put("handle", handle(written));
        view.put("id", written.entry().id().toString());
        view.put("type", written.entry().type());
        view.put("title", fm.get("title"));
        view.put("status", fm.get("status"));
        view.put("revision", written.revision());
        view.put("path", written.entry().path());
        view.put("field", field);
        view.put("number", number);
        store.putStalePins(written, view);
        return view;
    }

    private static String handle(Stored stored) {
        return stored.entry().handle().toString();
    }
}
