package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import com.gft.tsbo.agenttools.common.domain.document.Ulid;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.facts.domain.Entity;
import com.gft.tsbo.agenttools.facts.domain.Extractor;
import com.gft.tsbo.agenttools.facts.domain.ExtractorId;
import com.gft.tsbo.agenttools.facts.domain.Fact;
import com.gft.tsbo.agenttools.facts.domain.KindRegistry;
import com.gft.tsbo.agenttools.facts.domain.Location;
import com.gft.tsbo.agenttools.facts.domain.Relation;
import com.gft.tsbo.agenttools.facts.domain.Scan;
import com.gft.tsbo.agenttools.facts.domain.ScanManifest;
import com.gft.tsbo.agenttools.facts.port.ScanStore;
import com.gft.tsbo.agenttools.facts.port.SourceTree;
import java.io.IOException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

/**
 * {@code ingest}: writes the Facts of an external Extractor and those of the current Scan as a new Scan, all or none
 * (Scans and build units item 7, Finding and ingesting Facts items 3 to 7).
 */
public final class IngestFacts {

    private static final List<String> ENTITY_REQUIRED = List.of("id", "kind", "name", "path");
    private static final List<String> RELATION_REQUIRED = List.of("kind", "from", "to");
    private static final Set<String> ENTITY_FIELDS = Set.of("id", "kind", "name", "path", "lines", "hash", "extractor",
            "attrs");
    private static final Set<String> RELATION_FIELDS = Set.of("kind", "from", "to", "path", "lines", "hash",
            "extractor", "attrs");
    /** So many violations are listed; the detail counts them all. */
    private static final int LISTED = 100;

    /**
     * Something that forbids the ingest.
     *
     * @param line of the input; {@code null} for a Fact the current Scan has already
     */
    private record Violation(Integer line, String message) {

        Map<String, Object> toTree() {
            var tree = new LinkedHashMap<String, Object>();
            tree.put("line", line);
            tree.put("message", message);
            return tree;
        }
    }

    /** A line of the input whose fields are right. */
    private record Line(int number, Map<?, ?> tree) {

        boolean relation() {
            return isRelation(tree);
        }

        String text(String field) {
            return (String) tree.get(field);
        }
    }

    private final SourceTree sources;
    private final ScanStore store;
    private final JsonCodec json;
    private final Clock clock;
    private final RandomGenerator random;

    public IngestFacts(SourceTree sources, ScanStore store, JsonCodec json, Clock clock, RandomGenerator random) {
        this.sources = sources;
        this.store = store;
        this.json = json;
        this.clock = clock;
        this.random = random;
    }

    /**
     * @param name  of the Extractor, as declared
     * @param jsonl its Facts, one per line; none removes the ones it has in the current Scan
     * @throws ToolException usage (exit 2) for an Extractor that is not declared, not found (exit 3) without a Scan,
     *                       rejected (exit 5) with every violation
     */
    public Map<String, Object> ingest(String name, String jsonl, KindRegistry kinds) {
        if (kinds.extractors().stream().anyMatch(e -> e.name().equals(name) && !e.rules().isEmpty())) {
            throw ToolException.usage("The Facts of the Extractor '" + name + "' come from its rules, which scan runs; "
                    + "an Extractor whose Facts are ingested has none.");
        }
        var extractor = kinds.external(name).orElseThrow(() -> ToolException.usage("The Extractor '" + name
                + "' is not declared; its declaration is .agent-tools/extractors/<name>.json."));
        return store.exclusively(() -> new Run(CurrentScan.of(store), extractor, kinds).ingest(jsonl));
    }

    private static boolean isRelation(Map<?, ?> tree) {
        return tree.containsKey("from") || tree.containsKey("to");
    }

    /** One ingest into one Scan. */
    private final class Run {

        private final Scan base;
        private final Extractor extractor;
        private final KindRegistry kinds;
        private final List<Violation> violations = new ArrayList<>();

        Run(Scan base, Extractor extractor, KindRegistry kinds) {
            this.base = base;
            this.extractor = extractor;
            this.kinds = kinds;
        }

        Map<String, Object> ingest(String jsonl) {
            var lines = lines(jsonl);
            var locations = locations(lines);
            refuseViolations();

            var numbers = new IdentityHashMap<Fact, Integer>();
            var entities = new ArrayList<>(base.entities().stream().filter(this::stays).toList());
            var relations = new ArrayList<>(base.relations().stream().filter(this::stays).toList());
            int entitiesBefore = entities.size();
            int relationsBefore = relations.size();
            for (var line : lines) {
                Fact fact;
                if (line.relation()) {
                    var relation = new Relation(line.text("kind"), line.text("from"), line.text("to"),
                            locations.get(line.number()), extractor.id().text(), Fact.attrs(line.tree()));
                    relations.add(relation);
                    fact = relation;
                } else {
                    var entity = new Entity(line.text("id"), line.text("kind"), line.text("name"),
                            locations.get(line.number()), extractor.id().text(), Fact.attrs(line.tree()));
                    entities.add(entity);
                    fact = entity;
                }
                numbers.put(fact, line.number());
            }
            // The Facts that stay are checked too: they may have pointed to one that is replaced.
            kinds.check(entities, relations).forEach(v -> violations.add(new Violation(numbers.get(v.fact()),
                    v.message())));
            refuseViolations();

            var scan = new Scan(manifest(), entities, relations);
            store.write(scan);
            var out = new LinkedHashMap<String, Object>();
            out.put("scan", scan.manifest().id());
            out.put("based-on", scan.manifest().basedOn());
            out.put("extractor", extractor.id().text());
            out.put("entities", entities.size() - entitiesBefore);
            out.put("relations", relations.size() - relationsBefore);
            out.put("replaced-entities", base.entities().size() - entitiesBefore);
            out.put("replaced-relations", base.relations().size() - relationsBefore);
            return out;
        }

        private boolean stays(Fact fact) {
            return !extractor.id().madeFact(fact.extractor());
        }

        private ScanManifest manifest() {
            var before = base.manifest();
            var extractors = new ArrayList<ExtractorId>(before.extractors());
            extractors.removeIf(e -> e.name().equals(extractor.name()));
            extractors.add(extractor.id());
            var now = clock.instant();
            return new ScanManifest(Ulid.next(now.toEpochMilli(), random), Timestamps.format(now), before.id(),
                    before.roots(), before.exclude(), extractors, before.leftOut(),
                    before.files());
        }

        private void refuseViolations() {
            if (violations.isEmpty()) {
                return;
            }
            int count = violations.size();
            throw new ToolException(Problem.rejected("Nothing was ingested: " + count + (count == 1 ? " violation"
                    : " violations") + (count > LISTED ? ", the first " + LISTED + " listed" : "") + ". The first: "
                    + (violations.getFirst().line() == null ? "" : "line " + violations.getFirst().line() + ": ")
                    + violations.getFirst().message())
                    .with("violations", violations.stream().limit(LISTED).map(Violation::toTree).toList()));
        }

        /** The lines whose fields are right; a violation for every other one. */
        private List<Line> lines(String jsonl) {
            var lines = new ArrayList<Line>();
            int number = 0;
            for (var text : jsonl.split("\r?\n", -1)) {
                number++;
                if (text.isBlank()) {
                    continue;
                }
                int before = violations.size();
                Object tree;
                try {
                    tree = json.parse(text);
                } catch (IllegalArgumentException e) {
                    tree = null;
                }
                if (tree instanceof Map<?, ?> map) {
                    checkFields(number, map);
                    if (violations.size() == before) {
                        lines.add(new Line(number, map));
                    }
                } else {
                    violate(number, "is no JSON object.");
                }
            }
            return lines;
        }

        private void checkFields(int number, Map<?, ?> tree) {
            boolean relation = isRelation(tree);
            var type = relation ? "relation" : "entity";
            for (var field : relation ? RELATION_REQUIRED : ENTITY_REQUIRED) {
                if (!tree.containsKey(field)) {
                    violate(number, "the " + type + " has no '" + field + "'.");
                }
            }
            tree.forEach((name, value) -> {
                if (!(relation ? RELATION_FIELDS : ENTITY_FIELDS).contains(name)) {
                    violate(number, "'" + name + "' is no field of " + (relation ? "a relation" : "an entity")
                            + "; what a kind declares goes into attrs.");
                } else if (name.equals("attrs") ? !(value instanceof Map)
                        : !(value instanceof String s) || s.isBlank()) {
                    violate(number, "'" + name + "' must be " + (name.equals("attrs") ? "an object." : "a text."));
                }
            });
            if (!tree.containsKey("path") && (tree.containsKey("lines") || tree.containsKey("hash"))) {
                violate(number, "lines and hash need a 'path'.");
            }
            if (tree.get("kind") instanceof String name) {
                var kind = kinds.kind(name);
                if (kind == null || kind.relation() != relation) {
                    violate(number, "'" + name + "' is no declared " + type + " kind.");
                } else {
                    kinds.closed(extractor, name).ifPresent(reason -> violate(number, reason));
                }
            }
            if (tree.get("extractor") instanceof String given && !given.equals(extractor.id().text())) {
                violate(number, "extractor must be '" + extractor.id().text() + "', as declared, not '" + given + "'.");
            }
        }

        /** Where the Fact of each line is, by line number; every file is read once. */
        private Map<Integer, Location> locations(List<Line> lines) {
            var byPath = new TreeMap<String, List<Line>>();
            lines.stream().filter(l -> l.text("path") != null)
                    .forEach(l -> byPath.computeIfAbsent(l.text("path"), p -> new ArrayList<>()).add(l));
            var locations = new HashMap<Integer, Location>();
            byPath.forEach((path, there) -> {
                var content = new byte[1][];
                var refusal = refusal(path, content);
                var hashes = new HashMap<String, Optional<String>>();
                for (var line : there) {
                    if (refusal != null) {
                        violate(line.number(), refusal);
                        continue;
                    }
                    var range = line.text("lines");
                    var hash = hashes.computeIfAbsent(range, r -> EvidenceAnchor.hash(content[0], r));
                    var given = line.text("hash");
                    if (hash.isEmpty()) {
                        violate(line.number(), "'" + range + "' is no line range in " + path + ".");
                    } else if (given != null && !given.equals(hash.get())) {
                        violate(line.number(), "hash must be '" + hash.get() + "', what the Tool computes, not '"
                                + given + "'; it may be left out.");
                    } else {
                        locations.put(line.number(), new Location(path, range, hash.get()));
                    }
                }
            });
            violations.sort(Comparator.comparing(Violation::line));
            return locations;
        }

        /** Why no Fact can be in {@code path}; {@code null} when one can, with the file in {@code content}. */
        private String refusal(String path, byte[][] content) {
            var scanned = base.manifest().files().get(path);
            if (scanned == null) {
                return "'" + path + "' is no file of the current Scan; give the path relative to the Workspace root, "
                        + "or run at-source-inventory scan first when the file is new.";
            }
            try {
                content[0] = sources.bytes(path);
            } catch (IOException e) {
                return path + " cannot be read.";
            }
            return EvidenceAnchor.hash(content[0], null).orElseThrow().equals(scanned) ? null : path
                    + " changed since the current Scan; run at-source-inventory scan first, then the Extractor again.";
        }

        private void violate(int line, String message) {
            violations.add(new Violation(line, message));
        }
    }
}
