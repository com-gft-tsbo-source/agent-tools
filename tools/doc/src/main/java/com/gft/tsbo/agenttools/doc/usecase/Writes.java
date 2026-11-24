package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.doc.domain.Scope;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What every write of the doc Tool checks before it changes a Document (Document lifecycle details; Supersede
 * chains and the written state), and the {@code supersedes} chains it follows.
 */
final class Writes {

    private Writes() {
    }

    /** The messages joined by {@code separator}, each without its closing period, so that a sentence can follow. */
    static String joined(Collection<?> messages, String separator) {
        return messages.stream().map(String::valueOf)
                .map(m -> m.endsWith(".") ? m.substring(0, m.length() - 1) : m)
                .collect(Collectors.joining(separator));
    }

    /**
     * Adds {@code stale-pins: [{ref, pinned, current}]} to a write's response when the written Document has a pin
     * whose target moved since (Detailing pins in common); a stale pin does not stop the write.
     */
    static void putStalePins(DocumentStore store, Stored written, Map<String, Object> response) {
        var stale = store.stalePins(written);
        if (!stale.isEmpty()) {
            response.put("stale-pins", stale.stream().map(Pins.Stale::toTree).toList());
        }
    }

    /**
     * The Document, refreshed, when {@code scope} writes its type and its Tool fields are as the Tool wrote them.
     *
     * @throws ToolException not found (exit 3), usage (exit 2) for a type the scope does not cover, rejected
     *                       (exit 5) for a hand edit of a Tool field
     */
    /** The executable owning a type of the registry ({@code x-owner}). */
    static String owner(DocumentStore store, String type) {
        return store.types().owner(type).orElse(Scope.DOC.executable());
    }

    static Stored writable(DocumentStore store, Scope scope, String idOrHandle, String command) {
        var stored = store.read(idOrHandle);
        var handle = stored.entry().handle().toString();
        var type = stored.entry().type();
        if (!scope.covers(type, owner(store, type))) {
            throw ToolException.usage(scope.refusal(handle, type, owner(store, type), command));
        }
        refuseToolFieldEdits(store, stored, "");
        return stored;
    }

    /**
     * @param context what the refusal adds after the Handle, e.g. a predecessor's role
     * @throws ToolException rejected (exit 5) naming each Tool field whose value differs from the recorded one
     */
    static void refuseToolFieldEdits(DocumentStore store, Stored stored, String context) {
        var edit = store.handEdit(stored);
        if (edit.isEmpty() || edit.get().toolFields().isEmpty()) {
            return;
        }
        var fields = new ArrayList<Object>();
        edit.get().toolFields().forEach((field, recorded) -> {
            var view = new LinkedHashMap<String, Object>();
            view.put("field", field);
            view.put("recorded", recorded);
            view.put("found", stored.document().frontmatter().get(field));
            fields.add(view);
        });
        throw new ToolException(Problem.rejected(stored.entry().handle() + context + " has hand edits of Tool fields: "
                + describe(edit.get().toolFields()) + ". Only the Tool changes them; restore them in the file. "
                + "Nothing was written.").with("fields", fields));
    }

    /** {@code status (recorded 'draft')}, comma-separated. */
    static String describe(Map<String, Object> toolFields) {
        var parts = new ArrayList<String>();
        toolFields.forEach((field, recorded) -> parts.add(field + " (recorded '" + recorded + "')"));
        return String.join(", ", parts);
    }

    /** @throws ToolException rejected (exit 5) when the Document's status is none of {@code from} */
    static void requireStatus(Stored stored, String command, String... from) {
        var status = String.valueOf(stored.document().frontmatter().get("status"));
        if (!List.of(from).contains(status)) {
            throw new ToolException(Problem.rejected(stored.entry().handle() + " is " + status + "; " + command
                    + " starts from " + String.join(" or ", from) + "."));
        }
    }

    /**
     * @param done e.g. {@code revised}
     * @throws ToolException rejected (exit 5) for a frozen Document: no draft, or one with an open successor
     */
    static void requireOpenDraft(DocumentIndex index, Stored stored, String done) {
        var handle = stored.entry().handle();
        var status = stored.document().frontmatter().get("status");
        if (!"draft".equals(status)) {
            throw new ToolException(Problem.rejected(handle + " is " + status + "; only a draft is " + done
                    + ". A frozen Document stays as it is: rework it from review, or supersede it."));
        }
        var open = openSuccessor(index, stored.entry());
        if (open.isPresent()) {
            throw new ToolException(Problem.rejected(handle + " has the open successor " + open.get().handle()
                    + " and stays as it is until that is approved."));
        }
    }

    /** The first {@code draft} or {@code review} Document after {@code entry} in its {@code supersedes} chain. */
    static Optional<Entry> openSuccessor(DocumentIndex index, Entry entry) {
        return openSuccessor(index, entry, new HashSet<>());
    }

    private static Optional<Entry> openSuccessor(DocumentIndex index, Entry entry, Set<Object> seen) {
        for (var successor : successors(index, entry)) {
            if (!seen.add(successor.id())) {
                continue;
            }
            if (List.of("draft", "review").contains(successor.frontmatter().get("status"))) {
                return Optional.of(successor);
            }
            var later = openSuccessor(index, successor, seen);
            if (later.isPresent()) {
                return later;
            }
        }
        return Optional.empty();
    }

    /** The Documents with a {@code supersedes} ref to {@code entry}. */
    static List<Entry> successors(DocumentIndex index, Entry entry) {
        return index.entries().stream().filter(e -> supersedes(e).stream()
                .anyMatch(id -> id.equals(entry.id().toString()) || id.equals(entry.handle().toString()))).toList();
    }

    /** The Documents {@code entry} supersedes, as far as the index knows them. */
    static List<Entry> predecessors(DocumentIndex index, Entry entry) {
        return supersedes(entry).stream().flatMap(id -> index.find(id).stream()).toList();
    }

    private static List<String> supersedes(Entry entry) {
        var out = new ArrayList<String>();
        if (entry.frontmatter().get("refs") instanceof List<?> refs) {
            for (var raw : refs) {
                if (raw instanceof Map<?, ?> ref && "supersedes".equals(ref.get("rel"))
                        && ref.get("id") instanceof String id) {
                    out.add(id);
                }
            }
        }
        return out;
    }
}
