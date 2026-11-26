package com.gft.tsbo.agenttools.common.domain.document;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The Document Types an Executable of the doc Tool covers (Expressive Executables for humans): {@code at-doc} reads
 * and writes the whole store, the Frontends {@code at-spec} and {@code at-review} only their subset. The store keeps
 * the types {@code at-doc} owns ({@code x-owner}); the types other Tools own are written by them alone. Every
 * refusal of a type outside the scope is worded here (Detailing the human Frontends).
 *
 * @param types the types it covers; empty for the whole store
 */
public record Scope(String executable, Set<String> types) {

    public static final Scope DOC = new Scope("at-doc", Set.of());
    public static final Scope SPEC = new Scope("at-spec", Set.of("spec", "adr"));
    public static final Scope REVIEW = new Scope("at-review", Set.of("review-report"));

    private static final List<Scope> FRONTENDS = List.of(SPEC, REVIEW);

    public Scope {
        types = Set.copyOf(types);
    }

    /** Whether Documents of a type with this owner live in the doc Tool's store: it is {@code at-doc}. */
    public static boolean stored(String owner) {
        return DOC.executable.equals(owner);
    }

    /** The Executable owning {@code type} ({@code x-owner}); a type the registry does not know is {@code at-doc}'s. */
    public static String owner(TypeRegistry types, String type) {
        return types.owner(type).orElse(DOC.executable);
    }

    /**
     * The Executables that write Documents of {@code type}: the Frontend covering it, if any, then {@code at-doc};
     * or the other Tool's Executable that owns it.
     */
    public static List<String> writers(String type, String owner) {
        if (!stored(owner)) {
            return List.of(owner);
        }
        var out = new ArrayList<String>();
        FRONTENDS.stream().filter(f -> f.types.contains(type)).forEach(f -> out.add(f.executable));
        out.add(DOC.executable);
        return out;
    }

    /** Whether it reads Documents of {@code type}. */
    public boolean includes(String type) {
        return types.isEmpty() || types.contains(type);
    }

    /** Whether it writes Documents of {@code type}, owned by {@code owner}. */
    public boolean covers(String type, String owner) {
        return stored(owner) && includes(type);
    }

    /**
     * {@code SPEC-0001 is a spec, which at-review does not cover. Use at-spec submit SPEC-0001, or at-doc submit
     * SPEC-0001.}
     */
    public String refusal(String handle, String type, String owner, String command) {
        return handle + " is " + ("aeiou".indexOf(type.charAt(0)) >= 0 ? "an " : "a ") + type + ", which " + executable + " does not cover. "
                + use(type, owner, command + " " + handle, command + " " + handle);
    }

    /** {@code at-review does not cover spec. Use at-spec create, or at-doc create --type spec.} */
    public String refusal(String type, String owner, String command) {
        return executable + " does not cover " + type + ". " + use(type, owner, command, command + " --type " + type);
    }

    /** One file of a refused import: {@code docs/a.md (adr): use at-spec import or at-doc import}. */
    public String importRefusal(String file, String type, String owner) {
        return file + " (" + type + "): " + (stored(owner)
                ? "use " + String.join(" or ", writers(type, owner).stream().map(w -> w + " import").toList())
                : owner + " writes it");
    }

    private static String use(String type, String owner, String frontendCommand, String docCommand) {
        if (!stored(owner)) {
            return owner + " writes it.";
        }
        var commands = new ArrayList<String>();
        for (var writer : writers(type, owner)) {
            commands.add(writer + " " + (writer.equals(DOC.executable) ? docCommand : frontendCommand));
        }
        return "Use " + String.join(", or ", commands) + ".";
    }
}
