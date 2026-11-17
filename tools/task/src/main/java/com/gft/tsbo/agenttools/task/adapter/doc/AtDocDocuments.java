package com.gft.tsbo.agenttools.task.adapter.doc;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.port.Documents;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * {@link Documents} through {@code at-doc}'s contract, called in-process (ADR 0006). One {@code find} over every
 * status, run on the first read and kept for the rest of the invocation, answers all lookups; {@code show} is called
 * only for a full read.
 */
public final class AtDocDocuments implements Documents {

    static final String AT_DOC = "at-doc";
    static final Map<String, Object> FIND = Map.of("status", List.of("draft", "review", "approved", "superseded"),
            "fields", "refs,revision,author,created,vars,verdict,kind");

    private final InvocationContext context;
    private List<Item> items;
    private Map<String, Item> byRef;
    private Map<String, Map<String, Object>> vars;

    public AtDocDocuments(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Map<String, Object> briefVars() {
        load();
        return items.stream().filter(i -> "brief".equals(i.type()) && "approved".equals(i.status()))
                .max(Comparator.comparing(i -> Objects.toString(i.created(), "")))
                .map(i -> vars.getOrDefault(i.id(), Map.of())).orElse(Map.of());
    }

    @Override
    public Optional<Item> find(String ref) {
        load();
        return Optional.ofNullable(byRef.get(ref));
    }

    @Override
    public List<Item> derivingFrom(String id, String handle) {
        load();
        return items.stream().filter(i -> i.refersTo("derives-from", id, handle)).toList();
    }

    @Override
    public Full read(String ref) {
        var shown = Entry.map(context.call(AT_DOC, "show", Map.of("document", ref), null));
        return new Full(Entry.map(shown.get("frontmatter")), Objects.toString(shown.get("body"), ""));
    }

    /** {@code at-doc lint} reports errors as exit 5 with the issues; that is a result here. */
    @Override
    public List<Issue> lint(List<String> handles) {
        try {
            return issues(Entry.map(context.call(AT_DOC, "lint", Map.of("documents", handles), null)).get("issues"));
        } catch (ToolException e) {
            if (e.problem().exit() == ExitCode.REJECTED
                    && Entry.map(e.problem().extensions().get("problem")).get("issues") instanceof List<?> issues) {
                return issues(issues);
            }
            throw e;
        }
    }

    @Override
    public void approve(String handle, long revision) {
        context.call(AT_DOC, "approve", Map.of("document", handle, "revision", revision), null);
    }

    private void load() {
        if (items != null) {
            return;
        }
        var found = Entry.maps(Entry.map(context.call(AT_DOC, "find", FIND, null)).get("documents"));
        items = new ArrayList<>();
        byRef = new HashMap<>();
        vars = new HashMap<>();
        for (var d : found) {
            var item = new Item(string(d, "id"), string(d, "handle"), string(d, "type"), string(d, "title"),
                    string(d, "status"), string(d, "path"), Entry.maps(d.get("refs")),
                    d.get("revision") instanceof Number n ? n.longValue() : 0, string(d, "author"),
                    string(d, "created"), string(d, "verdict"), string(d, "kind"));
            items.add(item);
            byRef.put(item.id(), item);
            byRef.put(item.handle(), item);
            vars.put(item.id(), Entry.map(d.get("vars")));
        }
    }

    private static String string(Map<String, Object> map, String key) {
        return map.get(key) == null ? null : String.valueOf(map.get(key));
    }

    private static List<Issue> issues(Object raw) {
        return Entry.maps(raw).stream().map(i -> new Issue(string(i, "severity"), string(i, "document"),
                string(i, "message"))).toList();
    }
}
