package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.doc.domain.RefArgument;
import com.gft.tsbo.agenttools.doc.domain.Scope;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Writing drafts by an Executable of the doc Tool, each only for the types it covers (Spec/ADR tool and document store):
 * {@code create} and {@code reanchor} (Extensible frontmatter and references). A draft edit raises
 * {@code revision} and folds in pending hand edits.
 */
public final class Drafts {

    /** What {@code create} takes: {@code ref} as {@code <rel>=<Handle>[:<name>]}, {@code refs} as entries. */
    public record NewDraft(String type, String title, List<String> ref, List<Map<String, Object>> refs,
                           List<Object> evidence, Map<String, Object> fields) {

        public NewDraft {
            ref = ref == null ? List.of() : List.copyOf(ref);
            refs = refs == null ? List.of() : List.copyOf(refs);
            evidence = evidence == null ? List.of() : List.copyOf(evidence);
            fields = fields == null ? Map.of() : Map.copyOf(fields);
        }
    }

    /** Fields every Document has; the Tool sets them, or {@code create} takes them in their own arguments. */
    private static final Set<String> RESERVED = Set.of("id", "handle", "type", "title", "status", "revision",
            "created", "updated", "author", "run", "refs", "evidence");

    private final DocumentStore store;
    private final TextFiles files;
    private final Path documents;
    private final List<Path> skeletons;
    private final String author;

    /**
     * @param documents the store's root, {@code <ws>/docs}; a type's Documents go to {@code <documents>/<type>/}
     * @param skeletons where body skeletons {@code <type>.body.md} are looked up, first match wins: the
     *                  Workspace's types, then the built-in ones
     * @param author    who {@code create} records as the author
     */
    public Drafts(DocumentStore store, TextFiles files, Path documents, List<Path> skeletons, String author) {
        this.store = store;
        this.files = files;
        this.documents = documents;
        this.skeletons = List.copyOf(skeletons);
        this.author = author;
    }

    /**
     * {@code {handle, id, type, title, status, revision, path}}: writes a draft with its body skeleton, the title
     * filled in. Refs given by Handle are stored as Document IDs where the store knows them.
     *
     * @throws ToolException usage (exit 2) for an unknown type, a type the scope does not cover, a malformed
     *                       {@code ref} or a field the Tool sets; rejected (exit 5) for a ref to a Document that is
     *                       not in the store or a break of the type's rules; nothing is written then
     */
    public Map<String, Object> create(Scope scope, NewDraft draft) {
        var types = store.types();
        var type = types.type(draft.type()).orElseThrow(() -> ToolException.usage("Unknown Document Type '"
                + draft.type() + "'; known are " + new TreeSet<>(types.types().stream().map(DocumentType::name)
                        .toList()) + "."));
        if (!scope.covers(type.name(), type.owner())) {
            throw ToolException.usage(scope.refusal(type.name(), type.owner(), "create"));
        }
        var reserved = new TreeSet<>(draft.fields().keySet());
        reserved.retainAll(RESERVED);
        if (!reserved.isEmpty()) {
            throw ToolException.usage("The Tool sets " + reserved + " itself; give the title, refs and evidence "
                    + "in their own arguments.");
        }
        var refs = new ArrayList<Map<String, Object>>();
        draft.refs().forEach(ref -> refs.add(Pins.split(ref)));
        for (var text : draft.ref()) {
            try {
                refs.add(RefArgument.parse(text).toRef());
            } catch (IllegalArgumentException e) {
                throw ToolException.usage("--ref " + e.getMessage());
            }
        }
        var ids = refs.stream().map(r -> String.valueOf(r.get("id"))).toList();
        var answers = store.references().resolve(ids);
        var missing = new ArrayList<String>();
        for (var id : ids) {
            var target = types.typeOf(id);
            if (target.isEmpty()) {
                missing.add(id + " is no Handle or Document ID of a known type");
            } else if (answers.get(id).isMissing()) {
                missing.add(id + " is no Document in " + (Scope.stored(target.get().owner()) ? "the store"
                        : target.get().owner() + "'s store"));
            }
        }
        if (!missing.isEmpty()) {
            throw new ToolException(Problem.rejected("The refs do not resolve: " + String.join("; ", missing)
                    + ". Nothing was written.").with("violations", missing));
        }
        var fields = new LinkedHashMap<>(draft.fields());
        if (!draft.evidence().isEmpty()) {
            fields.put("evidence", draft.evidence());
        }
        DocumentStore.Stored created;
        try {
            created = store.create(new NewDocument(type.name(), draft.title(), "draft", author, null, refs, fields,
                    skeleton(skeletonName(type.name(), fields)).replace("{{.title}}", draft.title()),
                    documents.resolve(type.name())));
        } catch (ToolException e) {
            if (!(e.problem().extensions().get("violations") instanceof List<?> violations)) {
                throw e;
            }
            throw new ToolException(Problem.rejected("The new " + type.name() + " breaks the rules of its type: "
                    + Writes.joined(violations, "; ") + ". Nothing was written; at-doc schema " + type.name()
                    + " shows its fields.").with("violations", violations));
        }
        var fm = created.document().frontmatter();
        var result = new LinkedHashMap<String, Object>();
        result.put("handle", created.entry().handle().toString());
        result.put("id", created.entry().id().toString());
        result.put("type", type.name());
        result.put("title", draft.title());
        result.put("status", fm.get("status"));
        result.put("revision", created.revision());
        result.put("path", created.entry().path());
        Writes.putStalePins(store, created, result);
        return result;
    }

    /**
     * The name of the skeleton a new Document starts from: its type's, but an approving Review Report's own
     * ({@code review-report.approved}), whose sections are already answered (Fixing the P2 review findings).
     */
    private static String skeletonName(String type, Map<String, Object> fields) {
        return Reviews.TYPE.equals(type) && "approved".equals(fields.get("verdict")) ? type + ".approved" : type;
    }

    /** The named body skeleton, Workspace first, or empty when there is none. */
    private String skeleton(String name) {
        for (var dir : skeletons) {
            var text = files.read(dir.resolve(name + ".body.md"));
            if (text.isPresent()) {
                return text.get();
            }
        }
        return "";
    }

    /**
     * {@code {handle, path, revision, anchors: [{name, path, lines, hash, changed}]}}: re-hashes every Evidence
     * Anchor of a draft after checking that its file and lines still exist.
     *
     * @throws ToolException usage (exit 2) for a type the scope does not cover, rejected (exit 5) for a frozen
     *                       Document (no draft, or one with an open successor), a hand edit of a Tool field or an anchor
     *                       that is gone, conflict (exit 4) on a stale revision
     */
    public Map<String, Object> reanchor(Scope scope, String idOrHandle, long revision) {
        var stored = Writes.writable(store, scope, idOrHandle, "reanchor");
        var handle = stored.entry().handle().toString();
        Writes.requireOpenDraft(store.index(), stored, "reanchored");
        var anchors = new ArrayList<Map<String, Object>>();
        var gone = new ArrayList<String>();
        var updated = store.update(handle, revision, document -> {
            var evidence = new ArrayList<Object>();
            for (var raw : list(document.frontmatter().get("evidence"))) {
                if (!(raw instanceof Map<?, ?> given) || !(given.get("path") instanceof String path)) {
                    evidence.add(raw);
                    continue;
                }
                var anchor = new LinkedHashMap<String, Object>();
                given.forEach((k, v) -> anchor.put(String.valueOf(k), v));
                String lines = anchor.get("lines") == null ? null : String.valueOf(anchor.get("lines"));
                var hash = store.anchorHash(path, lines);
                if (hash.isEmpty()) {
                    gone.add(path + (lines == null ? "" : " lines " + lines));
                    continue;
                }
                var view = new LinkedHashMap<String, Object>();
                view.put("name", anchor.get("name"));
                view.put("path", path);
                view.put("lines", lines);
                view.put("hash", hash.get());
                view.put("changed", !hash.get().equals(anchor.get("hash")));
                anchors.add(view);
                anchor.put("hash", hash.get());
                evidence.add(anchor);
            }
            if (!gone.isEmpty()) {
                throw new ToolException(Problem.rejected(handle + " has Evidence Anchors that no longer exist: "
                        + String.join(", ", gone) + ". Fix or drop them in the file, then reanchor.")
                        .with("gone", List.copyOf(gone)));
            }
            var fm = new LinkedHashMap<>(document.frontmatter());
            if (fm.containsKey("evidence")) {
                fm.put("evidence", evidence);
            }
            return new Document(fm, document.body());
        });
        var result = new LinkedHashMap<String, Object>();
        result.put("handle", handle);
        result.put("path", updated.entry().path());
        result.put("revision", updated.revision());
        result.put("anchors", anchors);
        return result;
    }

    private static List<?> list(Object raw) {
        return raw instanceof List<?> l ? l : List.of();
    }
}
