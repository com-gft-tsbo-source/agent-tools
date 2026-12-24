package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.doc.domain.Operations;
import java.time.Clock;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.domain.document.RelativeLinks;
import com.gft.tsbo.agenttools.common.domain.document.Scope;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Creation;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Importing hand-written Documents into the store by an Executable of the doc Tool, only of the types it covers
 * (Spec/ADR tool and document store), all or none. A Document keeps its fields and, when free, its Handle; it gets
 * a Document ID and revision 1. The source stays where it is.
 */
public final class Imports {

    /** What the import assigns; a source giving it is refused. */
    private static final List<String> ASSIGNED = List.of("id", "revision", "content-revision");

    /** Fields that {@link NewDocument} carries in its own components, or that the store sets. */
    private static final Set<String> OWN = Set.of("id", "handle", "type", "title", "status", "revision", "created",
            "updated", "author", "run", "refs");

    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private final DocumentStore store;
    private final TextFiles files;
    private final DocumentCodec codec;
    private final Path workingDirectory;
    private final Path documents;
    private final String author;
    private final String run;
    private final Clock clock;

    /**
     * @param workingDirectory what the source is resolved against
     * @param documents        the store's root, {@code <ws>/docs}; a type's Documents go to
     *                         {@code <documents>/<type>/}
     * @param author           who the History line names
     * @param run              the Run that imports, named in the History line, or {@code null}
     */
    public Imports(DocumentStore store, TextFiles files, DocumentCodec codec, Path workingDirectory,
            Path documents, String author, String run, Clock clock) {
        this.store = store;
        this.files = files;
        this.codec = codec;
        this.workingDirectory = workingDirectory;
        this.documents = documents;
        this.author = author;
        this.run = run;
        this.clock = clock;
    }

    /** A file of the source as read, and what it becomes. */
    private static final class Source {
        final String name;
        final Path path;
        final List<String> violations = new ArrayList<>();
        Map<String, Object> frontmatter = Map.of();
        String body = "";
        DocumentType type;
        Handle given;
        Handle handle;

        Source(String name, Path path) {
            this.name = name;
            this.path = path;
        }

        String title() {
            return frontmatter.get("title") instanceof String t ? t : null;
        }
    }

    /**
     * {@code {source, imported, documents: [{source, handle, renumbered, id, type, title, status, path}]}}: imports
     * a Markdown file, or every {@code *.md} directly in a directory. A taken or missing Handle gets the next free
     * one ({@code renumbered} names the one given); refs and relative body links among the source's files follow.
     * A date-only {@code created} becomes the start of that day in UTC.
     *
     * @throws ToolException not found (exit 3) for a missing source; usage (exit 2) for an empty one or one holding
     *                       a type the Executable does not cover, listing those files; rejected (exit 5) with
     *                       {@code files: [{source, violations}]} when a file is no Document or breaks its type's
     *                       rules. Nothing is written then.
     */
    public Map<String, Object> importFrom(Scope scope, String source) {
        var sources = read(source);
        var types = store.types();
        var foreign = new ArrayList<Object>();
        var refusals = new ArrayList<String>();
        for (var s : sources) {
            if (s.type != null && !scope.covers(s.type.name(), s.type.owner())) {
                var view = new LinkedHashMap<String, Object>();
                view.put("source", s.name);
                view.put("type", s.type.name());
                view.put("executable", Scope.writers(s.type.name(), s.type.owner()).get(0));
                foreign.add(view);
                refusals.add(scope.importRefusal(s.name, s.type.name(), s.type.owner()));
            }
        }
        if (!foreign.isEmpty()) {
            throw new ToolException(Problem.usage(scope.executable() + " imports only the types it covers, so the "
                    + "source is refused as a whole: " + String.join("; ", refusals) + ". Nothing was written.")
                    .with("files", foreign));
        }
        var index = store.index();
        assignHandles(sources);
        var renamed = new HashMap<Handle, Handle>();
        var moved = new HashMap<Path, Path>();
        for (var s : sources) {
            if (s.handle != null) {
                if (s.given != null) {
                    renamed.putIfAbsent(s.given, s.handle);
                }
                moved.put(s.path, target(s));
            }
        }
        var batch = new ArrayList<Source>();
        var creations = new ArrayList<Creation>();
        for (var s : sources) {
            if (!s.violations.isEmpty()) {
                continue;
            }
            var refs = refs(s, renamed);
            var fields = new LinkedHashMap<String, Object>();
            s.frontmatter.forEach((key, value) -> {
                if (!OWN.contains(key)) {
                    fields.put(key, value);
                }
            });
            var document = new NewDocument(s.type.name(), text(s, "title", fields), text(s, "status", fields),
                    text(s, "author", fields), text(s, "run", fields), refs, fields,
                    Writes.created(RelativeLinks.relocate(s.body, s.path.getParent(), target(s).getParent(), moved),
                            clock, author, run, Operations.IMPORT, "imported from " + s.name),
                    documents.resolve(s.type.name()), created(s.frontmatter.get("created")));
            batch.add(s);
            creations.add(new Creation(document, s.handle));
        }
        var checked = store.check(creations);
        for (int i = 0; i < batch.size(); i++) {
            batch.get(i).violations.addAll(checked.get(i));
        }
        var broken = sources.stream().filter(s -> !s.violations.isEmpty()).toList();
        if (!broken.isEmpty()) {
            var views = new ArrayList<Object>();
            var lines = new ArrayList<String>();
            for (var s : broken) {
                var view = new LinkedHashMap<String, Object>();
                view.put("source", s.name);
                view.put("violations", List.copyOf(s.violations));
                views.add(view);
                lines.add(s.name + ": " + Writes.joined(s.violations, "; "));
            }
            throw new ToolException(Problem.rejected(broken.size() + " of " + sources.size() + " files break the "
                    + "rules: " + String.join(" | ", lines) + ". Nothing was written; " + schemaHint(scope)
                    + " shows the fields.").with("files", views));
        }
        var stored = store.createAll(creations);
        var out = new ArrayList<Object>();
        for (int i = 0; i < batch.size(); i++) {
            var s = batch.get(i);
            var entry = stored.get(i).entry();
            var view = new LinkedHashMap<String, Object>();
            view.put("source", s.name);
            view.put("handle", entry.handle().toString());
            view.put("renumbered", s.given == null || s.given.equals(s.handle) ? "" : s.given.toString());
            view.put("id", entry.id().toString());
            view.put("type", entry.type());
            view.put("title", s.title());
            view.put("status", entry.frontmatter().get("status"));
            view.put("path", entry.path());
            store.putStalePins(stored.get(i), view);
            out.add(view);
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("source", display(source));
        result.put("imported", (long) out.size());
        result.put("documents", out);
        return result;
    }

    /** The source's Markdown files, parsed, with what is wrong with each before its type's rules are checked. */
    private List<Source> read(String source) {
        var root = workingDirectory.resolve(source).normalize();
        var out = new ArrayList<Source>();
        if (files.isDirectory(root)) {
            String prefix = display(source) + "/";
            files.list(root).stream().filter(p -> p.getFileName().toString().endsWith(".md"))
                    .forEach(p -> out.add(new Source(prefix + p.getFileName(), p)));
            if (out.isEmpty()) {
                throw ToolException.usage("There are no Markdown files in " + display(source) + ".");
            }
        } else if (files.read(root).isPresent()) {
            out.add(new Source(display(source), root));
        } else {
            throw new ToolException(Problem.notFound("No file or directory '" + source + "'."));
        }
        for (var s : out) {
            parse(s);
        }
        return out;
    }

    private void parse(Source s) {
        try {
            var document = codec.parse(files.read(s.path).orElse(""));
            s.frontmatter = document.frontmatter();
            s.body = document.body();
        } catch (RuntimeException e) {
            s.violations.add("not a Document: " + e.getMessage());
            return;
        }
        var fm = s.frontmatter;
        if (!(fm.get("type") instanceof String typeName)) {
            s.violations.add("no type in the frontmatter; a Document starts with a frontmatter naming its type");
            return;
        }
        var type = store.types().type(typeName);
        if (type.isEmpty()) {
            s.violations.add("Unknown Document Type '" + typeName + "'");
            return;
        }
        s.type = type.get();
        for (var field : ASSIGNED) {
            if (fm.containsKey(field)) {
                s.violations.add("frontmatter." + field + " is assigned by the import; drop it from the file");
            }
        }
        for (var field : List.of("created", "refs")) {
            if (!fm.containsKey(field)) {
                s.violations.add("frontmatter." + field + " is required");
            }
        }
        if (fm.containsKey("handle")) {
            var handle = Handle.parse(String.valueOf(fm.get("handle")));
            if (handle.isEmpty()) {
                s.violations.add("handle '" + fm.get("handle") + "' is no Handle");
            } else if (!handle.get().prefix().equals(s.type.prefix())) {
                s.violations.add("handle " + handle.get() + " is no " + s.type.name() + " Handle ("
                        + s.type.prefix() + "-NNNN)");
            } else {
                s.given = handle.get();
            }
        }
    }

    /** Free given Handles first, so a file without one never takes another file's; then the next free ones. */
    private void assignHandles(List<Source> sources) {
        var claimed = new HashSet<Handle>();
        var retired = new HashSet<>(store.retired());
        var index = store.index();
        for (var s : sources) {
            if (s.type != null && s.given != null && index.get(s.given).isEmpty() && !retired.contains(s.given)
                    && claimed.add(s.given)) {
                s.handle = s.given;
            }
        }
        for (var s : sources) {
            if (s.type != null && s.handle == null) {
                s.handle = store.nextHandle(s.type.prefix(), claimed);
                claimed.add(s.handle);
            }
        }
    }

    private Path target(Source s) {
        return documents.resolve(s.type.name()).resolve(DocumentStore.fileName(s.handle, s.title()));
    }

    /**
     * The source's refs, a Handle given in the source following its renumbering. Any other ref must name a Document
     * its owner knows: in the store, the source or another Tool's store.
     */
    private List<Map<String, Object>> refs(Source s, Map<Handle, Handle> renamed) {
        var out = new ArrayList<Map<String, Object>>();
        if (!(s.frontmatter.get("refs") instanceof List<?> raw)) {
            return out;
        }
        var checked = new ArrayList<String>();
        for (var item : raw) {
            if (!(item instanceof Map<?, ?> m)) {
                continue;
            }
            var ref = Pins.split(m);
            String id = String.valueOf(ref.get("id"));
            var asHandle = Handle.parse(id);
            if (asHandle.isPresent() && renamed.containsKey(asHandle.get())) {
                ref.put("id", renamed.get(asHandle.get()).toString());
            } else {
                checked.add(id);
            }
            out.add(ref);
        }
        var answers = store.references().resolve(checked);
        for (var id : checked) {
            var type = store.types().typeOf(id);
            if (type.isEmpty()) {
                s.violations.add("refs names " + id + ", which is no Handle or Document ID of a known type");
            } else if (answers.get(id).isMissing()) {
                s.violations.add("refs names " + id + ", which is no Document in " + (Scope.stored(type.get().owner())
                        ? "the store or the source" : type.get().owner() + "'s store"));
            }
        }
        return out;
    }

    /** A text field for its own component; any other value goes to {@code fields}, so the schema check names it. */
    private static String text(Source s, String key, Map<String, Object> fields) {
        var value = s.frontmatter.get(key);
        if (value == null || value instanceof String) {
            return (String) value;
        }
        fields.put(key, value);
        return null;
    }

    /**
     * A date alone becomes the start of that day in UTC, and an instant is written in the Tools' format; anything
     * else is checked by the schema as it is.
     */
    private static String created(Object value) {
        if (!(value instanceof String text)) {
            return value == null ? null : String.valueOf(value);
        }
        try {
            return Timestamps.format(DATE.matcher(text).matches()
                    ? LocalDate.parse(text).atStartOfDay(ZoneOffset.UTC).toInstant() : Instant.parse(text));
        } catch (DateTimeParseException e) {
            return text;
        }
    }

    private static String schemaHint(Scope scope) {
        return "at-doc schema" + (scope.types().isEmpty() ? " <type>" : " " + String.join(" ",
                new TreeSet<>(scope.types())));
    }

    private static String display(String source) {
        String text = source.replace('\\', '/');
        while (text.length() > 1 && text.endsWith("/")) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }
}
