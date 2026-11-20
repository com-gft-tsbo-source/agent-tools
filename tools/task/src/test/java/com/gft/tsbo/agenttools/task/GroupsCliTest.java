package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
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

/** Managing Groups: create, update, list, show, disable, enable, delete, and {@code list} grouped by Group. */
class GroupsCliTest {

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

    /** The problem's text after asserting the exit code. */
    private String fails(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        return run.stderr();
    }

    private String revision(String handle) {
        return String.valueOf(json("show", handle).get("revision"));
    }

    private void done(String handle) {
        ok("start", handle, "--revision", revision(handle));
        ok("finish", handle);
    }

    private List<?> groups(String... args) {
        var all = new java.util.ArrayList<String>(List.of("list"));
        all.addAll(List.of(args));
        return (List<?>) json(all.toArray(String[]::new)).get("groups");
    }

    @Nested
    class Definitions {

        @Test
        void varsAndDefaultsAreFlagsAndUpdatesMergeThem() {
            var g = json("group", "create", "--key", "p2", "--title", "P2", "--var", "phase=P2", "--var", "x=1",
                    "--default", "review=none", "--default", "labels=a, b", "--default", "render=false");
            assertEquals("G-0001", g.get("handle"));
            assertEquals("enabled", g.get("status"));
            assertEquals(Map.of("phase", "P2", "x", "1"), g.get("vars"));
            assertEquals(Map.of("review", "none", "labels", List.of("a", "b"), "render", false), g.get("defaults"));

            var changed = json("group", "update", "p2", "--revision", "1", "--var", "x=2", "--unset", "var.phase",
                    "--unset", "default.labels");
            assertEquals(Map.of("x", "2"), changed.get("vars"));
            assertEquals(Map.of("review", "none", "render", false), changed.get("defaults"));
        }

        @Test
        void aDescriptionMustParseAndShowKeepsItRaw() {
            String bad = "{{ if not (has \"no-code\" .task.labels) }}open";
            assertTrue(fails(2, "group", "create", "--key", "g", "--title", "G", "--description", bad)
                    .contains("Group 'g'"));
            assertFalse(Files.exists(ws.resolve("tasks")), "nothing written");

            String good = "Always.\n{{ if not (has \"no-code\" .task.labels) }}Run the build.{{ end }}";
            ok("group", "create", "--key", "g", "--title", "G", "--description", good);
            assertTrue(fails(2, "group", "update", "g", "--revision", "1", "--description", bad)
                    .contains("Group 'g'"));
            var g = json("group", "show", "g");
            assertEquals(1L, g.get("revision"));
            assertEquals(good, g.get("description"));
            assertTrue(ok("group", "show", "g", "--format", "md").stdout()
                    .contains("{{ if not (has \"no-code\" .task.labels) }}Run the build.{{ end }}"));
        }

        @Test
        void badEntriesAreUsageErrors() {
            assertTrue(fails(2, "group", "create", "--key", "g", "--title", "G", "--var", "novalue")
                    .contains("key=value"));
            assertTrue(fails(2, "group", "create", "--key", "g", "--title", "G", "--default", "colour=red")
                    .contains("not a Task field"));
            assertTrue(fails(2, "group", "create", "--key", "g", "--title", "G", "--default", "render=maybe")
                    .contains("expects boolean"));
        }

        @Test
        void listAndShowGroups() {
            ok("group", "create", "--key", "g", "--title", "G");
            ok("create", "--title", "One", "--group", "g");
            ok("create", "--title", "Two", "--group", "g");
            var all = (List<?>) ok("group", "list").json();
            assertEquals(List.of("G-0000", "G-0001"), all.stream().map(x -> ((Map<?, ?>) x).get("handle")).toList());
            var g = (Map<?, ?>) all.get(1);
            assertEquals(2L, g.get("total"));
            assertEquals(Map.of("ready", 2L), g.get("states"));
            assertEquals(List.of("T-0001", "T-0002"), json("group", "show", "g").get("tasks"));
            assertEquals(List.of(), ok("group", "list", "--filter", "status = disabled").json());
            var described = (List<?>) ok("group", "list", "--filter", "key = g and not description ~ 'zzz*'").json();
            assertEquals(1, described.size());
            assertTrue(fails(2, "group", "list", "--filter", "state = ready").contains("state"));
            assertTrue(fails(2, "group", "list", "--status", "disabled").contains("--status"));
        }
    }

    @Nested
    class Listing {

        @Test
        void tasksAreListedUnderTheirGroups() {
            ok("group", "create", "--key", "a", "--title", "A");
            ok("group", "create", "--key", "empty", "--title", "Empty");
            ok("create", "--title", "In default");
            ok("create", "--title", "In a", "--group", "a");
            var all = groups();
            assertEquals(List.of("default", "a"), all.stream().map(x -> ((Map<?, ?>) x).get("key")).toList());
            var a = (Map<?, ?>) all.get(1);
            assertEquals("A", a.get("title"));
            assertEquals("enabled", a.get("status"));
            assertEquals(1L, a.get("total"));
            assertEquals("T-0002", ((Map<?, ?>) ((List<?>) a.get("tasks")).get(0)).get("handle"));

            ok("create", "--title", "After", "--group", "a", "--depends-on", "T-0002");
            var waiting = (List<?>) ((Map<?, ?>) groups("--filter", "state = waiting").get(0)).get("tasks");
            assertEquals(List.of("T-0003"), waiting.stream().map(t -> ((Map<?, ?>) t).get("handle")).toList());
            assertEquals(List.of("T-0002"), ((Map<?, ?>) waiting.get(0)).get("depends-on"));

            assertEquals(List.of(), groups("--filter", "group = empty"));
            assertEquals(List.of("a"), groups("--filter", "group = a", "--filter", "state < in-progress").stream()
                    .map(x -> ((Map<?, ?>) x).get("key")).toList());
        }

        @Test
        void theFilterTestsLabelsDescriptionsAndAges() {
            ok("create", "--title", "Labelled", "--labels", "core", "--description", "Parse the loop.");
            ok("create", "--title", "Plain");
            assertEquals(List.of("T-0001"), handles(groups("--filter", "labels = core")));
            assertEquals(List.of("T-0002"), handles(groups("--filter", "labels != core")));
            assertEquals(List.of("T-0001"), handles(groups("--filter", "description ~ '*loop*'")));
            assertEquals(List.of("T-0001", "T-0002"), handles(groups("--filter",
                    "(mtime < 1h or exists(lease-until)) and type = task and path ~ 'tasks/*'")));
            assertEquals(List.of("T-0002"), handles(groups("--filter", "not title = Labelled and status <= open")));
        }

        @Test
        void theOldFiltersAreGoneAndMistakesAreUsageErrors() {
            assertTrue(fails(2, "list", "--status", "open").contains("--status"));
            assertTrue(fails(2, "list", "--group", "default").contains("--group"));
            assertTrue(fails(2, "list", "--label", "core").contains("--label"));
            assertTrue(fails(2, "list", "--filter", "colour = red").contains("colour"));
            assertTrue(fails(2, "list", "--filter", "status = opne").contains("opne"));
            assertTrue(fails(2, "list", "--filter", "status = open and").contains("position 18"));
        }

        @Test
        void helpListsTheFieldsOfTasksSetsAndLoops() {
            var help = ok("list", "--help").stdout();
            assertTrue(help.contains("--filter <filter> ..."), help);
            assertTrue(help.contains("Virtual Fields: path (text), mtime (timestamp, = updated), ctime (timestamp,"
                    + " = created), ftime (timestamp, file), description (text), state (waiting|ready|blocked|open|"
                    + "in-progress|in-review|done|cancelled)."), help);
            assertTrue(help.contains("task: "), help);
            assertTrue(help.contains("status (open|in-progress|in-review|done|cancelled)"), help);
            assertTrue(help.contains("loop: "), help);
            var groups = ok("group", "list", "--help").stdout();
            assertTrue(groups.contains("status (enabled|disabled)"), groups);
            assertFalse(groups.contains("state ("), groups);
        }

        private List<?> handles(List<?> groups) {
            return groups.stream().flatMap(g -> ((List<?>) ((Map<?, ?>) g).get("tasks")).stream())
                    .map(t -> ((Map<?, ?>) t).get("handle")).toList();
        }

        @Test
        void aLimitCountsTasksAcrossGroupsAndKeepsTheGroupTotals() {
            ok("group", "create", "--key", "a", "--title", "A");
            ok("create", "--title", "One");
            ok("create", "--title", "Two");
            ok("create", "--title", "Three", "--group", "a");
            ok("create", "--title", "Four", "--group", "a");
            assertEquals(4, ok("list", "--format", "jsonl").stdout().lines().count());

            var page = groups("--limit", "2", "--offset", "1");
            assertEquals(List.of("default", "a"), page.stream().map(x -> ((Map<?, ?>) x).get("key")).toList());
            var first = (Map<?, ?>) page.get(0);
            assertEquals(2L, first.get("total"));
            assertEquals(List.of("T-0002"), ((List<?>) first.get("tasks")).stream()
                    .map(t -> ((Map<?, ?>) t).get("handle")).toList());
            assertEquals(List.of("T-0003"), ((List<?>) ((Map<?, ?>) page.get(1)).get("tasks")).stream()
                    .map(t -> ((Map<?, ?>) t).get("handle")).toList());
            assertEquals(List.of("a"), groups("--limit", "1", "--offset", "3").stream()
                    .map(x -> ((Map<?, ?>) x).get("key")).toList());

            assertEquals(List.of("G-0001"), ((List<?>) ok("group", "list", "--limit", "1", "--offset", "1").json())
                    .stream().map(x -> ((Map<?, ?>) x).get("handle")).toList());
            assertTrue(fails(2, "list", "--offset", "1").contains("--offset needs --limit"));
            assertTrue(fails(2, "group", "list", "--offset", "1").contains("--offset needs --limit"));
        }

        @Test
        void jsonLinesGivesOneTaskPerLineWithItsGroup() {
            ok("group", "create", "--key", "a", "--title", "A");
            ok("create", "--title", "In default");
            ok("create", "--title", "In a", "--group", "a");
            var lines = ok("list", "--format", "jsonl").stdout().lines()
                    .map(l -> (Map<?, ?>) new GsonJsonCodec().parse(l)).toList();
            assertEquals(List.of("T-0001", "T-0002"), lines.stream().map(t -> t.get("handle")).toList());
            assertEquals(List.of("default", "a"), lines.stream().map(t -> t.get("group")).toList());
        }
    }

    @Nested
    class Switching {

        @Test
        void aDisabledGroupIsSkippedAndResumesWhenEnabled() {
            ok("group", "create", "--key", "off", "--title", "Off");
            ok("group", "create", "--key", "on", "--title", "On");
            ok("create", "--title", "Paused", "--group", "off", "--review", "none");
            ok("create", "--title", "Running", "--group", "on", "--review", "none");
            var disabled = json("group", "disable", "off", "--revision", "1", "--reason", "Waiting for the API key");
            assertEquals("disabled", disabled.get("status"));
            assertEquals("Waiting for the API key", disabled.get("reason"));

            assertEquals("T-0002", json("next").get("handle"));
            assertEquals("blocked", json("show", "T-0001").get("state"));
            assertTrue(fails(5, "start", "T-0001", "--revision", "1").contains("is disabled"));
            assertTrue(fails(5, "group", "disable", "off", "--revision", "2").contains("already disabled"));

            done("T-0002");
            var run = cli.run("at-task", "next");
            assertEquals(10, run.exit(), run::stdout);
            assertTrue(run.stdout().contains("disabled-groups"), run.stdout());

            var enabled = json("group", "enable", "off", "--revision", "2");
            assertEquals("enabled", enabled.get("status"));
            assertFalse(enabled.containsKey("reason"));
            assertEquals("T-0001", json("next").get("handle"));
        }

        @Test
        void tasksCanBeAddedToADisabledGroup() {
            ok("group", "create", "--key", "later", "--title", "Later");
            ok("group", "disable", "later", "--revision", "1");
            assertEquals("blocked", json("create", "--title", "Prepared", "--group", "later").get("state"));
        }
    }

    @Nested
    class Deleting {

        @Test
        void aDisabledGroupIsDeletedWithItsTasksAndItsHandlesAreRetired() {
            ok("group", "create", "--key", "g", "--title", "G");
            ok("create", "--title", "One", "--group", "g");
            assertTrue(fails(5, "group", "delete", "g").contains("disable it first"));
            ok("group", "disable", "g", "--revision", "1");

            var dry = json("group", "delete", "g", "--dry-run");
            assertEquals(List.of("T-0001"), dry.get("deleted"));
            assertEquals(true, dry.get("dry-run"));
            assertTrue(Files.exists(ws.resolve("tasks/T-0001-one.md")));

            var deleted = json("group", "delete", "g");
            assertEquals("G-0001", deleted.get("group"));
            assertFalse(Files.exists(ws.resolve("tasks/T-0001-one.md")));
            assertFalse(Files.exists(ws.resolve("tasks/G-0001-g.md")));
            fails(3, "show", "T-0001");

            assertEquals("G-0002", json("group", "create", "--key", "g", "--title", "G").get("handle"));
            assertEquals("T-0002", json("create", "--title", "Again", "--group", "g").get("handle"));
            assertEquals(0, ok("reindex").exit());
            assertEquals("T-0003", json("create", "--title", "After reindex").get("handle"));
        }

        @Test
        void completedWorkNeedsCleanup() {
            ok("group", "create", "--key", "g", "--title", "G");
            ok("create", "--title", "Finished", "--group", "g", "--review", "none");
            done("T-0001");
            ok("group", "disable", "g", "--revision", "1");
            assertTrue(fails(5, "group", "delete", "g").contains("--cleanup"));
            assertEquals(List.of("T-0001"), json("group", "delete", "g", "--cleanup").get("deleted"));
        }

        @Test
        void referencesFromOtherGroupsAndTheDefaultGroupRefuse() {
            ok("group", "create", "--key", "first", "--title", "First");
            ok("group", "create", "--key", "second", "--title", "Second");
            ok("create", "--title", "Base", "--group", "first");
            ok("create", "--title", "Uses base", "--group", "second", "--depends-on", "T-0001");
            ok("group", "disable", "first", "--revision", "1");
            assertTrue(fails(5, "group", "delete", "first").contains("T-0002 in 'second' refers to T-0001"));

            ok("group", "disable", "default", "--revision", "1");
            assertTrue(fails(5, "group", "delete", "default").contains("Default Group"));
        }
    }
}
