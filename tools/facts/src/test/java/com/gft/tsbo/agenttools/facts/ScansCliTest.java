package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code status}, {@code summary} and {@code prune} end to end (Source inventory facts items 1 and 5). */
class ScansCliTest {

    @TempDir
    Path dir;

    private ScanWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScanWorkspace(dir);
        Files.createDirectories(ws.root.resolve(".agent-tools"));
    }

    @Test
    void withoutAScan() {
        assertEquals(Collections.singletonMap("scan", null), ws.ok("status"));
        assertEquals(Map.of("kept", 0L, "removed", List.of()), ws.ok("prune", "--keep", "1"));
        var summary = ws.at("summary");
        assertEquals(3, summary.exit());
        assertTrue(summary.problem().get("detail").toString().contains("at-source-inventory scan"));
    }

    @Nested
    class Status {

        private List<Object> drift() {
            var status = ws.ok("status");
            return List.of(status.get("drift"), status.get("unchanged"), status.get("changed"), status.get("added"),
                    status.get("removed"));
        }

        @Test
        void namesWhatChangedSinceTheScan() throws IOException {
            ws.file("legacy/a", "a\n").file("legacy/b", "b\n").file("legacy/c", "c\n");
            ws.scan();
            assertEquals(List.of(false, 3L, List.of(), List.of(), List.of()), drift());

            // Only the line ends differ: the hash of an Evidence Anchor stays.
            ws.file("legacy/a", "a\r\n").file("legacy/b", "B\n").file("legacy/d", "d\n");
            Files.delete(ws.root.resolve("legacy/c"));

            assertEquals(List.of(true, 1L, List.of("legacy/b"), List.of("legacy/d"), List.of("legacy/c")), drift());
            assertEquals(List.of("scan", "created", "drift", "unchanged", "changed", "added", "removed", "warnings"),
                    List.copyOf(ws.ok("status").keySet()));
            var md = ws.at("status", "--format", "md").stdout();
            assertTrue(md.contains("legacy/b") && md.contains("legacy/d"), md);
        }

        @Test
        void aChangedConfigurationIsNoDrift() throws IOException {
            ws.file("old/a", "a").file("old/skip/b", "b").config("facts:\n  exclude: ['old/skip/**']\n");
            ws.scan("--root", "old");

            ws.config("facts:\n  roots: [elsewhere]\n  exclude: []\n");

            assertEquals(List.of(false, 1L, List.of(), List.of(), List.of()), drift());
        }

        @Test
        void aRootThatIsGoneCountsAsItsFilesRemoved() throws IOException {
            ws.file("one/a", "a").file("two/b", "b");
            ws.scan("--root", "one", "--root", "two");
            Files.move(ws.root.resolve("two"), ws.root.resolve("three"));

            assertEquals(List.of(true, 1L, List.of(), List.of(), List.of("two/b")), drift());
            assertEquals(List.of("The root 'two' does not exist."), ws.ok("status").get("warnings"));
        }

        @Test
        void anUnreadableFileIsAWarningAndNoDrift() throws IOException {
            ws.file("legacy/a", "a").file("legacy/sub/b", "b");
            ws.scan();
            var file = ws.root.resolve("legacy/a").toFile();
            var sub = ws.root.resolve("legacy/sub").toFile();
            assumeTrue(file.setReadable(false) && sub.setReadable(false)
                    && !Files.isReadable(file.toPath()), "needs a file system with permissions and no root");
            try {
                assertEquals(List.of(false, 0L, List.of(), List.of(), List.of()), drift());
                assertEquals(2, ((List<?>) ws.ok("status").get("warnings")).size());
            } finally {
                assertTrue(file.setReadable(true) && sub.setReadable(true));
            }
        }

        @Test
        void aCurrentScanThatIsGoneIsNotFound() throws IOException {
            ws.file("legacy/a", "a");
            ws.scan();
            ws.file("facts/current", "01AAAAAAAAAAAAAAAAAAAAAAAA\n");

            assertEquals(3, ws.at("status").exit());
            assertEquals(3, ws.at("find").exit());
        }
    }

    @Test
    void theSummaryCountsLanguagesSizesAndBuildUnits() throws IOException {
        ws.file("legacy/pom.xml", "<project><groupId>g</groupId><artifactId>app</artifactId><version>1</version>"
                + "<modules><module>lib</module></modules></project>\n")
                .file("legacy/lib/pom.xml", "<project><parent><groupId>g</groupId><artifactId>app</artifactId>"
                        + "<version>1</version></parent><artifactId>lib</artifactId></project>\n")
                .file("legacy/lib/A.java", "class A {\n}\n").file("legacy/web/package.json", "{\"name\": \"web\"}\n")
                .file("legacy/web/logo.bin", "\0\0\0").file("legacy/NOTES", "x\ny\n");
        ws.scan();

        var summary = ws.ok("summary");

        assertEquals(List.of("scan", "created", "roots", "files", "directories", "size", "lines", "binary-files",
                "languages", "build-units", "extractors"), List.copyOf(summary.keySet()));
        long size = 0;
        for (var file : List.of("pom.xml", "lib/pom.xml", "lib/A.java", "web/package.json", "web/logo.bin", "NOTES")) {
            size += Files.size(ws.root.resolve("legacy").resolve(file));
        }
        assertEquals(List.of(6L, 3L, size, 7L, 1L), List.of(summary.get("files"), summary.get("directories"),
                summary.get("size"), summary.get("lines"), summary.get("binary-files")));
        assertEquals(List.of("XML 2 2", "JSON 1 1", "Java 1 2", "null 2 2"), ((List<?>) summary.get("languages"))
                .stream().map(l -> (Map<?, ?>) l).map(l -> l.get("language") + " " + l.get("files") + " "
                        + l.get("lines")).toList());
        assertEquals(List.of("lib maven legacy/lib/pom.xml 1 2 [legacy/pom.xml]",
                "app maven legacy/pom.xml 1 2 [legacy/lib/pom.xml]", "web npm legacy/web/package.json null 2 []"),
                ((List<?>) summary.get("build-units")).stream().map(u -> (Map<?, ?>) u)
                        .map(u -> String.join(" ", u.values().stream().map(String::valueOf).toList())).toList());
        assertEquals(List.of(Map.of("extractor", "java@1", "entities", 1L, "relations", 1L)), summary.get("extractors"));
        var md = ws.at("summary", "--format", "md").stdout();
        assertTrue(md.contains("| Java ") && md.contains("| legacy/lib/pom.xml "), md);
    }

    @Test
    void pruneKeepsTheNewestAndAlwaysTheCurrentScan() throws IOException {
        ws.file("legacy/a", "a");
        var ids = new ArrayList<String>();
        for (int i = 0; i < 4; i++) {
            var run = ws.at(CliHarness.NOW.plusSeconds(i), "scan");
            ids.add(String.valueOf(run.jsonObject().get("scan")));
        }
        ws.file("facts/scans/notes/keep.txt", "not a Scan");

        assertEquals(2, ws.at("prune", "--keep", "0").exit());
        assertEquals(2, ws.at("prune").exit());
        assertEquals(Map.of("kept", 3L, "removed", List.of(ids.get(0))), ws.ok("prune", "--keep", "3"));
        // The current Scan stays whatever its age.
        ws.file("facts/current", ids.get(1) + "\n");
        assertEquals(Map.of("kept", 1L, "removed", List.of(ids.get(3), ids.get(2))), ws.ok("prune", "--keep", "1"));
        assertEquals(1L, ws.ok("find", "--kind", "file").get("total"));
        try (var left = Files.list(ws.root.resolve("facts/scans"))) {
            assertEquals(List.of(ids.get(1), "notes"), left.map(p -> p.getFileName().toString()).sorted().toList());
        }
        try (var left = Files.list(ws.root.resolve("facts"))) {
            assertEquals(List.of("current", "scans"), left.map(p -> p.getFileName().toString()).sorted().toList());
        }
    }
}
