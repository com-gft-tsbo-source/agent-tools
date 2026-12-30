package com.gft.tsbo.agenttools.doc;

import com.gft.tsbo.agenttools.common.domain.document.History;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.common.usecase.LoadContract;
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
        assertFalse(detail.matches("(?s).*[^.]\\.[.;](\\s.*|$)"), "a doubled period: " + detail);
    }

    private String report(String verdict) {
        return (String) ok("at-review", "create", "--task", T13, "--verdict", verdict).get("handle");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fm(String handle) {
        return (Map<String, Object>) ok("at-doc", "show", handle).get("frontmatter");
    }

    private String text(String handle) {
        try {
            return History.description(Files.readString(ws.resolve((String) ok("at-doc", "show", handle).get("path"))));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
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
        var issues = (List<Map<String, Object>>) run.jsonObject().get("issues");
        return issues.stream().map(i -> i.get("severity") + ": " + i.get("message"))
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
            assertEquals(List.of(Map.of("id", T13_ID, "rel", "reviews", "handle", T13, "revision", 1L)),
                    fm.get("refs"));
            assertEquals("approved", fm.get("verdict"));
            var text = History.description(Files.readString(ws.resolve((String) result.get("path"))));
            assertTrue(text.endsWith(APPROVED), text);
            assertEquals(List.of(), lint("at-review", "REVIEW-0001"));
            assertEquals(List.of("show " + T13), FakeTaskModule.calls());
        }

        @Test
        void stampsTheTasksCurrentRevisionOnItsReviewsRef() {
            FakeTaskModule.revision(T13, 4);

            var report = report("approved");

            assertEquals(List.of(Map.of("id", T13_ID, "rel", "reviews", "handle", T13, "revision", 4L)),
                    fm(report).get("refs"));
        }

        @Test
        void requestingChangesLeavesTheSkeletonEmpty() throws IOException {
            var result = ok("at-review", "create", "--task", T13, "--verdict", "changes-requested");

            var text = History.description(Files.readString(ws.resolve((String) result.get("path"))));
            assertTrue(text.endsWith(EMPTY), text);
        }

        @Test
        void aWorkspaceOverridesTheApprovedSkeleton() throws IOException {
            Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.writeString(ws.resolve(".agent-tools/types/review-report.approved.body.md"),
                    "# {{.title}}\n\nLooks good.\n");
            var result = ok("at-review", "create", "--task", T13, "--verdict", "approved");

            var text = History.description(Files.readString(ws.resolve((String) result.get("path"))));
            assertTrue(text.endsWith("---\n# Review of T-0013\n\nLooks good.\n"), text);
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
        void reopenToWritesTheFieldOfTheDraft() {
            ok("at-review", "create", "--task", T13, "--verdict", "changes-requested", "--reopen-to", "draft");
            assertEquals("draft", fm("REVIEW-0001").get("reopen-to"));
        }

        @Test
        void withoutTheFlagTheFieldIsAbsent() {
            ok("at-review", "create", "--task", T13, "--verdict", "changes-requested");
            assertFalse(fm("REVIEW-0001").containsKey("reopen-to"));
        }

        @Test
        void theFieldFlagStillWritesItAlone() {
            ok("at-review", "create", "--task", T13, "--verdict", "changes-requested", "--field",
                    "reopen-to=draft");
            assertEquals("draft", fm("REVIEW-0001").get("reopen-to"));
        }

        @Test
        void reopenToIsRefusedBesideApprovedAndBesideTheFieldAndForOtherValues() {
            fails(5, "only changes-requested", "at-review", "create", "--task", T13, "--verdict", "approved",
                    "--reopen-to", "open");
            fails(5, "only changes-requested", "at-review", "create", "--task", T13, "--verdict", "approved",
                    "--reopen-to", "draft");
            fails(5, "--field reopen-to", "at-review", "create", "--task", T13, "--verdict", "changes-requested",
                    "--reopen-to", "draft", "--field", "reopen-to=draft");
            assertEquals(2, run("at-review", "create", "--task", T13, "--verdict", "changes-requested",
                    "--reopen-to", "later").exit());
            assertFalse(Files.exists(ws.resolve("docs/review-report")));
        }

        @Test
        void aWorkspaceSkeletonOverridesTheBuiltInOneAndOnlyTheTitleIsFilledIn() throws IOException {
            Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.writeString(ws.resolve(".agent-tools/types/review-report.body.md"),
                    "Report: {{.title}} {{.verdict}}\n");

            report("changes-requested");

            assertEquals("Report: Review of T-0013 {{.verdict}}\n",
                    History.description(String.valueOf(ok("at-review", "show", "REVIEW-0001").get("body"))));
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
            var first = report("changes-requested");

            fails(4, first, "at-review", "create", "--task", T13, "--verdict", "approved");
            fails(4, first, "at-review", "create", "--task", T13_ID, "--verdict", "approved");
            ok("at-doc", "submit", first, "--revision", "1");
            fails(4, first, "at-review", "create", "--task", T13, "--verdict", "approved");

            ok("at-review", "approve", first, "--revision", "2");
            assertEquals("REVIEW-0002", report("changes-requested"));
        }

        @Test
        void aReportLinkedToItsTaskIsNoLongerOpen() {
            var linked = report("changes-requested");
            ok("at-review", "submit", linked, "--revision", "1");
            assertEquals("review", fm(linked).get("status"));

            var second = report("approved");

            assertEquals("review", fm(linked).get("status"));
            fails(4, second, "at-review", "create", "--task", T13, "--verdict", "approved");
        }

        @Test
        void aLinkedReportSentBackToDraftStaysOutOfTheRule() {
            var linked = report("changes-requested");
            ok("at-review", "submit", linked, "--revision", "1");
            ok("at-review", "rework", linked, "--revision", "2");

            var second = report("approved");

            assertEquals(List.of(), lint("at-doc", linked));
            assertEquals(List.of(), lint("at-doc", second));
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
            assertTrue(help.contains("--reopen-to"), help);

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
        void aDraftRequestingChangesIsSubmittedThenLinked() {
            var report = report("changes-requested");

            var result = ok("at-review", "submit", report, "--revision", "1");

            assertEquals("review", fm(report).get("status"));
            // the revision passed on is the report's after its submit
            assertEquals(List.of("show " + T13, "show " + T13, "review.submit " + T13 + " " + report + " 2"),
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
        void anApprovingDraftIsApprovedThenLinked() {
            var report = report("approved");

            var result = ok("at-review", "submit", report, "--revision", "1");

            var fm = fm(report);
            assertEquals("approved", fm.get("status"));
            assertEquals(Map.of("by", "agent:reviewer", "at", "2026-11-10T09:00:00.000000000Z", "revision", 2L),
                    fm.get("approved"));
            assertFalse(fm.containsKey("submitted"), fm.toString());
            assertEquals(List.of("show " + T13, "show " + T13, "review.submit " + T13 + " " + report + " 2"),
                    FakeTaskModule.calls());
            @SuppressWarnings("unchecked")
            var approved = (Map<String, Object>) result.get("report");
            assertEquals("approved", approved.get("status"));
            assertEquals(2L, approved.get("revision"));
        }

        @Test
        void theVerdictInTheDraftWhenSubmitRunsDecides() throws IOException {
            var approving = report("changes-requested");
            edit(approving, "verdict: changes-requested", "verdict: approved");
            ok("at-review", "revise", approving, "--revision", "1");

            ok("at-review", "submit", approving, "--revision", "2");

            assertEquals("approved", fm(approving).get("status"));
            FakeTaskModule.task("T-0014", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5M", "in-review");
            var requesting = (String) ok("at-review", "create", "--task", "T-0014", "--verdict", "approved")
                    .get("handle");
            edit(requesting, "verdict: approved", "verdict: changes-requested");
            ok("at-review", "revise", requesting, "--revision", "1");

            ok("at-review", "submit", requesting, "--revision", "2");

            assertEquals("review", fm(requesting).get("status"));
        }

        @Test
        void aReviewedOrApprovedReportIsOnlyLinked() {
            var report = report("approved");
            ok("at-review", "approve", report, "--revision", "1");
            FakeTaskModule.reset();
            FakeTaskModule.task(T13, T13_ID, "in-review");

            ok("at-review", "submit", report, "--revision", "2");

            assertEquals("approved", fm(report).get("status"));
            assertEquals(List.of("show " + T13, "review.submit " + T13 + " " + report + " 2"),
                    FakeTaskModule.calls());
        }

        @Test
        void aReportByTaskIdIsLinkedByTheHandleItsRefCarries() throws IOException {
            var report = (String) ok("at-review", "create", "--task", T13_ID, "--verdict", "approved")
                    .get("handle");

            ok("at-review", "submit", report, "--revision", "1");

            assertTrue(FakeTaskModule.calls().contains("review.submit " + T13 + " " + report + " 2"),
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
        void aReportWithoutAPinIsRefusedBeforeAnythingIsWritten() throws IOException {
            var report = report("approved");
            edit(report, "    handle: T-0013\n    revision: 1\n", "    handle: T-0013\n");
            ok("at-review", "revise", report, "--revision", "1");
            FakeTaskModule.revision(T13, 3);

            var run = run("at-review", "submit", report, "--revision", "2");

            assertEquals(5, run.exit(), run.stderr());
            assertEquals(report + " has no Pin on its reviews ref to T-0013; add \"revision: 3\" to its reviews "
                    + "ref, then: at-review revise " + report + " --revision 2", run.problem().get("detail"));
            assertEquals(2L, run.problem().get("revision"));
            assertEquals("draft", fm(report).get("status"));
            assertFalse(FakeTaskModule.calls().stream().anyMatch(c -> c.startsWith("review")));
        }

        @Test
        void aStalePinIsAConflictBeforeAnythingIsWritten() {
            var report = report("approved");
            FakeTaskModule.revision(T13, 3);

            var run = run("at-review", "submit", report, "--revision", "1");

            assertEquals(4, run.exit(), run.stderr());
            assertEquals(report + " is pinned at T-0013 revision 1, which is now at 3; read what changed with "
                    + "at-task show T-0013, add \"revision: 3\" to its reviews ref, then: at-review revise " + report
                    + " --revision 1", run.problem().get("detail"));
            assertEquals(1L, run.problem().get("pinned"));
            assertEquals(3L, run.problem().get("current"));
            assertEquals("draft", fm(report).get("status"));
            assertFalse(FakeTaskModule.calls().stream().anyMatch(c -> c.startsWith("review")));
        }

        @Test
        void aStalePinOfAReviewedReportNamesRework() {
            var report = report("changes-requested");
            FakeTaskModule.refuseNextReview(new ToolException(Problem.rejected("T-0013 needs a human's review.")));
            fails(5, "needs a human's review", "at-review", "submit", report, "--revision", "1");
            FakeTaskModule.revision(T13, 2);

            fails(4, "read what changed with at-task show T-0013, send it back to draft with at-review rework "
                    + report + " --revision 2, add \"revision: 2\" to its reviews ref, then: at-review revise "
                    + report, "at-review", "submit", report, "--revision", "2");
            assertEquals(1, FakeTaskModule.calls().stream().filter(c -> c.startsWith("review.submit")).count());
        }

        @Test
        void aFailedCallKeepsItsExitCodeAndASecondSubmitLinks() {
            var report = report("approved");
            FakeTaskModule.refuseNextReview(new ToolException(Problem.rejected("T-0013 needs a human's review.")));

            fails(5, "needs a human's review", "at-review", "submit", report, "--revision", "1");
            assertEquals("approved", fm(report).get("status"));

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
            FakeTaskModule.task(T13, T13_ID, "in-review");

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

    /** The Review Report's skeletons by verdict, title filled in. */
    private static final String EMPTY = "---\n# Review of T-0013\n\n## Summary\n\n## Findings\n\n## Requested changes\n";
    private static final String APPROVED = "---\n# Review of T-0013\n\n## Summary\n\nAll accepted.\n\n## Findings\n\n"
            + "None.\n\n## Requested changes\n\nNone.\n";

    private String genericReport(String task) {
        return (String) ok("at-doc", "create", "--type", "review-report", "--title", "Review of " + task, "--ref",
                "reviews=" + task, "--field", "verdict=approved").get("handle");
    }

    @Nested
    class GenericPath {

        @Test
        void atDocWritesAReviewReportWithoutAskingAtTask() {
            FakeTaskModule.task("T-0014", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5M", "in-progress");

            var report = genericReport("T-0014");

            assertEquals("draft", fm(report).get("status"));
            assertEquals(List.of(Map.of("id", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5M", "rel", "reviews", "handle", "T-0014",
                    "revision", 1L)),
                    fm(report).get("refs"));
            assertEquals(List.of(), lint("at-doc", report));
            ok("at-doc", "revise", report, "--revision", "1");
            assertEquals("review", ok("at-doc", "submit", report, "--revision", "1").get("status"));
            assertEquals(List.of(), FakeTaskModule.calls(), "at-doc neither checks the Task nor links the report");
            cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
            ok("at-doc", "approve", report, "--revision", "2");
            assertEquals("approved", fm(report).get("status"));
        }

        @Test
        void atDocPicksTheSkeletonByTheVerdict() throws IOException {
            FakeTaskModule.task("T-0014", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5M", "in-progress");

            var approved = genericReport("T-0014");
            var requested = (String) ok("at-doc", "create", "--type", "review-report", "--title", "Review of T-0013",
                    "--ref", "reviews=T-0014", "--field", "verdict=changes-requested").get("handle");

            assertTrue(text(approved).endsWith("## Requested changes\n\nNone.\n"), text(approved));
            assertTrue(text(requested).endsWith(EMPTY), text(requested));
        }

        @Test
        void atDocRunsEveryWriteOfAReviewReport() {
            var report = report("approved");

            ok("at-doc", "reanchor", report, "--revision", "1");
            assertEquals("review", ok("at-doc", "submit", report, "--revision", "2").get("status"),
                    "at-doc submit moves an approving draft only to review");
            ok("at-doc", "rework", report, "--revision", "3");
            ok("at-doc", "approve", report, "--revision", "4");
            assertEquals("REVIEW-0002", ok("at-doc", "supersede", report, "--revision", "5").get("handle"));
        }

        @Test
        void atDocCreateDoesNotCheckForAnOpenReportButAtReviewCreateStillDoes() {
            var first = report("approved");

            assertEquals("REVIEW-0002", genericReport(T13));
            fails(4, first, "at-review", "create", "--task", T13, "--verdict", "approved");
        }

        @Test
        void aReportWithoutAReviewsRefCannotBeSubmitted() {
            var report = (String) ok("at-doc", "create", "--type", "review-report", "--title", "R", "--field",
                    "verdict=approved").get("handle");

            fails(5, "has no 'reviews' reference to a Task", "at-doc", "submit", report, "--revision", "1");
        }
    }

    @Nested
    class Frontend {

        @Test
        void atReviewRefusesTheOtherTypesNamingTheirWriters() {
            ok("at-spec", "create", "--type", "adr", "--title", "Use records");
            ok("at-doc", "create", "--type", "analysis", "--title", "Parser");

            fails(2, "ADR-0001 is an adr, which at-review does not cover. Use at-spec approve ADR-0001, or at-doc "
                    + "approve ADR-0001.", "at-review", "approve", "ADR-0001", "--revision", "1");
            fails(2, "Use at-spec lint ADR-0001, or at-doc lint ADR-0001.", "at-review", "lint", "ADR-0001");
            fails(2, "Use at-spec show ADR-0001, or at-doc show ADR-0001.", "at-review", "show", "ADR-0001");
            fails(2, "ANALYSIS-0001 is an analysis, which at-review does not cover. Use at-doc submit ANALYSIS-0001.",
                    "at-review", "submit", "ANALYSIS-0001", "--revision", "1");
            fails(2, "Use at-doc show ANALYSIS-0001.", "at-review", "show", "ANALYSIS-0001");
            for (var command : List.of("revise", "rework", "supersede", "reanchor")) {
                fails(2, "Use at-spec " + command + " ADR-0001, or at-doc " + command + " ADR-0001.", "at-review",
                        command, "ADR-0001", "--revision", "1");
            }
        }

        @Test
        void atSpecRefusesAReviewReportNamingAtReviewAndAtDoc() {
            var report = report("approved");

            fails(2, report + " is a review-report, which at-spec does not cover. Use at-review submit " + report
                    + ", or at-doc submit " + report + ".", "at-spec", "submit", report, "--revision", "1");
            fails(2, "at-spec does not cover review-report. Use at-review create, or at-doc create --type "
                    + "review-report.", "at-spec", "create", "--type", "review-report", "--title", "R");
        }

        @Test
        void theFrontendsHaveNoAgentCommands() {
            var contract = new LoadContract(new SnakeYamlCodec()).load(new DocModule().contract(), "openapi.yaml");

            for (var frontend : List.of("at-spec", "at-review")) {
                assertFalse(contract.operationsOf(frontend).isEmpty(), frontend);
                assertEquals(List.of(), contract.operationsOf(frontend).stream().filter(Operation::agent)
                        .map(Operation::id).toList(), frontend);
            }
            assertTrue(contract.operationsOf("at-doc").stream().anyMatch(Operation::agent));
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
            assertEquals("REVIEW-0001 approved",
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
            var report = report("changes-requested");
            ok("at-review", "submit", report, "--revision", "1");
            ok("at-review", "rework", report, "--revision", "2");

            edit(report, "rel: reviews", "rel: depends-on");
            assertTrue(lint("at-doc", report).contains("error: has no 'reviews' reference to a Task."),
                    lint("at-doc", report).toString());

            edit(report, "    rel: depends-on\n    handle: T-0013", "    rel: reviews\n    handle: T-0013\n"
                    + "  - id: T-0014\n    rel: reviews");
            assertTrue(lint("at-review", report).contains("error: has 2 'reviews' references; a Review Report "
                    + "reviews one Task."), lint("at-review", report).toString());

            ok("at-doc", "create", "--type", "analysis", "--title", "Parser");
            edit(report, "  - id: T-0014\n    rel: reviews\n", "");
            edit(report, "id: " + T13_ID + "\n    rel: reviews\n    handle: T-0013", "id: ANALYSIS-0001\n    rel: reviews");
            assertTrue(lint("at-doc", report).contains("error: its 'reviews' reference names ANALYSIS-0001, "
                    + "which is no Task."), lint("at-doc", report).toString());
        }

        @Test
        void ofTwoOpenReportsForATaskTheNewerIsAnError() {
            var first = report("changes-requested");
            var second = genericReport(T13);

            assertEquals(List.of(), lint("at-review", first));
            assertEquals(List.of("error: T-0013 already has the open Review Report " + first + " (draft); a Task "
                    + "has one open Review Report."), lint("at-doc", second));
            ok("at-doc", "submit", first, "--revision", "1");
            assertEquals(List.of("error: T-0013 already has the open Review Report " + first + " (review); a Task "
                    + "has one open Review Report."), lint("at-review", second));
        }

        @Test
        void aLinkedReportDoesNotCount() {
            var linked = report("changes-requested");
            var second = genericReport(T13);
            ok("at-review", "submit", linked, "--revision", "1");

            for (var executable : List.of("at-doc", "at-review")) {
                assertEquals(List.of(), lint(executable, linked));
                assertEquals(List.of(), lint(executable, second));
            }
            assertTrue(FakeTaskModule.calls().contains("review.list " + T13), FakeTaskModule.calls().toString());
            var third = genericReport(T13);
            assertEquals(List.of("error: T-0013 already has the open Review Report " + second + " (draft); a Task "
                    + "has one open Review Report."), lint("at-doc", third));
            ok("at-doc", "submit", second, "--revision", "1");
        }

        @Test
        void aNewerReportThatIsLinkedIsClean() {
            cli.at(CliHarness.NOW.plusSeconds(60));
            var linked = report("changes-requested");
            ok("at-review", "submit", linked, "--revision", "1");
            cli.at(CliHarness.NOW);
            var older = genericReport(T13);

            assertEquals(List.of(), lint("at-doc", linked));
            assertEquals(List.of(), lint("at-doc", older));
        }

        @Test
        void ofATaskAtTaskDoesNotKnowNoReportIsLinked() {
            var first = report("approved");
            var second = genericReport(T13);
            FakeTaskModule.reset();

            assertTrue(lint("at-doc", second).contains("error: T-0013 already has the open Review Report " + first
                    + " (draft); a Task has one open Review Report."), lint("at-doc", second).toString());
        }

        @Test
        void theLaterCreatedIsTheNewerBeforeTheHandle() {
            cli.at(CliHarness.NOW.plusSeconds(60));
            var later = genericReport(T13);
            cli.at(CliHarness.NOW);
            var earlier = genericReport(T13);

            assertTrue(lint("at-doc", later).get(0).contains("open Review Report " + earlier),
                    lint("at-doc", later).toString());
            assertEquals(List.of(), lint("at-doc", earlier));
        }

        @Test
        void theErrorRefusesSubmitAndApproveOnEveryExecutable() {
            report("approved");
            var second = genericReport(T13);

            fails(5, "cannot be submitted", "at-doc", "submit", second, "--revision", "1");
            fails(5, "a Task has one open Review Report", "at-review", "submit", second, "--revision", "1");
            fails(5, "cannot be approved", "at-doc", "approve", second, "--revision", "1");
            fails(5, "a Task has one open Review Report", "at-review", "approve", second, "--revision", "1");
            assertEquals("draft", fm(second).get("status"));
        }

        @Test
        void aSuccessorDoesNotCollideWithTheReportItSupersedes() {
            var first = report("approved");
            ok("at-review", "submit", first, "--revision", "1");
            var successor = (String) ok("at-review", "supersede", first, "--revision", "2").get("handle");

            assertEquals(List.of(), lint("at-doc", successor));
            ok("at-review", "approve", successor, "--revision", "1");
            assertEquals("superseded", fm(first).get("status"));
        }

        @Test
        void approvedSupersededAndOtherTasksReportsDoNotCount() {
            FakeTaskModule.task("T-0014", "T-01M7MWR2BA5AAF4ZFV9R4MQZ5M", "in-review");
            var first = report("approved");
            ok("at-review", "approve", first, "--revision", "1");
            var successor = (String) ok("at-review", "supersede", first, "--revision", "2").get("handle");
            ok("at-review", "approve", successor, "--revision", "1");
            assertEquals("superseded", fm(first).get("status"));
            genericReport("T-0014");

            var open = genericReport(T13);

            assertEquals(List.of(), lint("at-doc", open));
        }
    }

    /** {@code at-review}'s writes keep the Pins of other Pin Contexts and {@code via} (Reference-native Preflight Pins). */
    @Nested
    class PinsInRefs {

        @Test
        void submitKeepsPinsAndViaOnTheRefs() throws IOException {
            Files.writeString(Files.createDirectories(ws.resolve(".agent-tools/types"))
                    .resolve("review-report.ext-selection.schema.json"), """
                    {"x-rels": {"selects": {"description": "selected", "via": true}}}
                    """);
            ok("at-doc", "create", "--type", "spec", "--title", "Parser");
            var report = report("changes-requested");
            edit(report, "    rel: reviews\n", """
                        rel: reviews
                        pins:
                          preflight:
                            revision: 1
                    """);
            edit(report, "refs:\n", """
                    refs:
                      - id: SPEC-0001
                        rel: selects
                        via:
                          - glob
                        pins:
                          preflight:
                            revision: 1
                    """);

            ok("at-review", "submit", report, "--revision", "1");

            assertEquals("review", fm(report).get("status"));
            @SuppressWarnings("unchecked")
            var refs = (List<Map<String, Object>>) fm(report).get("refs");
            assertEquals("selects", refs.get(0).get("rel"));
            assertEquals(Map.of("preflight", Map.of("revision", 1L)), refs.get(0).get("pins"));
            assertEquals(List.of("glob"), refs.get(0).get("via"));
            assertEquals("reviews", refs.get(1).get("rel"));
            assertEquals(Map.of("preflight", Map.of("revision", 1L)), refs.get(1).get("pins"));
        }
    }
}
