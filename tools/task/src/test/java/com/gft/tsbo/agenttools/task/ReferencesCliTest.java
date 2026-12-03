package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Refs across stores from the Task List's side (Detailing references across stores): {@code at-task resolve}, and
 * {@code at-doc} resolving its refs to Tasks through it, also while {@code at-task} is already in the chain of calls.
 */
class ReferencesCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;
    private CliHarness doc;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
    }

    private Map<String, Object> ok(CliHarness harness, String executable, String... args) {
        var run = harness.run(executable, "at-task".equals(executable) ? WithoutPreflight.args(args) : args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    @Test
    void resolveAnswersFromTheTaskListInTheOrderGiven() {
        var task = ok(cli, "at-task", "create", "--title", "Parse");
        var id = (String) task.get("id");

        var results = (List<?>) ok(cli, "at-task", "resolve", "T-0001", "T-0009", "SPEC-0001", id, "G-0000")
                .get("results");

        assertEquals(List.of(
                Map.of("ref", "T-0001", "id", id, "handle", "T-0001", "type", "task", "title", "Parse",
                        "status", "open", "revision", 1L),
                Map.of("ref", "T-0009", "missing", true),
                Map.of("ref", "SPEC-0001", "missing", true),
                Map.of("ref", id, "id", id, "handle", "T-0001", "type", "task", "title", "Parse", "status", "open",
                        "revision", 1L)),
                results.subList(0, 4));
        var group = (Map<?, ?>) results.get(4);
        assertEquals(List.of("G-0000", "group", "Default"), List.of(group.get("handle"), group.get("type"),
                group.get("title")));
    }

    @Test
    void resolveReadsAsATableInMarkdown() {
        ok(cli, "at-task", "create", "--title", "Parse");

        var md = cli.run("at-task", "resolve", "T-0001", "T-0009", "--format", "md").stdout();

        assertTrue(md.startsWith("| ref    | id "), md);
        assertTrue(md.contains("| T-0001 | T-"), md);
        assertTrue(md.lines().findFirst().orElseThrow().endsWith("| missing |"), md);
    }

    @Test
    @SuppressWarnings("unchecked")
    void atDocWritesARefToATaskWithItsIdAndHandleAndRefusesAnUnknownOne() {
        var id = (String) ok(cli, "at-task", "create", "--title", "Parse").get("id");

        var analysis = (String) ok(doc, "at-doc", "create", "--type", "analysis", "--title", "Parser",
                "--ref", "derives-from=T-0001").get("handle");

        var fm = (Map<String, Object>) ok(doc, "at-doc", "show", analysis).get("frontmatter");
        assertEquals(List.of(Map.of("id", id, "rel", "derives-from", "handle", "T-0001")), fm.get("refs"));
        assertEquals(5, doc.run("at-doc", "create", "--type", "analysis", "--title", "Other",
                "--ref", "derives-from=T-0009").exit());
    }

    @Test
    void finishLintsItsFindingThroughAtDocWhichResolvesTheTaskThroughAtTask() throws IOException {
        ok(cli, "at-task", "create", "--body", "{\"title\": \"Summarise\", \"outputs\": [{\"type\": \"finding\", "
                + "\"kind\": \"note\"}]}");
        ok(cli, "at-task", "next", "--claim");
        doc.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:analyst");
        var finding = (String) ok(doc, "at-doc", "create", "--type", "finding", "--title", "Notes",
                "--ref", "derives-from=T-0001", "--field", "kind=note").get("handle");
        var path = ws.resolve((String) ok(doc, "at-doc", "show", finding).get("path"));
        Files.writeString(path, Files.readString(path).replace("    handle: T-0001\n",
                "    handle: T-0001\n  - id: T-0009\n    rel: depends-on\n"));

        var failed = cli.run("at-task", "finish", "T-0001");

        assertEquals(5, failed.exit(), failed.stderr());
        assertTrue(failed.problem().get("violations").toString()
                .contains("refs names T-0009, which is no Document in at-task's store."), failed.stderr());

        ok(cli, "at-task", "next", "--claim");
        Files.writeString(path, Files.readString(path).replace("  - id: T-0009\n    rel: depends-on\n", ""));
        assertEquals("done", ok(cli, "at-task", "finish", "T-0001").get("status"));
    }
}
