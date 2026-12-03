package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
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
 * Task status and Stage as one value: only {@code in-progress} stores {@code stage}, every write of a Task brings
 * the file under the rule, and the readers see the Stage the status implies.
 */
class TaskStatusCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    private Path path(String handle) throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return files.filter(p -> p.getFileName().toString().startsWith(handle + "-")).findFirst().orElseThrow();
        }
    }

    private String file(String handle) throws IOException {
        return Files.readString(path(handle));
    }

    /** The frontmatter of the Task's file, as text. */
    private String frontmatter(String handle) throws IOException {
        String text = file(handle);
        return text.substring(0, text.indexOf("\n---", 3));
    }

    /** A hand edit of the Task's file, as a person or an older at-task left it. */
    private void handEdit(String handle, String regex, String replacement) throws IOException {
        var path = path(handle);
        String text = Files.readString(path);
        String edited = text.replaceFirst(regex, replacement);
        assertFalse(edited.equals(text), regex);
        Files.writeString(path, edited);
    }

    private static List<?> handles(Object tasks) {
        return ((List<?>) tasks).stream().map(t -> ((Map<?, ?>) t).get("handle")).toList();
    }

    @Nested
    class FilesOffTheRule {

        /** T-0001 done with stage execute, T-0002 a draft without a Preflight with stage preflight, T-0003 in-progress
         * without stage. */
        @BeforeEach
        void legacy() throws IOException {
            ok("create", "--title", "Done", "--no-preflight");
            handEdit("T-0001", "(?m)^status: open$", "status: done\nstage: execute");
            ok("create", "--title", "Draft", "--no-preflight", "--draft");
            handEdit("T-0002", "(?m)^status: draft$", "status: draft\nstage: preflight");
            ok("create", "--title", "Running", "--no-preflight");
            ok("start", "T-0003", "--revision", "1");
            handEdit("T-0003", "(?m)^stage: execute\\R", "");
        }

        @Test
        void aReadTakesTheStatusAndDerivesTheStageLeavingTheFileAlone() throws IOException {
            var before = List.of(file("T-0001"), file("T-0002"), file("T-0003"));

            assertFalse(json("show", "T-0001").containsKey("stage"));
            assertFalse(json("show", "T-0002").containsKey("stage"));
            assertEquals("execute", json("show", "T-0003").get("stage"));
            ok("list", "--all");
            ok("list", "--all", "--format", "md");
            ok("reindex");
            var lint = ok("lint");

            assertEquals(before, List.of(file("T-0001"), file("T-0002"), file("T-0003")));
            assertTrue(lint.stdout().contains("stores stage execute, which its status done does not carry; the next "
                    + "write removes it."), lint.stdout());
            assertTrue(lint.stdout().contains("stores stage preflight, which its status draft does not carry"),
                    lint.stdout());
            assertTrue(lint.stdout().contains("is in-progress without a stage"), lint.stdout());
        }

        @Test
        void lintTellsAStageTheStatusImpliesFromOneItImpliesOtherwise() throws IOException {
            ok("create", "--title", "Open", "--no-preflight");
            handEdit("T-0004", "(?m)^status: open$", "status: open\nstage: execute");
            ok("create", "--title", "Contradicted", "--no-preflight");
            handEdit("T-0005", "(?m)^status: open$", "status: open\nstage: preflight");

            var lint = ok("lint");

            assertTrue(lint.stdout().contains("stores stage execute, which its status open implies; the next write "
                    + "removes it."), lint.stdout());
            assertTrue(lint.stdout().contains("stores stage preflight, but its status open implies execute; the next "
                    + "write removes it."), lint.stdout());
        }

        @Test
        void theNextWriteRemovesOrAddsTheKeyAndLogIsNone() throws IOException {
            ok("log", "T-0003", "--message", "still running");
            assertFalse(frontmatter("T-0003").contains("stage:"), file("T-0003"));

            for (var handle : List.of("T-0001", "T-0002", "T-0003")) {
                ok("update", handle, "--revision", revision(handle), "--labels", "touched");
            }

            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));
            assertFalse(frontmatter("T-0002").contains("stage:"), file("T-0002"));
            assertTrue(frontmatter("T-0003").contains("stage: execute"), file("T-0003"));
            assertFalse(ok("lint").stdout().contains("stage"));
        }
    }

    @Nested
    class Runs {

        @Test
        void aPreflightStartStoresTheStageAndAnAbortReturnsToDraftWithoutAnAttempt() throws IOException {
            var created = json("create", "--title", "Build");
            assertEquals("preflight", created.get("stage"));
            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));

            ok("start", "T-0001", "--revision", "1");
            assertTrue(frontmatter("T-0001").contains("status: in-progress\n"), file("T-0001"));
            assertTrue(frontmatter("T-0001").contains("stage: preflight"), file("T-0001"));

            var released = json("release", "T-0001", "--outcome", "aborted");
            assertEquals("draft", released.get("status"));
            assertEquals("preflight", released.get("stage"));
            assertEquals(0L, released.get("attempts"));
            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));
        }

        @Test
        void anExpiredPreflightLeaseReturnsToDraft() throws IOException {
            ok("create", "--title", "Build");
            ok("start", "T-0001", "--revision", "1");
            handEdit("T-0001", "lease-until: .*", "lease-until: '2026-11-10T08:00:00Z'");

            assertEquals(Map.of("released", List.of("T-0001")), json("recover"));
            assertEquals("draft", json("show", "T-0001").get("status"));
            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));
        }

        @Test
        void theEndOfAPreflightAndApproveStoreNoStage() throws IOException {
            ok("create", "--title", "Plain");
            ok("start", "T-0001", "--revision", "1");
            assertEquals("open", json("finish", "T-0001").get("status"));
            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));

            ok("create", "--title", "Refined");
            ok("start", "T-0002", "--revision", "1");
            ok("refine", "T-0002", "--revision", revision("T-0002"), "--description", "Sharper.");
            var awaiting = json("finish", "T-0002");
            assertEquals("awaiting-approval", awaiting.get("status"));
            assertFalse(awaiting.containsKey("stage"));
            assertFalse(frontmatter("T-0002").contains("stage:"), file("T-0002"));

            var approved = json("approve", "T-0002", "--revision", revision("T-0002"));
            assertEquals("open", approved.get("status"));
            assertEquals("execute", approved.get("stage"));
            assertFalse(frontmatter("T-0002").contains("stage:"), file("T-0002"));
        }

        @Test
        void anExecuteRunStoresExecuteAndAReleaseReturnsToOpenWithoutAnAttempt() throws IOException {
            ok("create", "--title", "Build", "--no-preflight");
            ok("start", "T-0001", "--revision", "1");
            assertTrue(frontmatter("T-0001").contains("stage: execute"), file("T-0001"));

            var released = json("release", "T-0001", "--outcome", "aborted");
            assertEquals("open", released.get("status"));
            assertEquals(0L, released.get("attempts"));
            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));
        }

        @Test
        void aFailedRunReturnsToOpenWithoutStage() throws IOException {
            ok("create", "--body", "{\"title\": \"Build\", \"outputs\": [{\"path\": \"src/a.c\"}]}",
                    "--no-preflight");
            ok("start", "T-0001", "--revision", "1");
            assertEquals(5, cli.run("at-task", "finish", "T-0001").exit());

            assertEquals("open", json("show", "T-0001").get("status"));
            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));
        }

        @Test
        void aBlockerDuringAPreflightReturnsToDraftWithoutStage() throws IOException {
            ok("create", "--title", "Build");
            ok("start", "T-0001", "--revision", "1");
            ok("blocker", "add", "T-0001", "--question", "Which language?");

            assertEquals("draft", json("show", "T-0001").get("status"));
            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));
        }

        @Test
        void aGroupUpdateRepairsAMemberOffTheRule() throws IOException {
            ok("group", "create", "--key", "g", "--title", "G", "--var", "x=1");
            ok("create", "--title", "Build", "--group", "g", "--no-preflight");
            handEdit("T-0001", "(?m)^status: open$", "status: open\nstage: execute");

            ok("group", "update", "g", "--revision", "1", "--var", "x=2");

            assertEquals("open", json("show", "T-0001").get("status"));
            assertFalse(frontmatter("T-0001").contains("stage:"), file("T-0001"));
        }
    }

    @Nested
    class Readers {

        @Test
        void theFilterMatchesTheDerivedStage() throws IOException {
            ok("create", "--title", "Draft");
            ok("create", "--title", "Running");
            ok("start", "T-0002", "--revision", "1");
            ok("create", "--title", "Open", "--no-preflight");
            ok("create", "--title", "Done", "--no-preflight");
            handEdit("T-0004", "(?m)^status: open$", "status: done\nstage: execute");

            var preflight = (Map<?, ?>) ((List<?>) ok("list", "--all", "--filter", "stage = preflight").jsonObject()
                    .get("groups")).get(0);
            assertEquals(List.of("T-0001", "T-0002"), handles(preflight.get("tasks")));
            var execute = (Map<?, ?>) ((List<?>) ok("list", "--all", "--filter", "stage = execute").jsonObject()
                    .get("groups")).get(0);
            assertEquals(List.of("T-0003"), handles(execute.get("tasks")));
            assertFalse(json("show", "T-0004").containsKey("stage"));
            assertEquals("<no value>", ok("show", "T-0004", "--format", "print:{{.stage}}").stdout().strip());
            assertEquals("execute", ok("show", "T-0003", "--format", "print:{{.stage}}").stdout().strip());
        }

        @Test
        void listShowsADuePreflightOnAnOpenTaskAndNoStageOnADoneOne() throws IOException {
            ok("create", "--title", "Unpinned");
            handEdit("T-0001", "(?m)^status: draft$", "status: open");
            ok("create", "--title", "Done", "--no-preflight");
            handEdit("T-0002", "(?m)^status: open$", "status: done\nstage: execute");

            String md = ok("list", "--all", "--format", "md").stdout();

            assertTrue(md.contains("| open/ready · preflight |"), md);
            assertTrue(md.contains("| done/done "), md);
            assertFalse(md.contains("done · "), md);
        }
    }
}
