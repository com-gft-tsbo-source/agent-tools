package com.gft.tsbo.agenttools.doc.domain;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The Document Types an Executable of the doc Tool reads and writes (Spec/ADR tool and document store):
 * {@code at-doc} reads the whole store, {@code at-spec} only its own types and refuses the rest, naming
 * {@code at-doc}. Each writes only the types it {@link #owner owns}.
 *
 * @param types the types it reads; empty for all
 */
public record Scope(String executable, Set<String> types) {

    public static final Scope DOC = new Scope("at-doc", Set.of());
    public static final Scope SPEC = new Scope("at-spec", Set.of("spec", "adr"));

    /** The types other Executables write; every other type, Workspace types too, is {@code at-doc}'s. */
    private static final Map<String, String> OWNERS = Map.of("spec", "at-spec", "adr", "at-spec",
            "task", "at-task", "group", "at-task", "set", "at-task", "loop", "at-task", "run", "at-prompt-runner");

    public Scope {
        types = Set.copyOf(types);
    }

    /** The Executable that writes Documents of {@code type}. */
    public static String owner(String type) {
        return OWNERS.getOrDefault(type, "at-doc");
    }

    /** Whether Documents of {@code type} live in the doc Tool's store, so references to them must resolve there. */
    public static boolean stored(String type) {
        return owner(type).equals(DOC.executable) || owner(type).equals(SPEC.executable);
    }

    public boolean includes(String type) {
        return types.isEmpty() || types.contains(type);
    }

    public boolean writes(String type) {
        return owner(type).equals(executable);
    }

    /** The types, sorted, for messages. */
    public String describe() {
        return String.join(" and ", new TreeSet<>(types));
    }
}
