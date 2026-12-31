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
 * {@code at-review} against the real {@code at-task}, in a scratch Workspace (The review Executable): the doc Tool
 * cannot depend on the task Tool, so the crossing is tested here, where both are on the class path. The chain of
 * calls is at-review, at-task, at-doc.
 */
class ReviewExecutableCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness task;
    private CliHarness doc;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        task.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
    }

    private Map<String, Object> ok(CliHarness cli, String executable, String... args) {
        var run = cli.run(executable, "at-task".equals(executable) ? WithoutPreflight.args(args) : args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private void fails(int exit, String expected, CliHarness cli, String executable, String... args) {
        var run = cli.run(executable, "at-task".equals(executable) ? WithoutPreflight.args(args) : args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        var detail = String.valueOf(run.problem().get("detail"));
        assertTrue(detail.contains(expected), detail);
    }

    /** T-0001, worked on and finished, so it waits for a review of this kind. */
    private void inReview(String review) {
        // A human creates the Task without a Preflight, which only a human omits.
        task.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:planner");
        ok(task, "at-task", "create", "--title", "Build", "--review", review);
        task.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:coder");
        ok(task, "at-task", "next", "--claim");
        assertEquals("in-review", ok(task, "at-task", "finish", "T-0001").get("status"));
    }

    private String status(String handle) {
        return String.valueOf(((Map<?, ?>) ok(doc, "at-doc", "show", handle).get("frontmatter")).get("status"));
    }

    private String reviewer(String author) {
        doc.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author);
        return author;
    }

    @Test
    void anAgentsApprovalMakesTheTaskDone() {
        inReview("agent");
        reviewer("agent:reviewer");

        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");
        var result = ok(doc, "at-review", "submit", report, "--revision", "1");

        assertEquals("approved", status(report));
        assertEquals("done", ((Map<?, ?>) result.get("task")).get("status"));
        assertEquals("done", ok(task, "at-task", "show", "T-0001").get("status"));
    }

    @Test
    void aHumanApprovesAndLinksAnApprovingDraftInOneSubmit() {
        inReview("human");
        reviewer("human:boss");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");

        var result = ok(doc, "at-review", "submit", report, "--revision", "1");

        var fm = (Map<?, ?>) ok(doc, "at-doc", "show", report).get("frontmatter");
        assertEquals("approved", fm.get("status"));
        assertEquals(Map.of("by", "human:boss", "at", "2026-11-10T09:00:00.000000000Z", "revision", 2L), fm.get("approved"));
        assertEquals("approved", ((Map<?, ?>) result.get("report")).get("status"));
        assertEquals("done", ok(task, "at-task", "show", "T-0001").get("status"));
    }

    @Test
    void aVerdictChangedInTheDraftDecidesAtSubmit() throws IOException {
        inReview("agent");
        reviewer("agent:reviewer");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");
        var path = ws.resolve((String) ok(doc, "at-doc", "show", report).get("path"));
        Files.writeString(path, Files.readString(path).replace("verdict: approved", "verdict: changes-requested"));
        ok(doc, "at-review", "revise", report, "--revision", "1");

        ok(doc, "at-review", "submit", report, "--revision", "2");

        assertEquals("review", status(report));
        var shown = ok(task, "at-task", "show", "T-0001");
        assertEquals("open", shown.get("status"));
        assertEquals(1L, shown.get("rework"));
    }

    @Test
    void requestedChangesReopenTheTaskWithTheReportAsInput() {
        inReview("agent");
        reviewer("agent:reviewer");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "changes-requested")
                .get("handle");

        ok(doc, "at-review", "submit", report, "--revision", "1");

        assertEquals("review", status(report));
        var shown = ok(task, "at-task", "show", "T-0001");
        assertEquals("open", shown.get("status"));
        assertEquals(1L, shown.get("rework"));
        assertTrue(String.valueOf(shown.get("inputs")).contains("review"), String.valueOf(shown.get("inputs")));
        fails(5, "T-0001 is ready, not in-review", doc, "at-review", "create", "--task", "T-0001", "--verdict",
                "approved");
    }

    @Test
    void aHumanReviewNeedsAHumansReportAndASecondSubmitLinksIt() {
        inReview("human");
        reviewer("agent:reviewer");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");

        fails(5, "needs a human's review", doc, "at-review", "submit", report, "--revision", "1");
        assertEquals("approved", status(report));
        assertEquals("in-review", ok(task, "at-task", "show", "T-0001").get("status"));

        reviewer("human:boss");
        var mine = (String) ok(doc, "at-review", "supersede", report, "--revision", "2").get("handle");
        ok(doc, "at-review", "approve", mine, "--revision", "1");
        ok(doc, "at-review", "submit", mine, "--revision", "2");
        assertEquals("done", ok(task, "at-task", "show", "T-0001").get("status"));
        fails(5, mine, doc, "at-review", "submit", report, "--revision", "3");
    }

    @Test
    void theHumanPathIsCreateApproveSubmit() {
        inReview("human");
        reviewer("human:boss");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");

        ok(doc, "at-review", "approve", report, "--revision", "1");
        assertEquals("in-review", ok(task, "at-task", "show", "T-0001").get("status"));
        ok(doc, "at-review", "submit", report, "--revision", "2");

        assertEquals("done", ok(task, "at-task", "show", "T-0001").get("status"));
    }

    @Test
    void reviewSubmitNamesAtReviewSubmitForADraft() {
        inReview("agent");
        reviewer("agent:reviewer");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");

        fails(5, report + " is a draft; submit it first: at-review submit " + report + " --revision 1", task,
                "at-task", "review", "submit", "T-0001", "--report", report, "--revision", "1");
    }

    @Test
    void createPinsTheTasksCurrentRevision() {
        inReview("agent");
        reviewer("agent:reviewer");
        long revision = (Long) ok(task, "at-task", "show", "T-0001").get("revision");
        assertEquals(3L, revision);

        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");

        var refs = (List<?>) ((Map<?, ?>) ok(doc, "at-doc", "show", report).get("frontmatter")).get("refs");
        assertEquals(revision, ((Map<?, ?>) refs.get(0)).get("revision"));
    }

    @Test
    void theHumansOwnReportWorksAtOnceAfterTheAgentsApproval() {
        inReview("agent+human");
        reviewer("agent:reviewer");
        // an Agent's way: at-doc leaves its approving report in review
        var agents = (String) ok(doc, "at-doc", "create", "--type", "review-report", "--title", "Review", "--ref",
                "reviews=T-0001@3", "--field", "verdict=approved").get("handle");
        ok(doc, "at-doc", "submit", agents, "--revision", "1");
        reviewer("human:boss");
        fails(4, agents, doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved");
        task.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:reviewer");
        assertEquals("in-review", ok(task, "at-task", "review", "submit", "T-0001", "--report", agents,
                "--revision", "2").get("status"));

        var mine = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");
        fails(4, mine, doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved");
        assertEquals(0L, ok(doc, "at-doc", "lint").get("errors"));
        ok(doc, "at-review", "submit", mine, "--revision", "1");

        assertEquals("done", ok(task, "at-task", "show", "T-0001").get("status"));
        assertEquals("review", status(agents));
        assertEquals("approved", status(mine));
        assertEquals(0L, ok(doc, "at-doc", "lint").get("errors"));
        assertEquals(List.of(agents, mine), ((List<?>) ok(task, "at-task", "review", "list", "T-0001").get("reviews"))
                .stream().map(r -> ((Map<?, ?>) r).get("report")).toList());
    }

    @Test
    void reviewListNamesTheLinkedReportsOnly() {
        inReview("agent+human");
        assertEquals(List.of(), ok(task, "at-task", "review", "list", "T-0001").get("reviews"));
        ok(task, "at-task", "log", "T-0001", "--message", "approved in REVIEW-0009");
        reviewer("agent:reviewer");
        ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved");
        assertEquals(List.of(), ok(task, "at-task", "review", "list", "T-0001").get("reviews"));
        ok(doc, "at-review", "submit", "REVIEW-0001", "--revision", "1");
        ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "changes-requested");
        ok(doc, "at-review", "submit", "REVIEW-0002", "--revision", "1");

        var listed = ok(task, "at-task", "review", "list", "T-0001");

        assertEquals("T-0001", listed.get("task"));
        assertEquals(List.of("REVIEW-0001", "REVIEW-0002"), ((List<?>) listed.get("reviews")).stream()
                .map(r -> ((Map<?, ?>) r).get("report")).toList());
        var md = task.run("at-task", "review", "list", "T-0001", "--format", "md").stdout();
        assertTrue(md.contains("| REVIEW-0002 | 2026-11-10T09:00:00.000000000Z | agent:reviewer | changes requested in "
                + "REVIEW-0002 "), md);
        fails(3, "T-0042", task, "at-task", "review", "list", "T-0042");
    }

    @Test
    void aReportOnAReworkedTaskNeedsNoSupersedesRef() {
        inReview("agent");
        reviewer("agent:reviewer");
        var first = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "changes-requested")
                .get("handle");
        ok(doc, "at-review", "submit", first, "--revision", "1");
        ok(task, "at-task", "next", "--claim");
        ok(task, "at-task", "finish", "T-0001");

        var second = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");
        ok(doc, "at-review", "submit", second, "--revision", "1");

        assertEquals("done", ok(task, "at-task", "show", "T-0001").get("status"));
        assertEquals("review", status(first));
    }

    @Test
    void agentPlusHumanRenewsThePinAfterTheAgentsLink() throws IOException {
        inReview("agent+human");
        reviewer("agent:reviewer");
        var agents = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");
        assertEquals("in-review", ((Map<?, ?>) ok(doc, "at-review", "submit", agents, "--revision", "1")
                .get("task")).get("status"));

        // the Agent's link raised the Task to revision 4; the human's successor copies the Pin at 3
        reviewer("human:boss");
        var mine = (String) ok(doc, "at-review", "supersede", agents, "--revision", "2").get("handle");
        fails(4, mine + " is pinned at T-0001 revision 3, which is now at 4; read what changed with at-task show "
                + "T-0001, add \"revision: 4\" to its reviews ref", doc, "at-review", "submit", mine,
                "--revision", "1");
        assertEquals("draft", status(mine));

        var path = ws.resolve((String) ok(doc, "at-doc", "show", mine).get("path"));
        Files.writeString(path, Files.readString(path).replace("    revision: 3\n", "    revision: 4\n"));
        ok(doc, "at-review", "revise", mine, "--revision", "1");
        ok(doc, "at-review", "approve", mine, "--revision", "2");
        ok(doc, "at-review", "submit", mine, "--revision", "3");
        assertEquals("done", ok(task, "at-task", "show", "T-0001").get("status"));
    }

    @Test
    void atTaskListsTheHistorySinceAStalePin() {
        inReview("human");
        reviewer("human:boss");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");
        ok(doc, "at-review", "approve", report, "--revision", "1");
        ok(task, "at-task", "log", "T-0001", "--message", "one more thing");
        ok(task, "at-task", "update", "T-0001", "--revision", "3", "--title", "Build it");

        var run = task.run("at-task", "review", "submit", "T-0001", "--report", report, "--revision", "2");

        assertEquals(4, run.exit(), run.stderr());
        assertEquals(List.of(3L, 4L), List.of(run.problem().get("pinned"), run.problem().get("current")));
        assertEquals(2, ((List<?>) run.problem().get("history")).size(), run.stderr());
        assertTrue(String.valueOf(run.problem().get("detail")).endsWith("start a successor with at-review supersede "
                + report + " --revision 2 and renew the Pin (\"revision: 4\") there"), run.stderr());
    }

    @Test
    void anUnknownTaskKeepsAtTasksExitCode() {
        reviewer("agent:reviewer");

        var run = doc.run("at-review", "create", "--task", "T-0042", "--verdict", "approved");

        assertEquals(3, run.exit(), run.stderr());
        assertEquals(List.of(), ok(doc, "at-doc", "find", "--type", "review-report").get("documents"));
    }
}
