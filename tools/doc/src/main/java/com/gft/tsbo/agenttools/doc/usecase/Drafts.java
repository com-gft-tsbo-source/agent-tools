package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.doc.domain.Scope;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Edits to drafts by an Executable of the doc Tool, each only for its own types: {@code reanchor} (Extensible
 * frontmatter and references). A draft edit raises {@code revision} and folds in pending hand edits.
 */
public final class Drafts {

    private final DocumentStore store;

    public Drafts(DocumentStore store) {
        this.store = store;
    }

    /**
     * {@code {handle, path, revision, anchors: [{name, path, lines, hash, changed}]}}: re-hashes every Evidence
     * Anchor of a draft after checking that its file and lines still exist.
     *
     * @throws ToolException usage (exit 2) for another Executable's type, rejected (exit 5) for a Document that is
     *                       no draft or an anchor that is gone, conflict (exit 4) on a stale revision
     */
    public Map<String, Object> reanchor(Scope scope, String idOrHandle, long revision) {
        store.refresh();
        var stored = store.read(idOrHandle);
        var handle = stored.entry().handle().toString();
        var type = stored.entry().type();
        if (!scope.writes(type)) {
            String owner = Scope.owner(type);
            throw ToolException.usage(handle + " is a " + type + ", which " + scope.executable() + " does not write. "
                    + (Scope.stored(type) ? "Use " + owner + " reanchor " + handle + "." : owner + " writes it."));
        }
        var status = stored.document().frontmatter().get("status");
        if (!"draft".equals(status)) {
            throw new ToolException(Problem.rejected(handle + " is " + status + "; only a draft is reanchored. "
                    + "A frozen Document stays as it is and is superseded instead."));
        }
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
