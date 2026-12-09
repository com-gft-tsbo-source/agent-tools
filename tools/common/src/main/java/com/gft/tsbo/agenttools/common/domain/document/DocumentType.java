package com.gft.tsbo.agenttools.common.domain.document;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    /**
     * Its Documents may be in the Document lifecycle, and then have a content revision: its {@code status} is the
     * lifecycle's or left open (a Workspace type). A type with statuses of its own has none, even where a name
     * matches: a Task's {@code draft} is not the lifecycle's.
     */
    public boolean hasLifecycle() {
        var status = schema.properties().get("status");
        return status == null || status.enumValues().isEmpty()
                || Pins.LIFECYCLE.equals(Set.copyOf(status.enumValues()));
    }

    /**
     * Its Documents have at most one ref per {@code (rel, id)} ({@code x-unique-refs}; Reference-native Preflight
     * Pins).
     */
    public boolean uniqueRefs() {
        return Boolean.TRUE.equals(schemaTree.get(TypeRegistry.UNIQUE_REFS));
    }

    /** Whether refs of the rel are written only by the type's owner. */
    public boolean toolOwned(String rel) {
        var definition = rels.get(rel);
        return definition != null && definition.toolOwned();
    }

    /** A built-in rel, or one this type declares. */
    public boolean allowsRel(String rel) {
        return RelDefinition.BUILT_IN.contains(rel) || rels.containsKey(rel);
    }
}
