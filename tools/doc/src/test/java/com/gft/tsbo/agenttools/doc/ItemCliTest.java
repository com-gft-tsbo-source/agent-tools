package com.gft.tsbo.agenttools.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code at-doc item add} and {@code item replace} end to end on a Workspace type with a list field of its own,
 * {@code memo} with {@code actions}.
 */
class ItemCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness doc;
    private Path memo;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools/types"));
        Files.writeString(ws.resolve(".agent-tools/types/memo.schema.json"), """
                {"x-prefix": "MEMO", "properties": {
                  "actions": {"type": "array", "items": {"type": "object", "additionalProperties": false,
                    "properties": {"text": {"type": "string"}}, "required": ["text"]}},
                  "labels": {"type": "array", "items": {"type": "string"}},
                  "owner": {"type": "string"}}}""");
        FakeTaskModule.reset();
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        doc.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
        memo = ws.resolve((String) ok("create", "--type", "memo", "--title", "Memo").jsonObject().get("path"));
    }

    private CliHarness.Run ok(String... args) {
        var run = doc.run("at-doc", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private CliHarness.Run refused(int exit, String... args) throws IOException {
        var before = Files.readString(memo);
        var run = doc.run("at-doc", args);
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        assertEquals(before, Files.readString(memo), "nothing was written");
        return run;
    }

    private String detail(CliHarness.Run run) {
        return String.valueOf(run.problem().get("detail"));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> frontmatter() {
        return (Map<String, Object>) ok("show", "MEMO-0001").jsonObject().get("frontmatter");
    }

    @Test
    void addAppendsAndPrintsTheNumber() {
        var first = ok("item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"parser\"}", "--revision", "1").jsonObject();
        var second = ok("item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"lexer\"}", "--revision", "2").jsonObject();

        assertEquals(1L, first.get("number"));
        assertEquals(2L, second.get("number"));
        assertEquals("actions", second.get("field"));
        assertEquals(3L, second.get("revision"));
        assertEquals("Memo", second.get("title"));
        assertEquals(List.of(Map.of("text", "parser"), Map.of("text", "lexer")), frontmatter().get("actions"));
    }

    @Test
    void replaceKeepsTheNumber() {
        ok("item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"parser\"}", "--revision", "1");
        ok("item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"lexer\"}", "--revision", "2");

        var result = ok("item", "replace", "MEMO-0001", "actions", "1", "--body", "{\"text\": \"scanner\"}", "--revision", "3")
                .jsonObject();

        assertEquals(1L, result.get("number"));
        assertEquals(List.of(Map.of("text", "scanner"), Map.of("text", "lexer")), frontmatter().get("actions"));
    }

    @Test
    void aPendingHandEditIsFoldedIn() throws IOException {
        Files.writeString(memo, Files.readString(memo).replace("type: memo\n", "type: memo\nowner: Ann\n"));

        ok("item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"parser\"}", "--revision", "1");

        assertEquals("Ann", frontmatter().get("owner"));
        assertEquals(List.of(Map.of("text", "parser")), frontmatter().get("actions"));
    }

    @Test
    void aNumberOutOfRangeIsRefused() throws IOException {
        var run = refused(5, "item", "replace", "MEMO-0001", "actions", "1", "--body", "{\"text\": \"x\"}", "--revision", "1");
        assertTrue(detail(run).contains("MEMO-0001's actions has no items, not 1"), detail(run));
        ok("item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"parser\"}", "--revision", "1");
        memo = ws.resolve((String) ok("show", "MEMO-0001").jsonObject().get("path"));
        run = refused(5, "item", "replace", "MEMO-0001", "actions", "2", "--body", "{\"text\": \"x\"}", "--revision", "2");
        assertTrue(detail(run).contains("has the items 1 to 1, not 2"), detail(run));
    }

    @Test
    void aFieldThatIsNoListOfTheTypesOwnIsRefused() throws IOException {
        for (var field : List.of("refs", "owner", "labels", "nope")) {
            var run = refused(5, "item", "add", "MEMO-0001", field, "--body", "{\"text\": \"x\"}", "--revision", "1");
            assertTrue(detail(run).contains("'" + field + "' is not a list of objects of type 'memo'; it has [actions]"),
                    detail(run));
        }
    }

    @Test
    void anItemBreakingTheSchemaIsRefused() throws IOException {
        var run = refused(5, "item", "add", "MEMO-0001", "actions", "--body", "{\"text\": 1}", "--revision", "1");
        assertTrue(detail(run).contains("frontmatter.actions[0].text must be a string, not 1"), detail(run));
    }

    @Test
    void aStaleRevisionIsAConflict() throws IOException {
        refused(4, "item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"x\"}", "--revision", "7");
    }

    @Test
    void aFrozenDocumentIsRefused() throws IOException {
        ok("submit", "MEMO-0001", "--revision", "1");

        var run = refused(5, "item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"x\"}", "--revision", "2");

        assertTrue(detail(run).contains("MEMO-0001 is review; only a draft is changed"), detail(run));
    }

    @Test
    void markdownIsATableOfTheWrite() {
        var add = ok("item", "add", "MEMO-0001", "actions", "--body", "{\"text\": \"parser\"}", "--revision", "1", "--format", "md")
                .stdout();
        assertTrue(add.contains("| number   | 1 "), add);
        assertTrue(add.contains("| field    | actions "), add);

        var replace = ok("item", "replace", "MEMO-0001", "actions", "1", "--body", "{\"text\": \"lexer\"}", "--revision", "2",
                "--format", "md").stdout();
        assertTrue(replace.contains("| number   | 1 "), replace);
        assertTrue(replace.contains("| revision | 3 "), replace);
    }
}
