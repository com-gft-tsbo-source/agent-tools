package com.gft.tsbo.agenttools.facts.adapter.system;

import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import com.gft.tsbo.agenttools.common.domain.document.Ulid;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.facts.domain.Entity;
import com.gft.tsbo.agenttools.facts.domain.ExtractorId;
import com.gft.tsbo.agenttools.facts.domain.LeftOut;
import com.gft.tsbo.agenttools.facts.domain.Relation;
import com.gft.tsbo.agenttools.facts.domain.Scan;
import com.gft.tsbo.agenttools.facts.domain.ScanManifest;
import com.gft.tsbo.agenttools.facts.port.ScanStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Scans as directories {@code facts/scans/<id>/} with {@code manifest.json}, {@code entities.jsonl} and
 * {@code relations.jsonl}; {@code facts/current} names the latest one (Source inventory facts item 5).
 */
public final class JsonlScanStore implements ScanStore {

    private static final String TEMPORARY = ".tmp-";
    private static final String CURRENT = "current";
    private static final String MANIFEST = "manifest.json";
    private static final String ENTITIES = "entities.jsonl";
    private static final String RELATIONS = "relations.jsonl";

    private final Workspace workspace;
    private final TextFiles files;
    private final JsonCodec json;
    private final NioTextFiles.Mover mover;

    /** @param mover puts the finished directory in its place; a test makes it fail */
    public JsonlScanStore(Workspace workspace, TextFiles files, JsonCodec json, NioTextFiles.Mover mover) {
        this.workspace = workspace;
        this.files = files;
        this.json = json;
        this.mover = mover;
    }

    @Override
    public void write(Scan scan) {
        var facts = facts();
        var id = scan.manifest().id();
        var temporary = facts.resolve(TEMPORARY + id);
        var target = scans().resolve(id);
        try (var lock = files.lock(workspace.indexLock("facts"))) {
            deleteLeftovers(facts);
            try {
                var entities = lines(scan.entities().stream().map(Entity::toTree));
                var relations = lines(scan.relations().stream().map(Relation::toTree));
                files.write(temporary.resolve(ENTITIES), entities);
                files.write(temporary.resolve(RELATIONS), relations);
                files.write(temporary.resolve(MANIFEST), json.writePretty(manifest(scan,
                        EvidenceAnchor.hash(entities + relations, null).orElseThrow())) + "\n");
                Files.createDirectories(target.getParent());
                NioTextFiles.move(mover, temporary, target);
                files.write(facts.resolve(CURRENT), id + "\n");
            } catch (IOException | RuntimeException e) {
                discard(temporary, e);
                discard(target, e);
                throw e instanceof IOException io ? new UncheckedIOException("Cannot write the Scan " + id, io)
                        : (RuntimeException) e;
            }
        }
    }

    private String lines(Stream<Map<String, Object>> facts) {
        return facts.map(fact -> json.write(fact) + "\n").collect(Collectors.joining());
    }

    /** @param hash of all Facts: the same for two Scans that found the same */
    private static Map<String, Object> manifest(Scan scan, String hash) {
        var from = scan.manifest();
        var manifest = new LinkedHashMap<String, Object>();
        manifest.put("scan", from.id());
        manifest.put("created", from.created());
        if (from.basedOn() != null) {
            manifest.put("based-on", from.basedOn());
        }
        manifest.put("hash", hash);
        manifest.put("roots", from.roots());
        manifest.put("exclude", from.exclude());
        manifest.put("extractors", from.extractors().stream()
                .map(e -> Map.of("name", e.name(), "version", e.version())).toList());
        manifest.put("entities", scan.entities().size());
        manifest.put("relations", scan.relations().size());
        var leftOut = new LinkedHashMap<String, Object>();
        from.leftOut().forEach((kind, numbers) -> leftOut.put(kind, numbers.toTree()));
        manifest.put("relations-left-out", leftOut);
        manifest.put("files", from.files());
        return manifest;
    }

    @Override
    public Optional<String> currentId() {
        return files.read(facts().resolve(CURRENT)).map(String::strip);
    }

    @Override
    public Optional<ScanManifest> manifest() {
        return currentId().map(id -> {
            var tree = (Map<?, ?>) json.parse(read(id, MANIFEST));
            var hashes = new LinkedHashMap<String, String>();
            ((Map<?, ?>) tree.get("files")).forEach((path, hash) -> hashes.put((String) path, (String) hash));
            var leftOut = new LinkedHashMap<String, LeftOut>();
            // A Scan written before rules existed has none.
            if (tree.get("relations-left-out") instanceof Map<?, ?> numbers) {
                numbers.forEach((kind, n) -> leftOut.put((String) kind, LeftOut.of((Map<?, ?>) n)));
            }
            return new ScanManifest(id, (String) tree.get("created"), (String) tree.get("based-on"),
                    texts(tree.get("roots")), texts(tree.get("exclude")), ((List<?>) tree.get("extractors")).stream()
                            .map(e -> (Map<?, ?>) e).map(e -> new ExtractorId((String) e.get("name"),
                                    (String) e.get("version"))).toList(), leftOut, hashes);
        });
    }

    @Override
    public Optional<Scan> current() {
        return manifest().map(manifest -> new Scan(manifest, facts(manifest.id(), ENTITIES).map(Entity::of).toList(),
                facts(manifest.id(), RELATIONS).map(Relation::of).toList()));
    }

    private Stream<Map<?, ?>> facts(String id, String file) {
        return Arrays.stream(read(id, file).split("\n")).filter(line -> !line.isEmpty())
                .map(line -> (Map<?, ?>) json.parse(line));
    }

    private String read(String id, String file) {
        return files.read(scans().resolve(id).resolve(file)).orElseThrow(() -> new ToolException(Problem.notFound(
                "facts/current names the Scan " + id + ", but facts/scans/" + id + "/" + file + " does not exist; make "
                        + "a new Scan with at-source-inventory scan.")));
    }

    private static List<String> texts(Object list) {
        return ((List<?>) list).stream().map(String::valueOf).toList();
    }

    @Override
    public List<String> ids() {
        if (!Files.isDirectory(scans())) {
            return List.of();
        }
        try (var entries = Files.list(scans())) {
            return entries.filter(Files::isDirectory).map(p -> p.getFileName().toString()).filter(Ulid::isValid)
                    .sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot list the Scans", e);
        }
    }

    @Override
    public void delete(String id) {
        var temporary = facts().resolve(TEMPORARY + id);
        try (var lock = files.lock(workspace.indexLock("facts"))) {
            // Moved away first: one killed while deleting is cleaned up by the next Scan.
            NioTextFiles.move(mover, scans().resolve(id), temporary);
            delete(temporary);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot delete the Scan " + id, e);
        }
    }

    @Override
    public <T> T exclusively(Supplier<T> action) {
        try (var lock = files.lock(workspace.indexLock("facts"))) {
            return action.get();
        }
    }

    private Path facts() {
        return workspace.root().resolve("facts");
    }

    private Path scans() {
        return facts().resolve("scans");
    }

    /** What a killed Scan left; no other one is being written while the lock is held. */
    private static void deleteLeftovers(Path facts) {
        if (!Files.isDirectory(facts)) {
            return;
        }
        try (var entries = Files.list(facts)) {
            for (var entry : entries.filter(p -> p.getFileName().toString().startsWith(TEMPORARY)).toList()) {
                delete(entry);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot clean up " + facts, e);
        }
    }

    private static void discard(Path directory, Exception cause) {
        try {
            delete(directory);
        } catch (IOException e) {
            cause.addSuppressed(e);
        }
    }

    private static void delete(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (var walk = Files.walk(directory)) {
            for (var path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
