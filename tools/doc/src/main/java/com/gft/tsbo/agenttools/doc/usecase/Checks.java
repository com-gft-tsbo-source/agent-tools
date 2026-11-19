package com.gft.tsbo.agenttools.doc.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentId;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue.Severity;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.FindingKinds;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Skipped;
import com.gft.tsbo.agenttools.doc.domain.Scope;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Checking Documents (Spec/ADR tool and document store): {@code lint} with every rule and a severity per issue,
 * {@code validate} against the effective schema only, {@code schema} to print types' effective schemas. Errors
 * of {@code lint} and {@code validate} are rejected (exit 5) with the issues in the problem details.
 */
public final class Checks {

    private final DocumentStore store;
    private final TextFiles files;
    private final DocumentCodec codec;
    private final Path workingDirectory;

    /** @param workingDirectory what {@code validate} resolves file arguments against */
    public Checks(DocumentStore store, TextFiles files, DocumentCodec codec, Path workingDirectory) {
        this.store = store;
        this.files = files;
        this.codec = codec;
        this.workingDirectory = workingDirectory;
    }

    /**
     * {@code {documents, errors, warnings, issues}} for the named Documents, or for all in the scope plus the files
     * in its directories that could not be indexed.
     *
     * @throws ToolException not found (exit 3), usage (exit 2) for a Document outside the scope, rejected (exit 5)
     *                       when there are errors
     */
    public Map<String, Object> lint(Scope scope, List<String> documents) {
        var refreshed = store.refresh();
        var index = refreshed.index();
        var entries = new LinkedHashSet<Entry>();
        var skipped = new ArrayList<Skipped>();
        if (documents.isEmpty()) {
            index.entries().stream().filter(e -> scope.includes(e.type())).forEach(entries::add);
            refreshed.skippedFiles().stream().filter(s -> scope.includes(directoryType(s.path())))
                    .forEach(skipped::add);
        } else {
            for (var document : documents) {
                var entry = index.find(document)
                        .orElseThrow(() -> new ToolException(Problem.notFound("No Document " + document + ".")));
                if (!scope.includes(entry.type())) {
                    throw ToolException.usage(entry.handle() + " is a " + entry.type() + "; " + scope.executable()
                            + " lints only " + scope.describe() + ". Use at-doc lint " + entry.handle() + ".");
                }
                entries.add(entry);
            }
        }
        var issues = new ArrayList<DocumentIssue>();
        for (var entry : entries) {
            try {
                issues.addAll(issues(store.read(entry.id().toString()), index));
            } catch (ToolException e) {
                issues.add(DocumentIssue.error(entry.handle().toString(), e.problem().detail()));
            }
        }
        skipped.forEach(s -> issues.add(DocumentIssue.error(s.path(), "not indexed: " + s.reason())));
        return report(entries.size(), issues, "in the Documents");
    }

    /**
     * What {@code lint} reports for one Document: the store's rules, unresolved refs and hand edits the Tool did not
     * record, which are errors for a Tool field, and for a Document that is no draft or has an open successor.
     */
    List<DocumentIssue> issues(DocumentStore.Stored stored, DocumentIndex index) {
        var handle = stored.entry().handle().toString();
        var issues = new ArrayList<>(store.lint(stored));
        issues.addAll(unresolvedRefs(handle, stored.document().frontmatter(), index));
        if (Reviews.TYPE.equals(stored.entry().type())) {
            issues.addAll(reviewedTask(handle, stored.document().frontmatter()));
        }
        var edit = store.handEdit(stored).filter(DocumentStore.HandEdit::edited);
        if (edit.isPresent() && !edit.get().toolFields().isEmpty()) {
            issues.add(DocumentIssue.error(handle, "hand edit of Tool fields: " + Writes.describe(edit.get()
                    .toolFields()) + "; every write is refused until they are restored."));
        } else if (edit.isPresent()) {
            var status = stored.document().frontmatter().get("status");
            var open = Writes.openSuccessor(index, stored.entry());
            if (!"draft".equals(status) || open.isPresent()) {
                issues.add(DocumentIssue.error(handle, "hand edit of a frozen Document ("
                        + (open.isPresent() ? "open successor " + open.get().handle() : String.valueOf(status))
                        + "); rework it from review, or supersede it."));
            }
        }
        return issues;
    }

    /**
     * {@code {documents, errors, warnings, issues}}: each Document or file against the effective schema of its
     * type, a Finding also against its Finding Kind.
     *
     * @param targets Handles, Document IDs or files, relative to the working directory
     * @throws ToolException not found (exit 3), rejected (exit 5) on violations
     */
    public Map<String, Object> validate(List<String> targets) {
        var index = store.index();
        var frontmatters = new LinkedHashMap<String, Map<String, Object>>();
        var issues = new ArrayList<DocumentIssue>();
        for (var target : targets) {
            var entry = index.find(target);
            if (entry.isPresent()) {
                frontmatters.put(entry.get().handle().toString(),
                        store.read(entry.get().id().toString()).document().frontmatter());
            } else if (DocumentId.parse(target).isPresent() || Handle.parse(target).isPresent()) {
                throw new ToolException(Problem.notFound("No Document " + target + "."));
            } else {
                var text = files.read(workingDirectory.resolve(target).normalize()).orElseThrow(() ->
                        new ToolException(Problem.notFound("No Document or file '" + target + "'.")));
                try {
                    frontmatters.put(target, codec.parse(text).frontmatter());
                } catch (RuntimeException e) {
                    issues.add(DocumentIssue.error(target, "not a Document: " + e.getMessage()));
                }
            }
        }
        var types = store.types();
        frontmatters.forEach((name, fm) -> {
            var violations = new ArrayList<>(types.check(fm));
            if ("finding".equals(fm.get("type")) && violations.isEmpty()) {
                violations.addAll(types.findingKinds().check(fm, null));
            }
            violations.forEach(v -> issues.add(DocumentIssue.error(name, v)));
        });
        return report(targets.size(), issues, "against the schemas");
    }

    /**
     * {@code {types: [{type, prefix, sources, kinds | kind, schema}]}}: the named types, or all, in name order.
     * {@code finding} lists its Finding Kinds; with {@code kind} its {@code items} are that kind's item schema.
     *
     * @param kind {@code null}, or a Finding Kind; only with the single type {@code finding}
     * @throws ToolException not found (exit 3) for an unknown type or kind, usage (exit 2) for a misplaced kind
     */
    public Map<String, Object> schema(List<String> typeNames, String kind) {
        var types = store.types();
        if (kind != null && !typeNames.equals(List.of("finding"))) {
            throw ToolException.usage("--kind only with the type finding: at-doc schema finding --kind " + kind
                    + ".");
        }
        var names = new TreeSet<>(typeNames.isEmpty() ? types.types().stream().map(DocumentType::name).toList()
                : typeNames);
        var out = new ArrayList<Object>();
        for (var name : names) {
            var type = types.type(name).orElseThrow(() -> new ToolException(Problem.notFound(
                    "No Document Type '" + name + "'; known are " + new TreeSet<>(types.types().stream()
                            .map(DocumentType::name).toList()) + ".")));
            var result = new LinkedHashMap<String, Object>();
            result.put("type", type.name());
            result.put("prefix", type.prefix());
            result.put("sources", type.sources());
            if (kind != null) {
                var narrowed = types.findingKinds().kind(kind).orElseThrow(() -> new ToolException(Problem.notFound(
                        "No Finding Kind '" + kind + "'; known are "
                                + new TreeSet<>(types.findingKinds().names()) + ".")));
                result.put("kind", kind);
                result.put("schema", narrowed(type.schemaTree(), narrowed));
            } else {
                if (type.name().equals("finding")) {
                    result.put("kinds", kinds(types.findingKinds()));
                }
                result.put("schema", type.schemaTree());
            }
            out.add(result);
        }
        return Map.of("types", out);
    }

    /** {@code [{name, description, items, key}]} in name order; {@code key} is the x-key pattern or empty. */
    private static List<Object> kinds(FindingKinds kinds) {
        var out = new ArrayList<Object>();
        for (var name : new TreeSet<>(kinds.names())) {
            var kind = kinds.kind(name).orElseThrow();
            var view = new LinkedHashMap<String, Object>();
            view.put("name", name);
            view.put("description", kind.description() == null ? "" : kind.description());
            view.put("items", kind.itemsAllowed());
            view.put("key", kind.keyPattern() == null ? "" : kind.keyPattern().pattern());
            out.add(view);
        }
        return out;
    }

    /** The Finding schema with {@code kind} fixed and {@code items} replaced by the kind's (or forbidden). */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> narrowed(Map<String, Object> finding, FindingKinds.Kind kind) {
        var schema = new LinkedHashMap<>(finding);
        var properties = new LinkedHashMap<>((Map<String, Object>) finding.get("properties"));
        var kindField = new LinkedHashMap<>((Map<String, Object>) properties.get("kind"));
        kindField.put("enum", List.of(kind.name()));
        properties.put("kind", kindField);
        var items = new LinkedHashMap<>((Map<String, Object>) properties.get("items"));
        if (kind.itemsAllowed()) {
            items.put("items", kind.itemTree());
        } else {
            items.remove("items");
            items.put("description", "A '" + kind.name() + "' Finding has no items; put the result in the body.");
            items.put("maxItems", 0L);
        }
        properties.put("items", items);
        schema.put("properties", properties);
        return schema;
    }

    /**
     * Refs to a type kept in the doc Tool's store must name a Document there; refs to another Tool's types (Tasks,
     * Runs) are checked by form only, by {@link DocumentStore#lint}.
     */
    /** A Review Report reviews exactly one Task, named by its Handle or Document ID (The review Executable). */
    private List<DocumentIssue> reviewedTask(String handle, Map<String, Object> fm) {
        var reviewed = Reviews.reviewed(fm);
        if (reviewed.isEmpty()) {
            return List.of(DocumentIssue.error(handle, "has no 'reviews' reference to a Task."));
        }
        if (reviewed.size() > 1) {
            return List.of(DocumentIssue.error(handle, "has " + reviewed.size() + " 'reviews' references; a Review "
                    + "Report reviews one Task."));
        }
        var id = reviewed.get(0);
        var prefix = DocumentId.parse(id).map(DocumentId::prefix).or(() -> Handle.parse(id).map(Handle::prefix));
        if (prefix.flatMap(p -> store.types().byPrefix(p)).filter(t -> t.name().equals("task")).isEmpty()) {
            return List.of(DocumentIssue.error(handle, "its 'reviews' reference names " + id + ", which is no Task."));
        }
        return List.of();
    }

    private List<DocumentIssue> unresolvedRefs(String handle, Map<String, Object> fm, DocumentIndex index) {
        var issues = new ArrayList<DocumentIssue>();
        if (!(fm.get("refs") instanceof List<?> refs)) {
            return issues;
        }
        for (var ref : refs) {
            if (!(ref instanceof Map<?, ?> m) || !(m.get("id") instanceof String id)) {
                continue;
            }
            var prefix = DocumentId.parse(id).map(DocumentId::prefix).or(() -> Handle.parse(id).map(Handle::prefix));
            var type = prefix.flatMap(p -> store.types().byPrefix(p));
            if (type.isPresent() && Scope.stored(type.get().name()) && index.find(id).isEmpty()) {
                issues.add(DocumentIssue.error(handle, "refs names " + id + ", which is no Document in the store."));
            }
        }
        return issues;
    }

    /** The type a file belongs to by its directory, {@code docs/<type>/}. */
    private static String directoryType(String path) {
        var parent = Path.of(path).getParent();
        return parent == null ? "" : parent.getFileName().toString();
    }

    private static Map<String, Object> report(int documents, List<DocumentIssue> issues, String where) {
        var views = new ArrayList<Object>();
        for (var issue : issues) {
            var view = new LinkedHashMap<String, Object>();
            view.put("severity", issue.severity().name().toLowerCase(Locale.ROOT));
            view.put("document", issue.handle());
            view.put("message", issue.message());
            views.add(view);
        }
        long errors = issues.stream().filter(i -> i.severity() == Severity.ERROR).count();
        long warnings = issues.size() - errors;
        if (errors > 0) {
            throw new ToolException(Problem.rejected(count(errors, "error") + " and " + count(warnings, "warning")
                    + " " + where + ".").with("errors", errors).with("warnings", warnings).with("issues", views));
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("documents", (long) documents);
        result.put("errors", errors);
        result.put("warnings", warnings);
        result.put("issues", views);
        return result;
    }

    private static String count(long n, String noun) {
        return n + " " + noun + (n == 1 ? "" : "s");
    }
}
