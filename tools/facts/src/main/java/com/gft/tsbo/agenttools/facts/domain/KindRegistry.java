package com.gft.tsbo.agenttools.facts.domain;

import com.gft.tsbo.agenttools.common.domain.contract.SchemaValidation;
import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The kinds of Facts a Workspace knows, those built in and those its Extractors declare, and the rules a Fact of each
 * keeps (Source inventory facts item 3).
 */
public final class KindRegistry {

    private static final Pattern HASH = Pattern.compile("sha256:[0-9a-f]{64}");

    /** A rule {@code fact} breaks. */
    public record Violation(Fact fact, String message) {
    }

    private final List<Extractor> extractors;
    private final Map<String, Kind> kinds = new LinkedHashMap<>();
    /** The Extractor that declares each kind. */
    private final Map<String, Extractor> owners = new HashMap<>();
    private final int shipped;

    /** @param shipped the Extractors of the Tool alone, as below */
    public KindRegistry(Map<String, Extractor> shipped) {
        this(shipped, Map.of());
    }

    /**
     * @param shipped  the Extractors of the Tool by where each is declared, first the built-in one, {@code scan} itself
     * @param declared those of the Workspace, likewise
     * @throws IllegalArgumentException for a name or kind declared twice, a relation between unknown kinds, or a rule
     *         that emits what it may not, naming the declaration
     */
    public KindRegistry(Map<String, Extractor> shipped, Map<String, Extractor> declared) {
        var extractors = new LinkedHashMap<>(shipped);
        extractors.putAll(declared);
        this.extractors = List.copyOf(extractors.values());
        this.shipped = shipped.size();
        var names = new HashMap<String, String>();
        var kindSources = new HashMap<String, String>();
        extractors.forEach((source, extractor) -> {
            var other = names.putIfAbsent(extractor.name(), source);
            if (other != null) {
                throw new IllegalArgumentException(source + ": the Extractor '" + extractor.name()
                        + "' is already declared by " + other + ".");
            }
            for (var kind : extractor.kinds()) {
                var first = kindSources.putIfAbsent(kind.name(), source);
                if (first != null) {
                    throw new IllegalArgumentException(source + ": the kind '" + kind.name()
                            + "' is already declared by " + first + ".");
                }
                kinds.put(kind.name(), kind);
                owners.put(kind.name(), extractor);
            }
        });
        for (var kind : kinds.values()) {
            for (var ends : List.of(kind.from(), kind.to())) {
                for (var end : ends) {
                    if (!kinds.containsKey(end) || kinds.get(end).relation()) {
                        throw new IllegalArgumentException(kindSources.get(kind.name()) + ": the relation '"
                                + kind.name() + "' names '" + end + "', which is no entity kind.");
                    }
                }
            }
        }
        extractors.forEach((source, extractor) -> {
            for (int i = 0; i < extractor.rules().size(); i++) {
                try {
                    checkRule(extractor, extractor.rules().get(i));
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException(source + ": rule " + (i + 1) + ": " + e.getMessage());
                }
            }
        });
    }

    /** Everything wrong with what a rule emits (Kinds shared between Extractors). */
    private void checkRule(Extractor extractor, Rule rule) {
        if (rule.entity() != null) {
            var kind = emitted(extractor, rule.entity().kind(), false);
            checkAttributes(kind, rule.entity().attrs().keySet());
        }
        if (rule.relation() != null) {
            var kind = emitted(extractor, rule.relation().kind(), true);
            checkAttributes(kind, rule.relation().attrs().keySet());
            checkEnd(kind, kind.from(), "goes out from", rule.relation().from(), rule);
            checkEnd(kind, kind.to(), "goes to", rule.relation().to(), rule);
        }
    }

    private Kind emitted(Extractor extractor, String name, boolean relation) {
        var kind = kinds.get(name);
        if (kind == null || kind.relation() != relation) {
            throw new IllegalArgumentException("'" + name + "' is no declared " + (relation ? "relation" : "entity")
                    + " kind.");
        }
        closed(extractor, name).ifPresent(reason -> {
            throw new IllegalArgumentException(reason);
        });
        return kind;
    }

    private static void checkAttributes(Kind kind, Collection<String> names) {
        if (kind.attrs() != null && kind.attrs().closed()) {
            names.stream().filter(n -> !kind.attrs().properties().containsKey(n)).findFirst().ifPresent(n -> {
                throw new IllegalArgumentException("the kind '" + kind.name() + "' has no attribute '" + n + "'.");
            });
        }
    }

    private void checkEnd(Kind relation, List<String> allowed, String goes, Rule.End end, Rule rule) {
        var kinds = switch (end) {
            case Rule.End.OfFile f -> List.of(Kind.FILE);
            case Rule.End.OfEntity e -> List.of(rule.entity().kind());
            case Rule.End.Named named -> List.of(named.kind());
            case Rule.End.ByPath path -> path.kinds();
        };
        kinds.stream().filter(kind -> !allowed.contains(kind)).findFirst().ifPresent(kind -> {
            throw new IllegalArgumentException("the relation '" + relation.name() + "' " + goes + " "
                    + String.join(", ", allowed) + ", not " + kind + ".");
        });
    }

    /**
     * Why {@code extractor} may not write Facts of a declared kind; empty when it may: its own kinds and those of the
     * shipped Extractors, but none that {@code scan} itself produces.
     */
    public Optional<String> closed(Extractor extractor, String kind) {
        var owner = owners.get(kind);
        if (owner == extractors.getFirst()) {
            return Optional.of("'" + kind + "' is a kind only scan itself writes.");
        }
        return owner.name().equals(extractor.name()) || extractors.indexOf(owner) < shipped ? Optional.empty()
                : Optional.of("'" + kind + "' is a kind of the Extractor '" + owner.name() + "', not shared with '"
                        + extractor.name() + "'.");
    }

    /** The declared kind of this name; {@code null} when there is none. */
    public Kind kind(String name) {
        return kinds.get(name);
    }

    /** The Extractors {@code scan} runs the rules of: the shipped ones first, then the Workspace's by name. */
    public List<Extractor> withRules() {
        return Stream.concat(extractors.stream().limit(shipped),
                extractors.stream().skip(shipped).sorted(Comparator.comparing(Extractor::name)))
                .filter(e -> !e.rules().isEmpty()).toList();
    }

    /** Every kind, the built-in ones first. */
    public Collection<Kind> kinds() {
        return List.copyOf(kinds.values());
    }

    /** Every Extractor, the built-in one first. */
    public List<Extractor> extractors() {
        return extractors;
    }

    /** The Extractor of this name that a declaration of the Workspace declares. */
    public Optional<Extractor> external(String name) {
        return extractors.stream().skip(shipped).filter(e -> e.name().equals(name)).findFirst();
    }

    /**
     * Checks the Facts of one Scan, which are written together.
     *
     * @return the violations, empty when all of them may be written
     */
    public List<Violation> check(Collection<Entity> entities, Collection<Relation> relations) {
        var all = new ArrayList<Violation>();
        var kindsById = new HashMap<String, String>();
        for (var entity : entities) {
            var violations = new ArrayList<String>();
            var at = "Entity '" + entity.id() + "'";
            if (kindsById.putIfAbsent(entity.id(), entity.kind()) != null) {
                violations.add(at + " is given twice.");
            }
            if (!entity.id().startsWith(entity.kind() + ":") || entity.id().length() == entity.kind().length() + 1) {
                violations.add(at + ": the id must be '" + entity.kind() + ":<key>'.");
            }
            var kind = kind(entity.kind(), false, at, violations);
            checkLocation(entity.location(), Kind.DIRECTORY.equals(entity.kind()), at, violations);
            checkAttrs(kind, entity.attrs(), at, violations);
            violations.forEach(v -> all.add(new Violation(entity, v)));
        }
        for (var relation : relations) {
            var violations = new ArrayList<String>();
            var at = "Relation '" + relation.kind() + "' from '" + relation.from() + "' to '" + relation.to() + "'";
            var kind = kind(relation.kind(), true, at, violations);
            checkEnd(relation.from(), kind == null ? List.of() : kind.from(), "from", at, kindsById, violations);
            checkEnd(relation.to(), kind == null ? List.of() : kind.to(), "to", at, kindsById, violations);
            if (relation.location() != null) {
                checkLocation(relation.location(), false, at, violations);
            }
            checkAttrs(kind, relation.attrs(), at, violations);
            violations.forEach(v -> all.add(new Violation(relation, v)));
        }
        return all;
    }

    private Kind kind(String name, boolean relation, String at, List<String> violations) {
        var kind = kinds.get(name);
        if (kind == null || kind.relation() != relation) {
            violations.add(at + ": '" + name + "' is no declared " + (relation ? "relation" : "entity") + " kind.");
            return null;
        }
        return kind;
    }

    private static void checkEnd(String id, List<String> allowed, String end, String at,
                                 Map<String, String> kindsById, List<String> violations) {
        var kind = kindsById.get(id);
        if (kind == null) {
            violations.add(at + ": the Scan has no entity '" + id + "'.");
        } else if (!allowed.isEmpty() && !allowed.contains(kind)) {
            violations.add(at + ": '" + end + "' must be of kind " + String.join(", ", allowed) + ", not " + kind
                    + ".");
        }
    }

    private static void checkLocation(Location location, boolean directory, String at, List<String> violations) {
        if (location.lines() != null && (directory || EvidenceAnchor.range(location.lines()).isEmpty())) {
            violations.add(at + ": lines '" + location.lines() + "' is no line range of a file.");
        }
        if (directory ? location.hash() != null
                : location.hash() == null || !HASH.matcher(location.hash()).matches()) {
            violations.add(at + (directory ? ": a directory has no hash." : ": hash must be 'sha256:<hex>', not '"
                    + location.hash() + "'."));
        }
    }

    private static void checkAttrs(Kind kind, Map<String, Object> attrs, String at, List<String> violations) {
        if (kind != null && kind.attrs() != null) {
            violations.addAll(SchemaValidation.validate(kind.attrs(), attrs, at + ": attrs"));
        }
    }
}
