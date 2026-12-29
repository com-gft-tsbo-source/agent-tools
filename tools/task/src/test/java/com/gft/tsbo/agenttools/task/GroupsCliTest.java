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
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    /** The problem's text after asserting the exit code. */
    private String fails(int exit, String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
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

        /** Group {@code g} (G-0001) with the var {@code table}; T-0001 uses it, T-0002 does not. */
        private void members() {
            ok("group", "create", "--key", "g", "--title", "G", "--var", "table=t");
            ok("create", "--title", "Uses var", "--group", "g", "--display", "{{ .vars.table }}");
            ok("create", "--title", "Plain", "--group", "g");
        }

        private Object lastHistory(String handle) {
            var history = (List<?>) json("show", handle).get("history");
            return history.get(history.size() - 1);
        }

        @Test
        void aVarChangeRaisesEveryMember() {
            members();
            ok("create", "--title", "Elsewhere");
            var changed = json("group", "update", "g", "--revision", "1", "--var", "table=u");
            // every member inherits the Group's vars, used or not
            assertEquals(List.of(Map.of("handle", "T-0001", "revision", 2L), Map.of("handle", "T-0002", "revision", 2L)),
                    changed.get("re-rendered"));
            assertEquals("u", json("show", "T-0001").get("display"));
            assertTrue(lastHistory("T-0001").toString()
                    .endsWith("r2 human:tester group update content {vars} — re-rendered by group update G-0001"),
                    lastHistory("T-0001").toString());
            assertEquals("1", revision("T-0003"));
            assertEquals("2", revision("G-0001"));
        }

        @Test
        void theReRenderedMembersShowInMarkdown() {
            members();
            var md = ok("group", "update", "g", "--revision", "1", "--var", "table=u", "--format", "md").stdout();
            assertTrue(md.contains("re-rendered") && md.contains("T-0001"), md);
        }

        @Test
        void aTitleChangeRaisesMembersUsingTheGroupTitle() {
            ok("group", "create", "--key", "g", "--title", "G");
            ok("create", "--title", "Titled", "--group", "g", "--description", "Work in {{ .group.title }}.");
            ok("create", "--title", "Plain", "--group", "g");
            var changed = json("group", "update", "g", "--revision", "1", "--title", "New G");
            assertEquals(List.of(Map.of("handle", "T-0001", "revision", 2L)), changed.get("re-rendered"));
            assertEquals("Work in New G.", json("show", "T-0001").get("description").toString().strip());
            assertEquals("1", revision("T-0002"));
        }

        @Test
        void aDescriptionChangeRaisesNobody() {
            members();
            var changed = json("group", "update", "g", "--revision", "1", "--description", "New rules for {{ .vars.table }}.");
            assertEquals(List.of(), changed.get("re-rendered"));
            assertEquals("1", revision("T-0001"));
            assertEquals("1", revision("T-0002"));
        }

        @Test
        void aDoneMemberIsRaisedToo() {
            members();
            done("T-0001");
            String before = revision("T-0001");
            json("group", "update", "g", "--revision", "1", "--var", "table=u");
            assertEquals(String.valueOf(Long.parseLong(before) + 1), revision("T-0001"));
            assertEquals("done", json("show", "T-0001").get("status"));
        }

        @Test
        void makingAMemberUnrenderableIsRefusedAndWritesNothing() {
            members();
            ok("create", "--title", "Also uses var", "--group", "g", "--description", "On {{ .vars.table }}.");
            var run = cli.run("at-task", "group", "update", "g", "--revision", "1", "--unset", "var.table");
            assertEquals(2, run.exit(), run.stderr());
            String detail = run.problem().get("detail").toString();
            assertTrue(detail.startsWith("group update G-0001 would make 2 Tasks unrenderable: T-0001: "), detail);
            assertTrue(detail.contains("; T-0003: "), detail);
            var unrenderable = (List<?>) run.problem().get("unrenderable");
            assertEquals(List.of("T-0001", "T-0003"),
                    unrenderable.stream().map(u -> ((Map<?, ?>) u).get("handle")).toList());
            var g = json("group", "show", "g");
            assertEquals(1L, g.get("revision"));
            assertEquals(Map.of("table", "t"), g.get("vars"));
            assertEquals("1", revision("T-0001"));
            assertEquals("1", revision("T-0002"));
            assertEquals("1", revision("T-0003"));
        }

        @Test
        void aMemberAlreadyUnrenderableDoesNotBlock() throws IOException {
            members();
            var plain = ws.resolve("tasks/T-0002-plain.md");
            Files.writeString(plain, Files.readString(plain).replace("group: g\n", "group: g\ndisplay: '{{ .vars.gone }}'\n"));
            assertTrue(json("show", "T-0002").containsKey("render-error"));
            String broken = revision("T-0002");

            // it fails the same way before and after: no change, no raise
            var changed = json("group", "update", "g", "--revision", "1", "--var", "table=u");
            assertEquals(List.of(Map.of("handle", "T-0001", "revision", 2L)), changed.get("re-rendered"));
            assertEquals(broken, revision("T-0002"));
        }

        @Test
        void aStaleGroupRevisionRaisesNoMember() {
            members();
            ok("group", "update", "g", "--revision", "1", "--title", "G2");
            fails(4, "group", "update", "g", "--revision", "1", "--var", "table=u");
            assertEquals("1", revision("T-0001"));
            assertEquals("t", json("show", "T-0001").get("display"));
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
                    + " = created), ftime (timestamp, file), description (text), state (draft|waiting|ready|blocked|"
                    + "open|in-progress|awaiting-approval|awaiting-human|in-review|done|cancelled), interaction (object; task),"
                    + " interaction.mode (co-work|supported|automatic; task), interaction.source (task|group|config;"
                    + " task), interaction.human (boolean; task)."), help);
            assertTrue(help.contains("task: status (draft|open|in-progress|awaiting-approval|awaiting-human|in-review|"
                    + "done|cancelled), stage (preflight|execute|quality-check)"), help);
            assertTrue(help.contains("set: status (open|in-progress|in-review|done|cancelled)"), help);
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

    /** A Backlog is a disabled Group; {@code lint} warns about a dependency into one from an enabled Group. */
    @Nested
    class Backlog {

        /** The lint issues about a {@code depends-on}, as {@code <severity> <document>: <message>}. */
        private List<String> dependencyIssues() {
            var run = cli.run("at-task", "lint");
            return ((List<?>) run.jsonObject().get("issues")).stream().map(i -> (Map<?, ?>) i)
                    .filter(i -> i.get("message").toString().startsWith("depends-on"))
                    .map(i -> i.get("severity") + " " + i.get("document") + ": " + i.get("message")).toList();
        }

        private String group(String key) {
            return String.valueOf(json("group", "show", key).get("handle"));
        }

        @Test
        void aTaskOfAnEnabledGroupDependingOnADisabledGroupIsWarned() {
            ok("group", "create", "--key", "parked", "--title", "Parked");
            ok("group", "create", "--key", "p1", "--title", "P1");
            ok("create", "--title", "Open point", "--group", "parked");
            ok("create", "--title", "Uses it", "--group", "p1", "--depends-on", "T-0001");
            assertEquals(List.of(), dependencyIssues());

            ok("group", "disable", "parked", "--revision", "1");

            assertEquals(List.of("warning T-0002: depends-on T-0001 is in the disabled Group " + group("parked")
                    + "."), dependencyIssues());
        }

        @Test
        void aDoneTargetIsWarnedToo() {
            ok("group", "create", "--key", "parked", "--title", "Parked");
            ok("group", "create", "--key", "p1", "--title", "P1");
            ok("create", "--title", "Open point", "--group", "parked", "--review", "none");
            ok("create", "--title", "Uses it", "--group", "p1", "--depends-on", "T-0001");
            done("T-0001");
            ok("group", "disable", "parked", "--revision", "1");

            assertEquals(1, dependencyIssues().size(), dependencyIssues()::toString);
        }

        @Test
        void setsAndLoopsAreWarnedOnEitherSide() {
            ok("group", "create", "--key", "parked", "--title", "Parked");
            ok("group", "create", "--key", "p1", "--title", "P1");
            ok("create", "--body", "{\"type\": \"set\", \"title\": \"Items\", \"group\": \"parked\", "
                    + "\"generator\": {\"list\": [\"x\"]}}");
            ok("create", "--title", "Open point", "--group", "parked");
            ok("create", "--body", "{\"title\": \"Uses the Set\", \"group\": \"p1\", \"depends-on\": [\"S-0001\"]}");
            ok("create", "--body", "{\"type\": \"loop\", \"title\": \"Each\", \"group\": \"p1\", "
                    + "\"depends-on\": [\"T-0001\"], \"for-each\": {\"set\": \"S-0001\"}, "
                    + "\"do\": [{\"title\": \"Item\"}]}");
            ok("group", "disable", "parked", "--revision", "1");

            String g = group("parked");
            assertEquals(List.of("warning L-0001: depends-on T-0001 is in the disabled Group " + g + ".",
                    "warning T-0002: depends-on S-0001 is in the disabled Group " + g + "."), dependencyIssues());
        }

        @Test
        void noWarningWhenBothGroupsAreEnabledOrBothDisabled() {
            ok("group", "create", "--key", "parked", "--title", "Parked");
            ok("group", "create", "--key", "p1", "--title", "P1");
            ok("create", "--title", "Open point", "--group", "parked");
            ok("create", "--title", "Uses it", "--group", "p1", "--depends-on", "T-0001");
            ok("create", "--title", "Also parked", "--group", "parked", "--depends-on", "T-0001");
            assertEquals(List.of(), dependencyIssues());

            ok("group", "disable", "parked", "--revision", "1");
            ok("group", "disable", "p1", "--revision", "1");

            assertEquals(List.of(), dependencyIssues());
        }

        @Test
        void aBacklogKeptLastGetsTheWarningAndTheLaterGroupError() throws IOException {
            ok("group", "create", "--key", "backlog", "--title", "Backlog");
            ok("group", "create", "--key", "p1", "--title", "P1");
            ok("create", "--title", "Open point", "--group", "backlog");
            ok("create", "--title", "Uses it", "--group", "p1", "--depends-on", "T-0001");
            ok("group", "disable", "backlog", "--revision", "1");
            String g = group("backlog");
            // moved last by hand: reorder refuses the move over the dependency
            var file = ws.resolve("tasks/" + g + "-backlog.md");
            Files.writeString(file, Files.readString(file).replace("key: backlog\n", "key: backlog\norder: 100\n"));

            assertEquals(List.of("error T-0002: depends-on T-0001 is in a later Group.",
                    "warning T-0002: depends-on T-0001 is in the disabled Group " + g + "."), dependencyIssues());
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
