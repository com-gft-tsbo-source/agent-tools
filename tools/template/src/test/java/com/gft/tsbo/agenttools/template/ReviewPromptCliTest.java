package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import com.gft.tsbo.agenttools.template.adapter.cli.TemplateModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * {@code render --task} on a Task in review: the built-in {@code review-task} while the review is an Agent's step, the
 * Task's own Prompt otherwise, and the commands {@code review-task} names (Interaction Modes in the Tools item 14).
 */
class ReviewPromptCliTest {

    private static final String REVIEW = "# Review of T-0001: Build";
    private static final String OWN = "# T-0001: Build";
    private static final String HUMAN = "human:tester";
    private static final String CODER = "agent:coder";
    private static final String REVIEWER = "agent:reviewer";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness task;
    private CliHarness doc;
    private CliHarness template;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        config("prompts/");
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        doc = new CliHarness(new DocModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
    }

    private void config(String prompts) throws IOException {
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                template:
                  search-path: ["%s", "builtin:"]
                """.formatted(prompts));
    }

    private static CliHarness.Run run(CliHarness cli, String author, String executable, String... args) {
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author);
        return cli.run(executable, args);
    }

    private static Map<String, Object> ok(CliHarness cli, String author, String executable, String... args) {
        var run = run(cli, author, executable, args);
        assertEquals(0, run.exit(), () -> executable + " " + String.join(" ", args) + "\n" + run.stderr()
                + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> at(String author, String... args) {
        return ok(task, author, "at-task", args);
    }

    private String revision() {
        return String.valueOf(at(HUMAN, "show", "T-0001").get("revision"));
    }

    private String prompt(String... more) {
        var args = new ArrayList<>(List.of("render", "--format", "text", "--task", "T-0001"));
        args.addAll(List.of(more));
        var run = template.run("at-template", args.toArray(String[]::new));
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.stdout();
    }

    private void create(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--description", "Build it.",
                "--no-preflight"));
        args.addAll(List.of(more));
        at(HUMAN, args.toArray(String[]::new));
    }

    private void work(String summary) {
        at(CODER, "start", "T-0001", "--revision", revision());
        at(CODER, "log", "T-0001", "--message", "half way");
        at(CODER, "finish", "T-0001", "--summary", summary);
    }

    private void inReview(String... more) {
        create(more);
        work("Built it");
        assertEquals("in-review", at(HUMAN, "show", "T-0001").get("status"));
    }

    private void mode(String mode) {
        at(HUMAN, "workmode", "T-0001", mode, "--revision", revision());
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    @Nested
    class WhichPrompt {

        @ParameterizedTest
        @CsvSource({
            "co-work,human,,false", "co-work,agent,,true", "co-work,agent+human,,true",
            "supported,human,,true", "supported,agent,,true", "supported,agent+human,,true",
            "supported,human,group-close,false", "supported,agent,group-close,true",
            "automatic,human,,true", "automatic,agent,,true", "automatic,agent+human,,true",
            "automatic,human,group-review,true", "automatic,human,roadmap,false"})
        void followsWhoDoesTheReview(String mode, String review, String type, boolean agent) {
            inReview(type == null ? new String[] {"--template", "work-on-task", "--review", review}
                    : new String[] {"--template", "work-on-task", "--review", review, "--task-type", type});
            mode(mode);

            assertTrue(prompt().startsWith(agent ? REVIEW : OWN), prompt());
            var next = run(task, HUMAN, "at-task", "next");
            assertEquals(agent, next.exit() == 0 && "review".equals(next.jsonObject().get("action")),
                    "the rule of at-task next: " + next.stdout());
        }

        @Test
        void afterTheAgentsApprovalItIsTheHumansReview() {
            inReview("--template", "work-on-task", "--review", "agent+human");
            assertTrue(prompt().contains("left to the human, who reviews it after you"), prompt());
            report("approved", "--ref", "reviews=T-0001@" + revision());
            submit("REVIEW-0001");
            assertTrue(prompt().startsWith(OWN), prompt());
            mode("automatic");
            assertTrue(prompt().startsWith(REVIEW), prompt());
            assertFalse(prompt().contains("left to the human"), prompt());
        }

        @Test
        void aPendingQualityCheckComesFirst() throws IOException {
            Files.createDirectories(ws.resolve("prompts"));
            Files.writeString(ws.resolve("prompts/qc.md"), "Check it.");
            create("--template", "work-on-task", "--review", "agent", "--quality-check.template", "qc",
                    "--quality-check.role", "reviewer");
            work("Built it");
            at(REVIEWER, "start", "T-0001", "--revision", revision());
            Files.writeString(ws.resolve("finding.json"), """
                    {"type": "finding", "title": "Quality check", "refs": [{"id": "T-0001", "rel": "derives-from"}],
                     "fields": {"kind": "quality-check", "items": [
                       {"key": "QC-1", "confidence": "observed", "severity": "note", "issue": "Unclear"}]}}
                    """);
            ok(doc, REVIEWER, "at-doc", "create", "--body", "@finding.json");
            at(REVIEWER, "finish", "T-0001");
            assertTrue(prompt().startsWith(REVIEW), prompt());

            at(HUMAN, "quality-check", "T-0001", "--revision", revision());
            assertEquals("in-review", at(HUMAN, "show", "T-0001").get("status"));
            assertEquals("Check it.", prompt().strip());
        }

        @Test
        void onlyATaskInReviewIsReviewed() {
            create("--template", "work-on-task", "--review", "agent");
            assertTrue(prompt().startsWith(OWN));
            at(CODER, "start", "T-0001", "--revision", "1");
            assertTrue(prompt().startsWith(OWN));
        }

        @Test
        void stageExecuteStillRendersTheTasksOwnPrompt() {
            inReview("--template", "work-on-task", "--review", "agent");
            assertTrue(prompt("--stage", "execute").startsWith(OWN));
        }

        @Test
        void isLookedUpForTheReviewerAndTheIncludedPromptForTheTasksRole() throws IOException {
            config("prompts/{role}/");
            for (var role : List.of("coder", "reviewer")) {
                Files.createDirectories(ws.resolve("prompts/" + role));
                Files.writeString(ws.resolve("prompts/" + role + "/own.md"), "Own of the " + role + ".");
            }
            Files.writeString(ws.resolve("prompts/reviewer/review-task.md"), "Mine: {{ .review.prompt }}");
            inReview("--template", "own", "--role", "coder", "--review", "agent");

            assertEquals("Mine: Own of the coder.", prompt().strip());
            var which = template.run("at-template", "which", "--task", "T-0001").jsonObject();
            assertEquals("review-task", which.get("template"));
            assertTrue(String.valueOf(which.get("found")).replace('\\', '/')
                    .endsWith("prompts/reviewer/review-task.md"), which.toString());
        }

        @Test
        void lintKnowsIt() {
            var run = template.run("at-template", "lint", "review-task");
            assertEquals(0, run.exit(), run.stdout());
            assertEquals("[]", run.stdout().strip());
        }
    }

    @Nested
    class WhatItCarries {

        @Test
        void theTasksOwnPromptTheHistoryAndTheOutputs() throws IOException {
            create("--template", "work-on-task", "--review", "agent", "--body",
                    "{\"outputs\": [{\"path\": \"out.txt\"}]}");
            at(HUMAN, "log", "T-0001", "--message", "before any Run");
            at(CODER, "start", "T-0001", "--revision", "1");
            Files.writeString(ws.resolve("out.txt"), "x");
            at(CODER, "finish", "T-0001", "--summary", "Built it");

            var prompt = prompt();

            var own = prompt.substring(prompt.indexOf("## The Task's own Prompt"));
            var review = prompt.substring(0, prompt.length() - own.length());
            assertTrue(own.contains(OWN) && own.contains("Build it."), own);
            assertTrue(review.contains("\n\n- the file out.txt\n\n"), review);
            assertTrue(review.contains("finished: Built it"), review);
            assertTrue(review.contains("its own claim"), review);
            assertTrue(review.contains("not the Agent that did\nthe work"), review);
            assertTrue(review.contains("Change nothing in the work"), review);
            assertFalse(prompt.toLowerCase(java.util.Locale.ROOT).contains("git "), prompt);
        }

        @Test
        void onlyTheHistoryOfTheLastRound() {
            inReview("--template", "work-on-task", "--review", "agent");
            report("changes-requested", "--ref", "reviews=T-0001@" + revision());
            submit("REVIEW-0001");
            work("Built it better");
            assertTrue(prompt().contains("finished: Built it better"), prompt());
            assertFalse(prompt().contains("finished: Built it;"), prompt());
        }

        @Test
        void theReasonOfAReviewRequest() {
            create("--template", "work-on-task", "--review", "none");
            work("Built it");
            at(HUMAN, "review", "request", "T-0001", "--revision", revision(), "--review", "agent", "--reason",
                    "Look at the names");
            assertTrue(prompt().startsWith(REVIEW), prompt());
            assertTrue(prompt().contains("Look at the names") && prompt().contains("finished: Built it"), prompt());
        }

        @Test
        void theAnswerToABlockerOnce() {
            inReview("--template", "work-on-task", "--review", "agent");
            at(REVIEWER, "blocker", "add", "T-0001", "--question", "Is TICKET-0001 meant?");
            assertEquals("in-review", at(HUMAN, "show", "T-0001").get("status"));
            at(HUMAN, "blocker", "resolve", "T-0001", "B1", "--answer", "It is.");

            assertEquals("review", at(HUMAN, "next").get("action"));
            assertEquals(1, count(prompt(), "Answer: It is."), prompt());
            assertTrue(prompt().indexOf("Answer: It is.") < prompt().indexOf("## 1."), prompt());
        }

        @Test
        void aTaskWithoutATemplateShowsItsDescriptionAndInputs() throws IOException {
            Files.createDirectories(ws.resolve("rules"));
            Files.writeString(ws.resolve("rules/one.md"), "Be brief.");
            inReview("--review", "agent", "--body",
                    "{\"inputs\": [{\"name\": \"rules\", \"glob\": \"rules/*.md\"}]}");
            var prompt = prompt();
            assertTrue(prompt.contains("T-0001 has no Prompt of its own."), prompt);
            assertTrue(prompt.contains("### Description\n\nBuild it."), prompt);
            assertTrue(prompt.contains("- rules: files matching rules/*.md"), prompt);
            assertFalse(prompt.contains("### Command"), prompt);
            assertFalse(prompt.contains("## The Task's own Prompt"), prompt);
        }

        @Test
        void aCommandTaskShowsItsCommand() {
            at(HUMAN, "create", "--title", "Build", "--description", "Build it.", "--command", "make all", "--review",
                    "agent");
            work("Built it");
            assertTrue(prompt().contains("it runs a command"), prompt());
            assertTrue(prompt().contains("### Command\n\n```\nmake all\n```"), prompt());
        }
    }

    private Map<String, Object> report(String verdict, String... refs) {
        var args = new ArrayList<>(List.of("create", "--type", "review-report", "--title", "Review of T-0001",
                "--field", "verdict=" + verdict));
        args.addAll(List.of(refs));
        return ok(doc, REVIEWER, "at-doc", args.toArray(String[]::new));
    }

    /** Steps 4 and 5 of the Prompt for a report just created. */
    private Map<String, Object> submit(String report) {
        var submitted = ok(doc, REVIEWER, "at-doc", "submit", report, "--revision", "1");
        return at(REVIEWER, "review", "submit", "T-0001", "--report", report, "--revision",
                String.valueOf(submitted.get("revision")));
    }

    /** The reviewer's way through the Prompt, its commands taken from the rendered text. */
    @Nested
    class TheCommandsItNames {

        private String command(String prompt, String start) {
            int from = prompt.indexOf("`" + start);
            assertTrue(from >= 0, () -> start + " in " + prompt);
            return prompt.substring(from + 1, prompt.indexOf('`', from + 1));
        }

        private Map<String, Object> follow(CliHarness cli, String command, String... more) {
            var words = new ArrayList<String>();
            var matcher = java.util.regex.Pattern.compile("\"([^\"]*)\"|(\\S+)").matcher(command);
            while (matcher.find()) {
                words.add(matcher.group(1) != null ? matcher.group(1) : matcher.group(2));
            }
            words.addAll(List.of(more));
            return ok(cli, REVIEWER, words.get(0), words.subList(1, words.size()).toArray(String[]::new));
        }

        /** Creates, writes, revises, submits and links a report; the Task after it. */
        private Map<String, Object> review(String verdict, String... more) throws IOException {
            var prompt = prompt();
            var draft = follow(doc, command(prompt, "at-doc create").replace("<approved|changes-requested>", verdict),
                    more);
            String report = String.valueOf(draft.get("handle"));
            var file = ws.resolve(String.valueOf(draft.get("path")));
            Files.writeString(file, Files.readString(file).replace("## Summary\n", "## Summary\n\nChecked it.\n"));
            var revised = follow(doc, fill(command(prompt, "at-doc revise"), report, "1"));
            assertFalse(revised.containsKey("stale-pins"), revised.toString());
            var submitted = follow(doc, fill(command(prompt, "at-doc submit"), report, revised.get("revision")));
            return follow(task, fill(command(prompt, "at-task review submit"), report, submitted.get("revision")));
        }

        private String fill(String command, String report, Object revision) {
            return command.replace("<report>", report).replace("<n>", String.valueOf(revision));
        }

        private List<?> earlier() {
            return (List<?>) follow(doc, command(prompt(), "at-doc find")).get("documents");
        }

        @Test
        void leadToDone() throws IOException {
            inReview("--template", "work-on-task", "--review", "human");
            mode("automatic");
            assertEquals(0, earlier().size());
            assertEquals("done", review("approved").get("status"));
        }

        @Test
        void leadToReworkAndThroughFurtherRoundsToDone() throws IOException {
            inReview("--template", "work-on-task", "--review", "human");
            mode("automatic");
            var reopened = review("changes-requested");
            assertEquals("open", reopened.get("status"));
            assertEquals(1, ((Number) reopened.get("rework")).intValue());

            work("Built it better");
            assertEquals(1, earlier().size());
            assertEquals("open", review("changes-requested").get("status"));

            work("Built it best");
            assertEquals(2, earlier().size());
            assertEquals("done", review("approved").get("status"));
        }

        @Test
        void sendAWronglyDescribedTaskBackToDraft() throws IOException {
            inReview("--template", "work-on-task", "--review", "agent");
            assertTrue(prompt().contains("`--field reopen-to=draft`"), prompt());
            assertEquals("draft", review("changes-requested", "--field", "reopen-to=draft").get("status"));
        }

        @Test
        void noticeATaskThatChangedBeforeTheReportIsSubmitted() throws IOException {
            inReview("--template", "work-on-task", "--review", "agent");
            var draft = follow(doc, command(prompt(), "at-doc create").replace("<approved|changes-requested>",
                    "approved"));
            String pinned = "revision: " + revision();
            at(HUMAN, "update", "T-0001", "--revision", revision(), "--description", "Build it well.");
            var revised = follow(doc, "at-doc revise REVIEW-0001 --revision 1");
            assertTrue(revised.containsKey("stale-pins"), revised.toString());

            var file = ws.resolve(String.valueOf(draft.get("path")));
            var text = Files.readString(file);
            int ref = text.indexOf(pinned, text.indexOf("rel: reviews"));
            assertTrue(ref > 0, text);
            Files.writeString(file, text.substring(0, ref) + "revision: " + revision()
                    + text.substring(ref + pinned.length()));
            revised = follow(doc, "at-doc revise REVIEW-0001 --revision " + revised.get("revision"));
            assertFalse(revised.containsKey("stale-pins"), revised.toString());
            follow(doc, "at-doc submit REVIEW-0001 --revision " + revised.get("revision"));
        }

        @Test
        void replaceAReportSubmittedForAnOlderRevision() throws IOException {
            inReview("--template", "work-on-task", "--review", "agent");
            report("approved", "--ref", "reviews=T-0001@" + revision());
            ok(doc, REVIEWER, "at-doc", "submit", "REVIEW-0001", "--revision", "1");
            at(HUMAN, "update", "T-0001", "--revision", revision(), "--description", "Build it well.");
            assertEquals(4, run(task, REVIEWER, "at-task", "review", "submit", "T-0001", "--report", "REVIEW-0001",
                    "--revision", "2").exit());
            // never handed to the Task, it is still open: the refusal names it, as the Prompt says
            String second = String.valueOf(report("approved", "--ref", "reviews=T-0001@" + revision()).get("handle"));
            var refused = run(doc, REVIEWER, "at-doc", "submit", second, "--revision", "1");
            assertEquals(5, refused.exit(), refused.stderr());
            assertTrue(refused.stderr().contains("already has the open Review Report REVIEW-0001"),
                    refused.stderr());
            Files.delete(ws.resolve(String.valueOf(ok(doc, REVIEWER, "at-doc", "show", second).get("path"))));
            assertEquals("done", review("approved", "--ref", "supersedes=REVIEW-0001").get("status"));
        }
    }
}
