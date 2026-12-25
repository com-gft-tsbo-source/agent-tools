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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code consult} and {@code dialogue} (Drafts and Consult Levels items 8 and 9, Stages and Dialogues in the one value
 * items 3 and 5): the status {@code awaiting-human} with its Stage, refused by level, condition and the consult limit;
 * the {@code ## Dialogue} section, with or without a {@code consult}; {@code required} at the end of a Stage.
 */
class ConsultDialogueCliTest {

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
        Files.writeString(ws.resolve("questions.md"), "1. Which store?\n   Recommended: the file store.\n");
        Files.writeString(ws.resolve("progress.md"), "The parser is done; the writer waits for the store.\n");
        Files.writeString(ws.resolve("round.md"), "The file store, said the human.\n");
        Files.writeString(ws.resolve("decisions.md"), "Use the file store.\n");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private Map<String, Object> json(String... args) {
        return ok(args).jsonObject();
    }

    private String refused(int exit, String... args) {
        var run = cli.run("at-task", args);
        assertEquals(exit, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.stderr();
    }

    private Path taskFile() throws IOException {
        try (var files = Files.list(ws.resolve("tasks"))) {
            return files.filter(p -> p.getFileName().toString().startsWith("T-0001-")).findFirst().orElseThrow();
        }
    }

    private String file() throws IOException {
        return Files.readString(taskFile());
    }

    private String history() {
        return String.valueOf(json("show", "T-0001").get("history"));
    }

    private String status() {
        return String.valueOf(json("show", "T-0001").get("status"));
    }

    /** T-0001 with a Preflight, its levels set by {@code more}, its Preflight Run started. */
    private void inPreflight(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build"));
        args.addAll(List.of(more));
        ok(args.toArray(String[]::new));
        ok("next", "--claim", "--run", "RUN-1");
    }

    /** T-0001 without a Preflight, its levels set by {@code more}, its Execute Run started. */
    private void inExecute(String... more) {
        var args = new ArrayList<>(List.of("create", "--title", "Build", "--no-preflight", "--review", "none"));
        args.addAll(List.of(more));
        ok(args.toArray(String[]::new));
        ok("next", "--claim", "--run", "RUN-1");
    }

    private CliHarness.Run consult(String... more) {
        var args = new ArrayList<>(List.of("consult", "T-0001", "--run", "RUN-1", "--questions", "questions.md",
                "--progress", "progress.md"));
        args.addAll(List.of(more));
        return cli.run("at-task", args.toArray(String[]::new));
    }

    private void consulted(String... more) {
        var run = consult(more);
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
    }

    /** Back from {@code awaiting-human} to the entry status of the Stage through a human's resume, and the next Run. */
    private void backAndStarted() {
        ok("resume", "T-0001", "--revision", String.valueOf(json("show", "T-0001").get("revision")), "--reason",
                "go on");
        ok("start", "T-0001", "--revision", String.valueOf(json("show", "T-0001").get("revision")), "--run",
                "RUN-1");
    }

    @Nested
    class Levels {

        @Test
        void forbiddenRefusesEveryConsult() {
            inExecute();
            assertTrue(consult("--condition", "grilling").stderr().contains("forbidden"));
            assertEquals(5, consult().exit());
            assertEquals("in-progress", status());
        }

        @Test
        void tentativeNeedsACondition() {
            inPreflight();
            var run = consult();
            assertEquals(5, run.exit());
            assertTrue(run.stderr().contains("tentative"), run.stderr());
            consulted("--condition", "grilling");
            assertEquals("awaiting-human", status());
            assertTrue(history().contains("[in-progress → awaiting-human] consult lifecycle — consulted the human "
                    + "(grilling): Dialogue D1"), history());
        }

        @Test
        void aWhenConditionNamesAnExistingSentence() {
            ok("create", "--no-preflight", "--body", "{\"title\": \"Build\", \"consult\": {\"execute\": "
                    + "{\"level\": \"tentative\", \"when\": [\"the schema changes\"]}}}");
            ok("next", "--claim", "--run", "RUN-1");
            assertEquals(5, consult("--condition", "when:2").exit());
            assertEquals(5, consult("--condition", "when:0").exit());
            consulted("--condition", "when:1");
            assertTrue(history().contains("(when:1)"), history());
        }

        @Test
        void aPromptConditionQuotesTheMention() {
            inPreflight();
            assertEquals(2, consult("--condition", "prompt:\"\"").exit());
            assertEquals(2, consult("--condition", "whenever").exit());
            consulted("--condition", "prompt:\"Ask about the store.\"");
            assertTrue(history().contains("(prompt:\"Ask about the store.\")"), history());
        }

        @Test
        void allowedTakesAnOptionalConditionAndRecordsIt() throws IOException {
            inExecute("--consult.execute.level", "allowed");
            consulted();
            assertTrue(history().contains("consulted the human: Dialogue D1"), history());
            assertTrue(file().contains("### D1 — 2026-11-10T09:00:00.000000000Z execute consult\n"), file());
            backAndStarted();
            consulted("--condition", "grilling");
            assertTrue(file().contains("### D2 — 2026-11-10T09:00:00.000000000Z execute consult (grilling)\n"), file());
        }

        @Test
        void requiredNeedsNoConditionAndSaysRequired() throws IOException {
            inExecute("--consult.execute.level", "required");
            consulted();
            assertTrue(history().contains("consulted the human (required): Dialogue D1"), history());
            assertTrue(file().contains("execute consult (required)\n"), file());
        }

        @Test
        void theQualityCheckHasNoDialogue() {
            ok("create", "--title", "Build", "--no-preflight", "--review", "none", "--quality-check.template", "qc",
                    "--consult.execute.level", "allowed");
            ok("next", "--claim");
            ok("finish", "T-0001");
            ok("next", "--claim", "--run", "RUN-1");
            assertTrue(consult().stderr().contains("Quality check"));
            assertEquals(5, consult().exit());
        }

        @Test
        void aConsultWithoutARunTakesTheOneOfTheEnvironment() {
            inExecute("--body", "{\"consult\": {\"execute\": {\"level\": \"allowed\"}}}");
            String[] consult = {"consult", "T-0001", "--questions", "questions.md", "--progress", "progress.md"};

            cli.environment().set("AGENT_TOOLS_COMMON_RUN", "RUN-2");
            assertEquals(4, cli.run("at-task", consult).exit());
            cli.environment().set("AGENT_TOOLS_COMMON_RUN", "RUN-1");
            ok(consult);

            assertEquals("awaiting-human", status());
        }

        @Test
        void aConsultOutsideARunOrInAnotherRunIsRefused() {
            ok("create", "--title", "Build", "--no-preflight", "--consult.execute.level", "allowed");
            assertEquals(5, consult().exit());
            ok("next", "--claim", "--run", "RUN-1");
            assertEquals(4, cli.run("at-task", "consult", "T-0001", "--run", "RUN-2", "--questions",
                    "questions.md", "--progress", "progress.md").exit());
        }

        @Test
        void theFilesMustExistAndHoldText() throws IOException {
            inExecute("--consult.execute.level", "allowed");
            Files.writeString(ws.resolve("empty.md"), "  \n");
            assertEquals(2, cli.run("at-task", "consult", "T-0001", "--questions", "missing.md", "--progress",
                    "progress.md").exit());
            assertEquals(2, cli.run("at-task", "consult", "T-0001", "--questions", "questions.md", "--progress",
                    "empty.md").exit());
            Files.writeString(ws.resolve("broken.md"), "Text\n## History\n");
            assertEquals(2, cli.run("at-task", "consult", "T-0001", "--questions", "broken.md", "--progress",
                    "progress.md").exit());
            assertEquals("in-progress", status());
        }
    }

    @Nested
    class TheLimit {

        @Test
        void threeConsultsPerEntryIntoTheStageByDefault() throws IOException {
            inExecute("--consult.execute.level", "allowed");
            for (int i = 0; i < 3; i++) {
                consulted();
                backAndStarted();
            }
            var run = consult();
            assertEquals(5, run.exit());
            assertTrue(run.stderr().contains("consult limit"), run.stderr());
        }

        @Test
        void itIsConfigurableAndANewEntryResetsIt() throws IOException {
            Files.writeString(ws.resolve(".agent-tools/config.yaml"), "task:\n  consult-limit: 1\n");
            inExecute("--consult.execute.level", "allowed");
            consulted();
            backAndStarted();
            assertEquals(5, consult().exit());
            ok("release", "T-0001", "--outcome", "failed");
            ok("start", "T-0001", "--revision", String.valueOf(json("show", "T-0001").get("revision")));
            assertEquals(5, consult().exit(), "a released Run is no new entry");
            ok("finish", "T-0001");
            ok("redo", "--entry", "T-0001");
            ok("next", "--claim", "--run", "RUN-1");
            consulted();
            assertEquals("awaiting-human", status());
        }
    }

    @Nested
    class AwaitingHuman {

        @Test
        void itStoresItsStageAndEndsTheRunWithoutAnAttempt() throws IOException {
            inPreflight();
            consulted("--condition", "grilling");
            var task = json("show", "T-0001");
            assertEquals("awaiting-human", task.get("status"));
            assertEquals("preflight", task.get("stage"));
            assertEquals(0L, task.get("attempts"));
            String text = file();
            assertTrue(text.contains("status: awaiting-human\n"), text);
            assertTrue(text.contains("stage: preflight\n"), text);
            assertFalse(text.contains("run:"), text);
            assertFalse(text.contains("lease-until"), text);
            assertTrue(ok("list", "--format", "md").stdout().contains("awaiting-human · preflight"));
        }

        @Test
        void anExecuteConsultShowsItsStage() {
            inExecute("--consult.execute.level", "allowed");
            consulted();
            assertEquals("execute", json("show", "T-0001").get("stage"));
            assertTrue(ok("list", "--format", "md").stdout().contains("awaiting-human · execute"));
        }

        @Test
        void onlyDialogueLogAndBlockersApplyThere() throws IOException {
            inExecute("--consult.execute.level", "allowed");
            consulted();
            String revision = String.valueOf(json("show", "T-0001").get("revision"));
            assertEquals(5, cli.run("at-task", "start", "T-0001", "--revision", revision).exit());
            assertEquals(5, cli.run("at-task", "finish", "T-0001").exit());
            assertEquals(5, consult().exit());
            assertEquals(5, cli.run("at-task", "release", "T-0001", "--outcome", "aborted").exit());
            ok("recover");
            assertEquals(10, cli.run("at-task", "next").exit(), "it waits for a human; next hands out nothing");
            ok("log", "T-0001", "--message", "waiting");
            ok("dialogue", "T-0001", "--entry", "round.md");
            ok("blocker", "add", "T-0001", "--question", "The store is down.");
            assertEquals("awaiting-human", status());
            assertTrue(file().contains("stage: execute\n"), file());
        }
    }

    @Nested
    class TheSection {

        @Test
        void consultOpensAnEntryAboveTheHistoryAndTheDescriptionStaysAsItWas() throws IOException {
            inPreflight();
            consulted("--condition", "grilling");
            assertTrue(file().contains("""
                    ## Dialogue

                    ### D1 — 2026-11-10T09:00:00.000000000Z preflight consult (grilling)

                    #### Questions

                    1. Which store?
                       Recommended: the file store.

                    #### Progress

                    The parser is done; the writer waits for the store.

                    ## History
                    """), file());
            assertFalse(String.valueOf(json("show", "T-0001").get("description")).contains("Dialogue"));
        }

        @Test
        void dialogueAppendsRoundsAndDecisionsWithoutARevision() throws IOException {
            inPreflight();
            consulted("--condition", "grilling");
            var revision = json("show", "T-0001").get("revision");
            ok("dialogue", "T-0001", "--entry", "round.md");
            cli.stdin("A second answer.\n");
            ok("dialogue", "T-0001", "--entry", "-");
            ok("dialogue", "T-0001", "--entry", "decisions.md", "--decisions");
            assertEquals(revision, json("show", "T-0001").get("revision"));
            assertTrue(file().contains("""
                    #### Round 1 — 2026-11-10T09:00:00.000000000Z human:tester

                    The file store, said the human.

                    #### Round 2 — 2026-11-10T09:00:00.000000000Z human:tester

                    A second answer.

                    #### Decisions

                    Use the file store.

                    ## History
                    """), file());
            assertTrue(history().contains("dialogue lifecycle — Dialogue D1, round 1"), history());
            assertTrue(history().contains("dialogue lifecycle — Dialogue D1, Decisions"), history());
            assertEquals("awaiting-human", status());
            @SuppressWarnings("unchecked")
            var entries = (List<Map<String, Object>>) json("show", "T-0001").get("dialogue");
            assertEquals(1, entries.size());
            assertEquals("D1", entries.get(0).get("entry"));
            assertEquals(false, entries.get(0).get("open"));
            assertEquals("Use the file store.", entries.get(0).get("decisions"));
            assertEquals(2, ((List<?>) entries.get(0).get("rounds")).size());
        }

        @Test
        void dialogueWithoutAConsultOpensAnEntryInTheRunningStage() throws IOException {
            inPreflight();
            ok("dialogue", "T-0001", "--entry", "round.md");
            assertEquals("in-progress", status());
            assertTrue(file().contains("### D1 — 2026-11-10T09:00:00.000000000Z preflight dialogue\n\n#### Round 1 — "), file());
            ok("dialogue", "T-0001", "--entry", "decisions.md", "--decisions");
            ok("dialogue", "T-0001", "--entry", "round.md");
            assertTrue(file().contains("### D2 — 2026-11-10T09:00:00.000000000Z preflight dialogue\n"), file());
        }

        @Test
        void dialogueIsRefusedOutsideARunOrAwaitingHumanAndInTheQualityCheck() {
            ok("create", "--title", "Build", "--no-preflight", "--review", "none", "--quality-check.template", "qc");
            assertEquals(5, cli.run("at-task", "dialogue", "T-0001", "--entry", "round.md").exit());
            ok("next", "--claim");
            ok("finish", "T-0001");
            ok("next", "--claim");
            assertEquals(5, cli.run("at-task", "dialogue", "T-0001", "--entry", "round.md").exit());
            assertEquals(2, cli.run("at-task", "dialogue", "T-0001", "--entry", "missing.md").exit());
        }

        @Test
        void aNewDescriptionKeepsTheSection() throws IOException {
            inPreflight();
            ok("dialogue", "T-0001", "--entry", "round.md");
            ok("refine", "T-0001", "--revision", String.valueOf(json("show", "T-0001").get("revision")), "--body",
                    "{\"description\": \"Build it with the file store.\"}");
            assertTrue(file().contains("Build it with the file store.\n\n## Dialogue\n\n### D1"), file());
            assertEquals("Build it with the file store.",
                    String.valueOf(json("show", "T-0001").get("description")).strip());
        }
    }

    @Nested
    class Required {

        @Test
        void thePreflightCannotEndWithoutADialogue() {
            inPreflight("--consult.preflight.level", "required");
            ok("log", "T-0001", "--message", "asked nobody");
            var run = cli.run("at-task", "finish", "T-0001");
            assertEquals(5, run.exit());
            assertTrue(run.stderr().contains("required"), run.stderr());
            ok("dialogue", "T-0001", "--entry", "decisions.md", "--decisions");
            ok("finish", "T-0001");
            assertEquals("open", status());
        }

        @Test
        void executeNeedsOneOfItsOwnSinceItsEntry() {
            inPreflight("--consult.execute.level", "required");
            ok("dialogue", "T-0001", "--entry", "round.md");
            ok("finish", "T-0001");
            ok("next", "--claim", "--run", "RUN-1");
            assertEquals(5, cli.run("at-task", "finish", "T-0001").exit(), "the Preflight's Dialogue does not count");
            ok("dialogue", "T-0001", "--entry", "round.md");
            ok("finish", "T-0001");
        }

        @Test
        void aConsultCountsAfterTheReturnFromAwaitingHuman() throws IOException {
            inExecute("--consult.execute.level", "required");
            consulted();
            backAndStarted();
            ok("finish", "T-0001");
            assertEquals("done", status());
        }

        @Test
        void otherLevelsLetTheStageEndWithout() {
            inPreflight();
            ok("finish", "T-0001");
            assertEquals("open", status());
        }
    }
}
