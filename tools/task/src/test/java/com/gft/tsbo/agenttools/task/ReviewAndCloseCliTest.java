package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The review and the closing of a Group: the warnings of {@code lint} and the opt-out {@code review-and-close}. */
class ReviewAndCloseCliTest {

    private static final String DETAIL = "group-detail";
    private static final String REVIEW = "group-review";
    private static final String CLOSE = "group-close";

    @TempDir
    Path dir;

    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        var ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        ok("group", "create", "--key", "a", "--title", "A");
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

    private String groupRevision() {
        return String.valueOf(json("group", "show", "a").get("revision"));
    }

    /** Creates a Task of Group a and returns its Handle; {@code type} null for an ordinary one. */
    private String task(String type, String... dependsOn) {
        return add("a", type, dependsOn);
    }

    private String add(String group, String type, String... dependsOn) {
        var args = new ArrayList<>(List.of("create", "--title", "T", "--group", group, "--review", "none"));
        if (type != null) {
            args.addAll(List.of("--task-type", type));
        }
        for (var dep : dependsOn) {
            args.addAll(List.of("--depends-on", dep));
        }
        return String.valueOf(json(args.toArray(String[]::new)).get("handle"));
    }

    private String done(String handle) {
        ok("start", handle, "--revision", revision(handle));
        ok("finish", handle, "--summary", "done");
        return handle;
    }

    /** The warnings about a Group's review and closing, as {@code <document>: <message>}. */
    private List<String> warnings(String... entries) {
        var args = new ArrayList<>(List.of("lint"));
        args.addAll(List.of(entries));
        return ((List<?>) json(args.toArray(String[]::new)).get("issues")).stream().map(i -> (Map<?, ?>) i)
                .filter(i -> String.valueOf(i.get("message")).contains("group-review")
                        || String.valueOf(i.get("message")).contains("group-close"))
                .peek(i -> assertEquals("warning", i.get("severity")))
                .map(i -> i.get("document") + ": " + i.get("message")).toList();
    }

    @Test
    void aDetailedGroupWithoutAReviewOrAClosingIsReportedOnTheGroup() {
        String detail = task(DETAIL);
        assertEquals(List.of(), warnings(), "its detailing is not done yet");

        done(detail);
        var missing = warnings();
        assertEquals(2, missing.size(), missing.toString());
        assertTrue(missing.stream().allMatch(w -> w.startsWith("G-0001: ") && w.contains(detail)), missing.toString());
        assertEquals(missing, warnings("G-0001"));
        assertEquals(List.of(), warnings(detail));

        String review = task(REVIEW, detail);
        assertEquals(1, warnings().size());
        String close = task(CLOSE, review);
        assertEquals(List.of(), warnings());

        ok("cancel", close, "--revision", revision(close));
        assertTrue(warnings().get(0).contains("no " + CLOSE), "a cancelled one does not count");
    }

    @Test
    void aGroupWithoutItsOwnDetailTaskStaysQuiet() {
        String ordinary = done(task(null));
        done(task(DETAIL, ordinary)); // it details another Group

        assertEquals(List.of(), warnings());
    }

    @Test
    void theOptOutIsSetShownAndRemovedWithoutTouchingTheTasks() {
        String detail = done(task(DETAIL));
        String open = task(null, detail);
        String before = revision(open);

        assertEquals("none", json("group", "update", "a", "--revision", groupRevision(), "--review-and-close", "none")
                .get("review-and-close"));
        assertEquals("none", json("group", "show", "a").get("review-and-close"));
        assertEquals(List.of(), warnings());

        assertFalse(json("group", "update", "a", "--revision", groupRevision(), "--unset", "review-and-close")
                .containsKey("review-and-close"));
        assertEquals(2, warnings().size());
        assertEquals(before, revision(open));

        assertEquals("none", json("group", "create", "--key", "b", "--title", "B", "--review-and-close", "none")
                .get("review-and-close"));
        done(add("b", DETAIL));
        assertEquals(2, warnings().size(), "those of Group a only");
        fails(2, "group", "update", "a", "--revision", groupRevision(), "--review-and-close", "later");
        fails(2, "group", "update", "a", "--revision", groupRevision(), "--unset", "title");
    }

    @Test
    void anUpdateWithoutTheOptOutKeepsIt() {
        ok("group", "update", "a", "--revision", groupRevision(), "--review-and-close", "none");

        assertEquals("none", json("group", "update", "a", "--revision", groupRevision(), "--title", "New")
                .get("review-and-close"));
    }

    @Test
    void aTaskNeitherBeforeNorAfterTheReviewIsNamed() {
        String first = task(null);
        String second = task(null, first);
        String review = task(REVIEW, second);
        String fix = task(null, review);
        String close = task(CLOSE, review, fix);
        assertEquals(List.of(), warnings(), "first counts through second, fix comes after the review");

        String beside = task(null);
        String besideToo = task(null, first);
        var found = warnings();
        assertEquals(2, found.size(), found.toString());
        for (int i = 0; i < 2; i++) {
            assertTrue(found.get(i).startsWith((i == 0 ? review : close) + ": "), found.toString());
            assertTrue(found.get(i).contains(beside + ", " + besideToo), found.toString());
            assertFalse(found.get(i).contains(fix), found.toString());
        }
        assertEquals(1, warnings(review).size());

        for (var handle : List.of(beside, besideToo)) {
            ok("cancel", handle, "--revision", revision(handle));
        }
        assertEquals(List.of(), warnings(), "cancelled Tasks do not count");
    }

    @Test
    void aClosingThatDoesNotWaitForTheReviewOrAFixTaskIsReported() {
        String work = task(null);
        String review = task(REVIEW, work);
        String fix = task(null, review);
        String close = task(CLOSE, work);

        var found = warnings();
        assertEquals(1, found.size(), found.toString());
        assertTrue(found.get(0).startsWith(close + ": ") && found.get(0).contains(review + ", " + fix),
                found.toString());

        done(work);
        done(close);
        assertEquals(List.of(), warnings(), "a done closing ends the check");
    }

    @Test
    void theOrderIsCheckedInAGroupThatOptsOut() {
        ok("group", "update", "a", "--revision", groupRevision(), "--review-and-close", "none");
        String work = task(null);
        String review = task(REVIEW);

        assertTrue(warnings().get(0).startsWith(review + ": ") && warnings().get(0).contains(work));
    }

    @Test
    void aDependencyThroughACancelledTaskDoesNotCount() {
        String work = task(null);
        String dropped = task(null, work);
        String review = task(REVIEW, dropped);
        ok("cancel", dropped, "--revision", revision(dropped));

        assertTrue(warnings(review).get(0).contains(work), warnings().toString());
    }

    @Test
    void setsAndLoopsCountInstanceTasksAndCallablesDoNot() {
        ok("create", "--body", "{\"type\": \"set\", \"title\": \"S\", \"group\": \"a\", "
                + "\"generator\": {\"list\": [{\"path\": \"x\"}, {\"path\": \"y\"}]}}");
        ok("create", "--body", "{\"title\": \"C\", \"group\": \"a\", \"command\": \"ls\", \"callable\": true}");
        ok("create", "--body", "{\"type\": \"loop\", \"title\": \"L\", \"group\": \"a\", \"for-each\": "
                + "{\"set\": \"S-0001\", \"as\": \"file\"}, "
                + "\"do\": [{\"title\": \"One\", \"review\": \"none\"}]}");
        String review = task(REVIEW);
        assertTrue(warnings(review).get(0).contains("L-0001") && warnings(review).get(0).contains("S-0001"),
                warnings().toString());

        ok("update", review, "--revision", revision(review), "--depends-on", "L-0001");
        assertEquals(List.of(), warnings());
        ok("next");
        assertTrue(ok("list", "--all").stdout().contains("\"title\": \"One\""), "the Loop is expanded");
        assertEquals(List.of(), warnings(), "its Instance Tasks are covered by it");
    }

    @Test
    void aSetComesBeforeWhatIteratesItAndALoopBeforeTheSetOfItsOutputs() {
        ok("create", "--body", "{\"type\": \"set\", \"title\": \"S\", \"group\": \"a\", "
                + "\"generator\": {\"list\": [{\"path\": \"x\"}]}}");
        ok("create", "--body", "{\"type\": \"set\", \"title\": \"Inner\", \"group\": \"a\", "
                + "\"generator\": {\"list\": [{\"path\": \"y\"}]}}");
        ok("create", "--body", "{\"type\": \"loop\", \"title\": \"L\", \"group\": \"a\", \"for-each\": "
                + "{\"set\": \"S-0001\", \"as\": \"a\"}, \"do\": [{\"type\": \"loop\", \"title\": \"N\", \"for-each\": "
                + "{\"set\": \"S-0002\", \"as\": \"b\"}, \"do\": [{\"title\": \"One\", \"review\": \"none\"}]}]}");
        ok("create", "--body", "{\"type\": \"set\", \"title\": \"Out\", \"group\": \"a\", "
                + "\"generator\": {\"outputs-of\": \"L-0001\"}}");
        String review = task(REVIEW, "S-0003");

        assertEquals(List.of(), warnings(review));
    }

    @Test
    void whatTheTemplatesOfTheseTasksNeedAreAgentCommands() throws IOException {
        var contract = Files.readString(Path.of("src/main/resources/openapi.yaml"));
        for (var operation : List.of("create", "update", "lint")) {
            assertTrue(contract.contains("operationId: " + operation + "\n      tags: [at-task]\n      x-agent: true\n"),
                    operation);
        }
        assertFalse(contract.contains("operationId: cancel\n      tags: [at-task]\n      x-agent"));

        String task = task(null);
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:reviewer");
        fails(5, "update", task, "--revision", revision(task), "--preflight", "none");
    }
}
