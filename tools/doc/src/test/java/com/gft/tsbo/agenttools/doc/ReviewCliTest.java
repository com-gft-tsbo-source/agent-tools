package com.gft.tsbo.agenttools.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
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
 * {@code at-review} end to end, in a scratch Workspace, with {@link FakeTaskModule} in place of {@code at-task}
 * (The review Executable): Review Reports bound to the Task under review, {@code submit} handing the verdict to
 * {@code at-task review submit}, and the {@code reviews} lint rule.
 */
class ReviewCliTest {

    private static final String T13 = "T-0013";
    private static final String T13_ID = "T-01M7MWR2BA5AAF4ZFV9R4MQZ5K";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:reviewer");
        FakeTaskModule.reset();
        FakeTaskModule.task(T13, T13_ID, "in-review");
    }

    private CliHarness.Run run(String executable, String... args) {
        return cli.run(executable, args);
    }

    private Map<String, Object> ok(String executable, String... args) {
        var run = run(executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private void fails(int exit, String expected, String executable, String... args) {
        var run = run(executable, args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        var detail = String.valueOf(run.problem().get("detail"));
        assertTrue(detail.contains(expected), detail);
    }

    private String report(String verdict) {
        return (String) ok("at-review", "create", "--task", T13, "--verdict", verdict).get("handle");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fm(String handle) {
        return (Map<String, Object>) ok("at-doc", "show", handle).get("frontmatter");
    }

    private void edit(String handle, String from, String to) throws IOException {
        var path = ws.resolve((String) ok("at-doc", "show", handle).get("path"));
        var text = Files.readString(path);
        assertTrue(text.contains(from), text);
        Files.writeString(path, text.replace(from, to));
    }

    @SuppressWarnings("unchecked")
    private List<String> lint(String executable, String handle) {
        var run = run(executable, "lint", handle);
        var tree = run.exit() == 0 ? run.jsonObject() : (Map<String, Object>) run.problem();
        var issues = (List<Map<String, Object>>) tree.get("issues");
        return issues == null ? List.of() : issues.stream().map(i -> i.get("severity") + ": " + i.get("message"))
                .toList();
    }

    @Nested
    class Create {

        @Test
        void writesADraftBoundToTheTaskWithItsSkeleton() throws IOException {
            var result = ok("at-review", "create", "--task", T13, "--verdict", "approved");

            assertEquals("REVIEW-0001", result.get("handle"));
            assertEquals("docs/review-report/REVIEW-0001-review-of-t-0013.md", result.get("path"));
            var fm = fm("REVIEW-0001");
            assertEquals("Review of T-0013", fm.get("title"));
            assertEquals("draft", fm.get("status"));
            assertEquals("agent:reviewer", fm.get("author"));
            assertEquals(List.of(Map.of("id", T13, "rel", "reviews")), fm.get("refs"));
            assertEquals("approved", fm.get("verdict"));
            var text = Files.readString(ws.resolve((String) result.get("path")));
            assertTrue(text.endsWith("---\n# Review of T-0013\n\n## Summary\n\n## Findings\n\n## Requested changes\n"),
                    text);
            assertEquals(List.of(), lint("at-review", "REVIEW-0001"));
            assertEquals(List.of("show " + T13), FakeTaskModule.calls());
        }

        @Test
        void takesATitleAndFurtherRefs() {
            ok("at-spec", "create", "--type", "spec", "--title", "Parser");

            ok("at-review", "create", "--task", T13, "--verdict", "changes-requested", "--title", "Second look",
                    "--ref", "depends-on=SPEC-0001");

            var fm = fm("REVIEW-0001");
            assertEquals("Second look", fm.get("title"));
            assertEquals("changes-requested", fm.get("verdict"));
            assertEquals(2, ((List<?>) fm.get("refs")).size());
        }

        @Test
        void aWorkspaceSkeletonOverridesTheBuiltInOneAndOnlyTheTitleIsFilledIn() throws IOException {
            Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.writeString(ws.resolve(".agent-tools/types/review-report.body.md"),
                    "Report: {{.title}} {{.verdict}}\n");

            report("approved");

            assertEquals("Report: Review of T-0013 {{.verdict}}\n",
                    ok("at-review", "show", "REVIEW-0001").get("body"));
        }

        @Test
        void refusesATaskThatIsNotInReview() {
            FakeTaskModule.task("T-0014", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5M", "in-progress");

            fails(5, "T-0014 is in-progress, not in-review", "at-review", "create", "--task", "T-0014",
                    "--verdict", "approved");
            fails(3, "No Task T-0099", "at-review", "create", "--task", "T-0099", "--verdict", "approved");
            assertFalse(Files.exists(ws.resolve("docs/review-report")));
        }

        @Test
        void refusesASecondOpenReportForTheTaskNamingIt() {
            var first = report("approved");

            fails(4, first, "at-review", "create", "--task", T13, "--verdict", "approved");
            fails(4, first, "at-review", "create", "--task", T13_ID, "--verdict", "approved");
            ok("at-review", "submit", first, "--revision", "1");
            fails(4, first, "at-review", "create", "--task", T13, "--verdict", "approved");

            ok("at-review", "approve", first, "--revision", "2");
            assertEquals("REVIEW-0002", report("changes-requested"));
        }

        @Test
        void anOpenSuccessorCountsAndASupersededReportDoesNot() {
            var first = report("approved");
            ok("at-review", "approve", first, "--revision", "1");
            var successor = (String) ok("at-review", "supersede", first, "--revision", "2").get("handle");

            fails(4, successor, "at-review", "create", "--task", T13, "--verdict", "approved");

            ok("at-review", "approve", successor, "--revision", "1");
            assertEquals("superseded", fm(first).get("status"));
            assertEquals("REVIEW-0003", report("changes-requested"));
        }

        @Test
        void hasNoTypeFlagAndRefusesBrokenInput() {
            var help = run("at-review", "create", "--help").stdout();
            assertTrue(help.contains("--task") && help.contains("--verdict"), help);
            assertFalse(help.contains("--type"), help);

            assertEquals(2, run("at-review", "create", "--task", T13, "--verdict", "fine").exit());
            assertEquals(2, run("at-review", "create", "--verdict", "approved").exit());
            fails(2, "--ref", "at-review", "create", "--task", T13, "--verdict", "approved", "--ref", "SPEC-1");
            assertEquals(List.of(), FakeTaskModule.calls().stream().filter(c -> c.startsWith("review")).toList());
        }

        @Test
        void markdownIsATableOfTheNewReport() {
            var md = run("at-review", "create", "--task", T13, "--verdict", "approved", "--format", "md").stdout();

            assertTrue(md.startsWith("| field "), md);
            assertTrue(md.contains("| handle   | REVIEW-0001 "), md);
        }
    }

    @Nested
    class Submit {

        @Test
        void aDraftIsSubmittedThenLinked() {
            var report = report("approved");

            var result = ok("at-review", "submit", report, "--revision", "1");

            assertEquals("review", fm(report).get("status"));
            assertEquals(List.of("show " + T13, "show " + T13, "review.submit " + T13 + " " + report),
                    FakeTaskModule.calls());
            @SuppressWarnings("unchecked")
            var submitted = (Map<String, Object>) result.get("report");
            assertEquals(report, submitted.get("handle"));
            assertEquals("review", submitted.get("status"));
            @SuppressWarnings("unchecked")
            var task = (Map<String, Object>) result.get("task");
            assertEquals("done", task.get("state"));
        }

        @Test
        void aReviewedOrApprovedReportIsOnlyLinked() {
            var report = report("approved");
            ok("at-review", "approve", report, "--revision", "1");
            FakeTaskModule.reset();
            FakeTaskModule.task(T13, T13_ID, "in-review");

            ok("at-review", "submit", report, "--revision", "2");

            assertEquals("approved", fm(report).get("status"));
            assertEquals(List.of("show " + T13, "review.submit " + T13 + " " + report), FakeTaskModule.calls());
        }

        @Test
        void aReportByTaskIdIsLinkedToThatId() throws IOException {
            var report = (String) ok("at-review", "create", "--task", T13_ID, "--verdict", "approved")
                    .get("handle");

            ok("at-review", "submit", report, "--revision", "1");

            assertTrue(FakeTaskModule.calls().contains("review.submit " + T13_ID + " " + report),
                    FakeTaskModule.calls().toString());
        }

        @Test
        void aTaskNotInReviewRefusesBeforeAnythingIsWritten() {
            var report = report("approved");
            FakeTaskModule.task(T13, T13_ID, "done");

            fails(5, "T-0013 is done, not in-review", "at-review", "submit", report, "--revision", "1");

            assertEquals("draft", fm(report).get("status"));
            assertFalse(FakeTaskModule.calls().stream().anyMatch(c -> c.startsWith("review")));
        }

        @Test
        void aFailedCallKeepsItsExitCodeAndASecondSubmitLinks() {
            var report = report("approved");
            FakeTaskModule.refuseNextReview(new ToolException(Problem.rejected("T-0013 needs a human's review.")));

            fails(5, "needs a human's review", "at-review", "submit", report, "--revision", "1");
            assertEquals("review", fm(report).get("status"));

            ok("at-review", "submit", report, "--revision", "2");
            assertEquals(2, FakeTaskModule.calls().stream().filter(c -> c.startsWith("review.submit")).count());
        }

        @Test
        void aSupersededReportIsRefusedNamingItsSuccessor() {
            var report = report("approved");
            ok("at-review", "approve", report, "--revision", "1");
            var successor = (String) ok("at-review", "supersede", report, "--revision", "2").get("handle");
            ok("at-review", "approve", successor, "--revision", "1");

            fails(5, successor, "at-review", "submit", report, "--revision", "3");
        }

        @Test
        void aStaleRevisionIsAConflict() {
            var report = report("approved");
            ok("at-review", "submit", report, "--revision", "1");

            fails(4, "revision 2", "at-review", "submit", report, "--revision", "1");
        }

        @Test
        void approveNeverCallsAtTask() {
            var report = report("approved");
            FakeTaskModule.reset();

            ok("at-review", "approve", report, "--revision", "1");

            assertEquals(List.of(), FakeTaskModule.calls());
        }

        @Test
        void markdownShowsTheReportAndTheTask() {
            var report = report("approved");

            var md = run("at-review", "submit", report, "--revision", "1", "--format", "md").stdout();

            assertTrue(md.contains("REVIEW-0001") && md.contains("T-0013"), md);
        }
    }

    @Nested
    class Ownership {

        @Test
        void atDocNoLongerWritesReviewReports() {
            fails(2, "Use at-review create", "at-doc", "create", "--type", "review-report", "--title", "R",
                    "--ref", "reviews=T-0013", "--field", "verdict=approved");
            var report = report("approved");
            for (var command : List.of("revise", "submit", "approve", "rework", "supersede", "reanchor")) {
                fails(2, "at-review " + command + " " + report, "at-doc", command, report, "--revision", "1");
            }
        }

        @Test
        void atReviewWritesAndReadsOnlyReviewReports() {
            ok("at-spec", "create", "--type", "adr", "--title", "Use records");
            ok("at-doc", "create", "--type", "analysis", "--title", "Parser");

            fails(2, "at-doc show", "at-review", "show", "ANALYSIS-0001");
            fails(2, "at-review", "at-review", "submit", "ANALYSIS-0001", "--revision", "1");
            fails(2, "at-spec approve", "at-review", "approve", "ADR-0001", "--revision", "1");
            fails(2, "at-doc lint", "at-review", "lint", "ADR-0001");
        }

        @Test
        void atDocStillReadsAndLintsReviewReports() {
            var report = report("approved");

            assertEquals(report, ok("at-doc", "show", report).get("handle"));
            assertEquals(List.of(), lint("at-doc", report));
        }
    }

    @Nested
    class Reading {

        @Test
        void listAndShowTakeFiltersAndFormats() {
            report("approved");
            ok("at-review", "submit", "REVIEW-0001", "--revision", "1");
            ok("at-doc", "create", "--type", "analysis", "--title", "Parser");

            var all = run("at-review", "list", "--format", "fields:handle,status,verdict").stdout();
            assertTrue(all.contains("REVIEW-0001") && all.contains("approved"), all);
            assertFalse(all.contains("ANALYSIS"), all);
            assertEquals(0L, ok("at-review", "list", "--filter", "status = draft").get("total"));
            assertEquals(1L, ok("at-review", "list", "--filter", "verdict = approved").get("total"));
            assertEquals("REVIEW-0001 review",
                    run("at-review", "show", "REVIEW-0001", "--format", "print:{{.handle}} {{.status}}").stdout()
                            .strip());
            var help = run("at-review", "list", "--help").stdout();
            assertTrue(help.contains("verdict"), help);
        }
    }

    @Nested
    class Lint {

        @Test
        void aReportNeedsExactlyOneReviewsRefToATask() throws IOException {
            var report = report("approved");
            ok("at-review", "submit", report, "--revision", "1");
            ok("at-review", "rework", report, "--revision", "2");

            edit(report, "rel: reviews", "rel: depends-on");
            assertTrue(lint("at-doc", report).contains("error: has no 'reviews' reference to a Task."),
                    lint("at-doc", report).toString());

            edit(report, "    rel: depends-on", "    rel: reviews\n  - id: T-0014\n    rel: reviews");
            assertTrue(lint("at-review", report).contains("error: has 2 'reviews' references; a Review Report "
                    + "reviews one Task."), lint("at-review", report).toString());

            ok("at-doc", "create", "--type", "analysis", "--title", "Parser");
            edit(report, "  - id: T-0014\n    rel: reviews\n", "");
            edit(report, "id: T-0013", "id: ANALYSIS-0001");
            assertTrue(lint("at-doc", report).contains("error: its 'reviews' reference names ANALYSIS-0001, "
                    + "which is no Task."), lint("at-doc", report).toString());
        }
    }
}
