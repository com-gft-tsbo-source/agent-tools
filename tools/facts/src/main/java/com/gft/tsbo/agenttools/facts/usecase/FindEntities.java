package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.Page;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.filter.FieldData;
import com.gft.tsbo.agenttools.common.domain.filter.FieldObjects;
import com.gft.tsbo.agenttools.common.domain.filter.FilterExpression;
import com.gft.tsbo.agenttools.common.domain.filter.FilterType;
import com.gft.tsbo.agenttools.common.domain.filter.Glob;
import com.gft.tsbo.agenttools.common.domain.listing.Listing;
import com.gft.tsbo.agenttools.facts.domain.Entity;
import com.gft.tsbo.agenttools.facts.domain.Kind;
import com.gft.tsbo.agenttools.facts.domain.KindRegistry;
import com.gft.tsbo.agenttools.facts.port.ScanStore;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** {@code find}: the entities of the current Scan that match every filter (Finding and ingesting Facts items 1, 2). */
public final class FindEntities {

    private static final String ATTRS = "attrs";

    /**
     * What {@code find} answers.
     *
     * @param body    {@code {scan, total, entities}}
     * @param objects the entities shown, with the kinds in scope as their types
     * @param listing the Markdown view
     */
    public record Found(Map<String, Object> body, FieldObjects objects, Listing listing) {
    }

    private final ScanStore store;
    private final Clock clock;

    public FindEntities(ScanStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /**
     * @param kinds  the entity kinds to look among; empty for all
     * @param path   a glob over the paths, or {@code null}
     * @param filter Filter Expressions
     * @throws ToolException usage (exit 2) for an unknown kind or a wrong filter, not found (exit 3) without a Scan
     */
    public Found find(KindRegistry registry, List<String> kinds, String path, List<String> filter, Page page) {
        var types = scope(registry, kinds).stream().map(FindEntities::type).toList();
        var names = types.stream().map(FilterType::name).toList();
        var expression = FilterExpression.of(filter, types, clock);
        var glob = path == null ? null : Glob.of(path);
        var scan = CurrentScan.of(store);
        var matches = scan.entities().stream().filter(e -> names.contains(e.kind())
                && (glob == null || glob.matches(e.location().path()))
                && expression.matches(fields(e, types))).toList();
        var shown = page.apply(matches);
        var body = new LinkedHashMap<String, Object>();
        body.put("scan", scan.manifest().id());
        body.put("total", matches.size());
        body.put("entities", shown.stream().map(Entity::toTree).toList());
        return new Found(body, new FieldObjects(types, shown.stream().map(e -> fields(e, types)).toList()),
                listing(matches.size(), shown));
    }

    /** The entity kinds {@code find} can ask for, as the types of a Filter Expression. */
    public static List<FilterType> types(KindRegistry registry) {
        return scope(registry, List.of()).stream().map(FindEntities::type).toList();
    }

    private static Collection<Kind> scope(KindRegistry registry, List<String> names) {
        var entities = new LinkedHashMap<String, Kind>();
        registry.kinds().stream().filter(k -> !k.relation()).forEach(k -> entities.put(k.name(), k));
        if (names.isEmpty()) {
            return entities.values();
        }
        var chosen = new LinkedHashMap<String, Kind>();
        for (var name : names) {
            if (!entities.containsKey(name)) {
                var relation = registry.kinds().stream().anyMatch(k -> k.name().equals(name));
                throw ToolException.usage("--kind '" + name + "' is " + (relation
                        ? "a relation, and find returns entities only" : "no declared kind")
                        + "; the entity kinds are " + String.join(", ", entities.keySet()) + ".");
            }
            chosen.put(name, entities.get(name));
        }
        return chosen.values();
    }

    private static FilterType type(Kind kind) {
        var fields = new LinkedHashMap<String, Schema>();
        fields.put("id", Schema.ofType("string"));
        fields.put("kind", new Schema("string", null, Map.of(), List.of(), null, List.of(kind.name()), null, null,
                false));
        for (var name : List.of("name", "path", "lines", "hash", "extractor")) {
            fields.put(name, Schema.ofType("string"));
        }
        var attrs = kind.attrs();
        if (attrs == null || attrs.properties().isEmpty() && !attrs.closed()) {
            fields.put(ATTRS, Schema.ofType("object"));
        } else if (!attrs.properties().isEmpty()) {
            fields.put(ATTRS, attrs);
        }
        // Without attributes the field stays undeclared: any name would be accepted below an object without properties.
        return new FilterType(kind.name(), new Schema("object", null, fields, List.of(), null, List.of(), null, null,
                false), Map.of());
    }

    /** The entity's fields, an attribute its kind declares but it lacks as {@code null}, as a Print Template expects. */
    private static FieldData fields(Entity entity, List<FilterType> types) {
        var attrs = new LinkedHashMap<String, Object>();
        types.stream().filter(t -> t.name().equals(entity.kind())).map(t -> t.schema().properties().get(ATTRS))
                .filter(s -> s != null).forEach(s -> s.properties().keySet().forEach(name -> attrs.put(name, null)));
        attrs.putAll(entity.attrs());
        var fields = entity.toTree();
        fields.put(ATTRS, attrs);
        return new FieldData(entity.kind(), fields, Map.of());
    }

    private static Listing listing(int total, List<Entity> shown) {
        var rows = new ArrayList<List<Listing.Cell>>();
        for (var entity : shown) {
            rows.add(List.of(new Listing.Plain(entity.id()), new Listing.Plain(entity.name()),
                    new Listing.Plain(entity.location().lines()), new Listing.Plain(entity.attrs().entrySet().stream()
                            .map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(", ")))));
        }
        return new Listing(total, "entities", List.of("id", "name", "lines", "attrs"), rows);
    }
}
