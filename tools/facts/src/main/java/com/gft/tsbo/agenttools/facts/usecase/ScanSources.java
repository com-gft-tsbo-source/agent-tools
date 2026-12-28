package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.AnchoredContent;
import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import com.gft.tsbo.agenttools.common.domain.document.Ulid;
import com.gft.tsbo.agenttools.common.domain.filter.Glob;
import com.gft.tsbo.agenttools.facts.domain.Entity;
import com.gft.tsbo.agenttools.facts.domain.Extractor;
import com.gft.tsbo.agenttools.facts.domain.FactsConfig;
import com.gft.tsbo.agenttools.facts.domain.Kind;
import com.gft.tsbo.agenttools.facts.domain.KindRegistry;
import com.gft.tsbo.agenttools.facts.domain.Languages;
import com.gft.tsbo.agenttools.facts.domain.Location;
import com.gft.tsbo.agenttools.facts.domain.Manifests;
import com.gft.tsbo.agenttools.facts.domain.Paths;
import com.gft.tsbo.agenttools.facts.domain.Relation;
import com.gft.tsbo.agenttools.facts.domain.Scan;
import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import com.gft.tsbo.agenttools.facts.port.ScanStore;
import com.gft.tsbo.agenttools.facts.port.SourceTree;
import java.io.IOException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

/**
 * {@code scan}: runs the built-in Extractor over the scan roots and writes its Facts as a new Scan, the files,
 * directories and build units with what contains and depends on what (Source inventory facts item 6, Scans and build
 * units).
 */
public final class ScanSources {

    /** Left out wherever they are. */
    private static final Set<String> VERSION_CONTROL = Set.of(".git", ".svn", ".hg");
    /** Left out at the Workspace root: what the Tools write there. */
    private static final Set<String> GENERATED = Set.of(".agent-tools", "facts", "runs");
    private static final Comparator<Relation> ORDER = Comparator.comparing(Relation::kind)
            .thenComparing(Relation::from).thenComparing(Relation::to).thenComparing(r -> r.attrs().toString());

    /** What the Tool knows without a configuration. */
    public record Catalogues(Extractor extractor, Map<String, String> languages, Map<String, String> manifests,
                             Map<String, BuildSystem> buildSystems) {
    }

    /** A manifest found in the sources. */
    private record Manifest(String path, Manifests.Match match, byte[] content, String hash) {

        String directory() {
            return Paths.parent(path).orElseThrow();
        }

        String unitId() {
            return Entity.id(Kind.BUILD_UNIT, path);
        }
    }

    private final SourceTree sources;
    private final ScanStore store;
    private final Catalogues catalogues;
    private final Clock clock;
    private final RandomGenerator random;

    public ScanSources(SourceTree sources, ScanStore store, Catalogues catalogues, Clock clock,
                       RandomGenerator random) {
        this.sources = sources;
        this.store = store;
        this.catalogues = catalogues;
        this.clock = clock;
        this.random = random;
    }

    /**
     * @param given the roots of this Scan alone; empty for the configured ones
     * @return the response: the Scan's id, what it found and the warnings
     * @throws ToolException usage (exit 2) for a root that cannot be scanned
     */
    public Map<String, Object> scan(List<String> given, FactsConfig config, KindRegistry kinds) {
        return new Run(config, given).scan(kinds);
    }

    /** One Scan in the making. */
    private final class Run {

        private final FactsConfig config;
        private final List<String> roots;
        private final Languages languages;
        private final Manifests manifests;
        private final TreeSet<String> directories = new TreeSet<>();
        private final TreeMap<String, String> files = new TreeMap<>();
        private final List<Entity> entities = new ArrayList<>();
        private final List<Relation> relations = new ArrayList<>();
        private final List<Manifest> found = new ArrayList<>();
        private final TreeMap<String, Long> byLanguage = new TreeMap<>();
        private final LinkedHashSet<String> warnings = new LinkedHashSet<>();
        private int links;

        Run(FactsConfig config, List<String> given) {
            this.config = config;
            this.roots = roots(given.isEmpty() ? config.roots() : given,
                    given.isEmpty() ? "Configuration " + FactsConfig.SECTION + ".roots" : "--root");
            this.languages = new Languages(catalogues.languages(), config.languages());
            this.manifests = new Manifests(catalogues.manifests(), config.manifests());
        }

        Map<String, Object> scan(KindRegistry kinds) {
            var excluded = excluded(config.exclude());
            // A root inside another one is walked with it.
            for (var root : roots) {
                if (excluded.test(root)) {
                    warnings.add("The root '" + root + "' is among what a Scan leaves out.");
                } else if (!directories.contains(root)) {
                    list(root, excluded);
                }
            }
            addUnits();
            addContains();
            entities.sort(Comparator.comparing(Entity::id));
            relations.sort(ORDER);
            var violations = kinds.check(entities, relations);
            if (!violations.isEmpty()) {
                throw new ToolException(Problem.internal("The Facts found break the rules of their kinds: "
                        + String.join(" ", violations.subList(0, Math.min(10, violations.size())))));
            }
            var now = clock.instant();
            var scan = new Scan(Ulid.next(now.toEpochMilli(), random), Timestamps.format(now), roots,
                    config.exclude(), List.of(catalogues.extractor()), entities, relations);
            store.write(scan);
            return response(scan);
        }

        private void list(String root, Predicate<String> excluded) {
            var listing = sources.list(root, path -> excluded.test(path) || directories.contains(path));
            links += listing.links();
            listing.unreadable().forEach(path -> warnings.add(path + " cannot be read and is left out."));
            for (var directory : listing.directories()) {
                directories.add(directory);
                add(Kind.DIRECTORY, directory, Paths.name(directory), null, Map.of());
            }
            listing.files().forEach(this::addFile);
        }

        private void addFile(String path) {
            var name = Paths.name(path);
            var match = manifests.of(name);
            byte[] bytes = null;
            AnchoredContent content;
            try {
                content = sources.content(path);
                if (match.isPresent()) {
                    bytes = sources.bytes(path);
                }
            } catch (IOException e) {
                warnings.add(path + " cannot be read and is left out.");
                return;
            }
            var attrs = new LinkedHashMap<String, Object>();
            languages.of(name).ifPresent(language -> {
                attrs.put("language", language);
                byLanguage.merge(language, 1L, Long::sum);
            });
            attrs.put("size", content.size());
            if (content.binary()) {
                attrs.put("binary", true);
            } else {
                attrs.put("line-count", content.lines());
            }
            files.put(path, content.hash());
            add(Kind.FILE, path, name, content.hash(), attrs);
            if (match.isPresent()) {
                found.add(new Manifest(path, match.get(), bytes, content.hash()));
            }
        }

        private void addUnits() {
            var contents = new TreeMap<String, Map<String, byte[]>>();
            found.stream().filter(m -> m.match().builtIn()).forEach(m -> contents
                    .computeIfAbsent(m.match().buildSystem(), s -> new TreeMap<>()).put(m.path(), m.content()));
            var units = new LinkedHashMap<String, BuildSystem.Unit>();
            contents.forEach((system, content) -> units.putAll(catalogues.buildSystems().get(system)
                    .read(content, (path, message) -> warnings.add(path + " " + message))));
            for (var manifest : found) {
                var unit = units.getOrDefault(manifest.path(), new BuildSystem.Unit(null, null, List.of()));
                var attrs = new LinkedHashMap<String, Object>();
                attrs.put("build-system", manifest.match().buildSystem());
                attrs.put("directory", manifest.directory());
                if (unit.version() != null) {
                    attrs.put("version", unit.version());
                }
                add(Kind.BUILD_UNIT, manifest.path(), unit.name() != null ? unit.name()
                        : sources.name(manifest.directory()), manifest.hash(), attrs);
                for (var edge : unit.edges()) {
                    var line = String.valueOf(edge.line());
                    // A manifest changed since it was hashed may have lost the line; then the whole file is meant.
                    var hash = EvidenceAnchor.hash(manifest.content(), line);
                    relations.add(new Relation(Kind.DEPENDS_ON, manifest.unitId(),
                            Entity.id(Kind.BUILD_UNIT, edge.manifest()), new Location(manifest.path(),
                            hash.isPresent() ? line : null, hash.orElse(manifest.hash())),
                            catalogues.extractor().id(), Map.of("via", edge.via().key())));
                }
            }
        }

        private void addContains() {
            var unitsIn = new TreeMap<String, List<Manifest>>();
            found.forEach(m -> unitsIn.computeIfAbsent(m.directory(), d -> new ArrayList<>()).add(m));
            for (var directory : directories) {
                Paths.parent(directory).filter(directories::contains).ifPresent(parent -> contains(
                        Entity.id(Kind.DIRECTORY, parent), Entity.id(Kind.DIRECTORY, directory)));
            }
            for (var file : files.keySet()) {
                var id = Entity.id(Kind.FILE, file);
                var parent = Paths.parent(file);
                contains(Entity.id(Kind.DIRECTORY, parent.orElseThrow()), id);
                while (parent.isPresent() && !unitsIn.containsKey(parent.get())) {
                    parent = Paths.parent(parent.get());
                }
                parent.map(unitsIn::get).ifPresent(units -> units.forEach(unit -> contains(unit.unitId(), id)));
            }
        }

        private void contains(String from, String to) {
            relations.add(new Relation(Kind.CONTAINS, from, to, null, catalogues.extractor().id(), Map.of()));
        }

        private void add(String kind, String path, String name, String hash, Map<String, Object> attrs) {
            entities.add(new Entity(Entity.id(kind, path), kind, name.equals(Paths.ROOT) ? sources.name(path) : name,
                    new Location(path, null, hash), catalogues.extractor().id(), attrs));
        }

        private Map<String, Object> response(Scan scan) {
            var out = new LinkedHashMap<String, Object>();
            out.put("scan", scan.id());
            out.put("roots", roots);
            out.put("files", files.size());
            out.put("directories", directories.size());
            out.put("build-units", found.size());
            out.put("relations", relations.size());
            out.put("languages", byLanguage);
            out.put("links-skipped", links);
            out.put("warnings", List.copyOf(warnings));
            return out;
        }
    }

    private List<String> roots(Collection<String> given, String source) {
        var roots = new LinkedHashSet<String>();
        for (var root : given) {
            var path = Paths.resolve(Paths.ROOT, root);
            var refusal = path.isEmpty() ? "lies outside the Workspace" : sources.refusal(path.get());
            if (refusal != null) {
                throw ToolException.usage(source + " names '" + root + "', which " + refusal + ". A scan root is a "
                        + "directory of the Workspace, relative to its root.");
            }
            roots.add(path.get());
        }
        return List.copyOf(roots);
    }

    private static Predicate<String> excluded(List<String> exclude) {
        var globs = exclude.stream().map(Glob::of).toList();
        return path -> GENERATED.contains(path) || VERSION_CONTROL.contains(Paths.name(path))
                || globs.stream().anyMatch(g -> g.matches(path) || g.matches(path + "/"));
    }
}
