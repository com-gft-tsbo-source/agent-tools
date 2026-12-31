package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.facts.adapter.cli.FactsModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** A scratch Workspace whose sources a test writes and scans, and the Facts of its current Scan. */
final class ScanWorkspace {

    final Path root;
    final CliHarness cli;

    ScanWorkspace(Path dir) throws IOException {
        this(dir, new FactsModule());
    }

    /** @param module e.g. one that ships other Extractors */
    ScanWorkspace(Path dir, FactsModule module) throws IOException {
        root = Files.createDirectories(dir.resolve("ws")).toRealPath();
        Files.createDirectories(root.resolve(".agent-tools"));
        cli = new CliHarness(module, root, dir.resolve("home"));
    }

    ScanWorkspace file(String path, String text) throws IOException {
        Files.createDirectories(root.resolve(path).getParent());
        Files.writeString(root.resolve(path), text);
        return this;
    }

    ScanWorkspace config(String yaml) throws IOException {
        return file(".agent-tools/config.yaml", yaml);
    }

    CliHarness.Run run(String... args) {
        var all = new ArrayList<>(List.of("scan"));
        all.addAll(List.of(args));
        return at(all.toArray(String[]::new));
    }

    /** Any command, {@link #run} being {@code scan}. */
    CliHarness.Run at(String... args) {
        return cli.run("at-source-inventory", args);
    }

    CliHarness.Run at(Instant now, String... args) {
        cli.at(now);
        return at(args);
    }

    Map<String, Object> ok(String... args) {
        var run = at(args);
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.jsonObject();
    }

    /** {@code ingest} of these lines from stdin. */
    CliHarness.Run ingest(String extractor, String... lines) {
        cli.stdin(String.join("\n", lines));
        return at("ingest", "--extractor", extractor, "--file", "-");
    }

    Map<String, Object> scan(String... args) {
        var run = run(args);
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.jsonObject();
    }

    String refused(int exit, String... args) {
        var run = run(args);
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        return String.valueOf(run.problem().get("detail"));
    }

    Path current() throws IOException {
        return root.resolve("facts/scans").resolve(Files.readString(root.resolve("facts/current")).strip());
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> manifest() throws IOException {
        return (Map<String, Object>) new GsonJsonCodec().parse(Files.readString(current().resolve("manifest.json")));
    }

    List<Map<String, Object>> entities() throws IOException {
        return lines("entities.jsonl");
    }

    Map<String, Object> entity(String id) throws IOException {
        return entities().stream().filter(e -> e.get("id").equals(id)).findFirst().orElseThrow(
                () -> new AssertionError("no entity " + id));
    }

    List<String> ids(String kind) throws IOException {
        return entities().stream().filter(e -> e.get("kind").equals(kind)).map(e -> String.valueOf(e.get("id")))
                .map(id -> id.substring(kind.length() + 1)).toList();
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> attrs(String id) throws IOException {
        return (Map<String, Object>) entity(id).get("attrs");
    }

    List<Map<String, Object>> relations() throws IOException {
        return lines("relations.jsonl");
    }

    /** What an entity contains, by id. */
    List<String> contained(String from) throws IOException {
        return relations().stream().filter(r -> r.get("kind").equals("contains") && r.get("from").equals(from))
                .map(r -> String.valueOf(r.get("to"))).toList();
    }

    /** Every depends-on as {@code <from> -<via>-> <to> @<line>}, without {@code build-unit:} and legacy/. */
    String dependencies() throws IOException {
        return relations().stream().filter(r -> r.get("kind").equals("depends-on"))
                .map(r -> r.get("from") + " -" + ((Map<?, ?>) r.get("attrs")).get("via") + "-> " + r.get("to") + " @"
                        + r.get("lines"))
                .map(s -> s.replace("build-unit:legacy/", "")).collect(Collectors.joining("\n"));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> lines(String file) throws IOException {
        return Files.readAllLines(current().resolve(file)).stream()
                .map(l -> (Map<String, Object>) new GsonJsonCodec().parse(l)).toList();
    }
}
