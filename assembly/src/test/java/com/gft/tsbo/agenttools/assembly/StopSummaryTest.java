package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.local.LocalCalls;
import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.contract.Flag;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.LoadContract;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.promptrunner.domain.LoopLimits;
import com.gft.tsbo.agenttools.promptrunner.usecase.NextUp;
import com.gft.tsbo.agenttools.promptrunner.usecase.StopSummary;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The text of the built-in {@code stop-summary} for each kind of stop (The loop of at-prompt-runner item 7), and that
 * each command in it is one of the installed Tools'. When it is written is {@code LoopTest}'s.
 */
class StopSummaryTest {

    private static final Pattern BLOCK = Pattern.compile("(?ms)^```\\n(.*?)^```$");
    private static final Pattern WORD = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|<[^>]*>|\\S+");

    /** The operations of each executable. */
    private static final Map<String, List<Operation>> TOOLS = new HashMap<>();

    @TempDir
    Path ws;

    private final Map<String, Object> more = new LinkedHashMap<>();
    private final List<Object> runs = new ArrayList<>();
    private LoopLimits flags = LoopLimits.NONE;
    private String text = "";

    @BeforeAll
    static void contracts() {
        var contracts = new LoadContract(new SnakeYamlCodec());
        for (var module : LocalCalls.serviceLoader()) {
            var contract = contracts.load(module.contract(), module.contractLocation().toString());
            contract.executables().forEach(e -> TOOLS.put(e, contract.operationsOf(e)));
        }
    }

    private void stop(StopReason reason, String cause) throws IOException {
        var data = new LinkedHashMap<String, Object>(Map.of("cause", cause, "detail", "Why it stopped."));
        data.putAll(more);
        data.put("runs", runs);
        data.put("totals", Map.of("runs", runs.size(), "duration-ms", 3_725_400L, "cost-usd", 0.3,
                "tokens", Map.of("input", 3L, "output", 6L), "runs-without-cost", 1));
        var group = Optional.ofNullable((String) more.get("group"));
        var stopped = new StopSummary(new Workspace(ws), new NioTextFiles(),
                new DocumentCodec(new SnakeYamlCodec(), new CommonmarkMarkdownParser()),
                new TemplateSearchPath(new NioTextFiles(), ws, Optional.of(FakeEnvironment.repositoryRoot()),
                        TemplateSearchPath.DEFAULT, List.of()),
                new StopSummary.Call(group, flags), Clock.fixed(Instant.parse("2026-12-31T00:00:00Z"), ZoneOffset.UTC),
                Logger.getAnonymousLogger()).write(new NextUp.Stop(reason, data));
        assertEquals("runs/stop-summary.md", stopped.data().get("summary"), stopped.data().toString());
        // The template has the line ends of the checkout.
        text = Files.readString(ws.resolve("runs/stop-summary.md")).replace("\r\n", "\n");
    }

    private void waiting(Map<String, ?> item) throws IOException {
        var full = new LinkedHashMap<String, Object>(Map.of("title", "A title", "driver", "human", "reason",
                "some reason"));
        full.putAll(item);
        more.put("waiting-for-human", List.of(full));
        stop(StopReason.WAITING_FOR_HUMAN, "next");
        contains("- " + item.get("handle") + ", A title: ", "### " + item.get("handle") + ": A title\n", "some reason");
    }

    private void contains(String... parts) {
        for (var part : parts) {
            assertTrue(text.contains(part), () -> "'" + part + "' is not in:\n" + text);
        }
    }

    private List<String> commands() {
        return BLOCK.matcher(text).results().flatMap(m -> m.group(1).lines()).toList();
    }

    /** Whatever a test rendered: the layout, and every command one that its executable has, with its flags. */
    @AfterEach
    void everyCommandExistsAndTheLayoutHolds() {
        assertFalse(text.isEmpty());
        assertFalse(text.contains("\n\n\n") || text.contains("<no value>") || text.contains("null"), text);
        contains("# Stop Summary\n\nThe loop", " stopped at 2026-12-31T00:00:00Z: ", "\n\n## What is done\n\n",
                "\n\n## What is blocked, and why\n\n", "\n\n## What you have to do\n\n");
        assertTrue(text.lines().noneMatch(line -> line.endsWith(" ")), text);
        commands().forEach(StopSummaryTest::assertExists);
    }

    private static void assertExists(String command) {
        var words = WORD.matcher(command).results().map(m -> m.group()).toList();
        assertTrue(TOOLS.containsKey(words.getFirst()), command);
        var operation = TOOLS.get(words.getFirst()).stream().filter(op -> words.size() > op.words().size()
                && words.subList(1, op.words().size() + 1).equals(op.words()))
                .max((a, b) -> Integer.compare(a.words().size(), b.words().size()))
                .orElseThrow(() -> new AssertionError("No such command: " + command));
        var flags = new HashMap<String, Flag>();
        Flag.of(operation).forEach(f -> flags.put("--" + f.name(), f));
        var given = new HashSet<String>();
        int positionals = 0;
        for (int i = operation.words().size() + 1; i < words.size(); i++) {
            var word = words.get(i);
            if (!word.startsWith("--")) {
                positionals++;
                continue;
            }
            given.add(word);
            assertTrue(word.equals("--format") || flags.containsKey(word), word + " in: " + command);
            if (word.equals("--format") || !flags.get(word).isBoolean()) {
                i++;
                assertTrue(i < words.size() && !words.get(i).startsWith("--"), "no value of " + word + ": " + command);
                var allowed = word.equals("--format") ? List.of("md", "text") : flags.get(word).schema().enumValues();
                assertTrue(allowed.isEmpty() || words.get(i).startsWith("<") || allowed.contains(words.get(i)),
                        words.get(i) + " in: " + command);
            }
        }
        assertEquals(operation.pathParameters().size(), positionals, command);
        flags.forEach((name, flag) -> assertTrue(!flag.required() || given.contains(name),
                name + " is missing in: " + command));
    }

    @Test
    void aBlocker() throws IOException {
        waiting(Map.of("kind", "task", "handle", "T-0001", "blocker", "B1"));

        contains("- T-0001, A title: Blocker B1: some reason", "Answer the Blocker B1");
        assertEquals(List.of("at-task show T-0001 --format md",
                "at-task blocker resolve T-0001 B1 --answer \"<answer>\"", "at-prompt-runner loop"), commands());
    }

    @Test
    void aBlockerThatNamesATicket() throws IOException {
        waiting(Map.of("kind", "task", "handle", "T-0001", "blocker", "B1", "ticket", "TICKET-0002"));

        contains("It names TICKET-0002.", "at-task update T-0001 --revision <n> --awaits TICKET-0002\nat-task blocker resolve ");
    }

    @Test
    void aReview() throws IOException {
        waiting(Map.of("kind", "task", "handle", "T-0001", "task-status", "in-review"));

        contains("Review the work.", "at-review create --task T-0001 --verdict approved\n",
                "at-review submit <report> --revision <n>\n");
    }

    @Test
    void anApproval() throws IOException {
        waiting(Map.of("kind", "task", "handle", "T-0001", "task-status", "awaiting-approval"));

        contains("Read it and approve it.", "at-task approve T-0001 --revision <n>\n");
    }

    @Test
    void aDraft() throws IOException {
        waiting(Map.of("kind", "task", "handle", "T-0001", "task-status", "draft"));

        contains("Complete the draft", "at-task approve T-0001 --revision <n>\n");
    }

    @Test
    void aDialogue() throws IOException {
        waiting(Map.of("kind", "task", "handle", "T-0001", "task-status", "awaiting-human", "stage", "execute",
                "dialogue", "D1"));

        contains("Hold the Dialogue", "at-template render --task T-0001 --format text\n");
    }

    @Test
    void aTaskThatWaitsForAnotherGroup() throws IOException {
        more.put("group", "p2");
        waiting(Map.of("kind", "task", "handle", "T-0002", "waits-for", List.of("T-0001")));

        contains("The loop over the Group p2 stopped", "at-task show T-0001 --format md\n",
                "at-prompt-runner loop --group p2\n");
    }

    @Test
    void aTicketTheHumanDrives() throws IOException {
        waiting(Map.of("kind", "ticket", "handle", "TICKET-0001"));

        contains("Decide the ticket", "needs a Prompt Template for it, the one it names or `ticket/<kind>`",
                "at-prompt-runner run --ticket TICKET-0001 --interactive\n",
                "at-roadmap ticket resolve TICKET-0001 --revision <n>");
    }

    @Test
    void aTicketAnAgentDrives() throws IOException {
        waiting(Map.of("kind", "ticket", "handle", "TICKET-0001", "driver", "agent"));

        contains("An Agent can work on this ticket", "needs a Prompt Template for it, the one it names or `ticket/<kind>`",
                """
                at-roadmap ticket show TICKET-0001 --format md
                at-prompt-runner run --ticket TICKET-0001
                at-roadmap claim TICKET-0001 --revision <n>
                at-roadmap ticket resolve TICKET-0001 --revision <n>""");
    }

    @Test
    void aTicketToTriage() throws IOException {
        waiting(Map.of("kind", "ticket", "handle", "TICKET-0002", "ticket-status", "open", "amends",
                List.of("TICKET-0001"), "triage", List.of("T-0001", "T-0002")));

        contains("The ticket is undecided and some reason.", "in a session with an Agent, the last command.", """
                at-roadmap ticket show TICKET-0002 --format md
                at-task affected TICKET-0002 --format md
                at-task triage TICKET-0002 --waits T-0001 --waits T-0002
                at-task triage TICKET-0002 --not-waiting T-0001 --not-waiting T-0002 --reason "<reason>"
                at-prompt-runner run --ticket TICKET-0002 --interactive
                """);
    }

    @Test
    void aClaimedTicketToTriage() throws IOException {
        waiting(Map.of("kind", "ticket", "handle", "TICKET-0002", "ticket-status", "claimed", "amends",
                List.of("TICKET-0001"), "triage", List.of("T-0001")));

        contains("somebody has claimed it already.");
        assertFalse(text.contains("run --ticket"), text);
    }

    @Test
    void aGroupToCreate() throws IOException {
        more.put("waiting-for-human", List.of(Map.of("kind", "group", "handle", "p8", "title",
                "The \"new\" $PATH `x`", "driver", "human", "reason", "why", "plan", "PLAN-0001")));
        stop(StopReason.WAITING_FOR_HUMAN, "group");

        contains("Create the Group",
                "at-task group create --key p8 --title \"The \\\"new\\\" \\$PATH \\`x\\`\"\n",
                "at-task create --group p8 --title \"Detail p8\" --task-type group-detail --role meta"
                        + " --template work-on-task --review human --description ");
    }

    @Test
    void aPlanThatCannotBeRead() throws IOException {
        waiting(Map.of("kind", "plan", "handle", "PLAN-0001"));

        contains("at-doc supersede PLAN-0001 --revision <n>\n");
    }

    @Test
    void aMap() throws IOException {
        waiting(Map.of("kind", "map", "handle", "MAP-0001"));

        contains("at-roadmap reach MAP-0001 --revision <n>\n", " --ref amends=<ticket>\n", " --amends-none\n");
    }

    private void run(String run, String outcome, Map<String, ?> more) {
        var tree = new LinkedHashMap<String, Object>(Map.of("run", run, "task", "T-0001", "stage", "execute", "title",
                "Build", "outcome", outcome));
        tree.putAll(more);
        runs.add(tree);
    }

    @Test
    void anAbortedRunAfterAFinishedOne() throws IOException {
        run("RUN-0001", "finished", Map.of());
        run("RUN-0002", "aborted", Map.of("reason", "no\nCLI", "record", "runs/RUN-0002-t-0001.md"));
        stop(StopReason.WAITING_FOR_HUMAN, "aborted-run");

        contains("""
                - RUN-0001: T-0001 execute, Build: finished
                - RUN-0002: T-0001 execute, Build: aborted, no CLI

                Together 2 Runs in 1h 2m 5s, 0.3 USD (1 without a reported cost), 3 tokens in and 6 out.
                """, "- Why it stopped.\n", "Find out why RUN-0002 was aborted and put it right.",
                "`runs/RUN-0002-t-0001.md`", "`runs/RUN-0002/`");
        assertEquals(List.of("at-prompt-runner loop"), commands());
    }

    /** In Parallel Mode the Runs that were active beside it end after it. */
    @Test
    void anAbortedRunBeforeOthers() throws IOException {
        run("RUN-0001", "aborted", Map.of("reason", "no CLI"));
        run("RUN-0002", "finished", Map.of());
        run("RUN-0003", "aborted", Map.of("reason", "no CLI"));
        stop(StopReason.WAITING_FOR_HUMAN, "aborted-run");

        contains("Find out why RUN-0001 was aborted", "Find out why RUN-0003 was aborted");
        assertFalse(text.contains("why RUN-0002"), text);
    }

    @Test
    void anAbortedRunWithoutARecord() throws IOException {
        run("RUN-0001", "aborted", Map.of("reason", "the prompt-runner failed"));
        stop(StopReason.WAITING_FOR_HUMAN, "aborted-run");

        contains("Together 1 Run in ");
        assertFalse(text.contains("Its record"), text);
    }

    @Test
    void theUsageLimit() throws IOException {
        run("RUN-0001", "aborted", Map.of("reason", "limit reached", "usage-limit", true));
        stop(StopReason.BUDGET_LIMIT, "aborted-run");

        contains("Wait until it resets", ": The usage or credit limit of the AI CLI ended a Run.\n");
        assertSaidOnce();
    }

    /** In Parallel Mode, whichever Run stopped the loop: one step for the limit, one for each other aborted Run. */
    @ParameterizedTest
    @EnumSource(names = {"BUDGET_LIMIT", "WAITING_FOR_HUMAN"})
    void theUsageLimitBesideOtherAbortedRuns(StopReason reason) throws IOException {
        run("RUN-0001", "aborted", Map.of("reason", "limit reached", "usage-limit", true));
        run("RUN-0002", "aborted", Map.of("reason", "no CLI"));
        run("RUN-0003", "aborted", Map.of("reason", "limit reached", "usage-limit", true));
        run("RUN-0004", "aborted", Map.of("reason", "no CLI"));
        stop(reason, "aborted-run");

        contains("Find out why RUN-0002 was aborted", "Find out why RUN-0004 was aborted");
        assertFalse(text.contains("why RUN-0001") || text.contains("why RUN-0003"), text);
        assertEquals(2, text.split("Wait until it resets", -1).length, text);
    }

    @ParameterizedTest
    @CsvSource({"ITERATION_LIMIT,max-runs", "BUDGET_LIMIT,max-duration", "BUDGET_LIMIT,max-cost-usd"})
    void aLimit(StopReason reason, String cause) throws IOException {
        stop(reason, cause);

        assertFalse(text.contains("<n>"), text);
        contains("The loop kept to its limit.", "## What is blocked, and why\n\nNothing.\n", "No Run was held.");
        assertEquals(List.of("at-prompt-runner loop"), commands());
    }

    /** In a form the flags take, whatever stopped the loop. */
    @Test
    void theLimitsGivenByFlagAreRepeated() throws IOException {
        more.put("group", "p2");
        flags = LoopLimits.of(Map.of("max-runs", 3, "max-duration", "90", "max-cost-usd", "1E+1"), key -> key);
        stop(StopReason.INTERRUPTED, "interrupted");

        assertEquals(List.of("at-prompt-runner loop --group p2 --max-runs 3 --max-duration 90s --max-cost-usd 10"),
                commands());
    }

    /** The command shows the step itself: {@code next} would show another one after a loop over one Group. */
    @ParameterizedTest
    @CsvSource({"repeated,task,T-0001,at-task show", "refused,task,T-0001,at-task show",
            "repeated,ticket,TICKET-0001,at-roadmap ticket show", "refused,ticket,TICKET-0001,at-roadmap ticket show"})
    void aStepThatDoesNotGoOn(String cause, String field, String handle, String show) throws IOException {
        more.put("group", "p2");
        more.put(field, handle);
        stop(StopReason.WAITING_FOR_HUMAN, cause);

        contains("- Why it stopped.\n", "### " + handle + "\n");
        assertEquals(List.of(show + " " + handle + " --format md", "at-prompt-runner loop --group p2"), commands());
        assertSaidOnce();
    }

    @Test
    void anError() throws IOException {
        stop(StopReason.WAITING_FOR_HUMAN, "error");

        contains("- Why it stopped.\n", "at-prompt-runner next --format md\n");
        assertSaidOnce();
    }

    /** The detail stands under what is blocked, so the lead says only which kind of stop it is. */
    private void assertSaidOnce() {
        assertEquals(text.indexOf("Why it stopped."), text.lastIndexOf("Why it stopped."), text);
    }

    @Test
    void anInterruption() throws IOException {
        stop(StopReason.INTERRUPTED, "interrupted");

        contains("You ended the loop.", "at-prompt-runner loop\n");
    }

    @Test
    void workElsewhere() throws IOException {
        more.put("running", List.of("T-0001"));
        more.put("claimed", List.of("TICKET-0001"));
        stop(StopReason.BUSY, "next");

        contains("- T-0001: is being worked on elsewhere\n", "- TICKET-0001: is claimed",
                "at-task show T-0001 --format md\n", "at-roadmap ticket show TICKET-0001 --format md\n");
    }

    @Test
    void whatNobodyCanActOnNow() throws IOException {
        more.put("waiting-for-human", List.of());
        more.put("disabled-groups", List.of("G-0002"));
        more.put("blocked", List.of(Map.of("handle", "TICKET-0003", "open-blockers", List.of("MAP-0002", "MAP-0003"))));
        more.put("skipped", List.of(Map.of("handle", "TICKET-0004", "reason", "edited by hand")));
        stop(StopReason.WAITING_FOR_HUMAN, "next");

        contains("- G-0002: the Group is disabled", "- TICKET-0003: waits for MAP-0002, MAP-0003\n",
                "- TICKET-0004: edited by hand\n", "at-task group enable G-0002 --revision <n>\n");
    }

    @Test
    void nothingToActOn() throws IOException {
        more.put("waiting-for-human", List.of());
        stop(StopReason.WAITING_FOR_HUMAN, "next");

        contains("Tasks are left that nobody can act on now.", "at-task list --format md\n");
    }

    @Test
    void done() throws IOException {
        stop(StopReason.DONE, "next");

        contains("## What is blocked, and why\n\nNothing.\n", "## What you have to do\n\nNothing.\n");
        assertEquals(List.of(), commands());
    }
}
