package com.gft.tsbo.agenttools.common.domain.document;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A Document Type with its effective schema: the common Document fields, the type's own fields and those of
 * all its Type Extensions. The schema is closed: a top-level field it does not declare is an error.
 *
 * @param prefix  the Handle and Document ID prefix, e.g. {@code T} or {@code SPEC}
 * @param owner   the executable owning the type ({@code x-owner}), e.g. {@code at-task}
 * @param rels    the rels declared by the type and its extensions (built-ins excluded)
 * @param sources the schema files the type was built from, for messages
 * @param schemaTree the effective schema as a JSON tree, for printing to Agents
 */
public record DocumentType(String name, String prefix, String owner, String description, Schema schema,
                           Map<String, RelDefinition> rels, List<String> sources, Map<String, Object> schemaTree) {

    public DocumentType {
        rels = Collections.unmodifiableMap(new LinkedHashMap<>(rels));
        sources = List.copyOf(sources);
        schemaTree = Collections.unmodifiableMap(new LinkedHashMap<>(schemaTree));
    }

    public boolean declares(String field) {
        return schema.properties().containsKey(field);
    }

    /** A built-in rel, or one this type declares. */
    public boolean allowsRel(String rel) {
        return RelDefinition.BUILT_IN.contains(rel) || rels.containsKey(rel);
    }
}
