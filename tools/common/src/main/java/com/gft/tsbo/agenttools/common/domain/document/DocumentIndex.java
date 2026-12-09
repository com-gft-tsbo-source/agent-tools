package com.gft.tsbo.agenttools.common.domain.document;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A Tool's index of its Documents: a cache, rebuildable from the files, which stay the source of truth.
 * Entries are kept in Handle order, so a rebuilt index equals the incrementally maintained one.
 */
public final class DocumentIndex {

    /**
     * @param path        relative to the Workspace root, with {@code /} separators
     * @param frontmatter the full frontmatter, for queries without reading files
     * @param size        the file's size when it was read, {@code -1} when unknown
     * @param modified    the file's modification time when it was read, {@code null} when unknown; with
     *                    {@code size} it tells whether the file must be read again
     * @param written     what the last Tool write left in the file, {@code null} when unknown (after a reindex)
     */
    public record Entry(DocumentId id, Handle handle, String type, String path, Map<String, Object> frontmatter,
                        long size, String modified, Written written) {
        public Entry {
            frontmatter = Collections.unmodifiableMap(new LinkedHashMap<>(frontmatter));
        }

        public Entry(DocumentId id, Handle handle, String type, String path, Map<String, Object> frontmatter,
                long size, String modified) {
            this(id, handle, type, path, frontmatter, size, modified, null);
        }

        public Entry(DocumentId id, Handle handle, String type, String path, Map<String, Object> frontmatter) {
            this(id, handle, type, path, frontmatter, -1, null);
        }

        /** The same entry with {@code written} as its written state. */
        public Entry withWritten(Written written) {
            return new Entry(id, handle, type, path, frontmatter, size, modified, written);
        }
    }

    /**
     * A Document's written state (Document lifecycle details): the hash of the file as a Tool wrote it and the
     * values of its Tool fields, so hand edits can be told apart from Tool writes.
     *
     * @param hash   {@code sha256:<hex>} of the file text, LF-normalised
     * @param fields the Tool fields present in the frontmatter, by name
     * @param refs   the refs written, each as {@code <rel> <Document ID>}, so a later write tells the refs it adds
     *               (Detailing pins in common); {@code null} when unknown, in an index written before
     * @param toolRefs the refs of tool-owned rels written, as they were written, so a later write tells a hand edit
     *                 of one (Reference-native Preflight Pins); {@code null} when unknown, in an index written before
     */
    public record Written(String hash, Map<String, Object> fields, List<String> refs,
                          List<Map<String, Object>> toolRefs) {
        public Written {
            fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
            refs = refs == null ? null : List.copyOf(refs);
            toolRefs = toolRefs == null ? null : List.copyOf(toolRefs);
        }

        public Written(String hash, Map<String, Object> fields, List<String> refs) {
            this(hash, fields, refs, null);
        }

        public Written(String hash, Map<String, Object> fields) {
            this(hash, fields, null, null);
        }
    }

    public static final int VERSION = 1;

    private final TreeMap<Handle, Entry> byHandle = new TreeMap<>();
    private final Map<DocumentId, Entry> byId = new HashMap<>();

    public static DocumentIndex empty() {
        return new DocumentIndex();
    }

    /** The next free Handle for {@code prefix}: one above the highest in use, so Handles are never reused. */
    public Handle allocate(String prefix) {
        int highest = byHandle.keySet().stream().filter(h -> h.prefix().equals(prefix))
                .mapToInt(Handle::number).max().orElse(0);
        return new Handle(prefix, highest + 1);
    }

    /** Removes the entry; nothing happens when it is not indexed. */
    public void remove(DocumentId id) {
        var previous = byId.remove(id);
        if (previous != null) {
            byHandle.remove(previous.handle());
        }
    }

    /**
     * Adds or replaces the entry for its Document ID.
     *
     * @throws IllegalArgumentException when the Handle belongs to another Document
     */
    public void put(Entry entry) {
        var holder = byHandle.get(entry.handle());
        if (holder != null && !holder.id().equals(entry.id())) {
            throw new IllegalArgumentException("duplicate Handle " + entry.handle() + ", also used by "
                    + holder.path() + ".");
        }
        var previous = byId.put(entry.id(), entry);
        if (previous != null) {
            byHandle.remove(previous.handle());
        }
        byHandle.put(entry.handle(), entry);
    }

    public Optional<Entry> get(DocumentId id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Optional<Entry> get(Handle handle) {
        return Optional.ofNullable(byHandle.get(handle));
    }

    /** By Document ID or Handle, as humans, Agents and frontmatter write them. */
    public Optional<Entry> find(String idOrHandle) {
        return DocumentId.parse(idOrHandle).flatMap(this::get)
                .or(() -> Handle.parse(idOrHandle).flatMap(this::get));
    }

    /** All entries in Handle order. */
    public Collection<Entry> entries() {
        return Collections.unmodifiableCollection(byHandle.values());
    }

    public Map<String, Object> toTree() {
        var documents = new ArrayList<Object>();
        for (var e : byHandle.values()) {
            var tree = new LinkedHashMap<String, Object>();
            tree.put("id", e.id().toString());
            tree.put("handle", e.handle().toString());
            tree.put("type", e.type());
            tree.put("path", e.path());
            if (e.modified() != null) {
                tree.put("size", e.size());
                tree.put("modified", e.modified());
            }
            tree.put("frontmatter", e.frontmatter());
            if (e.written() != null) {
                var written = new LinkedHashMap<String, Object>();
                written.put("hash", e.written().hash());
                written.put("fields", e.written().fields());
                if (e.written().refs() != null) {
                    written.put("refs", e.written().refs());
                }
                if (e.written().toolRefs() != null) {
                    written.put("tool-refs", e.written().toolRefs());
                }
                tree.put("written", written);
            }
            documents.add(tree);
        }
        var root = new LinkedHashMap<String, Object>();
        root.put("version", (long) VERSION);
        root.put("documents", documents);
        return root;
    }

    /** @throws IllegalArgumentException when the tree is not an index of this version */
    @SuppressWarnings("unchecked")
    public static DocumentIndex fromTree(Map<String, Object> root) {
        if (!(root.get("version") instanceof Number version) || version.intValue() != VERSION
                || !(root.get("documents") instanceof List<?> documents)) {
            throw new IllegalArgumentException("not an index of version " + VERSION);
        }
        var index = new DocumentIndex();
        for (var raw : documents) {
            var tree = (Map<String, Object>) raw;
            var id = DocumentId.parse(String.valueOf(tree.get("id")))
                    .orElseThrow(() -> new IllegalArgumentException("bad id " + tree.get("id")));
            var handle = Handle.parse(String.valueOf(tree.get("handle")))
                    .orElseThrow(() -> new IllegalArgumentException("bad handle " + tree.get("handle")));
            index.put(new Entry(id, handle, String.valueOf(tree.get("type")), String.valueOf(tree.get("path")),
                    (Map<String, Object>) tree.get("frontmatter"),
                    tree.get("size") instanceof Number size ? size.longValue() : -1,
                    tree.get("modified") instanceof String modified ? modified : null,
                    tree.get("written") instanceof Map<?, ?> w && w.get("hash") instanceof String hash
                            ? new Written(hash, w.get("fields") instanceof Map<?, ?> f ? (Map<String, Object>) f
                                    : Map.of(), w.get("refs") instanceof List<?> r
                                    ? r.stream().map(String::valueOf).toList() : null,
                                    w.get("tool-refs") instanceof List<?> t ? t.stream()
                                            .filter(Map.class::isInstance).map(m -> (Map<String, Object>) m)
                                            .toList() : null) : null));
        }
        return index;
    }
}
