package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.promptrunner.adapter.cli.PromptRunnerModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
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

/**
 * {@code at-prompt-runner next} end to end over the real Task List and Roadmap of a scratch Workspace (One next across
 * Tasks and tickets; The order and the stops of at-prompt-runner next): every step of the order and every exit code.
 */
class NextTest {

    @TempDir
    Path dir;

    private Path ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws/.agent-tools")).getParent();
    }

    private CliHarness.Run cli(ToolModule module, String executable, String... args) {
        var cli = new CliHarness(module, ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        return cli.run(executable, args);
    }

    private Map<String, Object> ok(ToolModule module, String executable, String... args) {
        var run = cli(module, executable, args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    private Map<String, Object> atTask(String... args) {
        return ok(new TaskModule(), "at-task", args);
    }

    private Map<String, Object> atRoadmap(String... args) {
        return ok(new RoadmapModule(), "at-roadmap", args);
    }

    /** A Task without a Preflight; its Handle. */
    private String task(String title, String... more) {
        var args = new ArrayList<>(List.of("create", "--title", title, "--role", "coder", "--no-preflight"));
        args.addAll(List.of(more));
        return (String) atTask(args.toArray(String[]::new)).get("handle");
    }

    private String ticket(String kind, String... more) {
        var args = new ArrayList<>(List.of("ticket", "create", "--map", "MAP-0001", "--kind", kind, "--title",
                "A " + kind, "--question", "Which?"));
        args.addAll(List.of(more));
        return (String) atRoadmap(args.toArray(String[]::new)).get("handle");
    }

    private void map() {
        atRoadmap("create", "--title", "Parser", "--destination", "A parser is chosen.");
    }

    private void decide(String ticket) {
        atRoadmap("claim", ticket, "--revision", "1");
        atRoadmap("ticket", "resolve", ticket, "--revision", "2", "--resolution", "This.", "--gist", "This");
    }

    private CliHarness.Run next(int exit, String... more) {
        var args = new ArrayList<>(List.of("next"));
        args.addAll(List.of(more));
        var run = cli(new PromptRunnerModule(), "at-prompt-runner", args.toArray(String[]::new));
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        return run;
    }

    private void assertHandsOut(String kind, String handle, String reason) {
        var item = next(0).jsonObject();
        assertEquals(kind, item.get("kind"), item.toString());
        assertEquals(handle, item.get("handle"), item.toString());
        assertEquals("agent", item.get("driver"));
        assertEquals(reason, item.get("reason"));
    }

    private Map<?, ?> stop(int exit, String reason) {
        var event = next(exit).jsonObject();
        assertTrue(event.toString().contains(reason), event.toString());
        return (Map<?, ?>) event.get("data");
    }

    private static List<Object> handles(Map<?, ?> data) {
        return ((List<?>) data.get("waiting-for-human")).stream().<Object>map(i -> ((Map<?, ?>) i).get("handle"))
                .toList();
    }

    @Test
    void withoutTasksAndMapsItIsDone() {
        stop(11, "done");
    }

    @Test
    void aReadyTaskComesBeforeTheFrontierAndIsNotStarted() {
        map();
        ticket("research");
        var task = task("Parse");

        assertEquals(Map.of("kind", "task", "handle", task, "title", "Parse", "driver", "agent", "stage", "execute",
                "reason", "the first Ready Task in Planned Order"), next(0).jsonObject());
        assertEquals("open", atTask("show", task).get("status"));
    }

    @Test
    void anApprovalAndAReviewAnAgentDoesComeBeforeAReadyTaskWithTheirAction() {
        task("Parse");
        atTask("create", "--title", "Print", "--role", "coder");
        atTask("start", "T-0002", "--revision", "1");
        atTask("refine", "T-0002", "--revision", "2", "--description", "Refined.");
        atTask("finish", "T-0002");
        assertHandsOut("task", "T-0001", "the first Ready Task in Planned Order");
        atTask("workmode", "T-0002", "automatic", "--revision", "4");

        assertEquals(Map.of("kind", "task", "handle", "T-0002", "title", "Print", "driver", "agent", "action",
                "approve", "reason", "its Preflight changed it, and an Agent approves it"), next(0).jsonObject());

        var reviewed = task("Read", "--review", "agent");
        atTask("start", reviewed, "--revision", "1");
        atTask("finish", reviewed);
        atTask("workmode", "T-0002", "co-work", "--revision", "5");
        assertEquals(Map.of("kind", "task", "handle", reviewed, "title", "Read", "driver", "agent", "action",
                "review", "reason", "waits for its review, which an Agent does"), next(0).jsonObject());
        assertTrue(next(0, "--format", "md").stdout().contains("review"));
    }

    @Test
    void aRunningTaskIsBusy() {
        var task = task("Parse");
        atTask("start", task, "--revision", "1");

        assertEquals(Map.of("running", List.of(task)), stop(14, "busy"));
    }

    @Test
    void aBlockersResearchComesBeforeAReadyTaskAndWithoutOneTheBlockerStops() {
        map();
        var asking = task("Parse");
        task("Print");
        var grilling = ticket("grilling");
        var research = ticket("research");
        atTask("start", asking, "--revision", "1");
        atTask("blocker", "add", asking, "--question", "Decide " + grilling + " and " + research + " first.");

        assertHandsOut("ticket", research, "named by the Blocker B1 of " + asking);
        assertEquals("open", ((Map<?, ?>) atRoadmap("ticket", "show", research).get("frontmatter")).get("status"));

        decide(research);
        var data = stop(10, "waiting-for-human");
        assertEquals(List.of(asking, grilling), handles(data));
        assertEquals(Map.of("kind", "task", "handle", asking, "title", "Parse", "driver", "human", "reason",
                "Decide " + grilling + " and " + research + " first.", "blocker", "B1", "ticket", grilling),
                ((List<?>) data.get("waiting-for-human")).get(0));

        decide(grilling);
        assertEquals(List.of(asking), handles(stop(10, "waiting-for-human")), "the Blocker is still open");
    }

    @Test
    void anAwaitedTicketComesAfterTheReadyTasksItsOwnBlockersFirst() {
        map();
        ticket("research");
        var blocking = ticket("research");
        var awaited = ticket("grilling", "--blocked-by", blocking);
        var waiting = task("Parse");
        atTask("update", waiting, "--revision", "1", "--awaits", awaited);
        var ready = task("Print");
        assertHandsOut("task", ready, "the first Ready Task in Planned Order");

        atTask("cancel", ready, "--revision", "1", "--reason", "not needed");
        assertHandsOut("ticket", blocking, "blocks " + awaited + ", awaited by " + waiting);

        atRoadmap("claim", blocking, "--revision", "1");
        assertEquals(Map.of("claimed", List.of(blocking)), stop(14, "busy"));

        atRoadmap("ticket", "resolve", blocking, "--revision", "2", "--resolution", "This.", "--gist", "This");
        assertEquals(List.of(awaited), handles(stop(10, "waiting-for-human")));
    }

    @Test
    void aTicketAnInputMatchesGoesOutThoughItsTaskStillWaitsForAnother() {
        map();
        var research = ticket("research");
        var draft = task("Draft", "--draft");
        var glob = "roadmap/ticket/" + research + "-*.md";
        var later = task("Parse", "--depends-on", draft, "--body",
                "{\"inputs\": [{\"name\": \"decision\", \"glob\": \"" + glob + "\"}]}");

        assertHandsOut("ticket", research, "matched by the input " + glob + " of " + later);

        decide(research);
        assertEquals(List.of(draft), handles(stop(10, "waiting-for-human")));
    }

    @Test
    void withTheTaskListEmptyTheFrontierThenTheMapThenDone() {
        map();
        var grilling = ticket("grilling");
        var research = ticket("research");
        assertHandsOut("ticket", research, "on the frontier of MAP-0001");

        decide(research);
        assertEquals(List.of(grilling), handles(stop(10, "waiting-for-human")));

        atRoadmap("claim", grilling, "--revision", "1");
        assertEquals(Map.of("claimed", List.of(grilling)), stop(14, "busy"));

        atRoadmap("ticket", "resolve", grilling, "--revision", "2", "--resolution", "This.", "--gist", "This");
        var item = (Map<?, ?>) ((List<?>) stop(10, "waiting-for-human").get("waiting-for-human")).get(0);
        assertEquals("map", item.get("kind"));
        assertEquals("MAP-0001", item.get("handle"));

        atRoadmap("reach", "MAP-0001", "--revision", "1");
        stop(11, "done");
    }

    @Test
    void readsWellInMarkdown() {
        map();
        var research = ticket("research");

        var item = next(0, "--format", "md").stdout();
        assertTrue(item.contains(research) && item.contains("on the frontier of MAP-0001"), item);

        decide(research);
        var stop = next(10, "--format", "md").stdout();
        assertTrue(stop.contains("MAP-0001"), stop);
    }
}
