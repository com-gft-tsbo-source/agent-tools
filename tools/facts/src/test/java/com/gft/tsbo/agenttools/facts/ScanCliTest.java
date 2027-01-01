package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code at-source-inventory scan}: roots, files, directories, the registry and the storage. */
class ScanCliTest {

    @TempDir
    Path dir;

    private ScanWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScanWorkspace(dir);
    }

    @Test
    void filesAndDirectoriesBecomeEntitiesWithTheirLocation() throws IOException {
        ws.file("legacy/src/Main.java", "class Main {\r\n}\r\n").file("legacy/README", "Hi");

        var result = ws.scan();

        assertEquals(List.of("scan", "roots", "files", "directories", "build-units", "relations",
                "relations-left-out", "languages", "links-skipped", "warnings"), List.copyOf(result.keySet()));
        assertEquals(2L, result.get("files"));
        assertEquals(2L, result.get("directories"));
        assertEquals(Map.of("Java", 1L), result.get("languages"));
        assertEquals(List.of(), result.get("warnings"));
        assertEquals(Map.of("id", "file:legacy/src/Main.java", "kind", "file", "name", "Main.java",
                "path", "legacy/src/Main.java", "hash", EvidenceAnchor.hash("class Main {\n}\n", null).orElseThrow(),
                "extractor", "builtin@1", "attrs", Map.of("language", "Java", "size", 17L, "line-count", 2L)),
                ws.entity("file:legacy/src/Main.java"));
        assertEquals(Map.of("size", 2L, "line-count", 1L), ws.attrs("file:legacy/README"), "no language is guessed");
        assertEquals(Map.of("id", "directory:legacy/src", "kind", "directory", "name", "src", "path", "legacy/src",
                "extractor", "builtin@1"), ws.entity("directory:legacy/src"), "a directory has no hash");
        assertEquals(List.of("directory:legacy/src", "file:legacy/README"), ws.contained("directory:legacy"));
        assertEquals(List.of("file:legacy/src/Main.java"), ws.contained("directory:legacy/src"));
    }

    @Test
    void aScanIsStoredWithItsManifestAndNamedByCurrent() throws IOException {
        ws.file("legacy/a.c", "int a;\n");

        var result = ws.scan();

        assertEquals(result.get("scan") + "\n", Files.readString(ws.root.resolve("facts/current")));
        try (var files = Files.list(ws.current())) {
            assertEquals(List.of("entities.jsonl", "manifest.json", "relations.jsonl"),
                    files.map(p -> p.getFileName().toString()).sorted().toList());
        }
        var manifest = ws.manifest();
        assertEquals(result.get("scan"), manifest.get("scan"));
        assertEquals("2026-11-10T09:00:00.000000000Z", manifest.get("created"));
        assertEquals(List.of("legacy"), manifest.get("roots"));
        assertEquals(List.of(Map.of("name", "builtin", "version", "1"), Map.of("name", "c", "version", "1")),
                manifest.get("extractors"));
        assertEquals(Map.of("legacy/a.c", ws.entity("file:legacy/a.c").get("hash")), manifest.get("files"));
        assertEquals(2L, manifest.get("entities"));
        assertEquals(1L, manifest.get("relations"));
    }

    @Test
    void everyScanIsANewOneAndTheHashShowsWhetherAnythingChanged() throws IOException {
        ws.file("legacy/a.c", "int a;\n");
        ws.scan();
        var first = ws.manifest();
        ws.scan();
        var second = ws.manifest();
        ws.file("legacy/a.c", "int b;\n").scan();
        var third = ws.manifest();

        assertNotEquals(first.get("scan"), second.get("scan"));
        assertEquals(first.get("hash"), second.get("hash"));
        assertNotEquals(first.get("hash"), third.get("hash"));
        try (var scans = Files.list(ws.root.resolve("facts/scans"))) {
            assertEquals(3, scans.count());
        }
    }

    @Test
    void theRootsComeFromTheConfigurationOrTheCall() throws IOException {
        ws.file("old/a.c", "").file("old/sub/b.c", "").file("other/c.c", "").file("legacy/d.c", "")
                .config("facts: {roots: [old/sub, ./old/]}\n");

        assertEquals(List.of("old/sub", "old"), ws.scan().get("roots"));
        assertEquals(List.of("old/a.c", "old/sub/b.c"), ws.ids("file"), "a root in a root is scanned once");
        assertEquals(List.of("directory:old/sub", "file:old/a.c"), ws.contained("directory:old"));

        ws.scan("--root", "other", "--root", "legacy");
        assertEquals(List.of("legacy/d.c", "other/c.c"), ws.ids("file"));
    }

    @Test
    void theWholeWorkspaceIsScannedWithoutWhatTheToolsWrite() throws IOException {
        ws.file("a.c", "").file("facts/x.jsonl", "").file("runs/r.md", "").file("sub/facts/y.c", "")
                .file(".git/config", "").file("sub/.svn/z", "").file("node_modules/m/i.js", "")
                .file("sub/node_modules/m/i.js", "").file("sub/target/o.class", "");

        ws.scan("--root", ".");

        assertEquals(List.of("a.c", "sub/facts/y.c"), ws.ids("file"));
        assertEquals(List.of(".", "sub", "sub/facts"), ws.ids("directory"));
        assertEquals("ws", ws.entity("directory:.").get("name"));
        assertEquals(List.of("directory:sub", "file:a.c"), ws.contained("directory:."));
    }

    @Test
    void configuredExclusionsReplaceTheDefault() throws IOException {
        ws.file("legacy/target/a.c", "").file("legacy/gen/b.c", "").file("legacy/c.log", "")
                .config("facts: {exclude: ['legacy/gen/**', '**/*.log']}\n");

        ws.scan();

        assertEquals(List.of("legacy/target/a.c"), ws.ids("file"));
        assertEquals(List.of("legacy", "legacy/target"), ws.ids("directory"));
        assertEquals(List.of("legacy/gen/**", "**/*.log"), ws.manifest().get("exclude"));
    }

    @Test
    void aRootThatCannotBeScannedIsRefusedNamingWhereItComesFrom() throws IOException {
        assertTrue(ws.refused(2).startsWith("Configuration facts.roots names 'legacy', which does not exist."));
        ws.file("a.c", "");
        assertTrue(ws.refused(2, "--root", "a.c").startsWith("--root names 'a.c', which is no directory."));
        assertTrue(ws.refused(2, "--root", "../home").contains("lies outside the Workspace"));
        assertTrue(ws.refused(2, "--root", "/tmp").contains("lies outside the Workspace"));
        ws.config("facts: {roots: legacy}\n");
        assertEquals("Configuration facts.roots 'legacy' must be a list of texts.", ws.refused(2));
        assertFalse(Files.exists(ws.root.resolve("facts")));
    }

    @Test
    void symbolicLinksAreCountedAndNotFollowed() throws IOException {
        ws.file("legacy/a.c", "").file("outside/b.c", "");
        try {
            Files.createSymbolicLink(ws.root.resolve("legacy/out"), ws.root.resolve("outside"));
            Files.createSymbolicLink(ws.root.resolve("legacy/a2.c"), ws.root.resolve("legacy/a.c"));
        } catch (IOException | UnsupportedOperationException e) {
            Assumptions.abort("no symbolic links here");
        }

        assertEquals(2L, ws.scan().get("links-skipped"));
        assertEquals(List.of("legacy/a.c"), ws.ids("file"));
        assertTrue(ws.refused(2, "--root", "legacy/out").contains("symbolic link"));
    }

    @Test
    void binaryAndLatin1FilesAreFactsToo() throws IOException {
        byte[] latin1 = "Gr\u00fc\u00dfe\r\n".getBytes(StandardCharsets.ISO_8859_1);
        ws.file("legacy/x", "");
        Files.write(ws.root.resolve("legacy/gruss.c"), latin1);
        Files.write(ws.root.resolve("legacy/logo.bin"), new byte[] {1, 0, 13, 10});

        ws.scan();

        assertEquals(EvidenceAnchor.hash(latin1, null).orElseThrow(), ws.entity("file:legacy/gruss.c").get("hash"));
        assertEquals(Map.of("language", "C", "size", 7L, "line-count", 1L), ws.attrs("file:legacy/gruss.c"));
        assertEquals(Map.of("size", 4L, "binary", true), ws.attrs("file:legacy/logo.bin"));
        assertEquals(Map.of("size", 0L, "line-count", 0L), ws.attrs("file:legacy/x"));
    }

    @Test
    void anUnreadableFileIsLeftOutWithAWarning() throws IOException {
        ws.file("legacy/a.c", "").file("legacy/secret.c", "x");
        var secret = ws.root.resolve("legacy/secret.c").toFile();
        Assumptions.assumeTrue(secret.setReadable(false) && !secret.canRead());

        assertEquals(List.of("legacy/secret.c cannot be read and is left out."), ws.scan().get("warnings"));
        assertEquals(List.of("legacy/a.c"), ws.ids("file"));
    }

    @Test
    void languagesComeFromTheNameAndCanBeAdded() throws IOException {
        ws.file("legacy/a.pc", "").file("legacy/B.CBL", "").file("legacy/Makefile", "").file("legacy/x.h", "")
                .file("legacy/y.txt", "").file("legacy/z.html.tpl", "").file("legacy/java", "")
                .config("facts: {languages: {.pc: 'Pro*C', .txt: Notes, .html.tpl: Smarty}}\n");

        assertEquals(Map.of("Pro*C", 1L, "COBOL", 1L, "Makefile", 1L, "C", 1L, "Notes", 1L, "Smarty", 1L),
                ws.scan().get("languages"));
        assertNull(ws.attrs("file:legacy/java").get("language"));
    }

    @Test
    void everyExtractorDeclarationIsChecked() throws IOException {
        ws.file("legacy/a.c", "");
        var good = """
                {"name": "calls", "version": "2.1", "kinds": [
                  {"name": "proc", "type": "entity", "description": "A function.",
                   "attrs": {"type": "object", "properties": {"static": {"type": "boolean"}}}},
                  {"name": "invokes", "type": "relation", "description": "A call.", "from": ["proc"], "to": ["proc", "file"]}]}
                """;
        var at = ".agent-tools/extractors/calls.json";
        ws.file(at, good).scan();
        assertEquals(List.of(Map.of("name", "builtin", "version", "1"), Map.of("name", "c", "version", "1")),
                ws.manifest().get("extractors"),
                "a declared Extractor has no Facts in a new Scan");

        declared(good.replace("\"proc\", \"type\"", "\"file\", \"type\""),
                at + ": the kind 'file' is already declared by the built-in Extractor.");
        declared(good.replace("\"proc\", \"file\"", "\"table\""),
                at + ": the relation 'invokes' names 'table', which is no entity kind.");
        declared(good.replace("\"kinds\"", "\"rules\": [], \"kinds\""), "declaration.rules must have at least 1 item");
        declared(good.replace("\"name\": \"calls\", \"version\"", "\"name\": \"call\", \"version\""),
                at + ": the file of the Extractor 'call' must be called call.json.");
        declared(good.replace("\"from\": [\"proc\"], ", ""), "Kind 'invokes' is a relation and needs 'from'.");
        declared(good.replace("\"entity\"", "\"thing\""), "must be one of [entity, relation]");
        declared(good.replace("\"2.1\"", "2.1"), "declaration.version must be a string");
        declared("{", at + ": ");
        ws.file(at, good).file(".agent-tools/extractors/more.json", good.replace("\"name\": \"calls\", \"version\"",
                "\"name\": \"more\", \"version\""));
        assertEquals(".agent-tools/extractors/more.json: the kind 'proc' is already declared by " + at + ".",
                ws.refused(2));
    }

    private void declared(String declaration, String message) throws IOException {
        ws.file(".agent-tools/extractors/calls.json", declaration);
        var detail = ws.refused(2);
        assertTrue(detail.contains(message), detail);
    }

    @Test
    void theMarkdownOutputReadsWell() throws IOException {
        ws.file("legacy/a.c", "").file("legacy/package.json", "{");

        var md = ws.run("--format", "md").stdout();

        assertTrue(md.contains("| files         | 2 "), md);
        assertTrue(md.contains("legacy/package.json cannot be read"), md);
        assertTrue(md.contains("- **JSON**: 1"), md);
    }

    @Test
    void allCommandsAreAtSourceInventorysAndAtFactsIsStillToCome() {
        var help = ws.cli.run("at-source-inventory", "--help").stdout();
        for (var command : List.of("scan", "ingest", "status", "summary", "prune", "find", "kinds")) {
            assertTrue(help.contains("  " + command + " "), help);
        }
        assertNotEquals(0, ws.cli.run("at-facts", "scan").exit());
    }
}
