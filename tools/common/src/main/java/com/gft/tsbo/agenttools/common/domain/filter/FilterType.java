package com.gft.tsbo.agenttools.common.domain.filter;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * A Document Type as a Filter Expression sees it (Filter Expressions): its effective schema and the Virtual Fields
 * the calling Tool computes for it.
 *
 * @param virtuals the Virtual Fields by name, each with its kind
 */
public record FilterType(String name, Schema schema, Map<String, FieldKind> virtuals) {

    public FilterType {
        virtuals = Collections.unmodifiableMap(new LinkedHashMap<>(virtuals));
    }

    /** The kind of the field at {@code path}; empty when the type declares no such field. */
    public Optional<FieldKind> kind(String path) {
        if (virtuals.containsKey(path)) {
            return Optional.of(virtuals.get(path));
        }
        if (!FieldPath.declared(schema, path)) {
            return Optional.empty();
        }
        return Optional.of(FieldPath.schema(schema, path).map(FieldKind::of).orElse(FieldKind.TEXT));
    }
}
