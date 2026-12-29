package com.gft.tsbo.agenttools.promptrunner.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.promptrunner.port.Roadmap;
import com.gft.tsbo.agenttools.promptrunner.port.TaskQueue;
import com.gft.tsbo.agenttools.promptrunner.usecase.NextUp.HandOut;
import com.gft.tsbo.agenttools.promptrunner.usecase.NextUp.Stop;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The order over both stores and its stops, with a fake Task List and a fake Roadmap. */
class NextUpTest {

    private TaskQueue.Answer answer = new TaskQueue.Empty();
    private final List<TaskQueue.Wait> waits = new ArrayList<>();
    private final Map<String, Roadmap.Node> nodes = new LinkedHashMap<>();
    private final Map<String, String> drivers = new LinkedHashMap<>();
    private final List<Object> skipped = new ArrayList<>();
    private boolean finished;
    private boolean roadmapRead;

    private final TaskQueue tasks = new TaskQueue() {
        @Override
        public Answer next() {
            return answer;
        }

        @Override
        public List<Wait> waits() {
            return waits;
        }

        @Override
        public Map<String, String> titles(Collection<String> handles) {
            return handles.stream().collect(Collectors.toMap(h -> h, h -> "Title of " + h));
        }
    };

    /** Takeable is an open ticket without an open or missing blocker, as the Roadmap has it. */
    private final Roadmap roadmap = new Roadmap() {
        @Override
        public Frontier frontier(String map) {
            roadmapRead = true;
            if (map != null) {
                return new Frontier(List.of(), List.of("C-9"), List.of(), false, List.of());
            }
            var open = nodes.values().stream().filter(n -> !n.map() && n.state() == State.OPEN).toList();
            var tickets = open.stream().filter(n -> n.dependsOn().stream()
                    .allMatch(d -> nodes.containsKey(d) && nodes.get(d).state() == State.CLOSED))
                    .map(n -> new Takeable(n.handle(), n.title(), drivers.get(n.handle()), "MAP-1")).toList();
            var claimed = nodes.values().stream().filter(n -> n.state() == State.CLAIMED).map(Node::handle).toList();
            return new Frontier(tickets, tickets.isEmpty() ? claimed : List.of(), List.of(), finished, skipped);
        }

        @Override
        public Optional<Node> find(String handle) {
            return Optional.ofNullable(nodes.get(handle));
        }

        @Override
        public List<Node> activeMaps() {
            return nodes.values().stream().filter(Node::map).toList();
        }
    };

    private void ticket(String handle, String driver, Roadmap.State state, String... dependsOn) {
        nodes.put(handle, new Roadmap.Node(handle, "Title of " + handle, false, state, List.of(dependsOn)));
        drivers.put(handle, driver);
    }

    private void open(String handle, String driver, String... dependsOn) {
        ticket(handle, driver, Roadmap.State.OPEN, dependsOn);
    }

    private void map(String handle) {
        nodes.put(handle, new Roadmap.Node(handle, "Title of " + handle, true, Roadmap.State.OPEN, List.of()));
    }

    private void awaits(String task, String ticket) {
        waits.add(new TaskQueue.Wait(task, ticket, TaskQueue.Via.AWAITS, null));
    }

    private void waiting(TaskQueue.Entry... entries) {
        answer = new TaskQueue.Waiting(List.of(entries), List.of());
    }

    private static TaskQueue.Entry blocker(String task, String ticket) {
        return new TaskQueue.Entry(task, "Which one?", "B1", ticket == null ? Map.of() : Map.of("ticket", ticket));
    }

    private static TaskQueue.Entry inReview(String task) {
        return new TaskQueue.Entry(task, "waits for its review", null, Map.of());
    }

    private void assertHandsOut(String handle, String reason) {
        var item = ((HandOut) new NextUp(tasks, roadmap).next()).item();
        assertEquals(handle, item.handle());
        assertEquals("agent", item.driver());
        assertEquals("Title of " + handle, item.title());
        assertEquals(reason, item.reason());
    }

    private Stop stop(StopReason reason) {
        var stop = (Stop) new NextUp(tasks, roadmap).next();
        assertEquals(reason, stop.reason(), stop.toString());
        return stop;
    }

    private static List<Object> handles(Stop stop) {
        return ((List<?>) stop.data().get("waiting-for-human")).stream().<Object>map(i -> ((Map<?, ?>) i).get("handle"))
                .toList();
    }

    @Test
    void aReadyTaskGoesOutBeforeAnyTicketAndSaysWhyItIsBackInItsPreflight() {
        open("D-1", "agent");
        answer = new TaskQueue.Ready("T-1", "Title of T-1", "execute", null, List.of());
        assertHandsOut("T-1", "the first Ready Task in Planned Order");
        assertFalse(roadmapRead);

        answer = new TaskQueue.Ready("T-1", "Title of T-1", "preflight", null, List.of("D-1 changed"));
        assertHandsOut("T-1", "the first Ready Task in Planned Order; back to its Preflight, since its preconditions "
                + "changed: D-1 changed");
    }

    @Test
    void aRunningTaskIsBusy() {
        open("D-1", "agent");
        answer = new TaskQueue.Running(List.of("T-1"));

        assertEquals(Map.of("running", List.of("T-1")), stop(StopReason.BUSY).data());
    }

    @Test
    void anAgentDrivenTicketABlockerNamesGoesOutBesideOtherBlockers() {
        open("D-1", "agent");
        open("D-2", "agent");
        awaits("T-3", "D-1");
        waiting(blocker("T-1", null), blocker("T-2", "D-2"));

        assertHandsOut("D-2", "named by the Blocker B1 of T-2");
    }

    @Test
    void everyTicketABlockerNamesCounts() {
        open("D-1", "human");
        open("D-2", "agent");
        waits.add(new TaskQueue.Wait("T-1", "D-2", TaskQueue.Via.BLOCKER, "B1"));
        waiting(blocker("T-1", "D-1"));

        assertHandsOut("D-2", "named by the Blocker B1 of T-1");
    }

    @Test
    void otherwiseAnOpenBlockerStopsAlsoWithItsTicketDecidedOrClaimed() {
        ticket("D-1", "agent", Roadmap.State.CLOSED);
        ticket("D-2", "agent", Roadmap.State.CLAIMED);
        open("D-3", "agent");
        awaits("T-3", "D-3");
        waiting(blocker("T-1", "D-1"), blocker("T-2", "D-2"));

        var stop = stop(StopReason.WAITING_FOR_HUMAN);

        assertEquals(List.of("T-1", "T-2"), handles(stop));
        assertEquals(Map.of("kind", "task", "handle", "T-1", "title", "Title of T-1", "driver", "human", "reason",
                "Which one?", "blocker", "B1", "ticket", "D-1"),
                ((List<?>) stop.data().get("waiting-for-human")).get(0));
        assertEquals(List.of("D-2"), stop.data().get("claimed"));
    }

    @Test
    void anAwaitedTicketGoesOutThoughOtherTasksWaitForTheHuman() {
        open("D-1", "human");
        open("D-2", "agent");
        awaits("T-1", "D-1");
        awaits("T-2", "D-2");
        waits.add(new TaskQueue.Wait("T-3", "D-2", TaskQueue.Via.INPUT, "d/D-2*"));
        waiting(inReview("T-4"));

        assertHandsOut("D-2", "awaited by T-2, matched by the input d/D-2* of T-3");
    }

    @Test
    void theOwnBlockersOfATicketComeBeforeIt() {
        open("D-1", "human", "D-2");
        open("D-2", "human", "D-3", "D-4");
        ticket("D-3", "agent", Roadmap.State.CLOSED);
        open("D-4", "agent");
        awaits("T-1", "D-1");
        waiting();

        assertHandsOut("D-4", "blocks D-2, blocks D-1, awaited by T-1");
    }

    @Test
    void withOnlyHumanDrivenTicketsLeftAllAreListedAfterTheTasks() {
        open("D-1", "human");
        open("D-2", "human", "gone");
        open("D-3", "agent");
        ticket("D-4", "agent", Roadmap.State.CLAIMED);
        awaits("T-1", "D-2");
        awaits("T-2", "D-1");
        awaits("T-3", "D-4");
        waiting(inReview("T-4"));

        var stop = stop(StopReason.WAITING_FOR_HUMAN);

        assertEquals(List.of("T-4", "D-1", "D-2"), handles(stop), "D-3 concerns no Task");
        assertEquals(List.of("D-4"), stop.data().get("claimed"));
    }

    @Test
    void onlyClaimedTicketsLeftIsBusyAlsoBehindAMap() {
        ticket("C-9", "agent", Roadmap.State.CLAIMED);
        map("MAP-2");
        open("D-1", "agent", "MAP-2");
        awaits("T-1", "D-1");
        waiting();

        assertEquals(Map.of("claimed", List.of("C-9")), stop(StopReason.BUSY).data());
    }

    @Test
    void ticketsBlockingEachOtherEndTheWalk() {
        open("D-1", "agent", "D-2");
        open("D-2", "agent", "D-1");
        awaits("T-1", "D-1");
        waiting();

        stop(StopReason.WAITING_FOR_HUMAN);
    }

    @Test
    void tasksNobodyCanActOnStillKeepTheFrontierBack() {
        open("D-1", "agent");
        answer = new TaskQueue.Waiting(List.of(), List.of("G-1"));

        assertEquals(Map.of("waiting-for-human", List.of(), "disabled-groups", List.of("G-1")),
                stop(StopReason.WAITING_FOR_HUMAN).data());
    }

    @Test
    void withTheTaskListEmptyTheFrontierFollowsAgentDrivenFirst() {
        map("MAP-1");
        open("D-1", "human");
        open("D-2", "agent");
        assertHandsOut("D-2", "on the frontier of MAP-1");

        drivers.put("D-2", "human");
        assertEquals(List.of("D-1", "D-2"), handles(stop(StopReason.WAITING_FOR_HUMAN)));
    }

    @Test
    void lastTheMapsUnlessATicketIsClaimedOrNoMapIsLeft() {
        map("MAP-1");
        map("MAP-2");
        skipped.add(Map.of("handle", "D-7"));
        var stop = stop(StopReason.WAITING_FOR_HUMAN);
        assertEquals(List.of("MAP-1", "MAP-2"), handles(stop));
        assertTrue(stop.data().toString().contains("graduate fog into tickets, derive the next phase, or reach"));
        assertEquals(skipped, stop.data().get("skipped"));

        skipped.clear();
        ticket("D-1", "agent", Roadmap.State.CLAIMED);
        assertEquals(Map.of("claimed", List.of("D-1")), stop(StopReason.BUSY).data());

        nodes.clear();
        finished = true;
        assertEquals(Map.of(), stop(StopReason.DONE).data());
    }
}
