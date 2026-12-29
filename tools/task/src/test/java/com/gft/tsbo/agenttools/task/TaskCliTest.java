package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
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

/** {@code at-task} end to end through the real dispatcher, in a scratch Workspace. */
class TaskCliTest {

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

    private long revision(String handle) {
        return (Long) json("show", handle).get("revision");
    }

    /** The single {@code stopped} line of a stop, after asserting the exit code. */
    private Map<String, Object> stop(int exit, String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        var events = run.events();
        assertEquals(1, events.size());
        assertEquals("stopped", events.get(0).get("event"));
        return events.get(0);
    }

    private void document(String type, String handle, String ulidTail, String status, String extra)
            throws IOException {
        document(type, handle, ulidTail, status, "2026-11-10T09:00:00Z", extra);
    }

    private void document(String type, String handle, String ulidTail, String status, String created, String extra)
            throws IOException {
        String prefix = handle.substring(0, handle.lastIndexOf('-'));
        String text = """
                ---
                id: %s-01JDXK3R5Q8MZ7T2V9W4C6B0%s
                handle: %s
                type: %s
                title: %s
                status: %s
                revision: 1
                created: '%s'
                updated: '2026-11-10T09:00:00Z'
                %s
                ---
                Body.
                """.formatted(prefix, ulidTail, handle, type, handle, status, created, extra);
        var path = ws.resolve("docs").resolve(type).resolve(handle + ".md");
        Files.createDirectories(path.getParent());
        Files.writeString(path, text);
    }

    /** An approved Review Report of {@code task}, its reviews ref pinned at the Task's current revision. */
    private void review(String handle, String tail, String task, String verdict, String author) throws IOException {
        document("review-report", handle, tail, "approved", "author: " + author + "\nrefs:\n- {id: " + task
                + ", rel: reviews, revision: " + revision(task) + "}\nverdict: " + verdict);
    }

    /**
     * Submitting a Review Report: only one in review or approved is linked; at-task never changes it. The reports
     * are written as files, in the status each case needs; ReviewExecutableCliTest goes through at-review.
     */
    @Nested
    class ReviewSubmit {

        private CliHarness doc;
        private int reports;

        @BeforeEach
        void setUp() {
            doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
            doc.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
            ok("create", "--title", "Build", "--review", "human");
            ok("next", "--claim");
            assertEquals("in-review", json("finish", "T-0001").get("status"));
        }

        private Map<String, Object> atDoc(String... args) {
            var run = doc.run("at-doc", args);
            assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
            return run.jsonObject();
        }

        /**
         * A Review Report of {@code task} by the human, in {@code status}, with more refs after its reviews ref,
         * pinned at T-0001's current revision.
         */
        private String report(String task, String status, String verdict, String refs) {
            return report(task, ", revision: " + revision("T-0001"), status, verdict, refs);
        }

        /** @param pin the pin of its reviews ref as {@code , revision: n}, or empty for none */
        private String report(String task, String pin, String status, String verdict, String refs) {
            reports++;
            String handle = "REVIEW-%04d".formatted(reports);
            try {
                document("review-report", handle, "R" + reports, status, "author: human:tester\nrefs:\n- {id: "
                        + task + ", rel: reviews" + pin + "}" + refs + "\nverdict: " + verdict);
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            return handle;
        }

        private String draft(String verdict) {
            return report("T-0001", "draft", verdict, "");
        }

        private Map<?, ?> frontmatter(String handle) {
            return (Map<?, ?>) atDoc("show", handle).get("frontmatter");
        }

        private long docRevision(String handle) {
            return (Long) frontmatter(handle).get("revision");
        }

        private String docStatus(String handle) {
            return (String) frontmatter(handle).get("status");
        }

        /** {@code review submit} with the report's current revision. */
        private CliHarness.Run submit(String report, String... more) {
            var args = new java.util.ArrayList<>(List.of("review", "submit", "T-0001", "--report", report,
                    "--revision", String.valueOf(docRevision(report))));
            args.addAll(List.of(more));
            return cli.run("at-task", args.toArray(String[]::new));
        }

        @Test
        void everyOperationWritesItsMarkedLine() {
            String report = report("T-0001", "review", "approved", "");
            assertEquals(0, submit(report).exit());
            ok("create", "--title", "Other");
            ok("update", "T-0002", "--revision", "1", "--title", "Another", "--role", "coder");
            ok("blocker", "add", "T-0002", "--question", "Which table?");

            var history = ((List<?>) json("show", "T-0001").get("history")).stream()
                    .map(l -> String.valueOf(l).substring(String.valueOf(l).indexOf(' ') + 1)).toList();
            assertEquals(List.of("r1 human:tester create content — created",
                    "r2 human:tester [open → in-progress] start lifecycle — started",
                    "r3 human:tester [in-progress → in-review] finish lifecycle — finished; waiting for review",
                    "r4 human:tester [in-review → done] review submit lifecycle — approved in " + report), history);
            var other = (List<?>) json("show", "T-0002").get("history");
            assertTrue(String.valueOf(other.get(1)).endsWith(" r2 human:tester update content {title, role} — "
                    + "updated"), other.toString());
            assertTrue(String.valueOf(other.get(2)).endsWith(" r3 human:tester blocker add lifecycle — blocker "
                    + "raised: Which table?"), other.toString());

            String md = ok("show", "T-0001", "--format", "md").stdout();
            assertTrue(md.contains("[in-review → done] review submit lifecycle — approved in " + report), md);
        }

        @Test
        void theRevisionIsRequired() {
            String report = report("T-0001", "review", "approved", "");
            var run = cli.run("at-task", "review", "submit", "T-0001", "--report", report);
            assertEquals(2, run.exit(), run.stderr());
        }

        @Test
        void reopenToDraftSendsTheTaskBackToDraftWithRework() {
            String report = report("T-0001", "review", "changes-requested\nreopen-to: draft", "");
            assertEquals(0, submit(report).exit());
            var task = json("show", "T-0001");
            assertEquals("draft", task.get("status"));
            assertFalse(task.containsKey("stage"), "a draft without a Preflight has no Stage");
            assertEquals(1L, task.get("rework"));
            assertTrue(((List<?>) task.get("inputs")).contains(Map.of("name", "review", "id",
                    "REVIEW-01JDXK3R5Q8MZ7T2V9W4C6B0R1", "min-status", "draft")), task.toString());
            var history = (List<?>) task.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1)).contains(
                    "[in-review → draft] review submit lifecycle — changes requested in " + report
                            + "; back to draft"), history.toString());
        }

        @Test
        void reopenToOpenIsTheDefault() {
            String report = report("T-0001", "review", "changes-requested", "");
            assertEquals(0, submit(report).exit());
            var task = json("show", "T-0001");
            assertEquals("open", task.get("status"));
            assertEquals("execute", task.get("stage"));
        }

        @Test
        void theFlagReopenToDraftOverridesAReportWithoutTheField() {
            String report = report("T-0001", "review", "changes-requested", "");
            assertEquals(0, submit(report, "--reopen-to", "draft").exit());
            var task = json("show", "T-0001");
            assertEquals("draft", task.get("status"));
            assertEquals(1L, task.get("rework"));
            var history = (List<?>) task.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1)).contains("; back to draft"),
                    history.toString());
            assertFalse(frontmatter(report).containsKey("reopen-to"), "the Report stays untouched");
        }

        @Test
        void theFlagOverridesAReportThatSaysOtherwise() {
            String toOpen = report("T-0001", "review", "changes-requested\nreopen-to: draft", "");
            assertEquals(0, submit(toOpen, "--reopen-to", "open").exit());
            assertEquals("open", json("show", "T-0001").get("status"));
            assertEquals("draft", frontmatter(toOpen).get("reopen-to"));
        }

        @Test
        void theFlagIsRefusedBesideTheVerdictApprovedForEitherValue() {
            String report = report("T-0001", "review", "approved", "");
            for (String value : List.of("draft", "open")) {
                var run = submit(report, "--reopen-to", value);
                assertEquals(5, run.exit(), run.stderr());
                assertTrue(String.valueOf(run.problem().get("detail")).contains("only changes-requested"),
                        run.stderr());
            }
            assertEquals("in-review", json("show", "T-0001").get("status"));
            assertEquals(0L, json("show", "T-0001").get("rework"));
        }

        @Test
        void aValueOtherThanDraftOrOpenIsAUsageError() {
            String report = report("T-0001", "review", "changes-requested", "");
            assertEquals(2, submit(report, "--reopen-to", "later").exit());
            assertEquals("in-review", json("show", "T-0001").get("status"));
        }

        @Test
        void theHelpNamesReopenTo() {
            String help = ok("review", "submit", "--help").stdout();
            assertTrue(help.contains("A changes-requested Report sends the Task back to open by default"), help);
            assertTrue(help.contains("--reopen-to"), help);
        }

        @Test
        void atDocRefusesReopenToBesideVerdictApproved() {
            String report = report("T-0001", "review", "approved\nreopen-to: draft", "");
            var run = doc.run("at-doc", "lint", report);
            assertEquals(5, run.exit(), run.stdout());
            assertTrue(run.stdout().contains("frontmatter.verdict must be one of [changes-requested], not approved."),
                    run.stdout());
        }

        @Test
        void aStaleRevisionOfTheReportIsAConflict() {
            String report = report("T-0001", "review", "approved", "");
            var run = cli.run("at-task", "review", "submit", "T-0001", "--report", report, "--revision", "2");
            assertEquals(4, run.exit(), run.stderr());
            assertEquals(1L, run.problem().get("revision"));
            assertEquals("in-review", json("show", "T-0001").get("status"));
        }

        @Test
        void aReportWithoutAPinIsRefusedWithTheWayToAddOne() {
            String report = report("T-0001", "", "review", "approved", "");
            long task = revision("T-0001");
            var run = submit(report);
            assertEquals(5, run.exit(), run.stderr());
            assertEquals(report + " has no Pin on its reviews ref to T-0001; send it back to draft with at-review "
                    + "rework " + report + " --revision 1, add \"revision: " + task + "\" to its reviews ref, then: "
                    + "at-review revise " + report, run.problem().get("detail"));
            assertEquals(1L, run.problem().get("revision"));
            assertEquals(task, revision("T-0001"));
        }

        @Test
        void anApprovedReportRenewsItsPinInASuccessor() {
            String report = report("T-0001", "", "approved", "approved", "");
            var run = submit(report);
            assertEquals(5, run.exit(), run.stderr());
            assertEquals(report + " has no Pin on its reviews ref to T-0001; start a successor with at-review "
                    + "supersede " + report + " --revision 1 and renew the Pin (\"revision: " + revision("T-0001")
                    + "\") there", run.problem().get("detail"));
        }

        @Test
        void aStalePinIsAConflictListingTheHistorySinceIt() {
            long pinned = revision("T-0001");
            String report = report("T-0001", "review", "approved", "");
            ok("log", "T-0001", "--message", "a note in between"); // raises no revision
            ok("update", "T-0001", "--revision", String.valueOf(pinned), "--title", "Build it");
            long current = revision("T-0001");
            assertEquals(pinned + 1, current);

            var run = submit(report);
            assertEquals(4, run.exit(), run.stderr());
            var problem = run.problem();
            assertEquals(report + " is pinned at T-0001 revision " + pinned + ", which is now at " + current
                    + "; read what changed, send it back to draft with at-review rework " + report + " --revision 1, "
                    + "add \"revision: " + current + "\" to its reviews ref, then: at-review revise " + report,
                    problem.get("detail"));
            assertEquals(pinned, problem.get("pinned"));
            assertEquals(current, problem.get("current"));
            var history = (List<?>) problem.get("history");
            assertEquals(2, history.size(), history.toString());
            assertTrue(String.valueOf(history.get(0)).endsWith("human:tester log lifecycle — a note in between"),
                    history.toString());
            assertTrue(String.valueOf(history.get(1)).contains(" r" + current
                    + " human:tester update content {title} — updated"), history.toString());
            assertEquals("in-review", json("show", "T-0001").get("status"));
            assertEquals(current, revision("T-0001"));
        }

        @Test
        void aRenewedPinLinks() throws IOException {
            String report = report("T-0001", ", revision: 1", "review", "approved", "");
            assertEquals(4, submit(report).exit());
            var path = ws.resolve("docs/review-report/" + report + ".md");
            Files.writeString(path, Files.readString(path).replace("revision: 1}", "revision: "
                    + revision("T-0001") + "}"));
            assertEquals("done", submit(report).jsonObject().get("status"));
        }

        @Test
        void theStatusIsCheckedBeforeThePin() {
            String report = report("T-0001", "", "draft", "approved", "");
            var run = submit(report);
            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("is a draft"), run.stderr());
        }

        @Test
        void theHistoryRecordsTheRevisionOfEachWriteButNotOfALog() {
            ok("log", "T-0001", "--message", "noted");
            var history = (List<?>) json("show", "T-0001").get("history");
            assertTrue(String.valueOf(history.get(0)).matches("\\S+ r1 human:tester create content — created"),
                    history.toString());
            assertTrue(String.valueOf(history.get(1)).matches("\\S+ r2 human:tester \\[open → in-progress] "
                    + "start lifecycle — .*"), history.toString());
            assertTrue(String.valueOf(history.get(history.size() - 1)).matches(
                    "\\S+ human:tester log lifecycle — noted"), history.toString());
        }

        @Test
        void refusesADraftForEitherVerdictAndChangesNothing() {
            for (var verdict : List.of("approved", "changes-requested")) {
                String report = draft(verdict);
                long task = revision("T-0001");
                var run = submit(report);
                assertEquals(5, run.exit(), run.stderr());
                assertTrue(run.stderr().contains(report + " is a draft; submit it first: at-review submit " + report
                        + " --revision 1"), run.stderr());
                assertTrue(run.problem().get("status") instanceof Long, run.stderr());
                assertEquals("in-review", json("show", "T-0001").get("status"));
                assertEquals(task, revision("T-0001"));
                assertEquals("draft", docStatus(report));
                assertEquals(1L, docRevision(report));
            }
        }

        @Test
        void linksASubmittedReport() {
            String report = report("T-0001", "review", "changes-requested", "");
            var reworked = submit(report);
            assertEquals(0, reworked.exit(), reworked.stderr());
            assertEquals("open", reworked.jsonObject().get("status"));
            assertEquals(1L, reworked.jsonObject().get("rework"));
            assertEquals("review", docStatus(report));
        }

        @Test
        void linksAReportApprovedWithoutASubmit() {
            String report = report("T-0001", "approved", "approved", "");
            assertEquals("done", submit(report).jsonObject().get("status"));
        }

        @Test
        void refusesASupersededReportAndLinksItsSuccessor() {
            String old = report("T-0001", "superseded", "approved", "");
            String successor = report("T-0001", "approved", "approved", "\n- {id: " + old + ", rel: supersedes}");

            var run = submit(old);
            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stderr().contains(old + " is superseded"), run.stderr());
            assertTrue(run.problem().get("status") instanceof Long, run.stderr());
            assertEquals("done", submit(successor).jsonObject().get("status"));
        }

        @Test
        void refusesTheWrongTypeOrTaskBeforeTheStatus() {
            String other = report("T-0002", "approved", "approved", "");
            var run = submit(other);
            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("no 'reviews' reference to T-0001"), run.stderr());

            String analysis = (String) atDoc("create", "--type", "analysis", "--title", "Notes").get("handle");
            run = submit(analysis);
            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stderr().contains("not a review-report"), run.stderr());
        }

        @Test
        void theRefusalReadsInMarkdown() {
            String report = draft("approved");
            var run = submit(report, "--format", "md");
            assertEquals(5, run.exit(), run.stderr());
            assertTrue(run.stderr().contains(report + " is a draft; submit it first: at-review submit " + report
                    + " --revision 1"), run.stderr());
        }
    }

    /** Reviewing a done Task: {@code review request} puts it in review without a Run. */
    @Nested
    class ReviewRequest {

        private CliHarness.Run request(String task, String... more) {
            var args = new java.util.ArrayList<>(List.of("review", "request", task, "--revision",
                    String.valueOf(revision(task))));
            args.addAll(List.of(more));
            return cli.run("at-task", args.toArray(String[]::new));
        }

        @Test
        void putsADoneTaskInReviewAndItsDependantsWaitAgain() throws IOException {
            ok("create", "--title", "Build");
            ok("create", "--title", "Use", "--depends-on", "T-0001");
            ok("next", "--claim");
            assertEquals("done", json("finish", "T-0001").get("status"));
            assertEquals("ready", json("show", "T-0002").get("state"));

            var run = request("T-0001", "--review", "human", "--reason", "needs a look after all");
            assertEquals(0, run.exit(), run.stderr());
            var task = run.jsonObject();
            assertEquals("in-review", task.get("status"));
            assertEquals("human", task.get("review"));
            var history = (List<?>) task.get("history");
            assertTrue(String.valueOf(history.get(history.size() - 1))
                    .endsWith("review requested (human): needs a look after all"), history.toString());
            assertEquals("waiting", json("show", "T-0002").get("state"));

            review("REVIEW-0001", "N1", "T-0001", "approved", "human:boss");
            assertEquals("done", json("review", "submit", "T-0001", "--report", "REVIEW-0001",
                    "--revision", "1").get("status"));
            assertEquals("ready", json("show", "T-0002").get("state"));
        }

        @Test
        void recoversATaskWhoseLastRunFailedOnlyItsOutputChecks() throws IOException {
            ok("create", "--body", "{\"title\": \"Build\", \"outputs\": [{\"path\": \"src/a.c\"}]}");
            ok("next", "--claim");
            assertEquals(5, cli.run("at-task", "finish", "T-0001").exit());
            ok("update", "T-0001", "--revision", String.valueOf(revision("T-0001")), "--labels", "late");

            var run = request("T-0001", "--review", "agent");
            assertEquals(0, run.exit(), run.stderr());
            assertEquals("in-review", run.jsonObject().get("status"));

            review("REVIEW-0001", "N1", "T-0001", "changes-requested", "agent:reviewer");
            var reworked = json("review", "submit", "T-0001", "--report", "REVIEW-0001", "--revision", "1");
            assertEquals("open", reworked.get("status"));
            assertEquals(1L, reworked.get("rework"));
        }

        @Test
        void refusesEveryOtherState() {
            ok("create", "--title", "Never run");
            assertEquals(5, request("T-0001", "--review", "human").exit());
            ok("next", "--claim");
            assertEquals(5, request("T-0001", "--review", "human").exit());

            ok("create", "--body", "{\"title\": \"Retried\", \"outputs\": [{\"path\": \"src/a.c\"}]}");
            ok("finish", "T-0001");
            ok("next", "--claim");
            assertEquals(5, cli.run("at-task", "finish", "T-0002").exit());
            ok("start", "T-0002", "--revision", String.valueOf(revision("T-0002")));
            assertEquals(5, request("T-0002", "--review", "human").exit());
            ok("release", "T-0002", "--outcome", "aborted");
            assertTrue(cli.run("at-task", "review", "request", "T-0002", "--revision",
                    String.valueOf(revision("T-0002")), "--review", "human").stderr().contains("last Run"));

            assertEquals(2, request("T-0001").exit());
            assertEquals(4, cli.run("at-task", "review", "request", "T-0001", "--revision", "1", "--review",
                    "human").exit());
        }
    }

    /** The maps at-task writes keep their key order in the file, so an edit changes only the lines it means. */
    @Nested
    class KeyOrder {

        private String file(String handle) throws IOException {
            try (var files = Files.list(ws.resolve("tasks"))) {
                var path = files.filter(p -> p.getFileName().toString().startsWith(handle + "-")).findFirst()
                        .orElseThrow();
                return Files.readString(path);
            }
        }

        private String refsBlock(String text) {
            int start = text.indexOf("\nrefs:");
            int end = text.indexOf("\n", text.indexOf("\n", start + 1) + 1);
            while (end + 1 < text.length() && text.charAt(end + 1) == ' ') {
                end = text.indexOf("\n", end + 1);
            }
            return text.substring(start, end);
        }

        @Test
        void dependsOnRefsAreWrittenIdFirst() throws IOException {
            ok("create", "--title", "One");
            ok("create", "--title", "Two");
            ok("create", "--title", "Three", "--depends-on", "T-0001");
            String id1 = (String) json("show", "T-0001").get("id");
            String id2 = (String) json("show", "T-0002").get("id");
            assertTrue(file("T-0003").contains("refs:\n  - id: " + id1 + "\n    rel: depends-on\n    handle: T-0001\n"),
                    file("T-0003"));

            ok("update", "T-0003", "--revision", String.valueOf(revision("T-0003")), "--depends-on", "T-0001",
                    "--depends-on", "T-0002");
            String updated = file("T-0003");
            assertTrue(updated.contains("refs:\n  - id: " + id1 + "\n    rel: depends-on\n    handle: T-0001\n  - id: "
                    + id2 + "\n    rel: depends-on\n    handle: T-0002\n"), updated);

            ok("update", "T-0003", "--revision", String.valueOf(revision("T-0003")), "--title", "Drei");
            assertEquals(refsBlock(updated), refsBlock(file("T-0003")));
        }

        @Test
        void theReviewInputOfChangesRequestedIsWrittenNameFirst() throws IOException {
            ok("create", "--title", "Build", "--review", "human");
            ok("next", "--claim");
            ok("finish", "T-0001");
            review("REVIEW-0001", "N1", "T-0001", "changes-requested", "human:boss");
            ok("review", "submit", "T-0001", "--report", "REVIEW-0001", "--revision", "1");

            assertTrue(file("T-0001").contains("  - name: review\n    id: REVIEW-01JDXK3R5Q8MZ7T2V9W4C6B0N1\n"
                    + "    min-status: draft\n"), file("T-0001"));
        }
    }

    @Nested
    class Lifecycle {

        @Test
        void groupsTasksReviewsBlockersAndTheStopReasons() throws IOException {
            assertEquals("G-0001", json("group", "create", "--key", "wave-1", "--title", "Wave 1").get("handle"));
            assertEquals("T-0001", json("create", "--title", "Analyse", "--group", "wave-1", "--review", "agent")
                    .get("handle"));
            assertEquals("T-0002", json("create", "--title", "Build", "--group", "wave-1",
                    "--depends-on", "T-0001").get("handle"));
            assertEquals("T-0003", json("create", "--title", "Prepare").get("handle"));
            assertTrue(Files.exists(ws.resolve("tasks/G-0000-default.md")));

            // The Default Group comes first in Group order.
            assertEquals("T-0003", json("next").get("handle"));
            ok("start", "T-0003", "--revision", "1", "--run", "RUN-0001");
            assertEquals(Map.of("running", List.of("T-0003")), stop(14, "next").get("data"));
            long before = revision("T-0003");
            ok("log", "T-0003", "--message", "halfway");
            assertEquals(before, revision("T-0003"));
            assertEquals("done", json("finish", "T-0003").get("status"));

            var first = json("next", "--claim");
            assertEquals("T-0001", first.get("handle"));
            assertEquals("in-progress", first.get("status"));
            assertEquals("in-review", json("finish", "T-0001").get("status"));
            // Its stored review is an Agent's, so the review is handed out.
            var review = json("next");
            assertEquals("T-0001", review.get("handle"));
            assertEquals("review", review.get("action"));

            review("REVIEW-0001", "N1", "T-0001", "changes-requested", "agent:reviewer");
            var reworked = json("review", "submit", "T-0001", "--report", "REVIEW-0001", "--revision", "1");
            assertEquals("open", reworked.get("status"));
            assertEquals(1L, reworked.get("rework"));
            assertEquals("T-0001", json("next", "--claim").get("handle"));
            ok("finish", "T-0001");
            review("REVIEW-0002", "N2", "T-0001", "approved", "agent:reviewer");
            assertEquals("done", json("review", "submit", "T-0001", "--report", "REVIEW-0002",
                    "--revision", "1").get("status"));

            assertEquals("T-0002", json("next", "--claim").get("handle"));
            assertEquals("open", json("blocker", "add", "T-0002", "--question", "Which database?").get("status"));
            var blockers = stop(10, "next").get("data");
            assertEquals(List.of(Map.of("task", "T-0002", "kind", "blocked", "blocker", "B1", "reason",
                    "Which database?")), ((Map<?, ?>) blockers).get("waiting-for-human"));
            stop(10, "ready");
            ok("blocker", "resolve", "T-0002", "B1", "--answer", "PostgreSQL");

            var stale = cli.run("at-task", "start", "T-0002", "--revision", "1");
            assertEquals(4, stale.exit(), stale.stderr());
            ok("start", "T-0002", "--revision", String.valueOf(revision("T-0002")));
            ok("finish", "T-0002");
            assertEquals("done", stop(11, "next").get("reason"));
        }

        @Test
        void aDependencyOnALaterGroupIsRejected() {
            ok("group", "create", "--key", "later", "--title", "Later");
            ok("create", "--title", "Late", "--group", "later");
            var run = cli.run("at-task", "create", "--title", "Early", "--depends-on", "T-0001");
            assertEquals(5, run.exit(), run.stderr());
        }

        @Test
        void reorderMovesATaskInPlannedOrder() {
            ok("create", "--title", "One");
            ok("create", "--title", "Two");
            var order = json("reorder", "T-0002", "--before", "T-0001");
            assertEquals(List.of("T-0002", "T-0001"), order.get("order"));
            assertEquals("T-0002", json("next").get("handle"));
        }

        @Test
        void statusChangesOnlyThroughTransitions() {
            ok("create", "--title", "One");
            var run = cli.run("at-task", "update", "T-0001", "--revision", "1", "--body", "{\"status\": \"done\"}");
            assertEquals(2, run.exit(), run.stderr());
        }

        @Test
        void updateCannotTouchFieldsTheTransitionsKeep() {
            ok("create", "--title", "One");
            ok("blocker", "add", "T-0001", "--question", "Why?");
            var run = cli.run("at-task", "update", "T-0001", "--revision", String.valueOf(revision("T-0001")),
                    "--body", "{\"blockers\": [], \"attempts\": 0}");
            assertEquals(2, run.exit(), run.stderr());
            assertEquals("blocked", json("show", "T-0001").get("state"));
        }

        @Test
        void aNewDescriptionKeepsTheHistory() {
            ok("create", "--title", "One", "--description", "Old.");
            ok("log", "T-0001", "--message", "noted — with a dash");
            var task = json("update", "T-0001", "--revision", "1", "--description", "New.");
            assertEquals("New.\n", task.get("description"));
            assertEquals(3, ((List<?>) task.get("history")).size(), task.toString());
        }

        @Test
        void tasksAreReorderedOnlyWithinTheirGroup() {
            ok("group", "create", "--key", "other", "--title", "Other");
            ok("create", "--title", "One");
            ok("create", "--title", "Two", "--group", "other");
            assertEquals(2, cli.run("at-task", "reorder", "T-0002", "--before", "T-0001").exit());
        }

        @Test
        void agentPlusHumanNeedsTheAgentFirstAndTheHumanLast() throws IOException {
            ok("create", "--title", "Spec", "--review", "agent+human");
            ok("next", "--claim");
            ok("finish", "T-0001");
            review("REVIEW-0001", "N1", "T-0001", "approved", "human:boss");
            assertEquals(5, cli.run("at-task", "review", "submit", "T-0001", "--report", "REVIEW-0001",
                    "--revision", "1").exit());
            review("REVIEW-0002", "N2", "T-0001", "approved", "agent:reviewer");
            assertEquals("in-review", json("review", "submit", "T-0001", "--report", "REVIEW-0002",
                    "--revision", "1").get("status"));
            // the Agent's link raised the Task's revision: the human's Pin is stale until renewed
            assertEquals(4, cli.run("at-task", "review", "submit", "T-0001", "--report", "REVIEW-0001",
                    "--revision", "1").exit());
            review("REVIEW-0001", "N1", "T-0001", "approved", "human:boss");
            assertEquals("done", json("review", "submit", "T-0001", "--report", "REVIEW-0001",
                    "--revision", "1").get("status"));
        }

        @Test
        void aTaskThatNoLongerRendersStopsTheLine() throws IOException {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", \"vars\": {\"table\": \"t\"}}");
            ok("create", "--title", "Uses var", "--group", "g", "--display", "{{ .vars.table }}");
            ok("create", "--title", "Later", "--group", "g");
            // group update refuses to break a member; a hand edit can
            var task = ws.resolve("tasks/T-0001-uses-var.md");
            Files.writeString(task, Files.readString(task).replace("{{ .vars.table }}", "{{ .vars.gone }}"));
            var data = (Map<?, ?>) stop(10, "next").get("data");
            assertTrue(data.get("waiting-for-human").toString().contains("no longer renders"), data.toString());
        }
    }

    @Nested
    class Findings {

        private static final String OUTPUTS = "{\"title\": \"Summarise\", \"outputs\": [{\"type\": \"finding\", "
                + "\"kind\": \"note\"}]}";

        private void finding(String tail, String items) throws IOException {
            finding("FINDING-0001", tail, items);
        }

        private void finding(String handle, String tail, String items) throws IOException {
            document("finding", handle, tail, "draft", "author: agent:analyst\nrefs:\n- {id: T-0001, "
                    + "rel: derives-from}\nkind: note" + items);
        }

        @Test
        void aBrokenFindingOfAnEarlierRunDoesNotFailTheNextOne() throws IOException {
            ok("create", "--body", OUTPUTS);
            ok("next", "--claim");
            finding("FINDING-0001", "N1", "\nitems:\n- {key: k, confidence: observed}");
            assertEquals(5, cli.run("at-task", "finish", "T-0001").exit());
            // The harness clock is fixed, so date the old file before the second Run's start.
            Files.setLastModifiedTime(ws.resolve("docs/finding/FINDING-0001.md"),
                    java.nio.file.attribute.FileTime.from(CliHarness.NOW.minusSeconds(3600)));
            ok("next", "--claim");
            finding("FINDING-0002", "N2", "");
            assertEquals("done", json("finish", "T-0001").get("status"));
        }

        @Test
        void aFindingBreakingItsKindIsAFailedRunAndAConformingOneIsApproved() throws IOException {
            ok("create", "--body", OUTPUTS);
            ok("next", "--claim");
            finding("N1", "\nitems:\n- {key: k, confidence: observed}");
            var failed = cli.run("at-task", "finish", "T-0001");
            assertEquals(5, failed.exit(), failed.stderr());
            assertEquals(1L, failed.problem().get("attempts"));
            assertTrue(failed.problem().get("violations").toString().contains("FINDING-0001: "), failed.stderr());
            var task = json("show", "T-0001");
            assertEquals("open", task.get("status"));
            assertTrue(((List<?>) task.get("history")).toString().contains("failed run"), task.toString());

            ok("next", "--claim");
            finding("N1", "");
            assertEquals("done", json("finish", "T-0001").get("status"));
            String approved = Files.readString(ws.resolve("docs/finding/FINDING-0001.md"));
            assertTrue(approved.contains("status: approved"), approved);
            assertTrue(approved.contains("approved:") && approved.contains("by: human:tester"), approved);
        }

        @Test
        void aFindingOfAnotherKindIsAFailedRun() throws IOException {
            var kinds = Files.createDirectories(ws.resolve(".agent-tools/types"));
            Files.copy(FakeEnvironment.repositoryRoot().resolve("types/finding.kind-note.schema.json"),
                    kinds.resolve("finding.kind-memo.schema.json"));
            ok("create", "--body", OUTPUTS);
            ok("next", "--claim");
            document("finding", "FINDING-0001", "N1", "draft", "author: agent:analyst\nrefs:\n- {id: T-0001, "
                    + "rel: derives-from}\nkind: memo");

            var failed = cli.run("at-task", "finish", "T-0001");

            assertEquals(5, failed.exit(), failed.stderr());
            assertEquals(List.of("FINDING-0001: its kind is 'memo', the output expects 'note'."),
                    failed.problem().get("violations"));
        }

        @Test
        void anAtDocFailureKeepsItsExitCodeAndARepeatedFinishCompletes() throws IOException {
            ok("create", "--body", OUTPUTS);
            ok("next", "--claim");
            finding("FINDING-0001", "N1", "");
            finding("FINDING-0002", "N2", "");
            ok("show", "T-0001"); // at-doc indexes both at revision 1
            // A change of the same size and time is not seen by at-doc's index, so approve meets a newer revision.
            var second = ws.resolve("docs/finding/FINDING-0002.md");
            var modified = Files.getLastModifiedTime(second);
            Files.writeString(second, Files.readString(second).replace("revision: 1", "revision: 2"));
            Files.setLastModifiedTime(second, modified);

            var failed = cli.run("at-task", "finish", "T-0001");

            assertEquals(4, failed.exit(), failed.stderr());
            String detail = failed.problem().get("detail").toString();
            assertTrue(detail.startsWith("at-doc approve: ") && detail.contains("FINDING-0002"), failed.stderr());
            assertEquals("in-progress", json("show", "T-0001").get("status"));
            assertTrue(Files.readString(ws.resolve("docs/finding/FINDING-0001.md")).contains("status: approved"));

            Files.setLastModifiedTime(second, java.nio.file.attribute.FileTime.from(java.time.Instant.now()));
            assertEquals("done", json("finish", "T-0001").get("status"));
            assertTrue(Files.readString(second).contains("status: approved"));
        }

        /** Back to open through a changes-requested review, the next round not yet started. */
        private void rework(String report, String tail) throws IOException {
            review(report, tail, "T-0001", "changes-requested", "human:boss");
            assertEquals("open", json("review", "submit", "T-0001", "--report", report, "--revision", "1")
                    .get("status"));
        }

        private void dateBeforeTheRound(String handle) throws IOException {
            // The harness clock is fixed, so every History line is at NOW and a file written now is after it.
            Files.setLastModifiedTime(ws.resolve("docs/finding/" + handle + ".md"),
                    java.nio.file.attribute.FileTime.from(CliHarness.NOW.minusSeconds(3600)));
        }

        private String status(String handle) throws IOException {
            return Files.readString(ws.resolve("docs/finding/" + handle + ".md")).contains("status: approved")
                    ? "approved" : "draft";
        }

        @Test
        void aDraftFromBeforeTheRoundIsNeitherCountedNorApproved() throws IOException {
            ok("create", "--body", OUTPUTS.replace("{\"title\"", "{\"review\": \"human\", \"title\""));
            ok("next", "--claim");
            finding("FINDING-0001", "N1", "");
            assertEquals("in-review", json("finish", "T-0001").get("status"));
            rework("REVIEW-0001", "R1");
            // Written between the rounds, such as a human's supersede successor copying the refs.
            finding("FINDING-0002", "N2", "");
            dateBeforeTheRound("FINDING-0002");

            ok("next", "--claim");
            finding("FINDING-0003", "N3", "");
            assertEquals("in-review", json("finish", "T-0001").get("status"));

            assertEquals("approved", status("FINDING-0001"));
            assertEquals("draft", status("FINDING-0002"));
            assertEquals("approved", status("FINDING-0003"));
        }

        @Test
        void aLaterRoundWithoutANewFindingFinishesOnTheApprovedOnes() throws IOException {
            ok("create", "--body", OUTPUTS.replace("{\"title\"", "{\"review\": \"human\", \"title\""));
            ok("next", "--claim");
            finding("FINDING-0001", "N1", "");
            ok("finish", "T-0001");
            rework("REVIEW-0001", "R1");

            ok("next", "--claim");
            assertEquals("in-review", json("finish", "T-0001").get("status"));
        }

        @Test
        void theViolationNamesTheStartOfThisRoundOnceTheTaskFinished() throws IOException {
            ok("create", "--title", "Summarise", "--review", "human");
            ok("next", "--claim");
            ok("finish", "T-0001");
            rework("REVIEW-0001", "R1");
            ok("update", "T-0001", "--revision", String.valueOf(revision("T-0001")), "--body",
                    "{\"outputs\": [{\"type\": \"finding\", \"kind\": \"note\"}]}");
            finding("FINDING-0001", "N1", "");
            dateBeforeTheRound("FINDING-0001");
            ok("next", "--claim");

            var failed = cli.run("at-task", "finish", "T-0001");

            assertEquals(5, failed.exit(), failed.stderr());
            assertEquals(List.of("No finding Document written since the start of this round has a derives-from "
                    + "reference to T-0001."), failed.problem().get("violations"));
            assertEquals("draft", status("FINDING-0001"));
        }

        @Test
        void threeFailedRunsRaiseABlocker() {
            ok("create", "--body", OUTPUTS);
            for (int attempt = 1; attempt <= 3; attempt++) {
                ok("next", "--claim");
                var failed = cli.run("at-task", "finish", "T-0001");
                assertEquals(5, failed.exit(), failed.stderr());
                assertEquals(List.of("No finding Document written since the first start has a derives-from "
                        + "reference to T-0001."), failed.problem().get("violations"));
            }
            assertEquals("blocked", json("show", "T-0001").get("state"));
            stop(10, "next");
        }
    }

    /** Outputs are a contract: produced until the first successful finish, afterwards they only have to exist. */
    @Nested
    class Outputs {

        private Path file(String path, java.time.Instant modified) throws IOException {
            var file = ws.resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, "x");
            Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.from(modified));
            return file;
        }

        private String history(String handle) {
            return json("show", handle).get("history").toString();
        }

        @Test
        void createAndUpdateRefuseAGlobOrAMixedOutput() {
            for (var outputs : List.of("[{\"glob\": \"src/**\"}]", "[{\"path\": \"a.md\", \"type\": \"spec\"}]",
                    "[{\"id\": \"SPEC-0001\", \"mode\": \"replace\"}]")) {
                var run = cli.run("at-task", "create", "--body", "{\"title\": \"T\", \"outputs\": " + outputs + "}");
                assertEquals(5, run.exit(), outputs + run.stderr());
                assertTrue(run.problem().get("detail").toString().contains("outputs name files"), run.stderr());
            }
            ok("create", "--body", "{\"title\": \"T\", \"outputs\": [{\"path\": \"a.md\"}]}");
            var run = cli.run("at-task", "update", "T-0001", "--revision", "1", "--body",
                    "{\"outputs\": [{\"glob\": \"*.md\"}]}");
            assertEquals(5, run.exit(), run.stderr());
        }

        @Test
        void aFileThatDidNotChangeFailsTheFirstRun() throws IOException {
            file("src/a.c", CliHarness.NOW.minusSeconds(3600));
            ok("create", "--body", "{\"title\": \"Build\", \"outputs\": [{\"path\": \"src/a.c\"}]}");
            ok("next", "--claim");

            var failed = cli.run("at-task", "finish", "T-0001");

            assertEquals(5, failed.exit(), failed.stderr());
            assertEquals(List.of("The output src/a.c has not changed since the Task's first start."),
                    failed.problem().get("violations"));
        }

        @Test
        void aRunAfterAFailedRunCountsChangesSinceTheFirstStart() throws IOException {
            ok("create", "--body", "{\"title\": \"Build\", \"outputs\": [{\"path\": \"src/a.c\"}, "
                    + "{\"path\": \"src/b.c\"}]}");
            ok("next", "--claim");
            // the first start an hour earlier, as a real clock would have it, in the format written before
            // Fixed-width timestamps; a.c written in that Run
            var task = ws.resolve("tasks/T-0001-build.md");
            Files.writeString(task, Files.readString(task).replace(
                    Timestamps.format(CliHarness.NOW) + " r2 human:tester [open → in-progress]",
                    CliHarness.NOW.minusSeconds(3600) + " r2 human:tester [open → in-progress]"));
            file("src/a.c", CliHarness.NOW.minusSeconds(1800));
            var failed = cli.run("at-task", "finish", "T-0001");
            assertEquals(List.of("The output src/b.c does not exist."), failed.problem().get("violations"));

            ok("next", "--claim");
            file("src/b.c", CliHarness.NOW.plusSeconds(60));

            assertEquals("done", json("finish", "T-0001").get("status"));
        }

        @Test
        void afterTheFirstSuccessfulFinishOutputsOnlyHaveToExist() throws IOException {
            ok("create", "--body", "{\"title\": \"Write\", \"review\": \"human\", "
                    + "\"outputs\": [{\"path\": \"doc.md\"}]}");
            ok("next", "--claim");
            var doc = file("doc.md", CliHarness.NOW.plusSeconds(60));
            assertEquals("in-review", json("finish", "T-0001").get("status"));
            review("REVIEW-0001", "N1", "T-0001", "changes-requested", "human:boss");
            ok("review", "submit", "T-0001", "--report", "REVIEW-0001", "--revision", "1");

            ok("next", "--claim");
            Files.setLastModifiedTime(doc, java.nio.file.attribute.FileTime.from(CliHarness.NOW.minusSeconds(7200)));
            assertEquals("in-review", json("finish", "T-0001").get("status"));

            review("REVIEW-0002", "N2", "T-0001", "changes-requested", "human:boss");
            ok("review", "submit", "T-0001", "--report", "REVIEW-0002", "--revision", "1");
            ok("next", "--claim");
            Files.delete(doc);
            var failed = cli.run("at-task", "finish", "T-0001");
            assertEquals(List.of("The output doc.md does not exist."), failed.problem().get("violations"));
        }

        @Test
        void transitionsMarkTheirStateChangeAndALogLineCannotFakeAFinish() throws IOException {
            file("src/a.c", CliHarness.NOW.minusSeconds(3600));
            ok("create", "--body", "{\"title\": \"Build\", \"outputs\": [{\"path\": \"src/a.c\"}]}");
            ok("next", "--claim");
            ok("log", "T-0001", "--message", "finished: all done, honestly");

            assertEquals(5, cli.run("at-task", "finish", "T-0001").exit());
            String history = history("T-0001");
            assertTrue(history.contains("human:tester [open → in-progress] start lifecycle — started"), history);
            assertTrue(history.contains("human:tester log lifecycle — finished: all done, honestly"), history);
            assertTrue(history.contains("[in-progress → open] fail lifecycle — failed run: "), history);
        }

        @Test
        void lintReportsAGlobOutputOfAnOpenTask() throws IOException {
            ok("create", "--body", "{\"title\": \"Old\", \"outputs\": [{\"path\": \"a.md\"}]}");
            var task = ws.resolve("tasks/T-0001-old.md");
            Files.writeString(task, Files.readString(task).replace("path: a.md", "glob: src/**"));

            var run = cli.run("at-task", "lint");

            assertEquals(5, run.exit(), run.stderr());
            assertEquals("", run.stderr());
            assertTrue(run.json().toString().contains("output src/** is a glob"), run.stdout());
        }

        @Test
        void lintCountsTheEntriesAndTheIssuesBySeverity() throws IOException {
            ok("create", "--body", "{\"title\": \"Old\", \"outputs\": [{\"path\": \"a.md\"}]}");
            ok("create", "--title", "Unchecked");
            var task = ws.resolve("tasks/T-0001-old.md");
            Files.writeString(task, Files.readString(task).replace("path: a.md", "glob: src/**"));

            var run = cli.run("at-task", "lint");

            assertEquals(5, run.exit(), run.stderr());
            var report = run.jsonObject();
            // the two Tasks and their Group
            assertEquals(List.of(3L, 1L, 1L, 0L), List.of(report.get("documents"), report.get("errors"),
                    report.get("warnings"), report.get("infos")), run.stdout());
            assertEquals(List.of("T-0001", "T-0002"), ((List<?>) report.get("issues")).stream()
                    .map(i -> ((Map<?, ?>) i).get("document")).toList());
        }

        @Test
        void markdownShowsTheIssuesAlsoWithErrors() throws IOException {
            ok("create", "--body", "{\"title\": \"Old\", \"outputs\": [{\"path\": \"a.md\"}]}");
            var task = ws.resolve("tasks/T-0001-old.md");
            Files.writeString(task, Files.readString(task).replace("path: a.md", "glob: src/**"));

            var run = cli.run("at-task", "lint", "T-0001", "--format", "md");

            assertEquals(5, run.exit(), run.stderr());
            assertEquals("", run.stderr());
            assertEquals("""
                    | field     | value |
                    | --------- | ----- |
                    | documents | 1     |
                    | errors    | 1     |
                    | warnings  | 0     |
                    | infos     | 0     |

                    ## issues

                    | severity | document | message                                                                      |
                    | -------- | -------- | ---------------------------------------------------------------------------- |
                    | error    | T-0001   | output src/** is a glob; outputs name files by path (Outputs as a contract). |

                    """, run.stdout());
        }
    }

    /** Documents are read through {@code at-doc}, started only when a command needs one. */
    @Nested
    class Documents {

        private final Path atDocIndex = Path.of(".agent-tools/index/documents.json");

        private void brief(String handle, String tail, String status, String created, String vars) throws IOException {
            document("brief", handle, tail, status, created, "author: human:tester\nrefs: []\nkind: migration\n"
                    + "target-architecture: given\nvars: " + vars);
        }

        @Test
        void varsComeFromTheNewestApprovedBriefBelowTheTasksOwn() throws IOException {
            brief("BRIEF-0001", "B1", "approved", "2026-11-05T00:00:00Z", "{table: orders, shared: brief}");
            brief("BRIEF-0002", "B2", "approved", "2026-11-01T00:00:00Z", "{table: old, shared: brief}");
            brief("BRIEF-0003", "B3", "draft", "2026-11-09T00:00:00Z", "{table: draft}");

            var task = json("create", "--body", "{\"title\": \"T\", \"vars\": {\"shared\": \"task\"}, "
                    + "\"display\": \"{{ .vars.table }} {{ .vars.shared }}\"}");

            assertEquals("orders task", task.get("display"));
            assertEquals(Map.of("table", "orders", "shared", "task"), task.get("vars"));
        }

        @Test
        void commandsWithoutATaskViewStartNoAtDoc() throws IOException {
            ok("group", "create", "--body", "{\"key\": \"g\", \"title\": \"G\", \"vars\": {\"table\": \"t\"}}");
            ok("create", "--title", "Uses var", "--group", "g", "--display", "{{ .vars.table }}");
            // at-doc writes its index on its first run; create returned the Task with its merged vars
            var index = ws.resolve(atDocIndex);
            Files.delete(index);

            ok("list");
            ok("lint");
            ok("progress");
            ok("ready");

            assertFalse(Files.exists(index), "no at-doc ran");
            ok("show", "T-0001");
            assertTrue(Files.exists(index));
        }

        @Test
        void inputsAreReadWithTheirBodyAndWaitForTheirStatus() throws IOException {
            document("spec", "SPEC-0001", "S1", "draft", "author: human:tester\nrefs: []");
            ok("create", "--body", "{\"title\": \"Read\", \"inputs\": [{\"id\": \"SPEC-0001\", \"name\": "
                    + "\"spec\"}], \"description\": \"{{ .inputs.spec.handle }} says: {{ .inputs.spec.body }}\"}");
            ok("create", "--body", "{\"title\": \"Draft is enough\", \"inputs\": [{\"id\": "
                    + "\"SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0S1\", \"min-status\": \"draft\"}]}");

            var read = json("show", "T-0001");
            assertEquals("waiting", read.get("state"));
            assertTrue(read.get("description").toString().startsWith("SPEC-0001 says: Body."), read.toString());
            assertEquals("ready", json("show", "T-0002").get("state"));
        }
    }

    @Nested
    class Rendering {

        @Test
        void templatedFieldsRenderOnReadWithGroupAndTaskVars() {
            ok("group", "create", "--body", "{\"key\": \"orders\", \"title\": \"Orders\", \"vars\": "
                    + "{\"table\": \"orders\"}}");
            var task = json("create", "--body", "{\"title\": \"Analyse\", \"group\": \"orders\", \"vars\": "
                    + "{\"subject\": \"the {{ .vars.table }} table\"}, \"display\": \"Analyse {{ .vars.subject }}\", "
                    + "\"description\": \"Look at {{ .task.display }} in {{ .group.title }}.\"}");
            assertEquals("Analyse the orders table", task.get("display"));
            assertEquals("Look at Analyse the orders table in Orders.\n", task.get("description"));
        }

        @Test
        void aMissingVariableIsAUsageError() {
            var run = cli.run("at-task", "create", "--title", "Broken", "--display", "{{ .vars.nope }}");
            assertEquals(2, run.exit(), run.stderr());
            assertTrue(run.problem().get("detail").toString().contains("map has no entry for key \"nope\""),
                    run.stderr());
        }

        @Test
        void renderFalseKeepsLiteralBraces() {
            var task = json("create", "--body", "{\"title\": \"Literal\", \"render\": false, "
                    + "\"display\": \"{{ not a template }}\"}");
            assertEquals("{{ not a template }}", task.get("display"));
        }
    }

    @Nested
    class Index {

        @Test
        void reindexRebuildsTheSameIndex() throws IOException {
            ok("create", "--title", "One");
            ok("create", "--title", "Two", "--depends-on", "T-0001");
            ok("next", "--claim");
            String incremental = Files.readString(ws.resolve(".agent-tools/index/tasks.json"));
            assertEquals(3L, json("reindex").get("entries"));
            assertEquals(withoutWrittenState(incremental),
                    withoutWrittenState(Files.readString(ws.resolve(".agent-tools/index/tasks.json"))));
        }

        @Test
        void lintAndProgressReportTheTaskList() {
            ok("create", "--title", "One", "--labels", "analysis");
            assertEquals(Map.of("documents", 2L, "errors", 0L, "warnings", 1L, "infos", 0L, "issues",
                    List.of(Map.of("severity", "warning", "document", "T-0001",
                            "message", "has neither outputs nor a review; nothing checks it."))), ok("lint").json());
            var progress = json("progress");
            assertEquals(Map.of("ready", 1L), progress.get("states"));
            assertEquals(Map.of("ready", 1L), ((Map<?, ?>) progress.get("labels")).get("analysis"));
        }

        @Test
        void aTaskChangedOnDiskIsSeenWithoutReindex() throws IOException {
            ok("create", "--title", "One");
            var path = ws.resolve("tasks/T-0001-one.md");
            // as a branch switch would leave it
            Files.writeString(path, Files.readString(path).replace("title: One", "title: Uno")
                    .replace("revision: 1", "revision: 7"));

            var shown = json("show", "T-0001");
            assertEquals("Uno", shown.get("title"));
            assertEquals(7L, shown.get("revision"));
            assertTrue(ok("list", "--format", "md").stdout().contains("Uno"));
        }

        @Test
        void aTaskFileFromOutsideIsKnownBeforeTheNextHandleIsChosen() throws IOException {
            ok("create", "--title", "One");
            String id = (String) json("show", "T-0001").get("id");
            var copy = Files.readString(ws.resolve("tasks/T-0001-one.md")).replace(id, "T-01M7AB6T1N7QVQ8BWNKK10AXM5")
                    .replace("T-0001", "T-0002").replace("title: One", "title: Pulled");
            Files.writeString(ws.resolve("tasks/T-0002-pulled.md"), copy);

            assertEquals("Pulled", json("show", "T-0002").get("title"));
            assertEquals("T-0003", json("create", "--title", "Three").get("handle"));
        }

        @Test
        void aDeletedTaskFileLeavesTheList() throws IOException {
            ok("create", "--title", "One");
            ok("create", "--title", "Two");
            Files.delete(ws.resolve("tasks/T-0002-two.md"));

            assertEquals(3, cli.run("at-task", "show", "T-0002").exit());
            var list = ok("list", "--format", "md").stdout();
            assertTrue(list.contains("T-0001"));
            assertTrue(!list.contains("T-0002"), list);
        }
    }

    /** The index without the written state, which a reindex drops (Supersede chains and the written state). */
    @SuppressWarnings("unchecked")
    private static Object withoutWrittenState(String index) {
        var tree = (Map<String, Object>) new GsonJsonCodec().parse(index);
        ((List<Map<String, Object>>) tree.get("documents")).forEach(d -> d.remove("written"));
        return tree;
    }

    /** Listing without finished entries and linting what is named (Listing and linting by name). */
    @Nested
    class ByName {

        /** T-0001 done, T-0002 cancelled, T-0003 open. */
        private void oneOfEach() {
            ok("create", "--title", "Done");
            ok("start", "T-0001", "--revision", String.valueOf(revision("T-0001")));
            ok("finish", "T-0001");
            ok("create", "--title", "Dropped");
            ok("cancel", "T-0002", "--revision", String.valueOf(revision("T-0002")));
            ok("create", "--title", "Open");
        }

        @SuppressWarnings("unchecked")
        private List<Object> handles(String... args) {
            var groups = (List<Map<String, Object>>) json(args).get("groups");
            return groups.stream().flatMap(g -> ((List<Map<String, Object>>) g.get("tasks")).stream())
                    .map(t -> t.get("handle")).toList();
        }

        @Test
        void listLeavesOutDoneAndCancelledEntriesUnlessAll() {
            oneOfEach();

            assertEquals(List.of("T-0003"), handles("list"));
            assertEquals(List.of("T-0001", "T-0002", "T-0003"), handles("list", "--all"));
            var md = ok("list", "--format", "md").stdout();
            assertTrue(md.contains("T-0003") && !md.contains("T-0001"), md);
        }

        @Test
        void aFilterNeverBringsFinishedEntriesBack() {
            oneOfEach();

            assertEquals(List.of(), handles("list", "--filter", "state = done"));
            assertEquals(List.of("T-0001"), handles("list", "--all", "--filter", "state = done"));
        }

        @Test
        void lintChecksOnlyTheNamedEntries() throws IOException {
            ok("create", "--body", "{\"title\": \"Broken\", \"outputs\": [{\"path\": \"a.md\"}]}");
            var task = ws.resolve("tasks/T-0001-broken.md");
            Files.writeString(task, Files.readString(task).replace("path: a.md", "glob: src/**"));
            ok("create", "--title", "Clean", "--review", "human");

            assertEquals(List.of(), ok("lint", "T-0002").jsonObject().get("issues"));
            assertEquals(List.of(), ok("lint", "G-0000").jsonObject().get("issues"));
            ok("lint", "T-0002", "--format", "md");
            var run = cli.run("at-task", "lint", "T-0002", "T-0001");
            assertEquals(5, run.exit(), run.stderr());
            assertEquals(2L, run.jsonObject().get("documents"));
            var issues = (List<?>) run.jsonObject().get("issues");
            assertEquals(1, issues.size(), run.stdout());
            assertTrue(issues.toString().contains("T-0001") && issues.toString().contains("output src/** is a glob"),
                    run.stdout());
        }

        @Test
        void lintOfAnUnknownEntryIsNotFound() {
            ok("create", "--title", "One");

            var run = cli.run("at-task", "lint", "T-0099");

            assertEquals(3, run.exit(), run.stderr());
        }
    }
}
