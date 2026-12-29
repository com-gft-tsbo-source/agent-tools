package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

/** The Interaction Mode of Tasks and Groups: {@code workmode}, the mode that applies, and {@code task-type}. */
class InteractionModeCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        author("human:tester");
        ok("group", "create", "--key", "a", "--title", "A", "--description", "First group.");
    }

    private void author(String author) {
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author);
    }

    private void config(String mode) throws IOException {
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), "task:\n  interaction-mode: " + mode + "\n");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    private String fails(int exit, String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.stderr();
    }

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    private Map<String, Object> workmode(String ref, String... args) {
        var all = new java.util.ArrayList<>(List.of("workmode", ref));
        all.addAll(List.of(args));
        all.addAll(List.of("--revision", ref.startsWith("T-") ? revision(ref)
                : String.valueOf(json("group", "show", ref).get("revision"))));
        return json(all.toArray(String[]::new));
    }

    private void task(String title, String... args) {
        var all = new java.util.ArrayList<>(List.of("create", "--title", title, "--group", "a"));
        all.addAll(List.of(args));
        ok(all.toArray(String[]::new));
    }

    private void done(String handle) {
        ok("start", handle, "--revision", revision(handle));
        ok("finish", handle);
    }

    private Object interaction(String handle) {
        return json("show", handle).get("interaction");
    }

    private static Map<String, Object> applies(String mode, String source, boolean human) {
        return Map.of("mode", mode, "source", source, "human", human);
    }

    private List<String> listed(String filter) {
        return ok("list", "--all", "--filter", filter, "--format", "print:{{.handle}}").stdout().lines().toList();
    }

    @Nested
    class Setting {

        @Test
        void theTaskComesBeforeItsGroupAndTheGroupBeforeTheConfig() throws IOException {
            task("One");
            assertEquals(applies("co-work", "config", true), interaction("T-0001"));

            config("automatic");
            assertEquals(applies("automatic", "config", false), interaction("T-0001"));

            assertEquals(Map.of("mode", "supported", "source", "group"),
                    workmode("a", "supported").get("interaction"));
            assertEquals(applies("supported", "group", false), interaction("T-0001"));

            assertEquals(applies("co-work", "task", true), workmode("T-0001", "co-work").get("interaction"));

            workmode("T-0001", "--clear");
            assertEquals(applies("supported", "group", false), interaction("T-0001"));
            workmode("G-0001", "--clear");
            assertEquals(applies("automatic", "config", false), interaction("T-0001"));
            assertFalse(Files.readString(ws.resolve("tasks/T-0001-one.md")).contains("interaction-mode:"));
        }

        @Test
        void anAgentGivesAReasonWhichTheHistoryKeeps() {
            task("One");
            author("agent:coder");

            assertTrue(fails(5, "workmode", "T-0001", "automatic", "--revision", "1").contains("--reason"));
            assertTrue(fails(5, "workmode", "T-0001", "automatic", "--revision", "1", "--reason", " ")
                    .contains("--reason"));
            assertTrue(fails(5, "workmode", "a", "automatic", "--revision", "1").contains("--reason"));

            var set = json("workmode", "T-0001", "automatic", "--revision", "1", "--reason", "Complete T-0001");
            var line = ((List<?>) set.get("history")).get(1).toString();
            assertTrue(line.endsWith("r2 agent:coder workmode lifecycle — automatic: Complete T-0001"), line);
        }

        @Test
        void exactlyOneModeOrClearAndTheCurrentRevision() {
            task("One");

            fails(2, "workmode", "T-0001", "--revision", "1");
            fails(2, "workmode", "T-0001", "automatic", "--clear", "--revision", "1");
            fails(2, "workmode", "T-0001", "automatic", "supported", "--revision", "1");
            fails(2, "workmode", "T-0001", "manual", "--revision", "1");
            fails(3, "workmode", "T-0009", "automatic", "--revision", "1");
            fails(4, "workmode", "T-0001", "automatic", "--revision", "7");
        }

        @Test
        void whatChangesNothingWritesNothing() {
            task("One");
            assertEquals(1L, workmode("T-0001", "--clear").get("revision"));
            assertEquals(2L, workmode("T-0001", "automatic").get("revision"));
            assertEquals(2L, workmode("T-0001", "automatic").get("revision"));
            workmode("a", "automatic");
            assertEquals(2L, workmode("a", "automatic").get("revision"));
        }

        @Test
        void aFinishedTaskRefusesItAndARedoKeepsTheMode() {
            task("One");
            task("Two");
            workmode("T-0001", "automatic");
            done("T-0001");
            assertEquals(applies("automatic", "task", false), interaction("T-0001"));
            assertTrue(fails(5, "workmode", "T-0001", "--clear", "--revision", revision("T-0001")).contains("done"));

            ok("redo", "--entry", "T-0001");
            assertEquals(applies("automatic", "task", false), interaction("T-0001"));
            workmode("T-0001", "co-work");

            ok("cancel", "T-0002", "--revision", revision("T-0002"));
            fails(5, "workmode", "T-0002", "automatic", "--revision", revision("T-0002"));
        }

        @Test
        void aGroupWithOnlyFinishedTasksRefusesItUntilATaskIsAdded() {
            workmode("a", "supported"); // ahead of time, without a Task
            task("One");
            task("Two");
            done("T-0001");
            workmode("a", "automatic");
            ok("cancel", "T-0002", "--revision", revision("T-0002"));

            var rev = String.valueOf(json("group", "show", "a").get("revision"));
            assertTrue(fails(5, "workmode", "a", "co-work", "--revision", rev).contains("done or cancelled"));
            assertTrue(fails(5, "workmode", "a", "--clear", "--revision", rev).contains("done or cancelled"));

            task("Three");
            assertEquals(applies("automatic", "group", false), interaction("T-0003"));
            workmode("a", "co-work");
        }

        @Test
        void aDisabledGroupTakesItAndASetOrLoopDoesNot() {
            ok("group", "disable", "a", "--revision", "1");
            workmode("a", "automatic");

            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Files\", \"mode\": \"static\", "
                    + "\"generator\": {\"list\": [{\"path\": \"x\"}]}}");
            assertTrue(fails(2, "workmode", "S-0001", "automatic", "--revision", "1").contains("set"));
            assertNull(json("list").get("interaction"));
            assertEquals(List.of(), listed("type = set and exists(interaction.mode)"));
        }

        @Test
        void itCausesNoNewPreflight() {
            ok("create", "--body", "{\"title\": \"Checked\", \"group\": \"a\", \"role\": \"coder\", "
                    + "\"preflight\": {\"approve\": \"human\"}}");
            done("T-0001"); // its Preflight
            assertEquals("open", json("show", "T-0001").get("status"));

            workmode("a", "supported");
            workmode("T-0001", "automatic");
            ok("update", "T-0001", "--revision", revision("T-0001"), "--task-type", "group-close");

            assertEquals("open", json("show", "T-0001").get("status"));
            ok("start", "T-0001", "--revision", revision("T-0001"));
        }

        @Test
        void aModeTheConfigMisspellsIsAUsageError() throws IOException {
            config("manual");
            assertTrue(fails(2, "list").contains("task.interaction-mode"));
        }
    }

    @Nested
    class SpecialTasks {

        private List<String> typeWarnings() {
            return ((List<?>) json("lint").get("issues")).stream().map(String::valueOf)
                    .filter(i -> i.contains("task-type")).toList();
        }

        @Test
        void supportedKeepsTheHumanForTheTasksThatDetailReviewAndCloseAGroup() {
            workmode("a", "supported");
            for (var type : List.of("group-detail", "group-review", "group-close")) {
                task(type, "--task-type", type);
            }
            task("ordinary");

            for (var handle : List.of("T-0001", "T-0002", "T-0003")) {
                assertEquals(applies("supported", "group", true), interaction(handle));
            }
            assertEquals(applies("supported", "group", false), interaction("T-0004"));

            workmode("a", "automatic");
            assertEquals(applies("automatic", "group", false), interaction("T-0001"));
        }

        @Test
        void aRoadmapTaskIsAlwaysCoWork() throws IOException {
            config("automatic");
            workmode("a", "automatic");
            task("Chart", "--task-type", "roadmap");
            workmode("T-0001", "automatic");

            assertEquals(applies("co-work", "task", true), interaction("T-0001"));
        }

        @Test
        void theModeOfAGroupSkipsATaskThatDetailsAnotherGroup() {
            workmode("a", "automatic");
            ok("group", "create", "--key", "b", "--title", "B");
            task("Detail A", "--task-type", "group-detail");
            task("Close A", "--task-type", "group-close", "--depends-on", "T-0001");
            task("Detail B", "--task-type", "group-detail", "--depends-on", "T-0002");
            ok("create", "--title", "Detail B, new", "--group", "b", "--task-type", "group-detail",
                    "--depends-on", "T-0002");
            workmode("b", "automatic");

            assertEquals(applies("automatic", "group", false), interaction("T-0001"));
            assertEquals(applies("co-work", "config", true), interaction("T-0003"));
            assertEquals(applies("automatic", "group", false), interaction("T-0004"));
            assertEquals(applies("supported", "task", true), workmode("T-0003", "supported").get("interaction"));
            assertEquals(List.of(), typeWarnings(), "the one detailing B does not count");
        }

        @Test
        void taskTypeIsSetChangedAndRemovedWhileOpen() {
            task("One", "--task-type", "group-review");
            assertEquals("group-review", json("show", "T-0001").get("task-type"));
            assertEquals("group-close", json("update", "T-0001", "--revision", "1", "--task-type", "group-close")
                    .get("task-type"));
            assertNull(json("update", "T-0001", "--revision", "2", "--body", "{\"task-type\": null}")
                    .get("task-type"));
            fails(2, "update", "T-0001", "--revision", "3", "--task-type", "special");

            done("T-0001");
            assertTrue(fails(5, "update", "T-0001", "--revision", revision("T-0001"), "--task-type", "roadmap")
                    .contains("task-type"));
        }

        @Test
        void taskTypeIsNoFieldOfSetsLoopsStepsOrDefaults() {
            fails(2, "create", "--body", "{\"type\": \"set\", \"title\": \"S\", \"mode\": \"static\", "
                    + "\"task-type\": \"roadmap\", \"generator\": {\"list\": [{\"path\": \"x\"}]}}");
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"S\", \"mode\": \"static\", "
                    + "\"generator\": {\"list\": [{\"path\": \"x\"}]}}");
            assertTrue(fails(5, "create", "--body", "{\"type\": \"loop\", \"title\": \"L\", \"for-each\": "
                    + "{\"set\": \"S-0001\"}, \"do\": [{\"title\": \"x\", \"task-type\": \"roadmap\"}]}")
                    .contains("task-type"));
            for (var field : List.of("task-type=roadmap", "interaction-mode=automatic")) {
                assertTrue(fails(5, "group", "create", "--key", "b", "--title", "B", "--default", field)
                        .contains(field.split("=")[0]));
                fails(5, "group", "update", "a", "--revision", "1", "--default", field);
            }
            fails(2, "create", "--body", "{\"title\": \"T\", \"interaction-mode\": \"automatic\"}");
            fails(2, "update", "G-0001", "--revision", "1", "--body", "{\"interaction-mode\": \"automatic\"}");
        }

        @Test
        void lintWarnsAboutTwoTasksOfAGroupWithTheSameType() {
            task("Review", "--task-type", "group-review");
            task("Dropped", "--task-type", "group-review");
            ok("cancel", "T-0002", "--revision", "1");
            assertEquals(List.of(), typeWarnings());

            task("Again", "--task-type", "group-review");
            var warnings = typeWarnings();
            assertEquals(1, warnings.size(), warnings.toString());
            assertTrue(warnings.get(0).contains("T-0003") && warnings.get(0).contains("group-review is T-0001's"),
                    warnings.toString());
        }
    }

    @Nested
    class Views {

        @Test
        void filtersFieldsAndTheMarkdownListReadTheModeThatApplies() {
            task("One");
            task("Two");
            workmode("T-0002", "automatic");

            assertEquals(List.of("T-0002"), listed("interaction.mode = automatic"));
            assertEquals(List.of("T-0001"), listed("interaction.source = config"));
            assertEquals(List.of("T-0001"), listed("interaction.human = true"));
            assertTrue(fails(2, "list", "--filter", "interaction.mode = manual").contains("manual"));
            assertEquals("T-0002 automatic task false\n", ok("show", "T-0002", "--format",
                    "print:{{.handle}} {{.interaction.mode}} {{.interaction.source}} {{.interaction.human}}")
                    .stdout());

            var md = ok("list", "--format", "md").stdout();
            assertTrue(md.contains("| mode/source"), md);
            assertTrue(md.lines().anyMatch(l -> l.contains("T-0002") && l.contains("automatic/task")), md);
            assertTrue(md.lines().anyMatch(l -> l.contains("T-0001") && l.contains("co-work/config")), md);
        }

        @Test
        void theGroupViewsShowTheModeOfTheGroup() {
            workmode("a", "automatic");

            var md = ok("group", "list", "--format", "md").stdout();
            assertTrue(md.lines().anyMatch(l -> l.contains("G-0001") && l.contains("mode: automatic")
                    && l.contains("source: group")), md);
            assertEquals("G-0001\n", ok("group", "list", "--filter", "interaction.mode = automatic", "--format",
                    "print:{{.handle}}").stdout());
            assertTrue(fails(2, "group", "list", "--filter", "interaction.human = true").contains("human"));
        }

        @Test
        void theHistoryOfAGroupIsShownAndKeptByItsUpdate() {
            workmode("a", "automatic");
            var history = json("group", "show", "a").get("history");
            assertTrue(history.toString().contains("human:tester workmode lifecycle — automatic"), history.toString());

            var updated = json("group", "update", "a", "--revision", "2", "--description", "Other text.");

            assertEquals("Other text.", updated.get("description").toString().strip());
            assertEquals(history, updated.get("history"));
        }
    }
}
