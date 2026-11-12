package com.gft.tsbo.agenttools.doc.domain;

import java.util.Set;
import java.util.TreeSet;

/**
 * The Document Types an Executable of the doc Tool reads (Spec/ADR tool and document store): {@code at-doc} reads
 * the whole store, {@code at-spec} only its own types and refuses the rest, naming {@code at-doc}.
 *
 * @param types the types it reads; empty for all
 */
public record Scope(String executable, Set<String> types) {

    public static final Scope DOC = new Scope("at-doc", Set.of());
    public static final Scope SPEC = new Scope("at-spec", Set.of("spec", "adr"));

    public Scope {
        types = Set.copyOf(types);
    }

    public boolean includes(String type) {
        return types.isEmpty() || types.contains(type);
    }

    /** The types, sorted, for messages. */
    public String describe() {
        return String.join(" and ", new TreeSet<>(types));
    }
}
