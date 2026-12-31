package com.gft.tsbo.agenttools.facts.domain;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.contract.SchemaTrees;
import com.gft.tsbo.agenttools.common.domain.contract.SchemaValidation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * An Extractor as its JSON declaration names it (prompt-runner and source-inventory in P6 item 8).
 *
 * @param kinds  the kinds of Facts it declares; it may write those of the shipped Extractors too
 * @param ignore the parts of a file its rules do not look into
 * @param rules  what {@code scan} runs to find its Facts; empty for a command whose Facts are ingested
 */
public record Extractor(String name, String version, List<Kind> kinds, List<Rule.Ignore> ignore, List<Rule> rules) {

    private static final Pattern NAME = Pattern.compile("[a-z][a-z0-9]*(-[a-z0-9]+)*");

    public Extractor {
        kinds = List.copyOf(kinds);
        ignore = List.copyOf(ignore);
        rules = List.copyOf(rules);
    }

    /** An Extractor without rules. */
    public Extractor(String name, String version, List<Kind> kinds) {
        this(name, version, kinds, List.of(), List.of());
    }

    public ExtractorId id() {
        return new ExtractorId(name, version);
    }

    /**
     * Reads a declaration.
     *
     * @param schema the schema of a declaration
     * @throws IllegalArgumentException naming everything wrong with it
     */
    public static Extractor of(Object declaration, Schema schema) {
        var violations = SchemaValidation.validate(schema, declaration, "declaration");
        if (!violations.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", violations));
        }
        var root = (Map<?, ?>) declaration;
        var kinds = new ArrayList<Kind>();
        for (var raw : (List<?>) root.get("kinds")) {
            kinds.add(kind((Map<?, ?>) raw, violations));
        }
        String name = (String) root.get("name");
        String version = (String) root.get("version");
        requireName(name, "name", violations);
        if (version.isBlank() || version.contains("@")) {
            violations.add("version must be a text without '@', not '" + version + "'.");
        }
        var ignore = numbered(root.get("ignore"), "ignore", Rule::ignore, violations);
        var rules = numbered(root.get("rules"), "rule", Rule::of, violations);
        if (root.containsKey("ignore") && !root.containsKey("rules")) {
            violations.add("ignore needs rules.");
        }
        if (!violations.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", violations));
        }
        return new Extractor(name, version, kinds, ignore, rules);
    }

    private static <T> List<T> numbered(Object raw, String what, Function<Map<?, ?>, T> read, List<String> violations) {
        var out = new ArrayList<T>();
        int number = 0;
        for (var tree : raw instanceof List<?> list ? list : List.of()) {
            number++;
            try {
                out.add(read.apply((Map<?, ?>) tree));
            } catch (IllegalArgumentException e) {
                violations.add(what + " " + number + ": " + e.getMessage());
            }
        }
        return out;
    }

    private static Kind kind(Map<?, ?> raw, List<String> violations) {
        String name = (String) raw.get("name");
        requireName(name, "kinds.name", violations);
        boolean relation = "relation".equals(raw.get("type"));
        for (var end : List.of("from", "to")) {
            if (relation != raw.containsKey(end)) {
                violations.add("Kind '" + name + "' " + (relation ? "is a relation and needs '" + end + "'."
                        : "is an entity and takes no '" + end + "'."));
            }
        }
        var attrs = (Map<?, ?>) raw.get("attrs");
        if (attrs != null && attrs.get("type") != null && !"object".equals(attrs.get("type"))) {
            violations.add("Kind '" + name + "': attrs must be the schema of an object.");
        }
        return new Kind(name, relation, (String) raw.get("description"), attrs == null ? null
                : SchemaTrees.toSchema(SchemaTrees.resolveRefs(attrs, violations)), names(raw.get("from")),
                names(raw.get("to")));
    }

    private static void requireName(String name, String at, List<String> violations) {
        if (!NAME.matcher(name).matches()) {
            violations.add(at + " must be kebab-case, not '" + name + "'.");
        }
    }

    private static List<String> names(Object raw) {
        return raw instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
    }
}
