package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.Page;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.filter.FieldData;
import com.gft.tsbo.agenttools.common.domain.filter.FieldObjects;
import com.gft.tsbo.agenttools.common.domain.filter.FieldPath;
import com.gft.tsbo.agenttools.common.domain.filter.FilterExpression;
import com.gft.tsbo.agenttools.common.domain.filter.FilterHelp;
import com.gft.tsbo.agenttools.common.domain.filter.FilterType;
import com.gft.tsbo.agenttools.common.domain.document.Coverage;
import com.gft.tsbo.agenttools.common.domain.document.DocumentQuery;
import com.gft.tsbo.agenttools.common.domain.document.Scope;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

/**
 * Reading the Documents of a Workspace (Document queries): {@code find}, {@code list}, {@code show} and
 * {@code reindex}, over a Tool's store and its index. Every call first refreshes the index from the files that
 * changed.
 */
public final class Documents {

    /**
     * The filters of {@code find} and {@code list}, as given on the command line.
     *
     * @param filter the Filter Expressions, combined with AND
     * @param all    whether Documents with a hidden status are included
     * @param fields fields added to each summary: stored fields, dot paths and Virtual Fields
     */
    public record Filters(List<String> types, List<String> filter, boolean all, String refTo, String rel,
                          String refFrom, String covers, String grep, List<String> fields) {
    }

    /** A response body and the Documents it shows, for {@code --format fields:} and {@code print:}. */
    public record Found(Map<String, Object> body, FieldObjects objects) {
    }

    private record Match(Entry entry, FieldData fields) {
    }

    private final DocumentStore store;
    private final Clock clock;
    private final Set<String> hidden;

    /** @param hidden the statuses {@code find} and {@code list} leave out without {@code --all} */
    public Documents(DocumentStore store, Clock clock, Set<String> hidden) {
        this.store = store;
        this.clock = clock;
        this.hidden = Set.copyOf(hidden);
    }

    /** The {@code --help} lines of {@code --filter} for the types of {@code scope} among {@code types}. */
    public static List<String> filterHelp(Scope scope, Collection<DocumentType> types) {
        return FilterHelp.lines(filterTypes(types.stream().filter(t -> scope.includes(t.name())).toList()));
    }

    /** The {@code --help} line of {@code --type}: the names of the types of {@code scope}, sorted. */
    public static List<String> typeNames(Scope scope, Collection<DocumentType> types) {
        return List.of(String.join(", ", types.stream().map(DocumentType::name).filter(scope::includes).sorted()
                .toList()));
    }

    /**
     * {@code {total, documents}}: the matching summaries in Handle order, limited to {@code page}; {@code total}
     * counts all matches. {@code find} and {@code list} share it; only {@code find} is an Agent Command.
     */
    public Found find(Scope scope, Filters filters, Page page) {
        var types = filterTypes(schemas(scope, types(scope, filters.types())));
        var matches = matches(scope, filters, types);
        var shown = page.apply(matches);
        var result = new LinkedHashMap<String, Object>();
        result.put("total", (long) matches.size());
        result.put("documents", summaries(shown, filters.fields()));
        return new Found(result, new FieldObjects(types, shown.stream().map(Match::fields).toList()));
    }

    /** The entries {@code find} selects for {@code filters}, all of them, in Handle order ({@code graph}). */
    public List<Entry> select(Scope scope, Filters filters) {
        return matches(scope, filters, filterTypes(schemas(scope, types(scope, filters.types())))).stream()
                .map(Match::entry).toList();
    }

    /**
     * {@code {handle, path, frontmatter, body}} of one Document.
     *
     * @throws ToolException not found (exit 3); usage (exit 2) when it lies outside the scope
     */
    public Found show(Scope scope, String idOrHandle) {
        var stored = store.read(idOrHandle);
        var entry = stored.entry();
        if (!scope.includes(entry.type())) {
            throw ToolException.usage(scope.refusal(entry.handle().toString(), entry.type(),
                    Scope.owner(store.types(), entry.type()), "show"));
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("handle", entry.handle().toString());
        result.put("path", entry.path());
        result.put("frontmatter", stored.document().frontmatter());
        result.put("body", stored.document().body());
        var fm = stored.document().frontmatter();
        var type = store.types().type(entry.type()).orElseThrow();
        return new Found(result, new FieldObjects(filterTypes(List.of(type)), List.of(new FieldData(entry.type(), fm,
                FieldData.common(fm, entry.path(), entry.modified())))));
    }

    /** {@code {documents, skipped}}: rebuilds the index from the files. */
    public Map<String, Object> reindex() {
        var reindexed = store.reindex();
        var result = new LinkedHashMap<String, Object>();
        result.put("documents", (long) reindexed.index().entries().size());
        result.put("skipped", reindexed.skipped());
        return result;
    }

    // --- querying

    private List<Match> matches(Scope scope, Filters filters, List<FilterType> filterTypes) {
        var index = store.index();
        var types = filters.types();
        var filter = FilterExpression.of(filters.filter(), filterTypes, clock);
        for (var field : filters.fields()) {
            if (filterTypes.stream().noneMatch(t -> t.kind(field).isPresent())) {
                throw ToolException.usage("--fields: no type among " + filterTypes.stream().map(FilterType::name)
                        .collect(Collectors.joining(", ")) + " has the field '" + field + "'.");
            }
        }
        if (filters.rel() != null && filters.refTo() == null && filters.refFrom() == null) {
            throw ToolException.usage("--rel needs --ref-to or --ref-from.");
        }
        Set<String> refTo = null;
        if (filters.refTo() != null) {
            var target = resolve(filters.refTo());
            refTo = Set.of(target.id().toString(), target.handle().toString());
        }
        Set<String> refFrom = null;
        if (filters.refFrom() != null) {
            refFrom = new HashSet<>();
            for (var ref : maps(resolve(filters.refFrom()).frontmatter().get("refs"))) {
                if (ref.get("id") instanceof String id && (filters.rel() == null || filters.rel().equals(ref.get("rel")))) {
                    refFrom.add(id);
                }
            }
        }
        Coverage covers = null;
        if (filters.covers() != null) {
            covers = Coverage.parse(filters.covers()).orElseThrow(() -> ToolException.usage("--covers '"
                    + filters.covers() + "' is not <path|glob>[:<lines>] with lines like 42 or 10-42."));
        }
        var allowed = new LinkedHashSet<>(types);
        if (allowed.isEmpty()) {
            allowed.addAll(scope.types());
        }
        var query = new DocumentQuery(allowed, filter, filters.all(), hidden, refTo, filters.rel(), refFrom, covers);
        var grep = grep(filters.grep());
        var out = new ArrayList<Match>();
        for (var e : index.entries()) {
            var fields = new FieldData(e.type(), e.frontmatter(), FieldData.common(e.frontmatter(), e.path(),
                    e.modified()));
            if (query.matches(e.id().toString(), e.handle().toString(), fields)
                    && (grep == null || grep.matcher(store.read(e.id().toString()).document().body()).find())) {
                out.add(new Match(e, fields));
            }
        }
        return out;
    }

    /** The {@code --type} values, checked to be known and within the scope. */
    private List<String> types(Scope scope, List<String> given) {
        for (var type : given) {
            if (store.types().type(type).isEmpty()) {
                throw ToolException.usage("Unknown Document Type '" + type + "'.");
            }
            if (!scope.includes(type)) {
                throw ToolException.usage(scope.refusal(type, Scope.owner(store.types(), type), "list"));
            }
        }
        return given;
    }

    /** The types whose effective schemas fields are checked against: the given ones, else all in the scope. */
    private List<DocumentType> schemas(Scope scope, List<String> types) {
        if (!types.isEmpty()) {
            return types.stream().map(t -> store.types().type(t).orElseThrow()).toList();
        }
        return store.types().types().stream().filter(t -> scope.includes(t.name())).toList();
    }

    /** The types as a Filter Expression sees them: effective schema plus the Virtual Fields. */
    private static List<FilterType> filterTypes(List<DocumentType> types) {
        return types.stream().map(t -> new FilterType(t.name(), t.schema(), FieldData.commonKinds())).toList();
    }

    private Entry resolve(String idOrHandle) {
        return store.index().find(idOrHandle)
                .orElseThrow(() -> new ToolException(Problem.notFound("No Document " + idOrHandle + ".")));
    }

    private static Pattern grep(String regex) {
        if (regex == null) {
            return null;
        }
        try {
            return Pattern.compile(regex);
        } catch (PatternSyntaxException e) {
            throw ToolException.usage("--grep '" + regex + "' is not a regular expression: " + e.getDescription()
                    + ".");
        }
    }

    /**
     * Per match {@code id, handle, type, title, status, path}, then the requested fields: a Virtual Field's value, a
     * dot path's values, a stored field as stored.
     */
    private static List<Map<String, Object>> summaries(Collection<Match> matches, List<String> fields) {
        var out = new ArrayList<Map<String, Object>>();
        for (var match : matches) {
            var e = match.entry();
            var summary = new LinkedHashMap<String, Object>();
            summary.put("id", e.id().toString());
            summary.put("handle", e.handle().toString());
            summary.put("type", e.type());
            summary.put("title", e.frontmatter().get("title"));
            summary.put("status", e.frontmatter().get("status"));
            summary.put("path", e.path());
            for (var field : fields) {
                var virtual = match.fields().virtuals().get(field);
                summary.putIfAbsent(field, virtual != null ? virtual.get() : field.contains(".")
                        ? FieldPath.values(e.frontmatter(), field) : e.frontmatter().get(field));
            }
            out.add(summary);
        }
        return out;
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
