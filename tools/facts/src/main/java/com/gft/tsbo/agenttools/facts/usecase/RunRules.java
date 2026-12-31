package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.domain.contract.SchemaValidation;
import com.gft.tsbo.agenttools.facts.domain.Entity;
import com.gft.tsbo.agenttools.facts.domain.Extractor;
import com.gft.tsbo.agenttools.facts.domain.FactTemplate;
import com.gft.tsbo.agenttools.facts.domain.Kind;
import com.gft.tsbo.agenttools.facts.domain.KindRegistry;
import com.gft.tsbo.agenttools.facts.domain.LeftOut;
import com.gft.tsbo.agenttools.facts.domain.Location;
import com.gft.tsbo.agenttools.facts.domain.MeteredText;
import com.gft.tsbo.agenttools.facts.domain.Paths;
import com.gft.tsbo.agenttools.facts.domain.Relation;
import com.gft.tsbo.agenttools.facts.domain.Rule;
import com.gft.tsbo.agenttools.facts.domain.Rule.End;
import com.gft.tsbo.agenttools.facts.domain.SourceText;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;

/**
 * Runs the regex rules of the Extractors over the files of one Scan (Extractors and chunks items 3 and 4): first
 * {@link #read} for every file, by path, then {@link #finish} once, when every entity a relation may lead to is known.
 */
final class RunRules {

    /** What the rules add to a Scan. */
    record Found(List<Entity> entities, List<Relation> relations, Map<String, LeftOut> leftOut) {
    }

    /** What a rule found at one place; the relation's ends are looked up at the end. */
    private record Match(int start, int rule, Entity entity, Pending relation) {
    }

    private record Pending(String kind, Target from, Target to, Location location, String extractor,
                           Map<String, Object> attrs) {
    }

    /** An entity by its id, or, when that is {@code null}, by kind and name. */
    private record Target(String id, String kind, String name) {
    }

    /** Matches whose attributes break the rules of their kind. */
    private static final class Misfits {
        private int count;
        private String first;
    }

    /** The start of a region not looked for yet. */
    private static final int PENDING = -2;

    private final KindRegistry kinds;
    private final Consumer<String> warnings;
    private final List<Extractor> extractors;
    /** By Extractor, so that the first match of an id is that of the first Extractor. */
    private final Map<Extractor, List<Match>> matches = new LinkedHashMap<>();
    private final Map<String, Misfits> misfits = new LinkedHashMap<>();

    /** @param warnings takes what a rule could not do */
    RunRules(KindRegistry kinds, Consumer<String> warnings) {
        this.kinds = kinds;
        this.warnings = warnings;
        this.extractors = kinds.withRules();
        extractors.forEach(e -> matches.put(e, new ArrayList<>()));
    }

    List<Extractor> extractors() {
        return extractors;
    }

    /** Whether any rule is for the file, so that it has to be read. */
    boolean reads(String path, String language) {
        return extractors.stream().flatMap(e -> e.rules().stream()).anyMatch(r -> r.files().selects(path, language));
    }

    void read(String path, String language, SourceText source) {
        for (var extractor : extractors) {
            new Reader(extractor, path, language, source).read();
        }
    }

    Found finish(Collection<Entity> others) {
        var entities = new LinkedHashMap<String, Entity>();
        matches.values().forEach(list -> list.stream().map(Match::entity).filter(e -> e != null)
                .forEach(e -> entities.putIfAbsent(e.id(), e)));
        var named = new HashMap<List<String>, List<String>>();
        for (var from : List.of(others, entities.values())) {
            from.forEach(e -> named.computeIfAbsent(List.of(e.kind(), e.name()), k -> new ArrayList<>()).add(e.id()));
        }
        var relations = new LinkedHashSet<Relation>();
        var leftOut = new TreeMap<String, LeftOut>();
        matches.values().forEach(list -> list.stream().map(Match::relation).filter(r -> r != null).forEach(r -> {
            var from = ids(r.from(), named);
            var to = ids(r.to(), named);
            if (from.size() == 1 && to.size() == 1) {
                relations.add(new Relation(r.kind(), from.getFirst(), to.getFirst(), r.location(), r.extractor(),
                        r.attrs()));
            } else {
                boolean unresolved = from.isEmpty() || to.isEmpty();
                leftOut.merge(r.kind(), new LeftOut(unresolved ? 1 : 0, unresolved ? 0 : 1), LeftOut::plus);
            }
        }));
        misfits.forEach((rule, m) -> warnings.accept(rule + " left out " + m.count + (m.count == 1 ? " match" : " matches")
                + " whose attributes do not fit their kind, the first in " + m.first));
        return new Found(List.copyOf(entities.values()), List.copyOf(relations), leftOut);
    }

    private static List<String> ids(Target target, Map<List<String>, List<String>> named) {
        return target.id() != null ? List.of(target.id())
                : named.getOrDefault(List.of(target.kind(), target.name()), List.of());
    }

    /** One Extractor over one file. */
    private final class Reader {

        private final Extractor extractor;
        private final String path;
        private final String language;
        private final SourceText source;
        private final String text;

        Reader(Extractor extractor, String path, String language, SourceText source) {
            this.extractor = extractor;
            this.path = path;
            this.language = language;
            this.source = source;
            this.text = source.text();
        }

        void read() {
            if (extractor.rules().stream().noneMatch(r -> r.files().selects(path, language))) {
                return;
            }
            var ignored = ignored();
            var found = new ArrayList<Match>();
            for (int i = 0; i < extractor.rules().size(); i++) {
                var rule = extractor.rules().get(i);
                if (!rule.files().selects(path, language) || rule.ignores() && ignored == null) {
                    continue;
                }
                int number = i + 1;
                var regions = rule.ignores() ? ignored : new TreeMap<Integer, Integer>();
                bounded(what("rule", number), "finds nothing there", () -> matches(rule, number, regions))
                        .ifPresent(found::addAll);
            }
            found.sort(Comparator.comparingInt(Match::start).thenComparingInt(Match::rule));
            matches.get(extractor).addAll(found);
        }

        private String what(String part, int number) {
            return part + " " + number + " of the Extractor '" + extractor.name() + "'";
        }

        /** What {@code work} finds; empty, with a warning, when its regex needs too much. */
        private <T> Optional<T> bounded(String what, String consequence, Supplier<T> work) {
            try {
                return Optional.of(work.get());
            } catch (MeteredText.Exhausted | StackOverflowError e) {
                warnings.accept(path + ": the regex of " + what + " needs too " + (e instanceof MeteredText.Exhausted
                        ? "many character reads" : "deep a recursion") + " and " + consequence + ".");
                return Optional.empty();
            }
        }

        /**
         * The regions to ignore by their start, with their end, none inside another; {@code null} when a regex failed:
         * what it would have hidden must not become a Fact.
         */
        private TreeMap<Integer, Integer> ignored() {
            var regions = new ArrayList<Next>();
            for (int i = 0; i < extractor.ignore().size(); i++) {
                if (extractor.ignore().get(i).files().selects(path, language)) {
                    regions.add(new Next(extractor.ignore().get(i), i + 1));
                }
            }
            var out = new TreeMap<Integer, Integer>();
            for (int at = 0; at <= text.length(); ) {
                Next first = null;
                for (var next : regions) {
                    int from = at;
                    if (bounded(what("ignore", next.number), "the rules that need it find nothing there",
                            () -> next.advance(from)).isEmpty()) {
                        return null;
                    }
                    if (next.start >= 0 && (first == null || next.start < first.start)) {
                        first = next;
                    }
                }
                if (first == null) {
                    break;
                }
                out.put(first.start, first.end);
                at = first.end;
            }
            return out;
        }

        private List<Match> matches(Rule rule, int number, TreeMap<Integer, Integer> ignored) {
            var out = new ArrayList<Match>();
            var matcher = rule.regex().matcher(new MeteredText(text));
            boolean found = matcher.find();
            while (found) {
                int start = matcher.start();
                int end = matcher.end();
                while (start < end && Character.isWhitespace(text.charAt(start))) {
                    start++;
                }
                while (end > start && Character.isWhitespace(text.charAt(end - 1))) {
                    end--;
                }
                var region = ignored.floorEntry(start);
                if (start < end && region != null && region.getValue() > start) {
                    // The match may have run on into the code behind the region.
                    found = matcher.find(region.getValue());
                    continue;
                }
                if (start < end) {
                    match(rule, number, matcher, source.location(path, start, end), start).ifPresent(out::add);
                }
                found = matcher.find();
            }
            return out;
        }

        private Optional<Match> match(Rule rule, int number, Matcher matcher, Location location,
                                      int start) {
            Function<String, String> values = name -> switch (name) {
                case FactTemplate.FILE_PATH -> path;
                case FactTemplate.FILE_NAME -> Paths.name(path);
                default -> matcher.start(name) < 0 ? null : text.substring(matcher.start(name), matcher.end(name));
            };
            var problems = new ArrayList<String>();
            Entity entity = null;
            if (rule.entity() != null) {
                var name = rule.entity().name().fill(values).filter(n -> !n.isEmpty()).orElse(null);
                var key = rule.entity().key() == null ? name == null ? null : path + "#" + name
                        : rule.entity().key().fill(values).filter(k -> !k.isEmpty()).orElse(null);
                if (name == null || key == null) {
                    return Optional.empty();
                }
                var kind = rule.entity().kind();
                entity = new Entity(Entity.id(kind, key), kind, name, location, extractor.id().text(),
                        attrs(kind, rule.entity().attrs(), values, problems));
            }
            Pending relation = null;
            if (rule.relation() != null) {
                var from = target(rule.relation().from(), entity, values);
                var to = target(rule.relation().to(), entity, values);
                if (from.isPresent() && to.isPresent()) {
                    relation = new Pending(rule.relation().kind(), from.get(), to.get(), location,
                            extractor.id().text(), attrs(rule.relation().kind(), rule.relation().attrs(), values,
                                    problems));
                }
            }
            if (!problems.isEmpty()) {
                var misfit = misfits.computeIfAbsent(what("rule", number), r -> new Misfits());
                misfit.count++;
                if (misfit.first == null) {
                    misfit.first = path + " line " + source.line(start) + ": " + problems.getFirst();
                }
                return Optional.empty();
            }
            return Optional.of(new Match(start, number, entity, relation));
        }

        private Optional<Target> target(End end, Entity entity, Function<String, String> values) {
            return switch (end) {
                case End.OfFile f -> Optional.of(new Target(Entity.id(Kind.FILE, path), null, null));
                case End.OfEntity e -> Optional.of(new Target(entity.id(), null, null));
                case End.Named named -> named.name().fill(values).filter(n -> !n.isEmpty())
                        .map(name -> new Target(null, named.kind(), name));
            };
        }

        private Map<String, Object> attrs(String kindName, Map<String, FactTemplate> templates,
                                          Function<String, String> values, List<String> problems) {
            var schema = kinds.kind(kindName).attrs();
            var attrs = new LinkedHashMap<String, Object>();
            templates.forEach((name, template) -> template.fill(values).ifPresent(text -> attrs.put(name,
                    typed(text, schema == null ? null : schema.properties().get(name)))));
            if (schema != null) {
                problems.addAll(SchemaValidation.validate(schema, attrs, "attrs"));
            }
            return attrs;
        }

        /** The next region of one {@link Rule.Ignore}. */
        private final class Next {

            private final int number;
            private final Matcher matcher;
            private int start = PENDING;
            private int end;

            Next(Rule.Ignore ignore, int number) {
                this.number = number;
                this.matcher = ignore.regex().matcher(new MeteredText(text));
            }

            /** Moves to the first region that starts at {@code from} or later; {@code start} is -1 without one. */
            boolean advance(int from) {
                if (start == PENDING || start >= 0 && start < from) {
                    boolean found = matcher.find(from);
                    while (found && matcher.end() == matcher.start()) {
                        found = matcher.end() < text.length() && matcher.find(matcher.end() + 1);
                    }
                    start = found ? matcher.start() : -1;
                    end = found ? matcher.end() : -1;
                }
                return true;
            }
        }
    }

    /** A text as the attribute's schema wants it; as it is when it cannot be, for the check to name it. */
    private static Object typed(String text, Schema schema) {
        try {
            return switch (schema == null || schema.type() == null ? "string" : schema.type()) {
                case "integer" -> Long.valueOf(text);
                case "number" -> Double.valueOf(text);
                case "boolean" -> text.equals("true") ? Boolean.TRUE : text.equals("false") ? Boolean.FALSE : text;
                default -> text;
            };
        } catch (NumberFormatException e) {
            return text;
        }
    }
}
