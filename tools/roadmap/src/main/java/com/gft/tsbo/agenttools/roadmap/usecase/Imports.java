package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.RelativeLinks;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Creation;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.roadmap.domain.Operations;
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
import java.util.regex.Pattern;

/**
 * {@code import-batch} (Detailing the roadmap import items 2 to 4): Maps and tickets that already have a past, mapped
 * by a Tool reading another format, written all or none. A Document keeps its wished Handle when it is free, its
 * status and the Tool fields an import may set, and its dated History; its relative links are rebased from its
 * source file to its new file.
 */
public final class Imports {

    /** The Tool fields an import sets; at-roadmap keeps the others. */
    private static final Set<String> SET_BY_IMPORT = Set.of("gist", "reason", "resolved");

    /** Fields that {@link NewDocument} carries in its own components, or that the store sets. */
    private static final Set<String> OWN = Set.of("title", "updated", "refs", "content-revision");

    /** The statuses a ticket is imported in: never claimed, as there is no Run. */
    private static final List<String> TICKET_STATUSES = List.of("open", "resolved", "out-of-scope", "withdrawn");

    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private final Writes writes;
    private final Path workspace;
    private final Path workingDirectory;

    /**
     * @param workspace        the Workspace root; a type's Documents go to {@code <workspace>/roadmap/<type>/}
     * @param workingDirectory what each Document's {@code source} is resolved against
     */
    public Imports(Writes writes, Path workspace, Path workingDirectory) {
        this.writes = writes;
        this.workspace = workspace;
        this.workingDirectory = workingDirectory;
    }

    /** One Document of the batch as given, and what it becomes. */
    private static final class Item {
        final Map<String, Object> given;
        final String key;
        final String type;
        final List<String> violations = new ArrayList<>();
        Handle wished;
        Handle handle;
        Path source;
        Path target;
        List<Map<String, Object>> refs = List.of();
        List<String> dependsOn = List.of();
        String map;

        Item(Map<String, Object> given) {
            this.given = given;
            this.key = (String) given.get("key");
            this.type = (String) given.get("type");
        }

        String text(String field) {
            return given.get(field) instanceof String s ? s : null;
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> list(String field) {
            return given.get(field) instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> fields() {
            return given.get("fields") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        }
    }

    /**
     * {@code {documents: [{key, handle, renumbered, id, path}]}}, in the order given; {@code id} is empty after a dry
     * run.
     *
     * @throws ToolException rejected (exit 5) with {@code documents: [{key, violations}]} when a Document breaks a
     *                       rule; nothing is written then
     */
    public Map<String, Object> importBatch(boolean dryRun, List<Map<String, Object>> documents) {
        var items = documents.stream().map(Item::new).toList();
        var store = writes.store();
        var keys = new HashSet<String>();
        for (var item : items) {
            if (!keys.add(item.key)) {
                item.violations.add("key '" + item.key + "' is given twice; each Document of the batch has its own");
            }
            checkStatus(item);
            var wished = item.text("handle");
            if (wished != null) {
                var handle = Handle.parse(wished);
                var prefix = store.types().type(item.type).orElseThrow().prefix();
                if (handle.isEmpty() || !handle.get().prefix().equals(prefix)) {
                    item.violations.add("handle '" + wished + "' is no " + item.type + " Handle (" + prefix
                            + "-NNNN)");
                } else {
                    item.wished = handle.get();
                }
            }
            item.fields().keySet().stream().filter(f -> OWN.contains(f)
                    || RoadmapPolicy.TOOL_FIELDS.contains(f) && !SET_BY_IMPORT.contains(f)).sorted()
                    .forEach(f -> item.violations.add("fields." + f + " is kept by at-roadmap; an import sets only "
                            + "gist, reason and resolved of its fields"));
        }
        assignHandles(items);
        var byKey = new HashMap<String, Item>();
        var moved = new HashMap<Path, Path>();
        for (var item : items) {
            byKey.putIfAbsent(item.key, item);
            item.source = workingDirectory.resolve(item.text("source")).normalize();
            item.target = workspace.resolve("roadmap").resolve(item.type)
                    .resolve(DocumentStore.fileName(item.handle, item.text("title")));
            moved.putIfAbsent(item.source, item.target);
        }
        var creations = new ArrayList<Creation>();
        for (var item : items) {
            refs(item, byKey);
            creations.add(new Creation(document(item, moved), item.handle));
        }
        var cycles = new Blocking(store.index()).cycles(items.stream().map(i -> new Blocking.Node(
                i.handle.toString(), i.handle.toString(), i.type, i.dependsOn, i.map)).toList());
        var checked = store.check(creations);
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            if (cycles.containsKey(item.handle.toString())) {
                item.violations.add(cycles.get(item.handle.toString()));
            }
            item.violations.addAll(checked.get(i));
        }
        refuseBroken(items);
        var out = new ArrayList<Object>();
        if (dryRun) {
            items.forEach(item -> out.add(view(item, "", workspace.relativize(item.target).toString()
                    .replace('\\', '/'))));
        } else {
            var stored = store.createAll(creations);
            for (int i = 0; i < items.size(); i++) {
                var entry = stored.get(i).entry();
                out.add(view(items.get(i), entry.id().toString(), entry.path()));
            }
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("documents", out);
        return result;
    }

    private static void checkStatus(Item item) {
        var status = item.text("status");
        if (RoadmapPolicy.MAP.equals(item.type) && !"active".equals(status)) {
            item.violations.add("a Map is imported active, not " + status);
        } else if (RoadmapPolicy.TICKET.equals(item.type) && !TICKET_STATUSES.contains(status)) {
            item.violations.add("a ticket is imported open, resolved, out-of-scope or withdrawn, not " + status);
        }
    }

    /** Free wished Handles first, so a Document without one never takes another's; then the next free ones. */
    private void assignHandles(List<Item> items) {
        var store = writes.store();
        var claimed = new HashSet<Handle>();
        var retired = new HashSet<>(store.retired());
        for (var item : items) {
            if (item.wished != null && store.index().get(item.wished).isEmpty() && !retired.contains(item.wished)
                    && claimed.add(item.wished)) {
                item.handle = item.wished;
            }
        }
        for (var item : items) {
            if (item.handle == null) {
                item.handle = store.nextHandle(store.types().type(item.type).orElseThrow().prefix(), claimed);
                claimed.add(item.handle);
            }
        }
    }

    /**
     * The refs as the store takes them, ordered {@code part-of}, {@code depends-on}, the rest: a key becomes the
     * Handle its Document gets, an id or handle stays for the store to resolve through its owner.
     */
    private void refs(Item item, Map<String, Item> byKey) {
        var partOf = new ArrayList<Map<String, Object>>();
        var dependsOn = new ArrayList<Map<String, Object>>();
        var others = new ArrayList<Map<String, Object>>();
        var blocking = new ArrayList<String>();
        var index = writes.store().index();
        for (var given : item.list("refs")) {
            var rel = String.valueOf(given.get("rel"));
            var named = List.of("key", "id", "handle").stream().filter(given::containsKey).toList();
            if (named.size() != 1) {
                item.violations.add("a ref names its target by one of key, id or handle, not " + named);
                continue;
            }
            String target;
            String node;
            if (given.get("key") instanceof String key) {
                var other = byKey.get(key);
                if (other == null) {
                    item.violations.add("a " + rel + " ref names key '" + key + "', which is no Document of the "
                            + "batch");
                    continue;
                }
                target = other.handle.toString();
                node = target;
            } else {
                target = String.valueOf(given.get(named.get(0)));
                var entry = index.find(target);
                node = entry.map(e -> e.id().toString()).orElse(target);
                if (RoadmapPolicy.PART_OF.equals(rel) && entry.map(Entry::frontmatter)
                        .map(fm -> "reached".equals(fm.get("status"))).orElse(false)) {
                    item.violations.add(target + " is reached; open fog in a new Map");
                }
            }
            var ref = new LinkedHashMap<String, Object>();
            ref.put("id", target);
            ref.put("rel", rel);
            if (RoadmapPolicy.PART_OF.equals(rel)) {
                partOf.add(ref);
                if (item.map == null) {
                    item.map = node;
                }
            } else if (RoadmapPolicy.DEPENDS_ON.equals(rel)) {
                dependsOn.add(ref);
                blocking.add(node);
            } else {
                others.add(ref);
            }
        }
        var refs = new ArrayList<Map<String, Object>>(partOf);
        refs.addAll(dependsOn);
        refs.addAll(others);
        item.refs = refs;
        item.dependsOn = blocking;
    }

    /** The Document as the store writes it, its lint rules checked: fields, rebased body, History. */
    private NewDocument document(Item item, Map<Path, Path> moved) {
        var fields = new LinkedHashMap<String, Object>();
        item.fields().forEach((field, value) -> {
            if (!OWN.contains(field) && (!RoadmapPolicy.TOOL_FIELDS.contains(field)
                    || SET_BY_IMPORT.contains(field))) {
                fields.put(field, value);
            }
        });
        if ("resolved".equals(item.text("status")) && !fields.containsKey("resolved")) {
            fields.put("resolved", writes.now());
        }
        tasks(item, fields);
        var body = RelativeLinks.relocate(item.text("body"), item.source.getParent(), item.target.getParent(),
                moved);
        for (var entry : item.list("history")) {
            var at = instant(String.valueOf(entry.get("at")));
            if (at == null) {
                item.violations.add("history at '" + entry.get("at") + "' is no date or instant");
                continue;
            }
            var text = RelativeLinks.relocate(String.valueOf(entry.get("text")), item.source.getParent(),
                    item.target.getParent(), moved);
            body = History.append(body, at, null, writes.author(), null, Operations.IMPORT, text);
        }
        body = History.append(body, writes.now(), 1L, writes.author(), null, Operations.IMPORT, "imported");
        var fm = new LinkedHashMap<String, Object>(fields);
        fm.put("type", item.type);
        fm.put("status", item.text("status"));
        fm.put("refs", item.refs);
        var store = writes.store();
        for (var issue : RoadmapPolicy.issues(store.types(), ref -> store.index().find(ref).map(Entry::frontmatter),
                item.handle.toString(), item.type, fm, body)) {
            item.violations.add(issue.message());
        }
        return new NewDocument(item.type, item.text("title"), item.text("status"), writes.author(), null, item.refs,
                fields, body, item.target.getParent());
    }

    /**
     * The ticket's {@code tasks} by their Handles, resolved as {@code ticket create} resolves them (Detailing T-0068
     * item 3); each one that does not resolve is a violation of the Document.
     */
    @SuppressWarnings("unchecked")
    private void tasks(Item item, Map<String, Object> fields) {
        if (!(fields.get(RoadmapPolicy.TASKS) instanceof List<?> given) || given.isEmpty()) {
            return;
        }
        try {
            fields.put(RoadmapPolicy.TASKS, writes.tasks(given.stream().map(String::valueOf).toList()));
        } catch (ToolException e) {
            if (e.problem().extensions().get("violations") instanceof List<?> violations) {
                item.violations.addAll((List<String>) violations);
            } else {
                item.violations.add(e.problem().detail());
            }
        }
    }

    /** A date alone is the start of that day in UTC; {@code null} when the text is neither date nor instant. */
    private static String instant(String text) {
        try {
            return Timestamps.format(DATE.matcher(text).matches()
                    ? LocalDate.parse(text).atStartOfDay(ZoneOffset.UTC).toInstant() : Instant.parse(text));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static void refuseBroken(List<Item> items) {
        var views = new ArrayList<Object>();
        var lines = new ArrayList<String>();
        for (var item : items) {
            if (!item.violations.isEmpty()) {
                var view = new LinkedHashMap<String, Object>();
                view.put("key", item.key);
                view.put("violations", List.copyOf(item.violations));
                views.add(view);
                lines.add(item.key + ": " + String.join("; ", item.violations.stream()
                        .map(v -> v.endsWith(".") ? v.substring(0, v.length() - 1) : v).toList()));
            }
        }
        if (!views.isEmpty()) {
            throw new ToolException(Problem.rejected(views.size() + " of " + items.size() + " Documents break the "
                    + "rules: " + String.join(" | ", lines) + ". Nothing was written.").with("documents", views));
        }
    }

    private static Map<String, Object> view(Item item, String id, String path) {
        var view = new LinkedHashMap<String, Object>();
        view.put("key", item.key);
        view.put("handle", item.handle.toString());
        view.put("renumbered", item.wished == null || item.wished.equals(item.handle) ? "" : item.wished.toString());
        view.put("id", id);
        view.put("path", path);
        return view;
    }
}
