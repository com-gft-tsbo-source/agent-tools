package com.gft.tsbo.agenttools.facts.domain;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A rule of an Extractor: the Facts every match of a regex in the selected files yields (Extractors and chunks item 3).
 *
 * @param files    where it looks
 * @param regex    over the whole text of a file
 * @param ignores  whether a match that starts in a region of its Extractor's {@link Ignore}s is dropped
 * @param entity   what it emits, or {@code null}
 * @param relation what it emits, or {@code null}
 * @param container how what is inside the match's body names it in the chain of its containers, or {@code null} when it
 *                  has no body
 * @param inside    the name of the container a match has to be directly inside of, or {@code null} when it may be
 *                  anywhere
 */
public record Rule(FileSelection files, Pattern regex, boolean ignores, EntityRule entity, RelationRule relation,
                   FactTemplate container, FactTemplate inside) {

    private static final Pattern PART = Pattern.compile("\\$\\{([^}]*)}");

    /** The parts of a file no rule looks into, such as comments and strings. */
    public record Ignore(FileSelection files, Pattern regex) {
    }

    /**
     * The entity of a match.
     *
     * @param key what identifies it, {@code null} for the file's path, {@code #}, the containers and the name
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

        /**
         * A file or directory by candidate paths, looked for by {@link PathIndex}.
         *
         * @param near     further ones, looked for near the file only
         * @param anywhere whether one without a directory part is looked for anywhere too
         */
        record ByPath(List<FactTemplate> candidates, List<FactTemplate> near, boolean anywhere) implements End {

            /** The kinds it may lead to: a directory has a slash at its end. */
            Set<String> kinds() {
                return Stream.concat(candidates.stream(), near.stream())
                        .map(c -> c.text().endsWith("/") ? Kind.DIRECTORY : Kind.FILE)
                        .collect(Collectors.toCollection(TreeSet::new));
            }
        }
    }

    /**
     * @param parts  the regexes its own may refer to as {@code ${name}}
     * @param nested whether its Extractor finds containers
     * @throws IllegalArgumentException for what its schema cannot tell
     */
    static Rule of(Map<?, ?> tree, Map<String, String> parts, boolean nested) {
        var regex = regex(tree, parts);
        var groups = new HashSet<>(regex.namedGroups().keySet());
        groups.addAll(List.of(FactTemplate.FILE_PATH, FactTemplate.FILE_NAME));
        if (nested) {
            groups.addAll(List.of(FactTemplate.CONTAINER, FactTemplate.CONTAINER_DOT));
        }
        var entity = tree.get("entity") instanceof Map<?, ?> e ? entity(e, groups) : null;
        var relation = tree.get("relation") instanceof Map<?, ?> r ? new RelationRule((String) r.get("kind"),
                end(r.get("from"), entity, groups), end(r.get("to"), entity, groups), attrs(r, groups)) : null;
        var container = tree.get("container") instanceof String c ? FactTemplate.of(c, groups) : null;
        var inside = tree.get("inside") instanceof String i ? FactTemplate.of(i, groups) : null;
        if ((container != null || inside != null) && !nested) {
            throw new IllegalArgumentException((container != null ? "container" : "inside")
                    + " needs the nesting of the Extractor.");
        }
        if (entity == null && relation == null && container == null) {
            throw new IllegalArgumentException("emits neither an entity nor a relation.");
        }
        return new Rule(FileSelection.of((Map<?, ?>) tree.get("files")), regex,
                !Boolean.FALSE.equals(tree.get("ignore")), entity, relation, container,
                inside);
    }

    /** @throws IllegalArgumentException for what its schema cannot tell */
    static Ignore ignore(Map<?, ?> tree, Map<String, String> parts) {
        return new Ignore(FileSelection.of((Map<?, ?>) tree.get("files")), regex(tree, parts));
    }

    private static EntityRule entity(Map<?, ?> tree, Set<String> groups) {
        return new EntityRule((String) tree.get("kind"), FactTemplate.of((String) tree.get("name"), groups),
                tree.get("key") instanceof String key ? FactTemplate.of(key, groups) : null, attrs(tree, groups));
    }

    private static End end(Object raw, EntityRule entity, Set<String> groups) {
        if (raw instanceof Map<?, ?> path && path.containsKey("path")) {
            return new End.ByPath(templates(path.get("path"), groups), templates(path.get("near"), groups),
                    Boolean.TRUE.equals(path.get("anywhere")));
        }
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

    private static List<FactTemplate> templates(Object raw, Set<String> groups) {
        return raw instanceof List<?> list ? list.stream().map(t -> FactTemplate.of((String) t, groups)).toList()
                : List.of();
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
    private static Pattern regex(Map<?, ?> tree, Map<String, String> parts) {
        try {
            return Pattern.compile(expand((String) tree.get("regex"), parts), Pattern.MULTILINE | Pattern.UNIX_LINES);
        } catch (PatternSyntaxException e) {
            throw new IllegalArgumentException("regex: " + e.getMessage().replaceAll("\\s+", " ") + ".");
        }
    }

    /**
     * The regex with every {@code ${name}} replaced by the part of that name, as a group; a regex has no other use for
     * these characters.
     *
     * @throws IllegalArgumentException for a part that does not exist
     */
    static String expand(String regex, Map<String, String> parts) {
        return PART.matcher(regex).replaceAll(m -> {
            var part = parts.get(m.group(1));
            if (part == null) {
                throw new IllegalArgumentException("'${" + m.group(1) + "}' names none of the parts " + parts.keySet()
                        + ".");
            }
            return Matcher.quoteReplacement("(?:" + part + ")");
        });
    }
}
