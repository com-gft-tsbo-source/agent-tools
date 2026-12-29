package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.filter.FieldKind;
import com.gft.tsbo.agenttools.facts.domain.Kind;
import com.gft.tsbo.agenttools.facts.domain.KindRegistry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** {@code kinds}: the kind registry in effect, what {@code find} can ask for. */
public final class ListKinds {

    private ListKinds() {
    }

    public static Map<String, Object> list(KindRegistry registry) {
        var kinds = new ArrayList<Map<String, Object>>();
        for (var extractor : registry.extractors()) {
            for (var kind : extractor.kinds()) {
                var row = new LinkedHashMap<String, Object>();
                row.put("name", kind.name());
                row.put("type", kind.relation() ? "relation" : "entity");
                row.put("extractor", extractor.id().text());
                row.put("description", kind.description());
                if (kind.relation()) {
                    row.put("from", kind.from());
                    row.put("to", kind.to());
                }
                row.put("other-attributes", kind.attrs() == null || !kind.attrs().closed());
                row.put("attributes", attributes(kind));
                kinds.add(row);
            }
        }
        var out = new LinkedHashMap<String, Object>();
        out.put("total", kinds.size());
        out.put("kinds", kinds);
        return out;
    }

    private static List<Map<String, Object>> attributes(Kind kind) {
        if (kind.attrs() == null) {
            return List.of();
        }
        return kind.attrs().properties().entrySet().stream().map(e -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", e.getKey());
            row.put("type", type(e.getValue()));
            row.put("required", kind.attrs().required().contains(e.getKey()));
            row.put("description", e.getValue().description());
            return row;
        }).toList();
    }

    /** As the help of {@code --filter} names it, an enum by its values. */
    private static String type(Schema schema) {
        return FieldKind.of(schema).describe() + (schema.isArray() ? " list" : "");
    }
}
