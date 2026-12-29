package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.gft.tsbo.agenttools.common.adapter.cli.Launcher;
import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code find} and {@code kinds} end to end (Finding and ingesting Facts items 1 and 2), and a Set made from find. */
class FindCliTest {

    @TempDir
    Path dir;

    private ScanWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScanWorkspace(dir);
        ws.file("legacy/pom.xml", "<project><groupId>g</groupId><artifactId>app</artifactId><version>1</version>"
                + "</project>\n").file("legacy/web/package.json", "{\"name\": \"web\", \"version\": \"2.0.0\"}\n")
                .file("legacy/src/A.java", "class A {}\n").file("legacy/src/Big.java", "class Big {\n\n\n}\n")
                .file("legacy/README", "hello\n");
        ws.scan();
    }

    private List<Object> ids(String... args) {
        var all = new ArrayList<>(List.of("find"));
        all.addAll(List.of(args));
        return ((List<?>) ws.ok(all.toArray(String[]::new)).get("entities")).stream()
                .map(e -> (Object) ((Map<?, ?>) e).get("id")).toList();
    }

    private String usage(String... args) {
        var run = ws.at(args);
        assertEquals(2, run.exit(), () -> run.stderr() + run.stdout());
        return run.problem().get("detail").toString();
    }

    @Test
    void wholeEntitiesOfTheCurrentScanById() throws IOException {
        var found = ws.ok("find");

        assertEquals(List.of("scan", "total", "entities"), List.copyOf(found.keySet()));
        assertEquals(ws.current().getFileName().toString(), found.get("scan"));
        assertEquals((long) ws.entities().size(), found.get("total"));
        assertEquals(ws.entities(), found.get("entities"));
    }

    @Test
    void theFiltersAreCombined() {
        assertEquals(List.of("build-unit:legacy/pom.xml", "build-unit:legacy/web/package.json"),
                ids("--kind", "build-unit"));
        assertEquals(5, ids("--kind", "build-unit", "--kind", "directory").size());
        assertEquals(List.of("directory:legacy/src", "file:legacy/src/A.java", "file:legacy/src/Big.java"),
                ids("--path", "legacy/src{,/**}"));
        assertEquals(List.of("file:legacy/src/Big.java"), ids("--path", "legacy/src/*", "--filter",
                "attrs.language = Java and attrs.line-count > 1"));
        assertEquals(List.of("file:legacy/src/Big.java"), ids("--filter", "attrs.language = Java", "--filter",
                "name ~ B*"));
        assertEquals(List.of("file:legacy/README"), ids("--kind", "file", "--filter", "not exists(attrs.language)"));
        assertEquals(List.of("build-unit:legacy/web/package.json"), ids("--filter", "attrs.version = 2.0.0"));
        assertEquals(List.of(), ids("--path", "none/**"));
    }

    @Test
    void aPageStillCountsAllMatches() {
        var page = ws.ok("find", "--kind", "file", "--limit", "1", "--offset", "1");

        assertEquals(5L, page.get("total"));
        assertEquals(1, ((List<?>) page.get("entities")).size());
        usage("find", "--offset", "1");
    }

    @Test
    void wrongKindsAndFieldsAreUsageErrors() {
        assertEquals("--kind 'contains' is a relation, and find returns entities only; the entity kinds are file, "
                + "directory, build-unit, chunk.", usage("find", "--kind", "contains"));
        assertTrue(usage("find", "--kind", "table").contains("no declared kind"));
        for (var filter : List.of("attrs.langage = Java", "colour = red", "attrs.size > big", "name > a",
                "kind = table")) {
            usage("find", "--filter", filter);
        }
        // Declared, but not by the kind in scope.
        usage("find", "--kind", "directory", "--filter", "attrs.size > 1");
    }

    @Test
    void theAttributesOfAnExtractorsKindsAreFields() throws IOException {
        ws.file(".agent-tools/extractors/x.json", "{\"name\": \"x\", \"version\": \"1\", \"kinds\": [{\"name\": "
                + "\"rule\", \"type\": \"entity\", \"description\": \"A rule.\", \"attrs\": {\"type\": \"object\", "
                + "\"required\": [\"level\"], \"properties\": {\"level\": {\"type\": \"string\", \"enum\": [\"low\", "
                + "\"high\"]}, \"tags\": {\"type\": \"array\", \"items\": {\"type\": \"string\"}}}}}, {\"name\": "
                + "\"free\", \"type\": \"entity\", \"description\": \"Anything.\"}]}");
        assertEquals(0, ws.ingest("x", "{\"id\": \"rule:1\", \"kind\": \"rule\", \"name\": \"1\", \"path\": "
                + "\"legacy/README\", \"attrs\": {\"level\": \"high\", \"tags\": [\"a\", \"b\"]}}",
                "{\"id\": \"free:1\", \"kind\": \"free\", \"name\": \"1\", \"path\": \"legacy/README\", \"attrs\": "
                        + "{\"any\": 1}}").exit());

        assertEquals(List.of("rule:1"), ids("--kind", "rule", "--filter", "attrs.level > low attrs.tags = b"));
        assertEquals(List.of("free:1"), ids("--kind", "free", "--filter", "attrs.any = 1"));
        usage("find", "--kind", "rule", "--filter", "attrs.level = medium");

        var kinds = (List<?>) ws.ok("kinds").get("kinds");
        assertEquals(8, kinds.size());
        var rule = (Map<?, ?>) kinds.get(6);
        assertEquals(List.of("rule", "entity", "x@1", "A rule.", true), List.of(rule.get("name"), rule.get("type"),
                rule.get("extractor"), rule.get("description"), rule.get("other-attributes")));
        assertEquals(List.of("level low|high true", "tags text list false"), ((List<?>) rule.get("attributes")).stream()
                .map(a -> (Map<?, ?>) a).map(a -> a.get("name") + " " + a.get("type") + " " + a.get("required"))
                .toList());
    }

    @Test
    void theOtherFormats() throws IOException {
        var lines = ws.at("find", "--kind", "file", "--format", "jsonl").stdout().lines().toList();
        assertEquals(5, lines.size());
        assertEquals(ws.entity("file:legacy/README"), new GsonJsonCodec().parse(lines.get(0)));

        assertEquals("legacy/README -\nlegacy/pom.xml XML\n", ws.at("find", "--kind", "file", "--path", "legacy/*",
                "--format", "print:{{.path}} {{with .attrs.language}}{{.}}{{else}}-{{end}}").stdout());
        var fields = ws.at("find", "--kind", "build-unit", "--format", "fields:name,attrs.version,lines").stdout();
        assertTrue(fields.contains("| app ") && fields.contains("| 2.0.0 "), fields);
        var md = ws.at("find", "--path", "legacy/src/*", "--format", "md").stdout();
        assertTrue(md.contains("| file:legacy/src/A.java ") && md.contains("language=Java"), md);
        var help = ws.at("find", "--help").stdout();
        assertTrue(help.contains("file, directory, build-unit, chunk") && help.contains("attrs.language"), help);
    }

    @Test
    void kindsNeedsNoScanAndFindDoes() throws IOException {
        var fresh = new ScanWorkspace(Files.createDirectories(dir.resolve("fresh")));
        Files.createDirectories(fresh.root.resolve(".agent-tools"));

        assertEquals(6L, fresh.ok("kinds").get("total"));
        assertEquals(3, fresh.at("find").exit());
        assertEquals(0, fresh.at("kinds", "--format", "md").exit());
    }

    @Test
    void aBrokenDeclarationRefusesEveryCommand() throws IOException {
        ws.file(".agent-tools/extractors/bad.json", "{}");

        for (var command : List.of(List.of("find"), List.of("kinds"), List.of("status"), List.of("summary"),
                List.of("prune", "--keep", "1"), List.of("ingest", "--extractor", "bad", "--file", "-"))) {
            assertTrue(usage(command.toArray(String[]::new)).contains(".agent-tools/extractors/bad.json"));
        }
    }

    /** The Set's script is a real second process, as an installed launcher starts it. */
    @Test
    void aSetGeneratedFromFindFeedsALoop() throws IOException {
        assumeTrue(bash(), "bash is needed for command generators");
        var find = "unset AGENT_TOOLS_WORKSPACE AGENT_TOOLS_ARGS_FILE; '" + Path.of(System.getProperty("java.home"),
                "bin", "java") + "' -Dstdout.encoding=UTF-8 -cp '" + System.getProperty("java.class.path") + "' "
                + Launcher.class.getName() + " at-source-inventory find --kind build-unit --format jsonl";
        var json = new GsonJsonCodec();
        var task = new CliHarness(new TaskModule(), ws.root, dir.resolve("home"));
        task.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        ok(task, "create", "--body", json.write(Map.of("type", "set", "title", "Units", "format", "jsonl",
                "generator", Map.of("command", find))));
        ok(task, "create", "--body", json.write(Map.of("type", "loop", "title", "Analyse",
                "for-each", Map.of("set", "S-0001", "as", "unit"),
                "do", List.of(Map.of("title", "Unit", "role", "analyst",
                        "display", "{{ .unit.name }} {{ .unit.path }} {{ index .unit.attrs \"build-system\" }}")))));

        ok(task, "next");

        var tasks = ((List<?>) ok(task, "list").get("groups")).stream().map(g -> (Map<?, ?>) g)
                .flatMap(g -> ((List<?>) g.get("tasks")).stream()).map(t -> (Map<?, ?>) t)
                .filter(t -> "task".equals(t.get("type"))).map(t -> t.get("display")).toList();
        assertEquals(List.of("app legacy/pom.xml maven", "web legacy/web/package.json npm"), tasks);
    }

    private static Map<String, Object> ok(CliHarness cli, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private static boolean bash() {
        try {
            return new ProcessBuilder("bash", "-c", "true").start().waitFor() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
