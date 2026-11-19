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
        var run = cli.run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private void fails(int exit, String expected, CliHarness cli, String executable, String... args) {
        var run = cli.run(executable, args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        var detail = String.valueOf(run.problem().get("detail"));
        assertTrue(detail.contains(expected), detail);
    }

    /** T-0001, worked on and finished, so it waits for a review of this kind. */
    private void inReview(String review) {
        ok(task, "at-task", "create", "--title", "Build", "--review", review);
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

        assertEquals("review", status(report));
        assertEquals("done", ((Map<?, ?>) result.get("task")).get("status"));
        assertEquals("done", ok(task, "at-task", "show", "T-0001").get("status"));
    }

    @Test
    void requestedChangesReopenTheTaskWithTheReportAsInput() {
        inReview("agent");
        reviewer("agent:reviewer");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "changes-requested")
                .get("handle");

        ok(doc, "at-review", "submit", report, "--revision", "1");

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
        assertEquals("review", status(report));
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
    void reviewSubmitNamesAtReviewForADraft() {
        inReview("agent");
        reviewer("agent:reviewer");
        var report = (String) ok(doc, "at-review", "create", "--task", "T-0001", "--verdict", "approved")
                .get("handle");

        fails(5, report + " is a draft; submit it first: at-review submit " + report + " --revision 1", task,
                "at-task", "review", "submit", "T-0001", "--report", report);
    }

    @Test
    void anUnknownTaskKeepsAtTasksExitCode() {
        reviewer("agent:reviewer");

        var run = doc.run("at-review", "create", "--task", "T-0042", "--verdict", "approved");

        assertEquals(3, run.exit(), run.stderr());
        assertEquals(List.of(), ok(doc, "at-doc", "find", "--type", "review-report").get("documents"));
    }
}
