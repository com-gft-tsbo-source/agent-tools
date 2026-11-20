package com.gft.tsbo.agenttools.doc.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Document Types an Executable of the doc Tool covers (Expressive Executables for humans): {@code at-doc} reads
 * and writes the whole store, the Frontends {@code at-spec} and {@code at-review} only their subset. The types
 * other Tools own are written by them alone. Every refusal of a type outside the scope is worded here (Detailing
 * the human Frontends).
 *
 * @param types the types it covers; empty for the whole store
 */
public record Scope(String executable, Set<String> types) {

    public static final Scope DOC = new Scope("at-doc", Set.of());
    public static final Scope SPEC = new Scope("at-spec", Set.of("spec", "adr"));
    public static final Scope REVIEW = new Scope("at-review", Set.of("review-report"));

    private static final List<Scope> FRONTENDS = List.of(SPEC, REVIEW);

    /** The types other Tools write; every other type, Workspace types too, lives in the doc Tool's store. */
    private static final Map<String, String> OTHER_TOOLS = Map.of("task", "at-task", "group", "at-task",
            "set", "at-task", "loop", "at-task", "run", "at-prompt-runner");

    public Scope {
        types = Set.copyOf(types);
    }

    /** Whether Documents of {@code type} live in the doc Tool's store, so references to them must resolve there. */
    public static boolean stored(String type) {
        return !OTHER_TOOLS.containsKey(type);
    }

    /**
     * The Executables that write Documents of {@code type}: the Frontend covering it, if any, then {@code at-doc};
     * or the one other Tool's Executable that owns it.
     */
    public static List<String> writers(String type) {
        if (!stored(type)) {
            return List.of(OTHER_TOOLS.get(type));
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

    /** Whether it writes Documents of {@code type}. */
    public boolean covers(String type) {
        return stored(type) && includes(type);
    }

    /**
     * {@code SPEC-0001 is a spec, which at-review does not cover. Use at-spec submit SPEC-0001, or at-doc submit
     * SPEC-0001.}
     */
    public String refusal(String handle, String type, String command) {
        return handle + " is " + ("aeiou".indexOf(type.charAt(0)) >= 0 ? "an " : "a ") + type + ", which " + executable + " does not cover. "
                + use(type, command + " " + handle, command + " " + handle);
    }

    /** {@code at-review does not cover spec. Use at-spec create, or at-doc create --type spec.} */
    public String refusal(String type, String command) {
        return executable + " does not cover " + type + ". " + use(type, command, command + " --type " + type);
    }

    /** One file of a refused import: {@code docs/a.md (adr): use at-spec import or at-doc import}. */
    public String importRefusal(String file, String type) {
        return file + " (" + type + "): " + (stored(type)
                ? "use " + String.join(" or ", writers(type).stream().map(w -> w + " import").toList())
                : OTHER_TOOLS.get(type) + " writes it");
    }

    private static String use(String type, String frontendCommand, String docCommand) {
        if (!stored(type)) {
            return OTHER_TOOLS.get(type) + " writes it.";
        }
        var commands = new ArrayList<String>();
        for (var writer : writers(type)) {
            commands.add(writer + " " + (writer.equals(DOC.executable) ? docCommand : frontendCommand));
        }
        return "Use " + String.join(", or ", commands) + ".";
    }
}
