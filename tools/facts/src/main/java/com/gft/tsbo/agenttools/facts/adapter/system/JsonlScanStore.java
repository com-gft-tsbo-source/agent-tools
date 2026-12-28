package com.gft.tsbo.agenttools.facts.adapter.system;

import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.facts.domain.Entity;
import com.gft.tsbo.agenttools.facts.domain.Kind;
import com.gft.tsbo.agenttools.facts.domain.Relation;
import com.gft.tsbo.agenttools.facts.domain.Scan;
import com.gft.tsbo.agenttools.facts.port.ScanStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Scans as directories {@code facts/scans/<id>/} with {@code manifest.json}, {@code entities.jsonl} and
 * {@code relations.jsonl}; {@code facts/current} names the latest one (Source inventory facts item 5).
 */
public final class JsonlScanStore implements ScanStore {

    private static final String TEMPORARY = ".tmp-";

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
        var facts = workspace.root().resolve("facts");
        var temporary = facts.resolve(TEMPORARY + scan.id());
        var target = facts.resolve("scans").resolve(scan.id());
        try (var lock = files.lock(workspace.indexLock("facts"))) {
            deleteLeftovers(facts);
            try {
                var entities = lines(scan.entities().stream().map(Entity::toTree));
                var relations = lines(scan.relations().stream().map(Relation::toTree));
                files.write(temporary.resolve("entities.jsonl"), entities);
                files.write(temporary.resolve("relations.jsonl"), relations);
                files.write(temporary.resolve("manifest.json"), json.writePretty(manifest(scan,
                        EvidenceAnchor.hash(entities + relations, null).orElseThrow())) + "\n");
                Files.createDirectories(target.getParent());
                NioTextFiles.move(mover, temporary, target);
                files.write(facts.resolve("current"), scan.id() + "\n");
            } catch (IOException | RuntimeException e) {
                discard(temporary, e);
                discard(target, e);
                throw e instanceof IOException io ? new UncheckedIOException("Cannot write the Scan " + scan.id(), io)
                        : (RuntimeException) e;
            }
        }
    }

    private String lines(Stream<Map<String, Object>> facts) {
        return facts.map(fact -> json.write(fact) + "\n").collect(Collectors.joining());
    }

    /** @param hash of all Facts: the same for two Scans that found the same */
    private static Map<String, Object> manifest(Scan scan, String hash) {
        var manifest = new LinkedHashMap<String, Object>();
        manifest.put("scan", scan.id());
        manifest.put("created", scan.created());
        manifest.put("hash", hash);
        manifest.put("roots", scan.roots());
        manifest.put("exclude", scan.exclude());
        manifest.put("extractors", scan.extractors().stream()
                .map(e -> Map.of("name", e.name(), "version", e.version())).toList());
        manifest.put("entities", scan.entities().size());
        manifest.put("relations", scan.relations().size());
        var hashes = new LinkedHashMap<String, Object>();
        scan.entities().stream().filter(e -> e.kind().equals(Kind.FILE))
                .forEach(e -> hashes.put(e.location().path(), e.location().hash()));
        manifest.put("files", hashes);
        return manifest;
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
