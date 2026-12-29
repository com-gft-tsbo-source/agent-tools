package com.gft.tsbo.agenttools.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import com.gft.tsbo.agenttools.template.adapter.cli.TemplateModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The built-in Prompts {@code preflight-task} and {@code work-on-task} by Interaction Mode and {@code task-type}, and
 * the decisions recorded in a Task (Interaction Modes items 5, 6 and 9, Interaction Modes in the Tools items 6, 8 and
 * 15, Consult Levels without the human).
 */
class InteractionPromptCliTest {

    private static final String LIMITS = "## What you decide without the human";
    private static final String DECISIONS = "## Decisions so far";
    private static final String GRILLING = "`agent-tools-core:grilling`";
    private static final String DETAILING = "`agent-tools-core:detailing`";
    private static final String AGENT_APPROVES = "Run `at-task approve T-0001 --revision <n>` yourself";
    private static final String HUMAN_APPROVES = "Ask the human to run\n`! at-task approve T-0001 --revision <n>`";

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness task;
    private CliHarness template;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        Files.writeString(ws.resolve(".agent-tools/config.yaml"), """
                common:
                  author: human:tester
                """);
        task = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        template = new CliHarness(new TemplateModule(), ws, dir.resolve("home"));
    }

    private Map<String, Object> at(String... args) {
        var run = task.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private String revision() {
        return String.valueOf(at("show", "T-0001").get("revision"));
    }

    private String prompt(String... more) {
        var args = new ArrayList<>(List.of("render", "--format", "text", "--task", "T-0001"));
        args.addAll(List.of(more));
        var run = template.run("at-template", args.toArray(String[]::new));
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.stdout();
    }

    /** T-0001 with the built-in Prompt. */
    private void create(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--description", "Build it.", "--template",
                "work-on-task"));
        args.addAll(List.of(more));
        at(args.toArray(String[]::new));
    }

    private void mode(String mode) {
        at("workmode", "T-0001", mode, "--revision", revision());
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    /** The Task's own Prompt at the end of a Preflight Prompt. */
    private static String embedded(String preflight) {
        return preflight.substring(preflight.indexOf("## The Task's Prompt"));
    }

    private static String ownPart(String preflight) {
        return preflight.substring(0, preflight.indexOf("## The Task's Prompt"));
    }

    private static final String WORKMODE = "workmode";

    @Nested
    class ThePreflight {

        @ParameterizedTest
        @CsvSource({"co-work,", "co-work,group-detail", "co-work,group-review", "co-work,group-close",
            "supported,group-detail", "supported,group-review", "supported,group-close", "automatic,roadmap",
            "supported,roadmap"})
        void withTheHumanGrillsThemAndMarksWhatIsSettled(String mode, String type) {
            create(type == null ? new String[0] : new String[] {"--task-type", type});
            mode(mode);

            var own = ownPart(prompt());

            assertTrue(own.contains(GRILLING), own);
            assertFalse(own.contains(DETAILING), own);
            assertTrue(own.contains("--decided-by <user|agent> --session grilling"), own);
            assertTrue(own.contains("`at-roadmap ticket resolve … --session grilling`"), own);
            assertFalse(own.contains("--session detailing"), own);
            assertFalse(own.contains("--decided-by agent"), own);
            assertTrue(own.contains(HUMAN_APPROVES), own);
            assertFalse(own.contains(AGENT_APPROVES), own);
            assertTrue(own.contains("only when the human confirms it"), own);
            assertFalse(own.contains(LIMITS), own);
        }

        @ParameterizedTest
        @CsvSource({"supported,", "automatic,", "automatic,group-detail", "automatic,group-review",
            "automatic,group-close"})
        void withoutTheHumanDetailsAndApprovesItself(String mode, String type) {
            create(type == null ? new String[0] : new String[] {"--task-type", type});
            mode(mode);

            var prompt = prompt();
            var own = ownPart(prompt);

            assertTrue(own.contains(DETAILING), own);
            assertFalse(own.contains(GRILLING), own);
            assertFalse(own.contains("--session grilling"), own);
            assertTrue(own.contains("`at-roadmap ticket resolve … --session detailing`"), own);
            assertTrue(own.contains("`at-roadmap ticket resolve … --decided-by agent`"), own);
            assertTrue(own.contains(AGENT_APPROVES), own);
            assertFalse(own.contains(HUMAN_APPROVES), own);
            assertTrue(own.contains("add it to the Task's `awaits` yourself"), own);
            assertEquals(1, count(own, LIMITS), own);
            assertTrue(own.contains("touches an ADR or the Whitelist"), own);
            assertTrue(own.contains("`at-task blocker add T-0001"), own);
            assertFalse(prompt.contains("at-task consult"), prompt);
        }

        @Test
        void storedApproveAgentNeedsNoApprovalInAnyMode() {
            create("--preflight.approve", "agent");
            assertFalse(prompt().contains(HUMAN_APPROVES));
            mode("automatic");
            assertFalse(prompt().contains(AGENT_APPROVES));
        }

        @Test
        void aChangeDuringTheRunReachesOnlyTheApprovalAndTheExecuteRun() {
            create();
            at("start", "T-0001", "--revision", "1");
            mode("automatic");

            var changed = prompt();
            assertTrue(ownPart(changed).contains(GRILLING), changed);
            assertTrue(ownPart(changed).contains(AGENT_APPROVES), changed);
            assertTrue(embedded(changed).contains(LIMITS), changed);
        }

        @Test
        void aChangeBackToCoWorkDuringTheRunNeedsTheHumansApproval() {
            create();
            mode("automatic");
            at("start", "T-0001", "--revision", revision());
            mode("co-work");

            var changed = prompt();
            assertTrue(ownPart(changed).contains(DETAILING), changed);
            assertTrue(ownPart(changed).contains(HUMAN_APPROVES), changed);
            assertFalse(embedded(changed).contains(LIMITS), changed);
        }
    }

    @Nested
    class TheExecuteRun {

        @ParameterizedTest
        @CsvSource({"co-work,", "co-work,group-detail", "supported,group-detail", "supported,group-review",
            "supported,group-close", "automatic,roadmap"})
        void withTheHumanNothingChanges(String mode, String type) {
            create(type == null ? new String[] {"--no-preflight"}
                    : new String[] {"--no-preflight", "--task-type", type});
            mode(mode);

            var prompt = prompt();

            assertFalse(prompt.contains(LIMITS), prompt);
            assertFalse(prompt.contains("without the human"), prompt);
            assertTrue(prompt.contains("never of kind `detail`"), prompt);
            assertFalse(prompt.contains("--decided-by"), prompt);
        }

        @ParameterizedTest
        @ValueSource(strings = {"supported", "automatic"})
        void withoutTheHumanDecidesWithinTheLimits(String mode) {
            create("--no-preflight");
            mode(mode);

            var prompt = prompt();

            assertEquals(1, count(prompt, LIMITS), prompt);
            assertTrue(prompt.contains("`at-task log T-0001 --decided-by agent --session detailing --question"), prompt);
            assertTrue(prompt.contains("`at-roadmap ticket resolve … --session detailing`"), prompt);
            assertTrue(prompt.contains("`at-roadmap ticket resolve … --decided-by agent`"), prompt);
            assertFalse(prompt.contains("never of kind `detail`"), prompt);
            assertFalse(prompt.contains("at-task consult"), prompt);
            assertFalse(prompt.contains("of a Group without the human"), "an ordinary Task: " + prompt);
        }

        @ParameterizedTest
        @CsvSource({"group-detail,The detailing", "group-review,The review", "group-close,The closing"})
        void aSpecialTaskWithoutTheHumanGetsItsOwnRulesOnly(String type, String heading) {
            create("--no-preflight", "--task-type", type);
            mode("automatic");

            var prompt = prompt();

            assertEquals(1, count(prompt, " of a Group without the human"), prompt);
            assertTrue(prompt.contains("## " + heading + " of a Group without the human"), prompt);
            assertEquals("group-detail".equals(type), prompt.contains("before you create any Task"), prompt);
            assertEquals("group-close".equals(type), prompt.contains("one Blocker at the end"), prompt);
            assertEquals(!"group-detail".equals(type), prompt.contains("(fix, defer or accept)"), prompt);
        }

        @Test
        void theRunKeepsItsModeAndTheNextOneFollowsTheChange() {
            create("--no-preflight");
            at("start", "T-0001", "--revision", "1");
            mode("automatic");
            assertFalse(prompt().contains(LIMITS), "started in co-work");
            at("release", "T-0001", "--outcome", "aborted");
            assertTrue(prompt().contains(LIMITS), "the next Run");
        }

        @Test
        void aTemplateRenderedWithoutATaskHasTheHuman() {
            var run = template.run("at-template", "render", "--format", "text", "--template", "work-on-task", "--set",
                    "task.handle=T-0009", "--set", "task.title=Build", "--set", "group.title=G", "--set",
                    "task.description=x", "--set", "group.description=y", "--set", "inputs.rules.glob=*.md");
            assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
            assertFalse(run.stdout().contains(LIMITS), run.stdout());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"co-work", "supported", "automatic"})
    void noPromptOffersTheChoiceOfTheMode(String mode) {
        for (var type : Arrays.asList(null, "group-detail", "group-review", "group-close", "roadmap")) {
            create(type == null ? new String[0] : new String[] {"--task-type", type});
            String handle = "T-000" + (1 + Arrays.asList(null, "group-detail", "group-review", "group-close", "roadmap")
                    .indexOf(type));
            at("workmode", handle, mode, "--revision", "1");
            for (var stage : List.of("preflight", "execute")) {
                var run = template.run("at-template", "render", "--format", "text", "--task", handle, "--stage", stage);
                assertEquals(0, run.exit(), run::stderr);
                assertFalse(run.stdout().contains(WORKMODE), run.stdout());
            }
        }
    }

    @Nested
    class TheDecisions {

        private void decide() {
            at("log", "T-0001", "--question", "Which store? [Task]", "--message", "Use SQLite", "--proposed",
                    "Plain files", "--decided-by", "user", "--session", "grilling");
            at("log", "T-0001", "--message", "half way");
            at("log", "T-0001", "--question", "How many tables? [Task]", "--message", "One table", "--reason",
                    "There is {{ one }} entity.", "--decided-by", "agent", "--session", "detailing");
        }

        private static final String LISTED = """
                - C1 [user, grilling] Which store? [Task]
                  Answer: Use SQLite
                - C2 [agent, detailing] How many tables? [Task]
                  Answer: One table
                  Why: There is {{ one }} entity.
                """;

        @Test
        void withoutAnyThereIsNoSection() {
            create("--no-preflight");
            at("log", "T-0001", "--message", "half way");
            assertFalse(prompt().contains(DECISIONS));
        }

        @ParameterizedTest
        @ValueSource(strings = {"co-work", "supported", "automatic"})
        void areListedOldestFirstWithTheirMarksInEveryMode(String mode) {
            create("--no-preflight");
            mode(mode);
            decide();
            var prompt = prompt();
            assertEquals(1, count(prompt, DECISIONS), prompt);
            assertTrue(prompt.contains("\n\n" + LISTED + "\n"), prompt);
            assertFalse(prompt.contains("half way"), prompt);
            assertFalse(prompt.contains("Plain files"), "the rejected proposal is left out: " + prompt);
            assertTrue(prompt.indexOf("Build it.") < prompt.indexOf(DECISIONS), prompt);
        }

        @Test
        void oneRecordedBeforeTheSectionExistedShowsItsText() throws IOException {
            create("--no-preflight");
            try (var files = Files.list(ws.resolve("tasks"))) {
                var file = files.filter(p -> p.getFileName().toString().startsWith("T-0001-")).findFirst()
                        .orElseThrow();
                Files.writeString(file, Files.readString(file).stripTrailing() + "\n- 2026-01-01T00:00:00Z agent:coder "
                        + "log lifecycle — decision [user, grilling]: Which store? — SQLite\n");
            }
            at("reindex");
            decide();
            assertTrue(prompt().contains("\n\n- [user, grilling] Which store? — SQLite\n" + LISTED), prompt());
        }

        /** How a Prompt has decisions recorded, with the human and without them. */
        @Test
        void thePreflightRecordsEachOneAsSoonAsItIsSettledWithTheHuman() {
            create();
            decide();
            var own = ownPart(prompt());
            assertTrue(own.contains("as soon as the human has settled it"), own);
            assertTrue(own.contains("--decided-by <user|agent> --session grilling --question"), own);
            assertTrue(own.contains("--proposed \"none, raised by the human\""), own);
            assertTrue(own.contains("present it to the human as an additional option"), own);
            assertTrue(own.contains("recorded in <ticket>: C<n>"), own);
            assertFalse(own.contains("--session detailing"), own);
            assertFalse(own.contains("one of the alternatives"), own);
        }

        @Test
        void thePreflightWithoutTheHumanLeavesTheRecordingToDetailing() {
            create();
            mode("automatic");
            decide();
            var own = ownPart(prompt());
            assertTrue(own.contains("records it at once as an entry `C<n>`"), own);
            assertTrue(own.contains("depart from one marked `user`"), own);
            assertTrue(own.contains("recorded in <ticket>: C<n>"), own);
            assertFalse(own.contains("--session grilling"), own);
            assertFalse(own.contains("additional option"), own);
        }

        @Test
        void theTaskPromptRecordsThemOnlyWithoutTheHuman() {
            create("--no-preflight");
            assertFalse(prompt().contains("--decided-by"), prompt());
            mode("automatic");
            assertTrue(prompt().contains("--session detailing --question \"<question> [<level>]\" --message "
                    + "\"<answer>\"\n--reason \"<reason>\"`"), prompt());
            assertTrue(prompt().contains("recorded in <ticket>: C<n>"), prompt());
        }

        @Test
        void areStillThereAfterARedo() {
            create("--no-preflight", "--review", "none");
            at("start", "T-0001", "--revision", "1");
            decide();
            at("finish", "T-0001");
            at("redo", "--entry", "T-0001");
            assertTrue(prompt().contains(LISTED), prompt());
        }

        @Test
        void aPreflightShowsThemOnceInTheTasksOwnPrompt() {
            create();
            decide();
            var prompt = prompt();
            assertEquals(1, count(prompt, DECISIONS), prompt);
            assertTrue(embedded(prompt).contains(LISTED), prompt);
            assertTrue(ownPart(prompt).contains("\"Decisions so far\""), prompt);
        }

        @Test
        void aPreflightWithoutAnyDoesNotMentionThem() {
            create();
            assertFalse(ownPart(prompt()).contains("\"Decisions so far\""));
        }

        @Test
        void aDialogueShowsThemOnce() throws IOException {
            Files.writeString(ws.resolve("q.md"), "1. Which store?\n");
            create("--no-preflight", "--consult.execute.level", "allowed");
            at("next", "--claim", "--run", "RUN-1");
            decide();
            at("consult", "T-0001", "--run", "RUN-1", "--questions", "q.md", "--progress", "q.md");
            var prompt = prompt();
            assertTrue(prompt.startsWith("# Dialogue on T-0001"), prompt);
            assertEquals(1, count(prompt, LISTED), prompt);
        }
    }
}
