package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.DocumentId;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Written;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.LinkDefinitions;
import com.gft.tsbo.agenttools.common.domain.document.LinkDefinitions.Link;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.domain.document.Revisions;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.domain.document.Ulid;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.References;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

/**
 * One Tool's Documents in a Workspace (Document identity and types): files under the Tool's directories, plus
 * the Tool's rebuildable index. Every write assigns identity, raises {@code revision}, normalises Handles in
 * {@code refs} to Document IDs, stamps and checks Pins ({@link Pins}), fills Evidence Anchor hashes, regenerates
 * the body's link definitions and validates the frontmatter against its type; a violation rejects the write (exit
 * 5). A Document with a lifecycle also keeps {@code content-revision}, the revision of its last content write.
 * Every write records the Document's written state in its index entry, so {@link #handEdit} can tell hand edits
 * apart. Opening, refreshing and every write hold the index's lock and read the index anew from its file first, so
 * no process saves an index older than what another one saved. What is particular to the Tool comes from its
 * {@link StorePolicy}.
 */
public final class DocumentStore {

    /**
     * What a caller gives to create a Document; identity, revision and timestamps are added.
     *
     * @param created {@code null} for now; an imported Document keeps its own
     */
    public record NewDocument(String type, String title, String status, String author, String run,
                              List<Map<String, Object>> refs, Map<String, Object> fields, String body,
                              Path directory, String created) {

        public NewDocument(String type, String title, String status, String author, String run,
                List<Map<String, Object>> refs, Map<String, Object> fields, String body, Path directory) {
            this(type, title, status, author, run, refs, fields, body, directory, null);
        }
    }

    /**
     * The History line an {@link #update} appends (A History for at-doc's Documents): the store adds the instant,
     * the revision it writes, the status change and the class, {@code content} when the write changes content (as
     * {@code content-revision} counts it), else {@code lifecycle}.
     *
     * @param operation the operation's name, one or more words
     * @param run       the Run that writes, or {@code null}
     */
    public record HistoryLine(String author, String run, String operation, String text) {
    }

    /** One Document of {@link #createAll}, under a Handle the caller chose. */
    public record Creation(NewDocument document, Handle handle) {
    }

    /** A Document ready to be written, with what breaks its type's rules. */
    private record Prepared(DocumentId id, Handle handle, Path path, Document document, List<String> violations) {
    }

    /** A Document with its index entry. */
    public record Stored(Entry entry, Document document) {

        public long revision() {
            return ((Number) document.frontmatter().get("revision")).longValue();
        }
    }

    /**
     * How a Document's file differs from what the last Tool write left in it.
     *
     * @param edited     whether the file changed at all
     * @param toolFields each Tool field that changed, with its recorded value ({@code null} when it had none)
     * @param toolRefs   each ref of a tool-owned rel that was added, removed or changed, as {@code <rel>=<id>}
     */
    public record HandEdit(boolean edited, Map<String, Object> toolFields, List<String> toolRefs) {
        public HandEdit {
            toolRefs = List.copyOf(toolRefs);
        }

        public HandEdit(boolean edited, Map<String, Object> toolFields) {
            this(edited, toolFields, List.of());
        }
    }

    /** A file in the store's directories that could not be indexed, and why. */
    public record Skipped(String path, String reason) {
    }

    public record Reindexed(DocumentIndex index, List<Skipped> skippedFiles) {

        /** The skipped files as {@code <path>: <reason>}. */
        public List<String> skipped() {
            return skippedFiles.stream().map(s -> s.path() + ": " + s.reason()).toList();
        }
    }

    private final Workspace workspace;
    private final String indexName;
    private final List<Path> directories;
    private final StorePolicy policy;
    private final TextFiles files;
    private final DocumentCodec codec;
    private final JsonCodec json;
    private final TypeRegistry types;
    private final Clock clock;
    private final RandomGenerator random;
    private final References references;
    private DocumentIndex index;
    private Reindexed opened;
    /** How often this instance holds the index's lock now; the outermost taking reads the index anew. */
    private int locked;

    /**
     * @param indexName   e.g. {@code notes} for {@code .agent-tools/index/notes.json}
     * @param directories where the Tool keeps its Documents; {@link #reindex()} scans them
     * @param policy      the Tool's fields, when its Documents are frozen, its own {@code lint} rules and the
     *                    executables whose types it keeps
     * @param references  the Tool's {@link References}, given the store's own: refs into other stores resolve
     *                    through them ({@link OwnerReferences}); {@code own -> own} for a store on its own
     */
    public DocumentStore(Workspace workspace, String indexName, List<Path> directories, StorePolicy policy,
            TextFiles files, DocumentCodec codec, JsonCodec json, TypeRegistry types, Clock clock,
            RandomGenerator random, Function<References, References> references) {
        this.workspace = workspace;
        this.indexName = Objects.requireNonNull(indexName);
        this.directories = List.copyOf(directories);
        this.policy = Objects.requireNonNull(policy);
        this.files = files;
        this.codec = codec;
        this.json = json;
        this.types = types;
        this.clock = clock;
        this.random = random;
        this.references = references.apply(this::resolveOwn);
    }

    public TypeRegistry types() {
        return types;
    }

    /** Resolves refs of every store: this one's from its index, the others' through their owners. */
    public References references() {
        return references;
    }

    /**
     * The answer of this store's index for each ref, in the order given, duplicates included: what the
     * {@code resolve} operation of the owning executable returns. It calls no Tool.
     */
    public List<Resolution> resolve(List<String> refs) {
        var answers = resolveOwn(refs);
        return refs.stream().map(answers::get).toList();
    }

    private Map<String, Resolution> resolveOwn(Collection<String> refs) {
        var out = new LinkedHashMap<String, Resolution>();
        for (var ref : refs) {
            out.put(ref, index().find(ref).filter(e -> owns(e.type()))
                    .map(e -> new Resolution(ref, e.id().toString(), e.handle().toString(), e.type(),
                            e.frontmatter().get("title") instanceof String t ? t : null,
                            e.frontmatter().get("status") instanceof String s ? s : null,
                            number(e.frontmatter().get("revision")), contentRevision(e.frontmatter()), false))
                    .orElseGet(() -> Resolution.missing(ref)));
        }
        return out;
    }

    /**
     * The revision of the Document's last content write; its {@code revision} when it has none yet (written before
     * content revisions), {@code null} for a Document without a lifecycle.
     */
    private Long contentRevision(Map<String, Object> fm) {
        if (!hasContentRevision(fm)) {
            return null;
        }
        var written = number(fm.get(Pins.CONTENT_REVISION));
        return written != null ? written : number(fm.get("revision"));
    }

    /** In a lifecycle status of a type that has the lifecycle ({@link DocumentType#hasLifecycle}). */
    private boolean hasContentRevision(Map<String, Object> fm) {
        return Pins.hasContentRevision(fm) && lifecycleType(String.valueOf(fm.get("type")));
    }

    private boolean lifecycleType(String type) {
        return types.type(type).map(DocumentType::hasLifecycle).orElse(true);
    }

    private static Long number(Object value) {
        return value instanceof Number n ? n.longValue() : null;
    }

    /** Whether this store keeps the type: its owner is one of the Tool's executables. */
    public boolean owns(String type) {
        return types.owner(type).filter(policy.owners()::contains).isPresent();
    }

    /**
     * The index, brought up to date with the files on the first access of this instance: read from its file and
     * refreshed, or rebuilt when the file is missing or unreadable.
     */
    public DocumentIndex index() {
        if (index == null) {
            locked(() -> {
                if (index == null) {
                    opened = open();
                }
                return null;
            });
        }
        return index;
    }

    /**
     * Runs {@code work} under the index's lock. The outermost taking drops the index read before, so the work reads
     * it anew from its file: another process may have saved it since.
     */
    private <T> T locked(Supplier<T> work) {
        try (var lock = files.lock(workspace.indexLock(indexName))) {
            if (locked++ == 0) {
                index = null;
            }
            try {
                return work.get();
            } finally {
                locked--;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Reindexed open() {
        var text = files.read(workspace.index(indexName));
        if (text.isPresent()) {
            try {
                index = DocumentIndex.fromTree((Map<String, Object>) json.parse(text.get()));
            } catch (RuntimeException e) {
                index = null;
            }
        }
        return index == null ? rebuild() : update();
    }

    /**
     * Rebuilds the index from the files; files without a valid identity are skipped and named. A ref without a
     * {@code handle} gets it in the index when it resolves, never in its file.
     */
    public Reindexed reindex() {
        return locked(() -> {
            var scanned = scan(directories);
            index = scanned.index();
            fillHandles();
            saveIndex();
            return scanned;
        });
    }

    /** {@link #reindex} without asking any owner: the index of a store opened without one. */
    private Reindexed rebuild() {
        var scanned = scan(directories);
        index = scanned.index();
        saveIndex();
        return scanned;
    }

    /** Puts the {@code handle} of every resolving ref that lacks one into the index entries, asking each owner once. */
    private void fillHandles() {
        var ids = new ArrayList<String>();
        for (var entry : index.entries()) {
            for (var ref : maps(entry.frontmatter().get("refs"))) {
                if (!ref.containsKey("handle") && ref.get("id") instanceof String id
                        && TypeRegistry.prefixOf(id).isPresent()) {
                    ids.add(id);
                }
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        var answers = references.resolve(ids);
        for (var entry : List.copyOf(index.entries())) {
            var refs = maps(entry.frontmatter().get("refs"));
            var filled = new ArrayList<Object>();
            boolean changed = false;
            for (var ref : refs) {
                var answer = ref.get("id") instanceof String id && !ref.containsKey("handle") ? answers.get(id)
                        : null;
                if (answer != null && answer.isFound()) {
                    var copy = new LinkedHashMap<>(ref);
                    copy.put("handle", answer.handle());
                    filled.add(copy);
                    changed = true;
                } else {
                    filled.add(ref);
                }
            }
            if (changed) {
                var fm = new LinkedHashMap<>(entry.frontmatter());
                fm.put("refs", filled);
                index.put(new Entry(entry.id(), entry.handle(), entry.type(), entry.path(), fm, entry.size(),
                        entry.modified(), entry.written()));
            }
        }
    }

    /** Reads the Documents in {@code dirs} into a fresh index without saving it. */
    private Reindexed scan(List<Path> dirs) {
        var rebuilt = DocumentIndex.empty();
        var skipped = new ArrayList<Skipped>();
        for (var path : documentFiles(dirs)) {
            put(rebuilt, path, skipped, null);
        }
        return new Reindexed(rebuilt, skipped);
    }

    /**
     * Brings the index up to date with the files: reads only files that are new or whose size or modification time
     * changed, and drops entries whose file is gone. Files without a valid identity are skipped and named. The first
     * access of an instance has already done so, and its result is returned.
     */
    public Reindexed refresh() {
        if (index == null) {
            index();
            return opened;
        }
        return locked(() -> {
            opened = open();
            return opened;
        });
    }

    private Reindexed update() {
        var current = index;
        var byPath = new HashMap<String, Entry>();
        current.entries().forEach(e -> byPath.put(e.path(), e));
        var skipped = new ArrayList<Skipped>();
        boolean changed = false;
        var seen = new HashSet<String>();
        for (var path : documentFiles(directories)) {
            String relative = workspace.relativize(path);
            seen.add(relative);
            var known = byPath.get(relative);
            var stamp = files.stamp(path);
            if (known != null && stamp.isPresent() && known.size() == stamp.get().size()
                    && Timestamps.format(stamp.get().modified()).equals(known.modified())) {
                continue;
            }
            changed = true;
            if (known != null) {
                current.remove(known.id());
            }
            put(current, path, skipped, known);
        }
        for (var gone : byPath.values()) {
            // A moved file was re-read under its new path; only an entry still at the vanished path goes.
            if (!seen.contains(gone.path())
                    && current.get(gone.id()).filter(e -> e.path().equals(gone.path())).isPresent()) {
                current.remove(gone.id());
                changed = true;
            }
        }
        if (changed) {
            saveIndex();
        }
        return new Reindexed(current, skipped);
    }

    private List<Path> documentFiles(List<Path> dirs) {
        var out = new ArrayList<Path>();
        for (var dir : dirs) {
            files.list(dir).stream().filter(p -> p.getFileName().toString().endsWith(".md")).forEach(out::add);
        }
        return out;
    }

    /**
     * Reads a Document file into {@code index}; a file without a valid identity is skipped and named. The written
     * state of the same Document, read before ({@code known}) or under another path, is kept, so a hand edit stays
     * recognisable after a refresh.
     */
    private void put(DocumentIndex index, Path path, List<Skipped> skipped, Entry known) {
        try {
            var entry = entry(path);
            var previous = known != null && known.id().equals(entry.id()) ? Optional.of(known)
                    : index.get(entry.id());
            if (previous.isPresent() && previous.get().written() != null) {
                entry = entry.withWritten(previous.get().written());
            }
            index.put(entry);
        } catch (IllegalArgumentException e) {
            skipped.add(new Skipped(workspace.relativize(path), e.getMessage()));
        }
    }

    /**
     * The stamped index entry of a Document file.
     *
     * @throws IllegalArgumentException when its frontmatter lacks a valid identity or cannot be read
     */
    private Entry entry(Path path) {
        var stamp = files.stamp(path);
        var fm = codec.parse(files.read(path).orElse("")).frontmatter();
        var id = DocumentId.parse(String.valueOf(fm.get("id")));
        var handle = Handle.parse(String.valueOf(fm.get("handle")));
        if (id.isEmpty() || handle.isEmpty() || !(fm.get("type") instanceof String type)) {
            throw new IllegalArgumentException("no valid id, handle and type in the frontmatter.");
        }
        if (types.type(type).isPresent() && !owns(type)) {
            throw new IllegalArgumentException("a " + type + ", which " + types.owner(type).orElseThrow()
                    + " keeps, not this store.");
        }
        return new Entry(id.get(), handle.get(), type, workspace.relativize(path), fm,
                stamp.map(TextFiles.Stamp::size).orElse(-1L), stamp.map(s -> Timestamps.format(s.modified())).orElse(null));
    }

    /**
     * Changes a Document without a revision check or bump, for appends that must not invalidate a reader's
     * revision (e.g. a log entry). The rules are still checked.
     */
    public Stored amend(String idOrHandle, UnaryOperator<Document> change) {
        return locked(() -> amendLocked(idOrHandle, change));
    }

    private Stored amendLocked(String idOrHandle, UnaryOperator<Document> change) {
        var stored = read(idOrHandle);
        refuseToolRefEdits(stored);
        var changed = change.apply(stored.document());
        var fm = new LinkedHashMap<>(changed.frontmatter());
        fm.put("id", stored.entry().id().toString());
        fm.put("handle", stored.entry().handle().toString());
        fm.put("revision", stored.revision());
        var path = workspace.root().resolve(stored.entry().path());
        return write(stored.entry().id(), stored.entry().handle(), path, new Document(fm, changed.body()),
                writtenRefs(stored));
    }

    /** @throws ToolException not found (exit 3) */
    public Stored read(String idOrHandle) {
        var entry = index().find(idOrHandle)
                .orElseThrow(() -> new ToolException(Problem.notFound("No Document " + idOrHandle + ".")));
        var path = workspace.root().resolve(entry.path());
        var text = files.read(path).orElseThrow(() -> new ToolException(Problem.notFound(
                "The file " + entry.path() + " of " + entry.handle() + " is gone; run reindex.")));
        return new Stored(entry, codec.parse(text));
    }

    /** @throws ToolException rejected (exit 5) when the result breaks its type's rules */
    public Stored create(NewDocument spec) {
        return create(spec, null);
    }

    /**
     * Creates a Document under a chosen Handle, e.g. a well-known Handle a Tool reserves.
     *
     * @param handle {@code null} allocates the next one
     * @throws IllegalArgumentException when the Handle is taken or has another type's prefix
     */
    public Stored create(NewDocument spec, Handle handle) {
        return create(spec, handle, Set.of());
    }

    /**
     * Creates a Document whose refs keep the pins they carry and get no new ones, as a copy does (the successor of
     * {@code supersede}): stamping them anew would renew them silently.
     *
     * @throws ToolException rejected (exit 5) when the result breaks its type's rules
     */
    public Stored createKeepingPins(NewDocument spec) {
        return create(spec, null, null);
    }

    private Stored create(NewDocument spec, Handle handle, Set<String> previousRefs) {
        return locked(() -> createLocked(spec, handle, previousRefs));
    }

    private Stored createLocked(NewDocument spec, Handle handle, Set<String> previousRefs) {
        var type = type(spec);
        if (handle == null) {
            handle = nextHandle(type.prefix(), List.of());
        } else if (!handle.prefix().equals(type.prefix()) || index().get(handle).isPresent()
                || retired().contains(handle)) {
            throw new IllegalArgumentException("Handle " + handle + " is taken or not of type " + spec.type());
        }
        var id = new DocumentId(type.prefix(), Ulid.next(clock.millis(), random));
        return write(id, handle, path(spec, handle), initial(id, handle, spec), previousRefs);
    }

    /**
     * The next free Handle for {@code prefix}: above every indexed and retired one, and above {@code claimed}, the
     * Handles a caller holds for Documents not written yet.
     */
    public Handle nextHandle(String prefix, Collection<Handle> claimed) {
        var next = index().allocate(prefix);
        int floor = Stream.concat(retired().stream(), claimed.stream())
                .filter(h -> h.prefix().equals(prefix)).mapToInt(Handle::number).max().orElse(0);
        return next.number() <= floor ? new Handle(prefix, floor + 1) : next;
    }

    /**
     * What breaks the rules if {@code creations} were written together, one list per creation in their order; all
     * empty when {@link #createAll} would write them. Refs among them resolve as if they were stored already. A
     * Handle that is taken, retired, of another type or given twice is a violation.
     *
     * @throws ToolException usage (exit 2) for an unknown type
     */
    public List<List<String>> check(List<Creation> creations) {
        return prepare(creations).stream().map(Prepared::violations).toList();
    }

    /**
     * Writes several Documents at once, all or none, e.g. an import; each keeps its {@code created}. Refs among them
     * are normalised to their Document IDs.
     *
     * @throws ToolException rejected (exit 5) with {@code documents: [{handle, violations}]} when one breaks the
     *                       rules, as {@link #check} names them; nothing is written then
     */
    public List<Stored> createAll(List<Creation> creations) {
        return locked(() -> createAllLocked(creations));
    }

    private List<Stored> createAllLocked(List<Creation> creations) {
        var prepared = prepare(creations);
        var broken = new ArrayList<Object>();
        for (var p : prepared) {
            if (!p.violations().isEmpty()) {
                var view = new LinkedHashMap<String, Object>();
                view.put("handle", p.handle().toString());
                view.put("violations", p.violations());
                broken.add(view);
            }
        }
        if (!broken.isEmpty()) {
            throw new ToolException(Problem.rejected(broken.size() + " of " + prepared.size()
                    + " Documents break the rules of their types; nothing was written.").with("documents", broken));
        }
        var stored = new ArrayList<Stored>();
        for (var p : prepared) {
            stored.add(persist(p.id(), p.handle(), p.path(), p.document()));
        }
        saveIndex();
        return stored;
    }

    /** Builds each creation as it would be written; the Documents stand in the index only while refs resolve. */
    private List<Prepared> prepare(List<Creation> creations) {
        var retired = retired();
        var claimed = new HashSet<Handle>();
        var standIns = new ArrayList<DocumentId>();
        var drafts = new ArrayList<Prepared>();
        try {
            for (var creation : creations) {
                var spec = creation.document();
                var type = type(spec);
                var handle = creation.handle();
                var violations = new ArrayList<String>();
                if (!handle.prefix().equals(type.prefix())) {
                    violations.add("Handle " + handle + " is not of type " + type.name() + ".");
                } else if (index().get(handle).isPresent() || retired.contains(handle) || !claimed.add(handle)) {
                    violations.add("Handle " + handle + " is taken.");
                }
                var id = new DocumentId(type.prefix(), Ulid.next(clock.millis(), random));
                var path = path(spec, handle);
                var document = initial(id, handle, spec);
                if (violations.isEmpty()) {
                    index().put(new Entry(id, handle, type.name(), workspace.relativize(path),
                            document.frontmatter()));
                    standIns.add(id);
                }
                drafts.add(new Prepared(id, handle, path, document, violations));
            }
            var out = new ArrayList<Prepared>();
            var batch = new HashSet<String>();
            standIns.forEach(id -> batch.add(id.toString()));
            for (var d : drafts) {
                var violations = new ArrayList<>(d.violations());
                var document = prepared(d.handle(), d.path(), d.document(), violations, null, batch);
                out.add(new Prepared(d.id(), d.handle(), d.path(), document, violations));
            }
            return out;
        } finally {
            standIns.forEach(index()::remove);
        }
    }

    private DocumentType type(NewDocument spec) {
        var type = types.type(spec.type()).orElseThrow(() -> new ToolException(
                Problem.usage("Unknown Document Type '" + spec.type() + "'.")));
        if (!owns(type.name())) {
            throw new ToolException(Problem.usage("A " + type.name() + " is kept by " + type.owner()
                    + ", not by this store."));
        }
        return type;
    }

    private static Path path(NewDocument spec, Handle handle) {
        return spec.directory().resolve(fileName(handle, spec.title()));
    }

    /** A new Document's file name, {@code <HANDLE>-<slug>.md}. */
    public static String fileName(Handle handle, String title) {
        return handle + "-" + slug(title) + ".md";
    }

    /** The new Document's frontmatter in its fixed order, with the body as given. */
    private Document initial(DocumentId id, Handle handle, NewDocument spec) {
        String now = Timestamps.format(clock.instant());
        var fm = new LinkedHashMap<String, Object>();
        fm.put("id", id.toString());
        fm.put("handle", handle.toString());
        fm.put("type", spec.type());
        putPresent(fm, "title", spec.title());
        putPresent(fm, "status", spec.status());
        fm.put("revision", 1L);
        if (Pins.LIFECYCLE.contains(spec.status()) && lifecycleType(spec.type())) {
            fm.put(Pins.CONTENT_REVISION, 1L);
        }
        fm.put("created", spec.created() == null ? now : spec.created());
        fm.put("updated", now);
        putPresent(fm, "author", spec.author());
        putPresent(fm, "run", spec.run());
        fm.put("refs", spec.refs());
        spec.fields().forEach(fm::putIfAbsent);
        return new Document(fm, spec.body());
    }

    private static void putPresent(Map<String, Object> fm, String key, Object value) {
        if (value != null) {
            fm.put(key, value);
        }
    }

    /**
     * Changes a Document in place; {@code revision} must match the stored one.
     *
     * @throws ToolException conflict (exit 4) on a stale revision, rejected (exit 5) on broken rules
     */
    public Stored update(String idOrHandle, long expectedRevision, UnaryOperator<Document> change) {
        return update(idOrHandle, expectedRevision, change, null);
    }

    /**
     * Changes a Document in place and appends {@code line} to its History; {@code revision} must match the stored
     * one.
     *
     * @param line {@code null} for none
     * @throws ToolException conflict (exit 4) on a stale revision, rejected (exit 5) on broken rules
     */
    public Stored update(String idOrHandle, long expectedRevision, UnaryOperator<Document> change, HistoryLine line) {
        return locked(() -> updateLocked(idOrHandle, expectedRevision, change, line));
    }

    /** One change of {@link #updateAll}: {@code revision} must match the stored one. */
    public record Change(String idOrHandle, long revision, UnaryOperator<Document> change) {
    }

    /**
     * Changes several Documents in place, all or none: every change is checked as {@link #update} checks it before the
     * first one is written. Each Document is changed once.
     *
     * @throws ToolException conflict (exit 4) on a stale revision, rejected (exit 5) on broken rules
     */
    public List<Stored> updateAll(List<Change> changes) {
        if (changes.isEmpty()) {
            return List.of();
        }
        return locked(() -> {
            var ready = changes.stream().map(c -> checked(c.idOrHandle(), c.revision(), c.change(), null)).toList();
            var written = ready.stream().map(r -> persist(r.id(), r.handle(), r.path(), r.document())).toList();
            saveIndex();
            return written;
        });
    }

    /** A Document as it will be written, its rules checked. */
    private record Ready(DocumentId id, Handle handle, Path path, Document document) {
    }

    private Stored updateLocked(String idOrHandle, long expectedRevision, UnaryOperator<Document> change,
            HistoryLine line) {
        return written(checked(idOrHandle, expectedRevision, change, line));
    }

    private Stored written(Ready ready) {
        var stored = persist(ready.id(), ready.handle(), ready.path(), ready.document());
        saveIndex();
        return stored;
    }

    private Ready checked(String idOrHandle, long expectedRevision, UnaryOperator<Document> change,
            HistoryLine line) {
        var stored = read(idOrHandle);
        Revisions.require(stored.entry().handle(), stored.revision(), expectedRevision);
        refuseToolRefEdits(stored);
        var changed = change.apply(stored.document());
        var fm = new LinkedHashMap<>(changed.frontmatter());
        fm.put("id", stored.entry().id().toString());
        fm.put("handle", stored.entry().handle().toString());
        fm.put("revision", stored.revision() + 1);
        String now = Timestamps.format(clock.instant());
        fm.put("updated", now);
        boolean content = (line != null || hasContentRevision(fm))
                && (handEdit(stored).map(HandEdit::edited).orElse(true) || changesContent(stored.document(), changed));
        if (hasContentRevision(fm)) {
            fm = withContentRevision(fm, content ? stored.revision() + 1
                    : Objects.requireNonNullElse(number(stored.document().frontmatter().get(Pins.CONTENT_REVISION)),
                            stored.revision()));
        }
        String body = changed.body();
        if (line != null) {
            var before = stored.document().frontmatter().get("status");
            var after = fm.get("status");
            body = History.append(body, now, stored.revision() + 1, line.author(), line.run(),
                    before == null ? null : String.valueOf(before), after == null ? null : String.valueOf(after),
                    new History.Operation(line.operation(), content ? History.Kind.CONTENT : History.Kind.LIFECYCLE),
                    List.of(), line.text());
        }
        var path = workspace.root().resolve(stored.entry().path());
        return checked(stored.entry().id(), stored.entry().handle(), path, new Document(fm, body),
                writtenRefs(stored));
    }

    /**
     * Whether a write changes the Document's content: its body or a field other than the Tool's own. A transition
     * changes only Tool fields. Hand edits are not seen here; {@link #handEdit} tells them, and without a written
     * state a write counts as a content write.
     */
    private boolean changesContent(Document before, Document after) {
        if (!before.body().equals(after.body())) {
            return true;
        }
        var keys = new HashSet<>(before.frontmatter().keySet());
        keys.addAll(after.frontmatter().keySet());
        policy.toolFields().forEach(keys::remove);
        keys.remove("updated");
        keys.remove(Pins.CONTENT_REVISION);
        return keys.stream().anyMatch(k -> !plain(before.frontmatter().get(k)).equals(plain(after.frontmatter().get(k))));
    }

    /** The frontmatter with {@code content-revision} set, right after {@code revision} when it is new. */
    private static LinkedHashMap<String, Object> withContentRevision(Map<String, Object> fm, long contentRevision) {
        var out = new LinkedHashMap<String, Object>();
        if (fm.containsKey(Pins.CONTENT_REVISION)) {
            out.putAll(fm);
            out.put(Pins.CONTENT_REVISION, contentRevision);
            return out;
        }
        fm.forEach((key, value) -> {
            out.put(key, value);
            if ("revision".equals(key)) {
                out.put(Pins.CONTENT_REVISION, contentRevision);
            }
        });
        return out;
    }

    /**
     * Refuses a write over a hand edit of a ref of a tool-owned rel (Reference-native Preflight Pins): only the
     * type's owner writes those refs, so the file is restored first.
     *
     * @throws ToolException rejected (exit 5)
     */
    private void refuseToolRefEdits(Stored stored) {
        var edited = handEdit(stored).map(HandEdit::toolRefs).orElse(List.of());
        if (!edited.isEmpty()) {
            throw new ToolException(Problem.rejected(stored.entry().handle() + " has refs of tool-owned rels "
                    + "changed by hand: " + String.join(", ", edited) + ". Only " + typeOwner(stored)
                    + " writes them; restore them in the file.").with("refs", edited));
        }
    }

    private String typeOwner(Stored stored) {
        return types.type(stored.entry().type()).map(DocumentType::owner).orElse("its Tool");
    }

    /** The Document's refs of tool-owned rels, as written. */
    private List<Map<String, Object>> toolRefs(Map<String, Object> fm) {
        var type = types.type(String.valueOf(fm.get("type"))).orElse(null);
        if (type == null) {
            return List.of();
        }
        return maps(fm.get("refs")).stream().filter(r -> type.toolOwned(String.valueOf(r.get("rel")))).toList();
    }

    /** The refs of {@code from} that {@code to} lacks, as {@code <rel>=<id>}. */
    private static List<String> missingFrom(List<Map<String, Object>> from, List<Map<String, Object>> to) {
        var present = to.stream().map(DocumentStore::plain).toList();
        return from.stream().filter(r -> !present.contains(plain(r))).map(r -> r.get("rel") + "=" + r.get("id"))
                .toList();
    }

    /** The refs the Document's last Tool write left, as {@code <rel> <id>}; {@code null} when unknown. */
    private static Set<String> writtenRefs(Stored stored) {
        var written = stored.entry().written();
        return written == null || written.refs() == null ? null : Set.copyOf(written.refs());
    }

    /**
     * @param previousRefs the refs the Document had, as {@code <rel> <id>}: a ref not among them is stamped when
     *                     {@link Pins#stamps} says so; {@code null} stamps nothing
     */
    private Stored write(DocumentId id, Handle handle, Path path, Document document, Set<String> previousRefs) {
        return written(checked(id, handle, path, document, previousRefs));
    }

    /** The Document as {@link #write} writes it, refused when it breaks a rule. */
    private Ready checked(DocumentId id, Handle handle, Path path, Document document, Set<String> previousRefs) {
        var violations = new ArrayList<String>();
        var result = prepared(handle, path, document, violations, previousRefs, Set.of());
        if (!violations.isEmpty()) {
            throw new ToolException(Problem.rejected(handle + " breaks the rules of its Document Type.")
                    .with("violations", violations));
        }
        return new Ready(id, handle, path, result);
    }

    /**
     * The Document as it is written: Handles in refs normalised, new refs stamped, evidence hashed, the body as
     * the policy shapes it, link definitions generated. Whatever breaks its type's rules, an invalid pin among them, goes to
     * {@code violations}.
     *
     * @param previousRefs as {@link #write} takes them
     * @param batch        the Document IDs written together with this one: no ref pins them
     */
    private Document prepared(Handle handle, Path path, Document document, List<String> violations,
            Set<String> previousRefs, Set<String> batch) {
        var fm = new LinkedHashMap<>(document.frontmatter());
        String relative = workspace.relativize(path);
        var type = types.type(String.valueOf(fm.get("type"))).orElse(null);
        fm.put("refs", normalisedRefs(fm.get("refs"), type, previousRefs, batch, violations));
        if (fm.get("evidence") instanceof List<?> evidence) {
            fm.put("evidence", hashedEvidence(evidence, violations));
        }
        String body = policy.body().apply(fm, document.body());
        if (!policy.keepBodies()) {
            body = LinkDefinitions.apply(body, links(fm, relative));
        }
        violations.addAll(types.check(fm));
        var declared = names(fm);
        for (var used : policy.keepBodies() ? Set.<String>of() : LinkDefinitions.usedNames(body)) {
            if (!declared.contains(used)) {
                violations.add("The body cites [" + used + "], which no refs or evidence entry names.");
            }
        }
        return new Document(fm, body);
    }

    /**
     * The Document as the next write stores it: hand edits folded in, refs normalised, missing evidence hashes
     * filled, link definitions generated. The file stays as it is; what the write would refuse is left to the lint
     * of the result.
     */
    public Stored asWritten(Stored stored) {
        var path = workspace.root().resolve(stored.entry().path());
        return new Stored(stored.entry(), prepared(stored.entry().handle(), path, stored.document(),
                new ArrayList<>(), writtenRefs(stored), Set.of()));
    }

    /** Writes the file and its index entry; the caller saves the index. */
    private Stored persist(DocumentId id, Handle handle, Path path, Document document) {
        var fm = document.frontmatter();
        String text = codec.format(document);
        files.write(path, text);
        var stamp = files.stamp(path);
        var toolFields = new LinkedHashMap<String, Object>();
        policy.toolFields().stream().filter(fm::containsKey).forEach(f -> toolFields.put(f, fm.get(f)));
        var entry = new Entry(id, handle, String.valueOf(fm.get("type")), workspace.relativize(path), fm,
                stamp.map(TextFiles.Stamp::size).orElse(-1L), stamp.map(s -> Timestamps.format(s.modified())).orElse(null),
                new Written(hash(text), toolFields, refKeys(maps(fm.get("refs"))), toolRefs(fm)));
        index().put(entry);
        return new Stored(entry, document);
    }

    /**
     * How the Document's file differs from its written state; empty when the index holds none, after a reindex
     * or before the first Tool write.
     */
    public Optional<HandEdit> handEdit(Stored stored) {
        var written = stored.entry().written();
        if (written == null) {
            return Optional.empty();
        }
        var text = files.read(workspace.root().resolve(stored.entry().path())).orElse("");
        if (hash(text).equals(written.hash())) {
            return Optional.of(new HandEdit(false, Map.of()));
        }
        var fm = stored.document().frontmatter();
        var changed = new LinkedHashMap<String, Object>();
        for (var field : policy.toolFields()) {
            var recorded = written.fields().get(field);
            if (!plain(recorded).equals(plain(fm.get(field)))) {
                changed.put(field, recorded);
            }
        }
        var toolRefs = new LinkedHashSet<String>();
        if (written.toolRefs() != null) {
            var current = toolRefs(fm);
            toolRefs.addAll(missingFrom(written.toolRefs(), current));
            toolRefs.addAll(missingFrom(current, written.toolRefs()));
        }
        return Optional.of(new HandEdit(true, changed, List.copyOf(toolRefs)));
    }

    private static String hash(String text) {
        return EvidenceAnchor.hash(text, null).orElseThrow();
    }

    /** A value as text, numbers without a fraction as integers, so YAML, JSON and memory compare alike. */
    private static String plain(Object value) {
        return switch (value) {
            case null -> "null";
            case Number n when n.doubleValue() == Math.rint(n.doubleValue()) -> Long.toString(n.longValue());
            case Map<?, ?> m -> {
                var sorted = new TreeMap<String, String>();
                m.forEach((k, v) -> sorted.put(String.valueOf(k), plain(v)));
                yield sorted.toString();
            }
            case List<?> l -> l.stream().map(DocumentStore::plain).toList().toString();
            default -> String.valueOf(value);
        };
    }

    /**
     * Deletes a Document's file and index entry and retires its Handle, so it is never allocated again. The caller
     * checks that nothing still refers to the Document.
     */
    public void delete(String idOrHandle, String author) {
        locked(() -> {
            deleteLocked(idOrHandle, author);
            return null;
        });
    }

    private void deleteLocked(String idOrHandle, String author) {
        var entry = read(idOrHandle).entry();
        files.delete(workspace.root().resolve(entry.path()));
        index().remove(entry.id());
        saveIndex();
        var line = new LinkedHashMap<String, Object>();
        line.put("handle", entry.handle().toString());
        line.put("id", entry.id().toString());
        line.put("path", entry.path());
        line.put("deleted", Timestamps.format(clock.instant()));
        line.put("by", author);
        var file = workspace.retired(indexName);
        files.write(file, files.read(file).orElse("") + json.write(line) + "\n");
    }

    /** The Handles {@link #delete} retired. */
    public List<Handle> retired() {
        var out = new ArrayList<Handle>();
        for (var line : files.read(workspace.retired(indexName)).orElse("").split("\n")) {
            if (!line.isBlank() && json.parse(line) instanceof Map<?, ?> m && m.get("handle") instanceof String h) {
                Handle.parse(h).ifPresent(out::add);
            }
        }
        return out;
    }

    private void saveIndex() {
        files.write(workspace.index(indexName), json.writePretty(index.toTree()) + "\n");
    }

    /**
     * Refs as they are written: each one that resolves as {@code id} (its Document ID), {@code rel},
     * {@code handle}, then the rest; one that does not, or that a Stub Owner echoes, as given. A pin given as
     * {@code id: <Handle>@<n>} moves into {@code revision}; a ref new to the Document is stamped with its target's
     * revision when {@link Pins#stamps} says so, unless {@code type} declares its rel tool-owned; an invalid pin goes
     * to {@code violations}.
     */
    private List<Object> normalisedRefs(Object raw, DocumentType type, Set<String> previousRefs, Set<String> batch,
            List<String> violations) {
        var out = new ArrayList<Object>();
        if (!(raw instanceof List<?> given)) {
            return out;
        }
        var refs = given.stream().map(item -> item instanceof Map<?, ?> m ? (Object) Pins.split(m) : item).toList();
        var answers = references.resolve(refIds(refs));
        for (var item : refs) {
            if (!(item instanceof Map<?, ?> ref) || !(ref.get("id") instanceof String id)) {
                out.add(item);
                continue;
            }
            var answer = answers.get(id);
            var pin = Pins.pinOf(ref);
            pin.flatMap(p -> pinProblem(ref, answer, p, batch)).ifPresent(violations::add);
            violations.addAll(contextPinProblems(ref, answer, batch, previousRefs));
            if (answer == null || !answer.isFound()) {
                out.add(item);
                continue;
            }
            var written = withHandle(ref, answer);
            String rel = String.valueOf(ref.get("rel"));
            // A ref of a tool-owned rel holds its owner's observation, never an ordinary Pin (No ordinary Pin on a
            // Materialized Reference).
            if (pin.isEmpty() && previousRefs != null && !previousRefs.contains(rel + " " + answer.id())
                    && (type == null || !type.toolOwned(rel)) && answer.revision() != null
                    && Pins.stamps(rel, answer.status(), answer.contentRevision())) {
                written.put(Pins.FIELD, answer.revision());
            }
            out.add(written);
        }
        return out;
    }

    /**
     * Why a ref's pin is invalid: its target is missing, a Stub Owner's (which keeps no revision) or written in the
     * same batch (nobody read it), or {@link Pins#invalid} names a reason.
     */
    private static Optional<String> pinProblem(Map<?, ?> ref, Resolution answer, long pinned, Set<String> batch) {
        String rel = String.valueOf(ref.get("rel"));
        String label = Pins.label(rel, String.valueOf(ref.get("id")), pinned);
        if (answer == null || answer.isMissing()) {
            return Optional.of("refs pins " + label + ", but its target is no Document.");
        }
        if (answer.stub()) {
            return Optional.of("refs pins " + label + ", but its target is answered by a Stub Owner, which keeps no "
                    + "revision.");
        }
        if (batch.contains(answer.id())) {
            return Optional.of("refs pins " + label + ", but the same import writes the target; nobody read it.");
        }
        if (answer.revision() == null) {
            return Optional.empty();
        }
        return Pins.invalid(label, rel, pinned, answer.revision(), answer.contentRevision());
    }

    /**
     * Why the Pins of other Pin Contexts on a ref ({@code pins.<context>.revision}) are invalid (Reference-native
     * Preflight Pins): checked only for their target and range, from 1 to the target's revision. Which contexts exist
     * and the shape are the schema's; the Tool of the context writes, renews and compares them, the store never. A
     * write keeps a Pin whose target vanished since an earlier write of the ref, as {@code previousRefs} tells; a
     * new one on a missing target, and every one in {@code lint} ({@code previousRefs} null), is refused.
     */
    private static List<String> contextPinProblems(Map<?, ?> ref, Resolution answer, Set<String> batch,
            Set<String> previousRefs) {
        var out = new ArrayList<String>();
        if (!(ref.get(Pins.CONTEXTS) instanceof Map<?, ?> pins)) {
            return out;
        }
        String rel = String.valueOf(ref.get("rel"));
        // A target that vanished after the Pin was written leaves the Pin as it was observed; a write keeps it.
        boolean kept = previousRefs != null && previousRefs.contains(rel + " " + ref.get("id"));
        pins.forEach((context, value) -> {
            if (!(value instanceof Map<?, ?> pin) || Pins.pinOf(pin).isEmpty()) {
                return;
            }
            long pinned = Pins.pinOf(pin).get();
            String label = Pins.label(rel, String.valueOf(ref.get("id")), pinned) + " in pins." + context;
            if (answer == null || answer.isMissing()) {
                if (!kept) {
                    out.add("refs pins " + label + ", but its target is no Document.");
                }
            } else if (answer.stub()) {
                out.add("refs pins " + label + ", but its target is answered by a Stub Owner, which keeps no "
                        + "revision.");
            } else if (batch.contains(answer.id())) {
                out.add("refs pins " + label + ", but the same import writes the target; nobody read it.");
            } else if (answer.revision() != null) {
                Pins.outOfRange(label, pinned, answer.revision()).ifPresent(out::add);
            }
        });
        return out;
    }

    /**
     * The Document's pins whose target has moved since (Pinning what a ref was read at): a Document's content
     * revision, or any other target's revision, above the pin. Refs without a pin, or whose target is missing, are
     * left out.
     */
    public List<Pins.Stale> stalePins(Stored stored) {
        var refs = maps(stored.document().frontmatter().get("refs")).stream().map(Pins::split).toList();
        var answers = references.resolve(refIds(refs));
        var out = new ArrayList<Pins.Stale>();
        for (var ref : refs) {
            var pin = Pins.pinOf(ref);
            var answer = ref.get("id") instanceof String id ? answers.get(id) : null;
            if (pin.isEmpty() || answer == null || !answer.isFound() || answer.revision() == null) {
                continue;
            }
            long current = Pins.current(answer.revision(), answer.contentRevision());
            if (pin.get() < current) {
                out.add(new Pins.Stale(ref.get("rel") + "=" + answer.handle(), pin.get(), current));
            }
        }
        return out;
    }

    /**
     * Adds {@code stale-pins: [{ref, pinned, current}]} to a write's response when the written Document has a pin
     * whose target moved since (Detailing pins in common); a stale pin does not stop the write.
     */
    public void putStalePins(Stored written, Map<String, Object> response) {
        var stale = stalePins(written);
        if (!stale.isEmpty()) {
            response.put("stale-pins", stale.stream().map(Pins.Stale::toTree).toList());
        }
    }

    /** The refs as {@code <rel> <id>}, how {@link Written#refs} records them. */
    private static List<String> refKeys(List<Map<String, Object>> refs) {
        return refs.stream().filter(r -> r.get("id") instanceof String).map(r -> r.get("rel") + " " + r.get("id"))
                .toList();
    }

    /** The ref with the resolved {@code id} and {@code handle}, in the order {@code id, rel, handle, …}. */
    private static LinkedHashMap<String, Object> withHandle(Map<?, ?> ref, Resolution resolution) {
        var copy = new LinkedHashMap<String, Object>();
        copy.put("id", resolution.id());
        if (ref.containsKey("rel")) {
            copy.put("rel", ref.get("rel"));
        }
        copy.put("handle", resolution.handle());
        ref.forEach((k, v) -> copy.putIfAbsent(String.valueOf(k), v));
        return copy;
    }

    /** The ids of refs that have the form of a Handle or Document ID. */
    private static List<String> refIds(List<?> refs) {
        var ids = new ArrayList<String>();
        for (var item : refs) {
            if (item instanceof Map<?, ?> ref && ref.get("id") instanceof String id
                    && TypeRegistry.prefixOf(id).isPresent()) {
                ids.add(id);
            }
        }
        return ids;
    }

    @SuppressWarnings("unchecked")
    private List<Object> hashedEvidence(List<?> evidence, List<String> violations) {
        var out = new ArrayList<Object>();
        for (int i = 0; i < evidence.size(); i++) {
            if (!(evidence.get(i) instanceof Map<?, ?> raw) || !(raw.get("path") instanceof String path)) {
                out.add(evidence.get(i));
                continue;
            }
            var anchor = new LinkedHashMap<>((Map<String, Object>) raw);
            if (anchor.get("lines") instanceof Number single) {
                anchor.put("lines", single.toString());
            }
            String at = "frontmatter.evidence[" + i + "]";
            var actual = anchorHash(path, (String) anchor.get("lines"));
            if (actual.isEmpty()) {
                violations.add(at + ": " + path + (anchor.get("lines") == null ? "" : " lines " + anchor.get("lines"))
                        + " does not exist in the Workspace.");
            } else if (anchor.get("hash") == null) {
                anchor.put("hash", actual.get());
            } else if (!actual.get().equals(anchor.get("hash"))) {
                violations.add(at + ": the hash does not match " + path + "; drop it to re-anchor.");
            }
            out.add(anchor);
        }
        return out;
    }

    /**
     * The hash of an Evidence Anchor's lines as they are now.
     *
     * @param lines {@code null} for the whole file
     * @return empty when the file or the line range does not exist
     */
    public Optional<String> anchorHash(String path, String lines) {
        if (lines != null && EvidenceAnchor.range(lines).isEmpty()) {
            return Optional.empty();
        }
        return files.bytes(workspace.root().resolve(path)).flatMap(file -> EvidenceAnchor.hash(file, lines));
    }

    private List<Link> links(Map<String, Object> fm, String relativePath) {
        var links = new ArrayList<Link>();
        Path from = Path.of(relativePath).getParent();
        for (var ref : maps(fm.get("refs"))) {
            if (ref.get("name") instanceof String name && ref.get("id") instanceof String id) {
                var target = index().find(id);
                String href = target.map(e -> relative(from, e.path())).orElse(id);
                String title = target.map(e -> e.handle().toString()).orElse(id);
                links.add(new Link(name, href, title));
            }
        }
        for (var anchor : maps(fm.get("evidence"))) {
            if (anchor.get("name") instanceof String name && anchor.get("path") instanceof String path) {
                String lines = anchor.get("lines") instanceof String l ? l : null;
                String href = relative(from, path) + (lines == null ? "" : "#L" + lines.replace("-", "-L"));
                links.add(new Link(name, href, lines == null ? path : path + " lines " + lines));
            }
        }
        return links;
    }

    private static String relative(Path from, String target) {
        Path base = from == null ? Path.of("") : from;
        return base.relativize(Path.of(target)).toString().replace('\\', '/');
    }

    private static HashSet<String> names(Map<String, Object> fm) {
        var names = new HashSet<String>();
        for (var key : List.of("refs", "evidence")) {
            maps(fm.get(key)).forEach(m -> {
                if (m.get("name") instanceof String n) {
                    names.add(n);
                }
            });
        }
        return names;
    }

    // --- lint

    /**
     * Problems a write does not catch, or that arose since: stale anchors, refs (their form, and through their
     * owners whether they resolve), hand edits, and the Tool's own rules from its {@link StorePolicy}. A stale anchor
     * is an error, and a warning in a Document the policy calls frozen. A ref to a missing Document is an error, a
     * {@code handle} that no longer names its target a warning, a ref a Stub Owner echoes an info.
     */
    public List<DocumentIssue> lint(Stored stored) {
        var issues = new ArrayList<DocumentIssue>();
        String handle = stored.entry().handle().toString();
        var fm = stored.document().frontmatter();
        types.check(fm).forEach(v -> issues.add(DocumentIssue.error(handle, v)));
        boolean frozen = policy.frozen().test(fm);
        var refs = maps(fm.get("refs")).stream().map(Pins::split).toList();
        var answers = references.resolve(refIds(refs));
        for (var ref : refs) {
            if (!(ref.get("id") instanceof String id)) {
                continue;
            }
            var type = types.typeOf(id);
            var answer = answers.get(id);
            if (TypeRegistry.prefixOf(id).isEmpty()) {
                issues.add(DocumentIssue.error(handle, "refs names '" + id + "', which is neither a Document ID "
                        + "nor a Handle."));
            } else if (type.isEmpty()) {
                issues.add(DocumentIssue.error(handle, "refs names " + id + ", whose prefix is no Document Type's."));
            } else if (answer == null || answer.isMissing()) {
                issues.add(DocumentIssue.error(handle, "refs names " + id + ", which is no Document in "
                        + (owns(type.get().name()) ? "the store." : type.get().owner() + "'s store.")));
            } else if (answer.stub()) {
                issues.add(DocumentIssue.info(handle, "refs names " + id + ", resolved by a Stub Owner ("
                        + type.get().owner() + ")."));
            } else if (ref.get("handle") instanceof String named && !named.equals(answer.handle())) {
                issues.add(DocumentIssue.warning(handle, "refs names " + id + " with the handle " + named
                        + ", but its Handle is " + answer.handle() + "."));
            }
            if (answer != null && !answer.isMissing()) {
                contextPinProblems(ref, answer, Set.of(), null).forEach(p -> issues.add(DocumentIssue.error(handle, p)));
            }
            var pin = Pins.pinOf(ref);
            if (pin.isPresent() && answer != null && !answer.isMissing()) {
                var problem = pinProblem(ref, answer, pin.get(), Set.of());
                problem.ifPresent(p -> issues.add(DocumentIssue.error(handle, p)));
                if (problem.isEmpty() && answer.isFound() && answer.revision() != null
                        && policy.openStatuses().contains(String.valueOf(fm.get("status")))) {
                    long current = Pins.current(answer.revision(), answer.contentRevision());
                    if (pin.get() < current) {
                        issues.add(DocumentIssue.warning(handle, "stale-pin: " + ref.get("rel") + "="
                                + answer.handle() + " is pinned at " + pin.get() + ", but its "
                                + (answer.contentRevision() == null ? "revision" : "content revision") + " is "
                                + current + "."));
                    }
                }
            }
        }
        issues.addAll(duplicateRefs(handle, fm, refs, answers));
        handEdit(stored).map(HandEdit::toolRefs).filter(r -> !r.isEmpty()).ifPresent(r -> issues.add(
                DocumentIssue.error(handle, "refs of tool-owned rels were changed by hand: " + String.join(", ", r)
                        + "; only " + typeOwner(stored) + " writes them, and every write is refused until they "
                        + "are restored.")));
        issues.addAll(policy.lint().apply(stored, frozen));
        var documentPaths = new HashSet<String>();
        index().entries().forEach(e -> documentPaths.add(e.path()));
        for (var anchor : maps(fm.get("evidence"))) {
            if (!(anchor.get("path") instanceof String path)) {
                continue;
            }
            if (documentPaths.contains(path) || isDocument(path)) {
                issues.add(DocumentIssue.error(handle, "evidence points at the Document " + path
                        + "; reference Documents with refs."));
                continue;
            }
            var lines = anchor.get("lines") instanceof String || anchor.get("lines") instanceof Number
                    ? anchor.get("lines").toString() : null;
            var actual = anchorHash(path, lines);
            // Without a hash the anchor is not stale: the next write fills it in.
            if (actual.isEmpty() || anchor.get("hash") != null && !actual.get().equals(anchor.get("hash"))) {
                String message = "stale-evidence: " + path + (anchor.get("lines") == null ? "" : " lines "
                        + anchor.get("lines")) + (actual.isEmpty() ? " no longer exists." : " has changed.");
                issues.add(frozen ? DocumentIssue.warning(handle, message) : DocumentIssue.error(handle, message));
            }
        }
        var declared = names(fm);
        for (var used : policy.keepBodies() ? Set.<String>of()
                : LinkDefinitions.usedNames(stored.document().body())) {
            if (!declared.contains(used)) {
                issues.add(DocumentIssue.error(handle, "The body cites [" + used
                        + "], which no refs or evidence entry names."));
            }
        }
        return issues;
    }

    /**
     * The refs of a type with {@code x-unique-refs} that name one target by different ids, a Handle and its Document
     * ID: a second ref per {@code (rel, id)} with the id canonical. Refs written alike are the schema check's.
     */
    private List<DocumentIssue> duplicateRefs(String handle, Map<String, Object> fm, List<Map<String, Object>> refs,
            Map<String, Resolution> answers) {
        var out = new ArrayList<DocumentIssue>();
        var type = types.type(String.valueOf(fm.get("type"))).orElse(null);
        if (type == null || !type.uniqueRefs()) {
            return out;
        }
        var seen = new HashMap<String, String>();
        for (var ref : refs) {
            if (!(ref.get("id") instanceof String id)) {
                continue;
            }
            var answer = answers.get(id);
            String canonical = answer != null && answer.isFound() ? answer.id() : id;
            var first = seen.putIfAbsent(ref.get("rel") + " " + canonical, id);
            if (first != null && !first.equals(id)) {
                out.add(DocumentIssue.error(handle, "refs names " + id + " as " + ref.get("rel") + " again, already "
                        + "named as " + first + "; a " + type.name() + " has at most one ref per rel and target."));
            }
        }
        return out;
    }

    /** A Markdown file with a Document ID in its frontmatter, wherever it lies (another Tool's Documents too). */
    private boolean isDocument(String path) {
        if (!path.endsWith(".md")) {
            return false;
        }
        try {
            return files.read(workspace.root().resolve(path)).map(text -> codec.parse(text).frontmatter().get("id"))
                    .filter(id -> DocumentId.parse(String.valueOf(id)).isPresent()).isPresent();
        } catch (RuntimeException unreadable) {
            return false;
        }
    }

    // --- helpers

    /** A file-name slug: lower case, words joined by {@code -}, at most 40 characters. */
    public static String slug(String title) {
        String slug = (title == null ? "" : title).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.length() > 40) {
            slug = slug.substring(0, 40).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "untitled" : slug;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> maps(Object raw) {
        var out = new ArrayList<Map<String, Object>>();
        if (raw instanceof List<?> list) {
            list.forEach(item -> {
                if (item instanceof Map<?, ?> m) {
                    out.add((Map<String, Object>) m);
                }
            });
        }
        return out;
    }
}
