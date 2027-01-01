package com.gft.tsbo.agenttools.workspace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.workspace.adapter.cli.WorkspaceModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** {@code at-workspace init} end to end on a scratch directory (What at-workspace init seeds). */
class InitCliTest {

    @TempDir
    Path dir;

    private ScratchWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScratchWorkspace(dir);
    }

    private static List<Object> handles(Map<String, Object> result) {
        return ((List<?>) result.get("created")).stream().<Object>map(c -> ((Map<?, ?>) c).get("handle")).toList();
    }

    private Map<?, ?> frontmatter(String ticket) {
        return (Map<?, ?>) ws.atRoadmap("ticket", "show", ticket).get("frontmatter");
    }

    private static List<String> refs(Map<?, ?> frontmatter) {
        return ((List<?>) frontmatter.get("refs")).stream().map(r -> (Map<?, ?>) r)
                .map(r -> r.get("rel") + "=" + r.get("handle")).toList();
    }

    private void assertRefused(int exit, String detail, String... args) {
        var before = ws.content();
        var run = ws.atWorkspace(args);
        assertRefused(run, exit, detail);
        assertEquals(before, ws.content());
    }

    private static void assertRefused(CliHarness.Run run, int exit, String detail) {
        assertEquals(exit, run.exit(), () -> run.stdout() + run.stderr());
        assertTrue(run.problem().get("detail").toString().contains(detail), run.problem().toString());
    }

    @Nested
    class Seeds {

        @Test
        void aMigrationGetsEverything() throws IOException {
            var result = ws.init("--kind", "migration");

            assertEquals(List.of("BRIEF-0001", "MAP-0001", "TICKET-0001", "TICKET-0002", "G-0001", "T-0001"),
                    handles(result));
            assertEquals(Map.of("handle", "BRIEF-0001", "type", "brief", "title", "Transformation Brief", "path",
                    "docs/brief/BRIEF-0001-transformation-brief.md"), ((List<?>) result.get("created")).get(0));
            assertEquals(ws.root.toString(), result.get("workspace"));
            assertEquals("migration", result.get("kind"));
            assertEquals("to-be-proposed", result.get("target-architecture"));
            assertEquals(List.of(), result.get("warnings"));
            assertTrue(result.get("next-steps").toString().contains("at-doc approve BRIEF-0001"));
            assertTrue(Files.readString(ws.root.resolve(".agent-tools/config.yaml")).contains("kind: migration"));

            var task = ws.atTask("show", "T-0001");
            assertEquals("analysis", task.get("group"));
            assertEquals("meta", task.get("role"));
            assertEquals("work-on-task", task.get("template"));
            assertEquals("migration", ((Map<?, ?>) task.get("vars")).get("kind"));
        }

        @Test
        void aCreationHasNoSourceToAnalyse() {
            assertEquals(List.of("BRIEF-0001", "MAP-0001", "TICKET-0001", "TICKET-0002"),
                    handles(ws.init("--kind", "creation")));
            assertFalse(Files.exists(ws.root.resolve("tasks")));
        }

        @Test
        void aDocumentationHasNoTargetArchitectureToDecide() {
            var result = ws.init("--kind", "documentation");

            assertEquals(List.of("BRIEF-0001", "MAP-0001", "TICKET-0001", "G-0001", "T-0001"), handles(result));
            assertEquals("given", result.get("target-architecture"));
            var plan = frontmatter("TICKET-0001");
            assertEquals("meta/transformation-plan", plan.get("template"));
            assertEquals(List.of("part-of=MAP-0001", "derives-from=BRIEF-0001"), refs(plan));
        }

        @ParameterizedTest
        @CsvSource({"given, errand, agent", "to-be-proposed, grilling, "})
        void theTargetArchitectureDecidesWhoDrivesItsTicket(String target, String kind, String driver) {
            ws.init("--kind", "creation", "--target-architecture", target);

            var adr = frontmatter("TICKET-0001");
            assertEquals(kind, adr.get("kind"));
            assertEquals(driver, adr.get("driver"));
            assertEquals("author/target-adr", adr.get("template"));
            assertEquals(List.of("part-of=MAP-0001", "derives-from=BRIEF-0001"), refs(adr));
            var plan = frontmatter("TICKET-0002");
            assertEquals("grilling", plan.get("kind"));
            assertEquals(true, plan.get("amends-none"));
            assertEquals(List.of("part-of=MAP-0001", "depends-on=TICKET-0001", "derives-from=BRIEF-0001"), refs(plan));
            var brief = (Map<?, ?>) ws.atDoc("show", "BRIEF-0001").get("frontmatter");
            assertEquals(target, brief.get("target-architecture"));
            assertEquals("creation", brief.get("kind"));
        }

        @Test
        void theBriefStartsFromItsSkeleton() throws IOException {
            ws.init("--kind", "migration");

            var brief = Files.readString(ws.root.resolve("docs/brief/BRIEF-0001-transformation-brief.md"));
            for (var line : List.of("# Transformation Brief", "## Purpose", "## Target architecture", "## Principles",
                    "## Out of scope")) {
                assertTrue(brief.contains("\n" + line + "\n"), brief);
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {"migration", "creation", "documentation"})
        void everyStoreIsCleanAfterwards(String kind) {
            ws.init("--kind", kind);

            for (var report : List.of(ws.atDoc("lint"), ws.atRoadmap("lint"), ws.atTask("lint"))) {
                assertEquals(List.of(), report.get("issues"), report.toString());
            }
        }

        @Test
        void theDetailTaskWaitsForTheApprovedBrief() {
            ws.init("--kind", "migration");
            assertEquals("waiting", ws.atTask("show", "T-0001").get("state"));
            assertEquals("group-detail", ws.atTask("show", "T-0001").get("task-type"));

            ws.approveBrief();

            assertEquals("T-0001", ws.atTask("next").get("handle"));
        }

        @Test
        void anAgentMayRunIt() {
            ws.author("agent:meta").init("--kind", "migration");

            assertTrue(ws.atTask("show", "T-0001").get("history").toString().contains("agent:meta"));
        }

        @Test
        void theReadableOutputListsWhatWasCreated() {
            var run = ws.atWorkspace("init", "--kind", "migration", "--format", "md");

            assertEquals(0, run.exit(), run.stderr());
            assertTrue(run.stdout().contains("| BRIEF-0001"), run.stdout());
            assertTrue(run.stdout().contains("## next-steps"), run.stdout());
        }
    }

    @Nested
    class TheDirectory {

        @Test
        void mayHoldASourceTreeWithItsOwnDocs() throws IOException {
            Files.createDirectories(ws.root.resolve("docs/guide"));
            Files.writeString(ws.root.resolve("docs/guide/intro.md"), "---\ntitle: Intro\n---\n# Intro\n");
            Files.writeString(ws.root.resolve("docs/guide/broken.md"), "---\ntitle: never closed\n");

            ws.init("--kind", "migration");

            assertTrue(Files.exists(ws.root.resolve("docs/guide/intro.md")));
        }

        @Test
        void mayLieInAnotherWorkspaceWithAWarning() throws IOException {
            ws.init("--kind", "creation");
            var inner = Files.createDirectories(ws.root.resolve("workspaces/inner"));
            var cli = ws.harness(new WorkspaceModule());
            cli.environment().cd(inner);
            var outer = ws.content();

            var result = ScratchWorkspace.ok(cli.run("at-workspace", "init", "--kind", "migration"));

            assertEquals(inner.toString(), result.get("workspace"));
            assertTrue(result.get("warnings").toString().contains("lies inside the Workspace " + ws.root),
                    result.toString());
            assertTrue(handles(result).contains("T-0001"));
            assertTrue(Files.exists(inner.resolve("docs/brief/BRIEF-0001-transformation-brief.md")));
            var outside = ws.content();
            outside.removeIf(p -> p.replace('\\', '/').startsWith("workspaces/inner/"));
            assertEquals(outer, outside, "nothing is written to the outer Workspace");
            assertEquals(inner.toString(), ScratchWorkspace.ok(cli.run("at-workspace", "status")).get("workspace"));
        }
    }

    @Nested
    class Refused {

        @Test
        void anInitialisedWorkspace() {
            ws.init("--kind", "creation");

            assertRefused(5, "is a Workspace already", "init", "--kind", "creation");
        }

        @ParameterizedTest
        @ValueSource(strings = {"docs/spec/SPEC-0001-a.md", "tasks/T-0001-a.md", "roadmap/map/MAP-0001-a.md"})
        void existingDocuments(String path) throws IOException {
            var file = ws.root.resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, "---\nhandle: X-0001\ntype: x\n---\n# X\n");

            assertRefused(5, "holds Documents of another Workspace already: " + path, "init", "--kind", "creation");
        }

        @Test
        void theHomeDirectory() {
            var cli = ws.harness(new WorkspaceModule());
            cli.environment().cd(ws.home);

            assertRefused(cli.run("at-workspace", "init", "--kind", "creation"), 5, "is the home directory");
        }

        @Test
        void aMissingKind() {
            assertRefused(2, "kind", "init");
        }

        @Test
        void aTargetArchitectureForADocumentation() {
            assertRefused(2, "--target-architecture does not go with --kind documentation", "init", "--kind",
                    "documentation", "--target-architecture", "given");
        }

        @Test
        void anotherDirectoryNamedAsTheWorkspace() throws IOException {
            var other = Files.createDirectories(dir.resolve("other/.agent-tools")).getParent().toRealPath();

            assertRefused(2, "names " + other, "init", "--kind", "creation", "--workspace", other.toString());
            var cli = ws.harness(new WorkspaceModule());
            cli.environment().set("AGENT_TOOLS_WORKSPACE", other.toString());
            assertRefused(cli.run("at-workspace", "init", "--kind", "creation"), 2, "names " + other);
        }

        @Test
        void theEnclosingWorkspaceNamedAsTheWorkspace() throws IOException {
            ws.init("--kind", "creation");
            var cli = ws.harness(new WorkspaceModule());
            cli.environment().cd(Files.createDirectories(ws.root.resolve("inner")));

            assertRefused(cli.run("at-workspace", "init", "--kind", "creation", "--workspace", ws.root.toString()), 2,
                    "names " + ws.root);
            assertFalse(Files.exists(ws.root.resolve("inner/.agent-tools")));
        }
    }

    @Test
    void aFailedStepLeavesTheDirectoryAsItWas() throws IOException {
        Files.createDirectories(ws.root.resolve("docs/brief"));
        Files.writeString(ws.root.resolve("docs/brief/notes.md"), "# Notes\n");
        // The last step fails: without the built-in templates at-task refuses the Detail Task.
        Files.createDirectories(ws.home.resolve(".agent-tools"));
        Files.writeString(ws.home.resolve(".agent-tools/config.yaml"), "template:\n  search-path: [\"prompts/\"]\n");

        assertRefused(5, "at-task create: Template 'work-on-task' is not found", "init", "--kind", "migration");

        assertEquals("# Notes\n", Files.readString(ws.root.resolve("docs/brief/notes.md")));
    }
}
