package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CliTest {

    @TempDir
    Path dir;

    CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        cli = new CliHarness(new SampleModule(), Files.createDirectories(dir.resolve("cwd")), dir.resolve("home"));
    }

    private static Object at(Object tree, String... path) {
        for (var key : path) {
            tree = ((Map<?, ?>) tree).get(key);
        }
        return tree;
    }

    @Nested
    class Mapping {

        @Test
        void pathParametersArePositionalsAndQueryAndHeaderParametersAreFlags() {
            var run = cli.run("at-sample", "item", "add", "inbox", "--title", "Buy milk", "--revision", "7", "--dry-run");

            assertEquals(0, run.exit(), run.stderr());
            var echo = run.jsonObject();
            assertEquals("item.add", echo.get("operation"));
            assertEquals(Map.of("group", "inbox", "If-Match", 7L, "dryRun", true), echo.get("parameters"));
            assertEquals(Map.of("title", "Buy milk"), echo.get("body"));
        }

        @Test
        void nestedBodyFieldsAreDottedFlagsAndArraysRepeat() {
            var run = cli.run("at-sample", "item", "add", "inbox", "--title=T", "--tags", "a", "--tags", "b",
                    "--meta.owner.name", "Ada", "--weight", "1.5");

            assertEquals(0, run.exit(), run.stderr());
            var body = at(run.json(), "body");
            assertEquals(List.of("a", "b"), at(body, "tags"));
            assertEquals("Ada", at(body, "meta", "owner", "name"));
            assertEquals(1.5, at(body, "weight"));
        }

        @Test
        void mapFieldsTakeRepeatedKeyValueFlagsMergedIntoTheBody() {
            var run = cli.run("at-sample", "item", "add", "inbox", "--title", "T", "--body",
                    "{\"title\":\"T\",\"labels\":{\"kept\":\"yes\",\"colour\":\"red\"}}",
                    "--label", "colour=blue", "--label", "eq=a=b");
            var help = cli.run("at-sample", "item", "add", "--help");

            assertEquals(0, run.exit(), run.stderr());
            assertEquals(Map.of("kept", "yes", "colour", "blue", "eq", "a=b"), at(run.json(), "body", "labels"));
            assertTrue(help.stdout().contains("--label <key=value> ..."), help.stdout());
        }

        @Test
        void bodyFlagTakesJsonAndFlagsOverrideItsFields() {
            var run = cli.run("at-sample", "item", "add", "inbox",
                    "--body", "{\"title\":\"From JSON\",\"children\":[{\"title\":\"c\"}],\"meta\":{\"owner\":{\"name\":\"X\"}}}",
                    "--meta.owner.name", "Ada");

            assertEquals(0, run.exit(), run.stderr());
            var body = at(run.json(), "body");
            assertEquals("From JSON", at(body, "title"));
            assertEquals(List.of(Map.of("title", "c")), at(body, "children"));
            assertEquals("Ada", at(body, "meta", "owner", "name"));
        }

        @Test
        void bodyFromFileAndFromStdin() throws IOException {
            Files.writeString(cli.environment().workingDirectory().resolve("item.json"), "{\"title\":\"From file\"}");

            var fromFile = cli.run("at-sample", "item", "add", "inbox", "--body", "@item.json");
            var fromStdin = cli.stdin("{\"title\":\"From stdin\"}").run("at-sample", "item", "add", "inbox", "--body", "-");

            assertEquals("From file", at(fromFile.json(), "body", "title"), fromFile.stderr());
            assertEquals("From stdin", at(fromStdin.json(), "body", "title"), fromStdin.stderr());
        }

        @Test
        void negatedBooleanAndSchemaDefault() {
            var run = cli.run("at-sample", "item", "add", "inbox", "--title", "T", "--no-dry-run");
            var list = cli.run("at-sample", "item", "list", "--status", "open", "--status", "done");

            assertEquals(false, at(run.json(), "parameters", "dryRun"));
            assertEquals(Map.of("limit", 10L, "status", List.of("open", "done")), at(list.json(), "parameters"));
        }

        @Test
        void positionalsAfterThePathParametersFillTheRestParameter() {
            var some = cli.run("at-sample", "item", "check", "inbox", "a", "b");
            var none = cli.run("at-sample", "item", "check", "inbox");
            var flag = cli.run("at-sample", "item", "check", "inbox", "--names", "a");

            assertEquals(Map.of("group", "inbox", "names", List.of("a", "b")), at(some.json(), "parameters"),
                    some.stderr());
            assertEquals(Map.of("group", "inbox"), at(none.json(), "parameters"), none.stderr());
            assertEquals(2, flag.exit(), "the rest parameter is no flag");
        }

        @Test
        void globalFlagsMayStandAnywhere() {
            var run = cli.run("at-sample", "--format", "text", "item", "list", "-q", "--limit", "3");

            assertEquals(0, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("limit: 3"), run.stdout());
        }
    }

    @Nested
    class UsageErrors {

        private void assertUsage(CliHarness.Run run, String detailPart) {
            assertAll(
                    () -> assertEquals(2, run.exit()),
                    () -> assertEquals("", run.stdout()),
                    () -> assertEquals("urn:agent-tools:problem:usage", run.problem().get("type")),
                    () -> assertEquals(400L, run.problem().get("status")),
                    () -> assertEquals(2L, run.problem().get("exit")),
                    () -> assertTrue(String.valueOf(run.problem().get("detail")).contains(detailPart),
                            () -> run.problem().get("detail").toString()));
        }

        @Test
        void unknownFlag() {
            assertUsage(cli.run("at-sample", "item", "list", "--colour", "red"), "unknown flag '--colour'");
        }

        @Test
        void missingRequiredBodyField() {
            assertUsage(cli.run("at-sample", "item", "add", "inbox"), "missing required flag '--title'");
            assertUsage(cli.run("at-sample", "item", "add", "inbox", "--title", "T", "--label", "nokey"),
                    "--label expects key=value");
        }

        @Test
        void missingAndExtraPositionals() {
            assertUsage(cli.run("at-sample", "item", "add", "--title", "T"), "missing argument <group>");
            assertUsage(cli.run("at-sample", "item", "add", "a", "b", "--title", "T"), "unexpected argument 'b'");
            assertUsage(cli.run("at-sample", "verify"), "missing argument <files>...");
        }

        @Test
        void wrongTypesAndEnumValues() {
            assertUsage(cli.run("at-sample", "item", "list", "--limit", "ten"), "expects an integer");
            assertUsage(cli.run("at-sample", "item", "list", "--status", "lost"), "must be one of [open, done]");
            assertUsage(cli.run("at-sample", "item", "add", "g", "--body", "{oops"), "--body is not valid JSON");
        }

        @Test
        void theBodyIsValidatedAgainstItsSchemaAtAnyDepth() {
            assertUsage(cli.run("at-sample", "item", "add", "g", "--body", "{\"title\":5}"),
                    "body.title must be a string, not 5.");
            assertUsage(cli.run("at-sample", "item", "add", "g", "--body", "{\"title\":\"t\",\"children\":[{\"title\":true}]}"),
                    "body.children[0].title must be a string");
            assertUsage(cli.run("at-sample", "item", "add", "g", "--body", "[1]"), "body must be an object, not an array.");
            assertUsage(cli.run("at-sample", "item", "add", "g", "--body", "[1]", "--title", "t"),
                    "body flags need --body to be a JSON object");
        }

        @Test
        void flagGivenTwice() {
            assertUsage(cli.run("at-sample", "item", "list", "--limit", "1", "--limit", "2"), "more than once");
        }

        @Test
        void commandErrors() {
            assertUsage(cli.run("at-sample"), "Missing command");
            assertUsage(cli.run("at-sample", "itme"), "Unknown command 'itme'");
            assertUsage(cli.run("at-sample", "item"), "is a command group: item add, item list");
            assertUsage(cli.run("at-sample", "purge"), "Unknown command 'purge'");
        }

        @Test
        void badFormat() {
            assertUsage(cli.run("at-sample", "item", "list", "--format", "xml"), "--format must be json, jsonl, text or md");
        }
    }

    @Nested
    class Executables {

        @Test
        void eachExecutableExposesOnlyItsTaggedOperations() {
            var admin = cli.run("at-sample-admin", "--help");

            assertEquals(0, admin.exit());
            assertTrue(admin.stdout().contains("item list"));
            assertTrue(admin.stdout().contains("purge"));
            assertTrue(!admin.stdout().contains("item add"), admin.stdout());
        }

        @Test
        void unknownExecutableIsAnInternalError() {
            var run = cli.run("at-nothing", "--help");

            assertEquals(1, run.exit());
            assertTrue(run.problem().get("detail").toString().contains("at-nothing"));
        }
    }

    @Nested
    class HelpAndVersion {

        @Test
        void operationHelpListsArgumentsFlagsAndBody() {
            var run = cli.run("at-sample", "item", "add", "--help");

            assertEquals(0, run.exit());
            assertAll(
                    () -> assertTrue(run.stdout().startsWith("Usage: at-sample item add <group> [flags]")),
                    () -> assertTrue(run.stdout().contains("--revision <integer>")),
                    () -> assertTrue(run.stdout().contains("--dry-run, --no-dry-run")),
                    () -> assertTrue(run.stdout().contains("--meta.owner.name <string>")),
                    () -> assertTrue(run.stdout().contains("--tags <string> ...")),
                    () -> assertTrue(run.stdout().matches("(?s).*--title <string> +The item title\\. Required\\..*"), run.stdout()),
                    () -> assertTrue(run.stdout().contains("--body <json>|@<file>|-")),
                    () -> assertTrue(!run.stdout().contains("--children"), "arrays of objects only via --body"));
        }

        @Test
        void operationHelpListsEnumValuesAndTheValuesTheToolSupplies() {
            var run = cli.run("at-sample", "item", "list", "--help");

            assertEquals(0, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("--status <open|done> ..."), run.stdout());
            assertTrue(run.stdout().contains("--shade <shade>"), run.stdout());
            assertTrue(run.stdout().contains("Values of --shade:\n  red\n  blue\n"), run.stdout());
        }

        @Test
        void operationHelpShowsTheRestParameterAsArguments() {
            var optional = cli.run("at-sample", "item", "check", "--help");
            var required = cli.run("at-sample", "verify", "--help");

            assertTrue(optional.stdout().startsWith("Usage: at-sample item check <group> [<names>...] [flags]"),
                    optional.stdout());
            assertTrue(optional.stdout().matches("(?s).*\\[<names>\\.\\.\\.] +The items to check; all without one\\..*"),
                    optional.stdout());
            assertTrue(!optional.stdout().contains("--names"), optional.stdout());
            assertTrue(required.stdout().startsWith("Usage: at-sample verify <files>... [flags]"), required.stdout());
        }

        @Test
        void groupHelp() {
            var run = cli.run("at-sample", "item", "--help");

            assertEquals(0, run.exit());
            assertTrue(run.stdout().contains("Usage: at-sample item <command>"));
            assertTrue(run.stdout().contains("item add"));
        }

        @Test
        void versionInEachFormat() {
            var json = cli.run("at-sample", "--version");
            var text = cli.run("at-sample", "--version", "--format", "text");
            var md = cli.run("at-sample", "--version", "--format", "md");

            assertEquals(Map.of("executable", "at-sample", "tool", "sample", "version", "dev", "contract", "2.3.4"), json.json());
            assertTrue(text.stdout().contains("contract: 2.3.4"), text.stdout());
            assertTrue(md.stdout().contains("| contract   | 2.3.4     |"), md.stdout());
        }
    }

    @Nested
    class Formats {

        @Test
        void xCliTextPrintsOneFieldRawInTextAndMarkdown() {
            assertEquals("Line one.\nLine two.\n", cli.run("at-sample", "note", "--format", "text").stdout());
            assertEquals("Line one.\nLine two.\n", cli.run("at-sample", "note", "--format", "md").stdout());
            assertEquals(4L, cli.run("at-sample", "note").jsonObject().get("words"));
        }

        @Test
        void xCliFenceWrapsTheRawFieldInACodeBlockInMarkdownOnly() {
            assertEquals("```mermaid\nflowchart LR\n  a --> b\n```\n",
                    cli.run("at-sample", "sketch", "--format", "md").stdout());
            assertEquals("flowchart LR\n  a --> b\n", cli.run("at-sample", "sketch", "--format", "text").stdout());
            assertEquals("flowchart LR\n  a --> b", cli.run("at-sample", "sketch").jsonObject().get("diagram"));
        }

        @Test
        void anOperationThatDoesNotStreamMayStopInsteadOfAnswering() {
            var run = cli.run("at-sample", "note", "--busy");

            assertEquals(14, run.exit(), run.stderr());
            assertEquals(List.of(Map.of("ts", "2026-11-10T09:00:00.000000000Z", "event", "stopped", "reason", "busy",
                    "data", Map.of("running", "T-0001"))), run.events());
        }

        @Test
        void aReportWithErrorsIsTheResponseInTheRequestedFormatWithItsExitCode() {
            var json = cli.run("at-sample", "verify", "bad.txt", "good.txt");
            var md = cli.run("at-sample", "verify", "bad.txt", "--format", "md");

            assertEquals(5, json.exit(), json.stderr());
            assertEquals(Map.of("errors", 1L, "issues", List.of(Map.of("file", "bad.txt"))), json.jsonObject());
            assertEquals("", json.stderr());
            assertEquals(5, md.exit(), md.stderr());
            assertEquals("| field  | value |\n| ------ | ----- |\n| errors | 1     |\n\n## issues\n\n| file    |\n"
                    + "| ------- |\n| bad.txt |\n\n", md.stdout());
            assertEquals("", md.stderr());
        }

        @Test
        void aReportWithoutErrorsExitsZero() {
            var run = cli.run("at-sample", "verify", "good.txt");

            assertEquals(0, run.exit(), run.stderr());
            assertEquals(0L, run.jsonObject().get("errors"));
        }

        @Test
        void markdownRendersListsOfFlatObjectsAsTables() {
            var renderer = new Renderer(new com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec());

            var table = renderer.render(List.of(Map.of("id", "T-1"), Map.of("id", "T-2")), OutputFormat.MD);

            assertEquals("| id  |\n| --- |\n| T-1 |\n| T-2 |\n", table);
        }

        @Test
        void textRendersNestedTrees() {
            var run = cli.run("at-sample", "item", "add", "g", "--title", "T", "--meta.owner.name", "Ada", "--format", "text");

            assertTrue(run.stdout().contains("body:\n  title: T\n  meta:\n    owner:\n      name: Ada\n"), run.stdout());
        }
    }

    @Nested
    class Streaming {

        @Test
        void eventsThenStoppedWithTheReasonsExitCode() {
            var expected = Map.of("waiting-for-human", 10, "done", 11, "iteration-limit", 12, "budget-limit", 13);
            expected.forEach((reason, exit) -> {
                var run = cli.run("at-sample", "run", "--until", reason);

                assertEquals(exit, run.exit(), reason);
                var events = run.events();
                assertEquals(2, events.size());
                assertEquals(Map.of("ts", "2026-11-10T09:00:00.000000000Z", "event", "started", "data", Map.of("step", 1L)), events.get(0));
                assertEquals("stopped", events.get(1).get("event"));
                assertEquals(reason, events.get(1).get("reason"));
            });
        }

        @Test
        void aFailureStillEndsWithAStoppedEvent() {
            var conflict = cli.run("at-sample", "run", "--until", "conflict");
            var crash = cli.run("at-sample", "run", "--until", "crash");

            assertEquals(4, conflict.exit());
            assertEquals("conflict", conflict.events().get(1).get("reason"));
            assertEquals("urn:agent-tools:problem:conflict", conflict.problem().get("type"));
            assertEquals(1, crash.exit());
            assertEquals("internal", crash.events().get(1).get("reason"));
            assertTrue(crash.problem().get("detail").toString().contains("boom"));
        }

        @Test
        void textFormatWritesOneLinePerEvent() {
            var run = cli.run("at-sample", "run", "--until", "done", "--format", "text");

            assertEquals("2026-11-10T09:00:00.000000000Z started step=1\n2026-11-10T09:00:00.000000000Z stopped done\n", run.stdout());
        }
    }

    /** Runs a streaming operation once its JVM is ending, as after a Ctrl-C that came early. */
    public static final class StreamAtTheEnd {
        public static void main(String[] args) {
            var dir = Path.of(args[0]);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                var run = new CliHarness(new SampleModule(), dir, dir).run("at-sample", "run", "--until", "done");
                System.out.print(run.exit() + " " + run.stderr() + run.stdout());
                System.out.flush();
            }));
        }
    }

    @Test
    void aStreamThatBeginsWhenTheJvmIsEndingIsInterrupted() throws Exception {
        var out = dir.resolve("out");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                System.getProperty("java.class.path"), StreamAtTheEnd.class.getName(), dir.toString())
                .redirectErrorStream(true).redirectOutput(out.toFile()).start();

        assertTrue(process.waitFor(60, TimeUnit.SECONDS));

        assertEquals("130 {\"ts\":\"2026-11-10T09:00:00.000000000Z\",\"event\":\"stopped\",\"reason\":\"interrupted\"",
                Files.readString(out).split(",\"data\"")[0].strip());
    }

    @Nested
    class WorkspaceAndConfig {

        @Test
        void operationNeedingAWorkspaceFailsWithUsageWithoutOne() {
            var run = cli.run("at-sample-admin", "purge");

            assertEquals(2, run.exit());
            assertTrue(run.problem().get("detail").toString().startsWith("No Workspace found"));
        }

        @Test
        void workspaceConfigAndLogFile() throws IOException {
            var ws = Files.createDirectories(dir.resolve("ws"));
            Files.createDirectories(ws.resolve(".agent-tools"));
            Files.writeString(ws.resolve(".agent-tools/config.yaml"), "sample:\n  colour: green\n");
            cli.environment().cd(Files.createDirectories(ws.resolve("deep/down")));

            var run = cli.run("at-sample-admin", "purge", "-v");

            assertEquals(0, run.exit(), run.stderr());
            assertEquals(Map.of("colour", "green", "workspace", ws.toAbsolutePath().normalize().toString()), run.json());
            var log = Files.readString(ws.resolve(".agent-tools/logs/sample.log"));
            assertTrue(log.contains("Running purge"), log);
            assertTrue(log.lines().allMatch(line -> line.matches("\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d:\\d\\d\\.\\d{9}Z .*")),
                    "every log line starts with a fixed-width timestamp: " + log);
            assertTrue(run.stderr().contains("Running purge"), "-v echoes the log to stderr");
        }

        @Test
        void quietLeavesOnlyTheErrorObject() throws IOException {
            var ws = Files.createDirectories(dir.resolve("ws/.agent-tools")).getParent();
            cli.environment().cd(ws);

            var run = cli.run("at-sample", "item", "list", "--limit", "x", "-q");

            assertEquals(1, run.stderr().strip().lines().count(), run.stderr());
        }

        @Test
        void userConfigSetsThePersonalDefaultFormat() throws IOException {
            Files.createDirectories(dir.resolve("home/.agent-tools"));
            Files.writeString(dir.resolve("home/.agent-tools/config.yaml"), "common:\n  format: text\n");

            var run = cli.run("at-sample", "item", "list");
            var json = cli.run("at-sample", "item", "list", "--format", "json");

            assertTrue(run.stdout().startsWith("operation: item.list"), run.stdout());
            assertEquals("item.list", json.jsonObject().get("operation"));
        }
    }

    @Nested
    class ObjectFormats {

        @Test
        void fieldsPrintsAMarkdownTableOfTheChosenFields() {
            var run = cli.run("at-sample", "item", "find", "--format", "fields:handle,labels,notes,owner.name,path");

            assertEquals(0, run.exit(), run.stderr());
            assertEquals("""
                    | handle | labels | notes                  | owner.name | path         |
                    | ------ | ------ | ---------------------- | ---------- | ------------ |
                    | I-1    | a, b   | Line one.<br>Line two. | Ada        | items/I-1.md |
                    | I-2    |        |                        |            | items/I-2.md |
                    """, run.stdout());
        }

        @Test
        void fieldsRefusesAnUnknownOrAnObjectField() {
            var unknown = cli.run("at-sample", "item", "find", "--format", "fields:handle,titel");
            var object = cli.run("at-sample", "item", "find", "--format=fields:owner");
            var empty = cli.run("at-sample", "item", "find", "--format", "fields:");

            assertEquals(2, unknown.exit(), unknown.stderr());
            assertTrue(unknown.stderr().contains("titel"), unknown.stderr());
            assertEquals(2, object.exit(), object.stderr());
            assertTrue(object.stderr().contains("dot path"), object.stderr());
            assertEquals(2, empty.exit(), empty.stderr());
            assertEquals("", unknown.stdout());
        }

        @Test
        void printRendersTheTemplateOncePerObject() {
            var run = cli.run("at-sample", "item", "find", "--format", "print:{{.handle}}={{.title}} {{index . \"lease-until\"}}");

            assertEquals(0, run.exit(), run.stderr());
            assertEquals("I-1=First 2026-11-10T10:00:00Z\nI-2=Second <no value>\n", run.stdout());
        }

        @Test
        void printAddsNoNewlineToARenderingEndingInOneAndPrintsNothingForAnEmptyOne() {
            var run = cli.run("at-sample", "item", "find", "--format", "print:{{if .labels}}{{.handle}}\n{{end}}");

            assertEquals(0, run.exit(), run.stderr());
            assertEquals("I-1\n", run.stdout());
        }

        @Test
        void printReadsTheTemplateFromAFileOrStdin() throws IOException {
            Files.writeString(dir.resolve("cwd/item.tmpl"), "{{.handle}}: {{.path}}");

            var file = cli.run("at-sample", "item", "find", "--format", "print:@item.tmpl");
            var stdin = cli.stdin("{{.title}}").run("at-sample", "item", "find", "--format", "print:-");
            var missing = cli.run("at-sample", "item", "find", "--format", "print:@nope.tmpl");

            assertEquals("I-1: items/I-1.md\nI-2: items/I-2.md\n", file.stdout(), file.stderr());
            assertEquals("First\nSecond\n", stdin.stdout(), stdin.stderr());
            assertEquals(2, missing.exit(), missing.stderr());
        }

        @Test
        void aParseErrorIsAUsageErrorNamingThePosition() {
            var run = cli.run("at-sample", "item", "find", "--format", "print:{{.handle}");

            assertEquals(2, run.exit(), run.stderr());
            assertTrue(run.problem().get("detail").toString().contains("print:1"), run.stderr());
            assertEquals("", run.stdout());
        }

        @Test
        void anExecutionErrorNamesTheObjectAfterTheRenderingsAlreadyPrinted() {
            var run = cli.run("at-sample", "item", "find", "--format",
                    "print:{{if eq .handle \"I-2\"}}{{.titel}}{{end}}{{.handle}}");

            assertEquals(2, run.exit(), run.stderr());
            assertEquals("I-1\n", run.stdout());
            assertTrue(run.problem().get("detail").toString().contains("I-2"), run.stderr());
        }

        @Test
        void otherFormatsShowTheBodyAsBefore() {
            var run = cli.run("at-sample", "item", "find");

            assertEquals(Map.of("items", List.of(Map.of("handle", "I-1"), Map.of("handle", "I-2"))), run.json());
        }

        @Test
        void aStopPrintsNothingAndKeepsItsExitCode() {
            var run = cli.run("at-sample", "item", "find", "--none", "--format", "fields:handle");

            assertEquals(14, run.exit(), run.stderr());
            assertEquals("", run.stdout());
        }

        @Test
        void aCommandWithoutObjectsRefusesThem() {
            var run = cli.run("at-sample", "item", "list", "--format", "fields:handle");

            assertEquals(2, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("fields:"), run.stderr());
        }

        @Test
        void theConfigurationCannotSetThem() throws IOException {
            Files.createDirectories(dir.resolve("home/.agent-tools"));
            Files.writeString(dir.resolve("home/.agent-tools/config.yaml"), "common:\n  format: fields:handle\n");

            var run = cli.run("at-sample", "item", "find");

            assertEquals(2, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("command line"), run.stderr());
        }

        @Test
        void onlyTheHelpOfACommandWithObjectsNamesThem() {
            var find = cli.run("at-sample", "item", "find", "--help");
            var list = cli.run("at-sample", "item", "list", "--help");

            assertTrue(find.stdout().contains("--format fields:"), find.stdout());
            assertTrue(find.stdout().contains("print:"), find.stdout());
            assertTrue(!list.stdout().contains("fields:"), list.stdout());
        }
    }
}
