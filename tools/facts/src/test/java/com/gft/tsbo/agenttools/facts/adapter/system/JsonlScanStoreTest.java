package com.gft.tsbo.agenttools.facts.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.facts.domain.Scan;
import com.gft.tsbo.agenttools.facts.domain.ScanManifest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonlScanStoreTest {

    @TempDir
    Path root;

    @Test
    void aFailureWhileWritingLeavesThePreviousScanAndNothingElse() throws IOException {
        store(NioTextFiles.ATOMIC, NioTextFiles.ATOMIC).write(scan("A"));
        NioTextFiles.Mover failing = (source, target) -> {
            throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "test");
        };
        NioTextFiles.Mover failingOnCurrent = (source, target) -> {
            if (target.endsWith("current")) {
                failing.move(source, target);
            }
            NioTextFiles.ATOMIC.move(source, target);
        };

        assertThrows(UncheckedIOException.class, () -> store(NioTextFiles.ATOMIC, failing).write(scan("B")));
        assertEquals(List.of("current", "scans", "scans/A"), facts());
        assertThrows(UncheckedIOException.class, () -> store(failingOnCurrent, NioTextFiles.ATOMIC).write(scan("C")));
        assertEquals(List.of("current", "scans", "scans/A"), facts());
        assertEquals("A\n", Files.readString(root.resolve("facts/current")));
    }

    @Test
    void whatAKilledScanLeftIsRemovedByTheNextOne() throws IOException {
        Files.createDirectories(root.resolve("facts/.tmp-X"));
        Files.writeString(root.resolve("facts/.tmp-X/entities.jsonl"), "{");

        store(NioTextFiles.ATOMIC, NioTextFiles.ATOMIC).write(scan("A"));

        assertEquals(List.of("current", "scans", "scans/A"), facts());
    }

    private JsonlScanStore store(NioTextFiles.Mover files, NioTextFiles.Mover directories) {
        return new JsonlScanStore(new Workspace(root), new NioTextFiles(files), new GsonJsonCodec(), directories);
    }

    private static Scan scan(String id) {
        return new Scan(new ScanManifest(id, "2026-12-28T00:00:00.000000000Z", null, List.of("legacy"), List.of(),
                List.of(), Map.of(), Map.of()), List.of(), List.of());
    }

    /** Everything in facts/, the files of the Scans aside. */
    private List<String> facts() throws IOException {
        var facts = root.resolve("facts");
        try (var walk = Files.walk(facts, 2)) {
            return walk.filter(p -> !p.equals(facts)).map(p -> facts.relativize(p).toString().replace('\\', '/'))
                    .sorted().toList();
        }
    }
}
