package com.gft.tsbo.agenttools.facts.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * A rule of an Extractor: the Facts every match of a regex in the selected files yields (Extractors and chunks item 3).
 *
 * @param files    where it looks
 * @param regex    over the whole text of a file
 * @param ignores  whether a match that starts in a region of its Extractor's {@link Ignore}s is dropped
 * @param entity   what it emits, or {@code null}
 * @param relation what it emits, or {@code null}
 */
public record Rule(FileSelection files, Pattern regex, boolean ignores, EntityRule entity, RelationRule relation) {

    /** The parts of a file no rule looks into, such as comments and strings. */
    public record Ignore(FileSelection files, Pattern regex) {
    }

    /**
     * The entity of a match.
     *
     * @param key what identifies it, {@code null} for the file's path, {@code #} and the name
     */
    public record EntityRule(String kind, FactTemplate name, FactTemplate key, Map<String, FactTemplate> attrs) {

        public EntityRule {
            attrs = Collections.unmodifiableMap(new LinkedHashMap<>(attrs));
        }
    }

    /** The relation of a match. */
    public record RelationRule(String kind, End from, End to, Map<String, FactTemplate> attrs) {

        public RelationRule {
            attrs = Collections.unmodifiableMap(new LinkedHashMap<>(attrs));
        }
    }

    /** An end of a relation. */
    public sealed interface End {

        /** The file the rule reads. */
        record OfFile() implements End {
        }

        /** The entity the same rule emits. */
        record OfEntity() implements End {
        }

        /** The one entity of a kind and name, wherever it was found. */
        record Named(String kind, FactTemplate name) implements End {
        }
    }

    /** @throws IllegalArgumentException for what its schema cannot tell */
    static Rule of(Map<?, ?> tree) {
        var regex = regex(tree);
        var groups = regex.namedGroups().keySet();
        var entity = tree.get("entity") instanceof Map<?, ?> e ? entity(e, groups) : null;
        var relation = tree.get("relation") instanceof Map<?, ?> r ? new RelationRule((String) r.get("kind"),
                end(r.get("from"), entity, groups), end(r.get("to"), entity, groups), attrs(r, groups)) : null;
        if (entity == null && relation == null) {
            throw new IllegalArgumentException("emits neither an entity nor a relation.");
        }
        return new Rule(FileSelection.of((Map<?, ?>) tree.get("files")), regex,
                !Boolean.FALSE.equals(tree.get("ignore")), entity, relation);
    }

    /** @throws IllegalArgumentException for what its schema cannot tell */
    static Ignore ignore(Map<?, ?> tree) {
        return new Ignore(FileSelection.of((Map<?, ?>) tree.get("files")), regex(tree));
    }

    private static EntityRule entity(Map<?, ?> tree, Set<String> groups) {
        return new EntityRule((String) tree.get("kind"), FactTemplate.of((String) tree.get("name"), groups),
                tree.get("key") instanceof String key ? FactTemplate.of(key, groups) : null, attrs(tree, groups));
    }

    private static End end(Object raw, EntityRule entity, Set<String> groups) {
        if (raw instanceof Map<?, ?> named) {
            return new End.Named((String) named.get("kind"), FactTemplate.of((String) named.get("name"), groups));
        }
        if ("file".equals(raw)) {
            return new End.OfFile();
        }
        if (entity == null) {
            throw new IllegalArgumentException("'entity' needs an entity the rule emits.");
        }
        return new End.OfEntity();
    }

    private static Map<String, FactTemplate> attrs(Map<?, ?> tree, Set<String> groups) {
        var attrs = new LinkedHashMap<String, FactTemplate>();
        if (tree.get("attrs") instanceof Map<?, ?> map) {
            map.forEach((name, text) -> {
                if (!(text instanceof String s)) {
                    throw new IllegalArgumentException("attrs." + name + " must be a text, not " + text + ".");
                }
                attrs.put(String.valueOf(name), FactTemplate.of(s, groups));
            });
        }
        return attrs;
    }

    /** Only a line feed ends a line, as for the lines of a location. */
    private static Pattern regex(Map<?, ?> tree) {
        try {
            return Pattern.compile((String) tree.get("regex"), Pattern.MULTILINE | Pattern.UNIX_LINES);
        } catch (PatternSyntaxException e) {
            throw new IllegalArgumentException("regex: " + e.getMessage().replaceAll("\\s+", " ") + ".");
        }
    }
}
