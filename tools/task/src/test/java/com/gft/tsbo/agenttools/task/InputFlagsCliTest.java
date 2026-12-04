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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * One input at a time (Adding one input with refine): {@code --input} and {@code --remove-input} on {@code update}
 * and {@code refine}, with a real doc store for the {@code id} inputs.
 */
class InputFlagsCliTest {

    private static final String TASK = "{\"title\": \"Build\", \"role\": \"coder\", \"inputs\": "
            + "[{\"name\": \"rules\", \"glob\": \"notes/*.md\"}, {\"glob\": \"src/*\"}]}";

    @TempDir
    Path dir;

    private CliHarness cli;
    private String analysis;

    @BeforeEach
    void setUp() throws IOException {
        var ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.createDirectories(ws.resolve("notes"));
        Files.createDirectories(ws.resolve("src"));
        Files.writeString(ws.resolve("notes/rules.md"), "# Rules\n");
        Files.writeString(ws.resolve("src/main.c"), "int main;\n");
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        var doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        for (var h : List.of(cli, doc)) {
            h.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        }
        var run = doc.run("at-doc", "create", "--type", "analysis", "--title", "Parser");
        assertEquals(0, run.exit(), run::stderr);
        analysis = (String) run.jsonObject().get("handle");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    private String refused(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.stderr();
    }

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    private static Object inputs(Map<String, Object> task) {
        return task.get("inputs");
    }

    private static final Map<String, Object> RULES = Map.of("name", "rules", "glob", "notes/*.md");
    private static final Map<String, Object> SOURCES = Map.of("glob", "src/*");

    /** The commands that take the flags, each on a Task in the state it needs. */
    abstract class Flags {

        /** T-0001 created from {@code TASK}, ready for {@link #change}; returns its revision. */
        abstract String prepare();

        abstract String command();

        Map<String, Object> change(String... flags) {
            var args = new java.util.ArrayList<>(List.of(command(), "T-0001", "--revision", prepare()));
            args.addAll(List.of(flags));
            return json(args.toArray(String[]::new));
        }

        String refusedChange(int exit, String... flags) {
            var args = new java.util.ArrayList<>(List.of(command(), "T-0001", "--revision", prepare()));
            args.addAll(List.of(flags));
            return refused(exit, args.toArray(String[]::new));
        }

        @Test
        void inputAddsAGlobInputAtTheEnd() {
            var task = change("--input", "specs=specs/**/*.md");
            assertEquals(List.of(RULES, SOURCES, Map.of("name", "specs", "glob", "specs/**/*.md")), inputs(task));
        }

        @Test
        void inputReplacesTheInputOfTheSameNameInPlace() {
            var task = change("--input", "rules=rules/*.md");
            assertEquals(List.of(Map.of("name", "rules", "glob", "rules/*.md"), SOURCES), inputs(task));
        }

        @Test
        void aValueWithoutGlobCharactersIsAnIdInputAsGiven() {
            var task = change("--input", "analysis=" + analysis);
            assertEquals(List.of(RULES, SOURCES, Map.of("name", "analysis", "id", analysis)), inputs(task));
        }

        @Test
        void aValueWithAQuestionMarkIsAGlob() {
            var task = change("--input", "one=a?.md");
            assertEquals(Map.of("name", "one", "glob", "a?.md"), ((List<?>) inputs(task)).get(2));
        }

        @Test
        void theValueIsSplitAtTheFirstEquals() {
            var task = change("--input", "odd=dir/a=b.md");
            assertEquals(Map.of("name", "odd", "glob", "dir/a=b.md"), ((List<?>) inputs(task)).get(2));
        }

        @Test
        void anIdValueNamingNoDocumentIsRefusedWithTheGlobForm() {
            var problem = refusedChange(5, "--input", "detailing=TICKET-0139");
            assertTrue(problem.contains("TICKET-0139") && problem.contains("roadmap/ticket/TICKET-NNNN-*.md"),
                    problem);
        }

        @Test
        void aMalformedInputIsAUsageError() {
            String rev = prepare();
            for (var input : List.of("rules", "=notes/*.md", "rules=")) {
                refused(2, command(), "T-0001", "--revision", rev, "--input", input);
            }
        }

        @Test
        void removeInputRemovesTheNamedInput() {
            var task = change("--remove-input", "rules");
            assertEquals(List.of(SOURCES), inputs(task));
        }

        @Test
        void removingAnUnknownNameIsRefused() {
            var problem = refusedChange(5, "--remove-input", "nothing");
            assertTrue(problem.contains("nothing"), problem);
        }

        @Test
        void anUnnamedInputIsNotRemovedByFlag() {
            refusedChange(5, "--remove-input", "input2");
        }

        @Test
        void theSameNameInBothFlagsIsAUsageError() {
            refusedChange(2, "--input", "rules=rules/*.md", "--remove-input", "rules");
        }

        @Test
        void theFlagsApplyAfterTheBody() {
            var task = change("--body", "{\"inputs\": [{\"name\": \"a\", \"glob\": \"a/*\"}, "
                    + "{\"name\": \"b\", \"glob\": \"b/*\"}]}", "--input", "c=c/*", "--remove-input", "a");
            assertEquals(List.of(Map.of("name", "b", "glob", "b/*"), Map.of("name", "c", "glob", "c/*")),
                    inputs(task));
        }

        @Test
        void removeInputChecksTheListAfterTheBody() {
            refusedChange(5, "--body", "{\"inputs\": [{\"name\": \"a\", \"glob\": \"a/*\"}]}",
                    "--remove-input", "rules");
        }

        @Test
        void theFlagsAreRepeatable() {
            var task = change("--input", "a=a/*", "--input", "b=b/*", "--remove-input", "rules");
            assertEquals(List.of(SOURCES, Map.of("name", "a", "glob", "a/*"), Map.of("name", "b", "glob", "b/*")),
                    inputs(task));
        }
    }

    @Nested
    class Update extends Flags {

        @Override
        String prepare() {
            ok("create", "--body", TASK);
            return "1";
        }

        @Override
        String command() {
            return "update";
        }

        @Test
        void anInputChangeSendsAnOpenTaskWithAPreflightToDraft() {
            ok("create", "--body", "{\"title\": \"Build\", \"role\": \"coder\", \"preflight\": {}}");
            ok("start", "T-0001", "--revision", "1");
            ok("finish", "T-0001");
            assertEquals("open", json("show", "T-0001").get("status"));

            var task = json("update", "T-0001", "--revision", revision("T-0001"), "--input", "specs=specs/*.md");
            assertEquals("draft", task.get("status"));
            assertEquals(List.of(Map.of("name", "specs", "glob", "specs/*.md")), inputs(task));
        }

        @Test
        void anInputChangeIsRefusedOnceTheTaskIsStarted() {
            ok("create", "--body", TASK);
            ok("start", "T-0001", "--revision", "1");
            refused(5, "update", "T-0001", "--revision", revision("T-0001"), "--input", "a=a/*");
        }

        @Test
        void theMarkdownOutputShowsTheNewInput() {
            ok("create", "--body", TASK);
            var md = ok("update", "T-0001", "--revision", "1", "--input", "analysis=" + analysis,
                    "--format", "md").stdout();
            assertTrue(md.contains("| analysis |") && md.contains(analysis), md);
        }

        @Test
        void theHelpNamesBothFlags() {
            var help = ok("update", "--help").stdout();
            assertTrue(help.contains("--input") && help.contains("--remove-input"), help);
        }
    }

    @Nested
    class Refine extends Flags {

        @Override
        String prepare() {
            ok("create", "--body", TASK.replace("\"role\": \"coder\"", "\"role\": \"coder\", \"preflight\": {}"));
            ok("start", "T-0001", "--revision", "1");
            cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
            return revision("T-0001");
        }

        @Override
        String command() {
            return "refine";
        }

        @Test
        void anInputThatIsAlreadyThereChangesNothing() {
            String rev = prepare();
            var task = json("refine", "T-0001", "--revision", rev, "--input", "rules=notes/*.md");
            assertEquals(Long.parseLong(rev), task.get("revision"));
        }

        @Test
        void anInputChangeIsRecordedAsARefineOfInputs() {
            var history = (List<?>) change("--input", "a=a/*").get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1))
                    .contains("agent:coder refine content {inputs} — refined"), history.toString());
        }

        @Test
        void theHelpNamesBothFlags() {
            var help = ok("refine", "--help").stdout();
            assertTrue(help.contains("--input") && help.contains("--remove-input"), help);
        }
    }
}
