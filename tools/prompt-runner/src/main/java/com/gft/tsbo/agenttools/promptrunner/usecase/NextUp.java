package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.promptrunner.domain.NextItem;
import com.gft.tsbo.agenttools.promptrunner.domain.NextItem.Kind;
import com.gft.tsbo.agenttools.promptrunner.domain.PlannedGroups;
import com.gft.tsbo.agenttools.promptrunner.port.Plans;
import com.gft.tsbo.agenttools.promptrunner.port.Roadmap;
import com.gft.tsbo.agenttools.promptrunner.port.Roadmap.State;
import com.gft.tsbo.agenttools.promptrunner.port.TaskQueue;
import com.gft.tsbo.agenttools.promptrunner.port.TaskQueue.Via;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The one next item over the Task List and the Roadmap (One next across Tasks and tickets; The order and the stops of
 * at-prompt-runner next; Interaction Modes in the Tools): the tickets an open Blocker names, a Task an Agent approves
 * or reviews, a Ready Task, the tickets that otherwise concern a Task, once the Task List is empty the next Group of
 * the Transformation Plan, then the frontier, last the Maps. Within a step an agent-driven ticket goes out before
 * a human-driven one. A Task held back only by tickets the human has to triage stops it, and no ticket goes out beside
 * it (Open tickets that amend a Task's inputs item 7). Which Task is ready and which ticket takeable is the stores' own answer. Limited to one Group
 * it hands out nothing but the Group's Tasks (Tickets in a loop over one Group).
 */
public final class NextUp {

    private static final String WAITING_FOR_HUMAN = "waiting-for-human";
    private static final String CLAIMED = "claimed";

    /** The item to hand out, or the stop with its data. */
    public sealed interface Outcome {
    }

    public record HandOut(NextItem item) implements Outcome {
    }

    public record Stop(StopReason reason, Map<String, Object> data) implements Outcome {
    }

    private final TaskQueue tasks;
    private final Roadmap roadmap;
    private final Plans plans;
    private final boolean oneGroup;

    public NextUp(TaskQueue tasks, Roadmap roadmap, Plans plans) {
        this(tasks, roadmap, plans, false);
    }

    /** @param oneGroup whether {@code tasks} is one Group: a ticket is then shown and never handed out */
    public NextUp(TaskQueue tasks, Roadmap roadmap, Plans plans, boolean oneGroup) {
        this.tasks = tasks;
        this.roadmap = roadmap;
        this.plans = plans;
        this.oneGroup = oneGroup;
    }

    public Outcome next() {
        return switch (tasks.next()) {
            case TaskQueue.Ready ready -> new HandOut(task(ready));
            case TaskQueue.Running running -> new Stop(StopReason.BUSY, Map.of("running", running.handles()));
            case TaskQueue.Waiting waiting -> waiting(waiting);
            case TaskQueue.Untriaged untriaged -> new Stop(StopReason.WAITING_FOR_HUMAN,
                    Map.of(WAITING_FOR_HUMAN, trees(untriaged.tickets().stream().map(NextUp::triage).toList())));
            case TaskQueue.Empty empty when oneGroup -> new Stop(StopReason.DONE, Map.of());
            case TaskQueue.Empty empty -> nextGroup().orElseGet(this::frontier);
        };
    }

    private static NextItem task(TaskQueue.Ready ready) {
        if (ready.action() != null) {
            String step = "approve".equals(ready.action()) ? "its Preflight changed it, and an Agent approves it"
                    : "waits for its review, which an Agent does";
            return new NextItem(Kind.TASK, ready.handle(), ready.title(), NextItem.AGENT, step,
                    Map.of("action", ready.action()));
        }
        String reason = "the first Ready Task in Planned Order" + (ready.stale().isEmpty() ? ""
                : "; back to its Preflight, since its preconditions changed: " + String.join("; ", ready.stale()));
        return new NextItem(Kind.TASK, ready.handle(), ready.title(), NextItem.AGENT, reason,
                ready.stage() == null ? Map.of() : Map.of("stage", ready.stage()));
    }

    private static NextItem triage(TaskQueue.Triage t) {
        var more = new LinkedHashMap<String, Object>();
        more.put("ticket-status", t.status());
        more.put("amends", t.amends());
        more.put("triage", t.tasks());
        return new NextItem(Kind.TICKET, t.ticket(), t.title(), NextItem.HUMAN, t.reason(), more);
    }

    /** An open Blocker, or nothing ready: the tickets that concern the Tasks, then what the human has to do. */
    private Outcome waiting(TaskQueue.Waiting waiting) {
        boolean blocked = waiting.entries().stream().anyMatch(e -> e.blocker() != null);
        var concerning = new Concerning(roadmap.frontier(null));
        concerning.visit(reasons(waiting, blocked));
        var agentDriven = concerning.agentDriven();
        if (agentDriven != null && !oneGroup) {
            return new HandOut(agentDriven);
        }
        var titles = waiting.entries().isEmpty() ? Map.<String, String>of()
                : tasks.titles(waiting.entries().stream().map(TaskQueue.Entry::task).distinct().toList());
        var human = new ArrayList<NextItem>();
        for (var e : waiting.entries()) {
            var more = new LinkedHashMap<String, Object>();
            if (e.blocker() != null) {
                more.put("blocker", e.blocker());
            }
            more.putAll(e.more());
            human.add(new NextItem(Kind.TASK, e.task(), titles.get(e.task()), NextItem.HUMAN, e.reason(), more));
        }
        human.addAll(concerning.left());
        var data = new LinkedHashMap<String, Object>();
        // Claimed tickets are only worth waiting for when the human can act on nothing.
        boolean busy = human.isEmpty() && !concerning.claimed.isEmpty();
        if (!busy) {
            data.put(WAITING_FOR_HUMAN, trees(human));
        }
        putUnlessEmpty(data, CLAIMED, List.copyOf(concerning.claimed));
        putUnlessEmpty(data, "disabled-groups", waiting.disabledGroups());
        putUnlessEmpty(data, "skipped", concerning.frontier.skipped());
        return new Stop(busy ? StopReason.BUSY : StopReason.WAITING_FOR_HUMAN, data);
    }

    /** The tickets of this step, each with why it concerns its Tasks. */
    private Map<String, String> reasons(TaskQueue.Waiting waiting, boolean blocked) {
        var reasons = new LinkedHashMap<String, Set<String>>();
        if (blocked) {
            for (var e : waiting.entries()) {
                if (e.more().get("ticket") instanceof String ticket) {
                    add(reasons, ticket, named(e.blocker(), e.task()));
                }
            }
        }
        for (var w : tasks.waits()) {
            if ((w.via() == Via.BLOCKER) == blocked) {
                add(reasons, w.ticket(), switch (w.via()) {
                    case AWAITS -> "awaited by " + w.task();
                    case INPUT -> "matched by the input " + w.source() + " of " + w.task();
                    case BLOCKER -> named(w.source(), w.task());
                });
            }
        }
        var joined = new LinkedHashMap<String, String>();
        reasons.forEach((ticket, why) -> joined.put(ticket, String.join(", ", why)));
        return joined;
    }

    private static String named(String blocker, String task) {
        return "named by the Blocker " + blocker + " of " + task;
    }

    private static void add(Map<String, Set<String>> reasons, String ticket, String reason) {
        reasons.computeIfAbsent(ticket, t -> new LinkedHashSet<>()).add(reason);
    }

    /**
     * The Task List is empty: the first Group of the approved Plan it does not have, or the stop at a Plan that cannot
     * be read (A Transformation Plan next cannot read); empty without a Plan or with every Group created.
     */
    private Optional<Outcome> nextGroup() {
        var approved = plans.approved();
        if (approved.isEmpty()) {
            return Optional.empty();
        }
        if (approved.size() > 1) {
            return Optional.of(unreadable(approved, "several Transformation Plans are approved: "
                    + String.join(", ", approved.stream().map(Plans.Plan::handle).toList())
                    + "; approve one Plan that supersedes them all"));
        }
        var plan = approved.getFirst();
        var planned = PlannedGroups.of(plan.body());
        if (!planned.faults().isEmpty()) {
            return Optional.of(unreadable(approved, "its next Group cannot be read: "
                    + String.join("; ", planned.faults()) + "; supersede the Plan"));
        }
        var created = tasks.groups();
        return planned.groups().stream().filter(g -> !created.contains(g.key())).findFirst()
                .map(g -> new HandOut(new NextItem(Kind.GROUP, g.key(), g.title(), NextItem.AGENT,
                        "the first Group of " + plan.handle() + " not yet in the Task List",
                        Map.of("plan", plan.handle()))));
    }

    private static Stop unreadable(List<Plans.Plan> plans, String reason) {
        return new Stop(StopReason.WAITING_FOR_HUMAN, Map.of(WAITING_FOR_HUMAN, trees(plans.stream()
                .map(p -> new NextItem(Kind.PLAN, p.handle(), p.title(), NextItem.HUMAN, reason)).toList())));
    }

    /** The rest of the frontier, then the Maps. */
    private Outcome frontier() {
        var frontier = roadmap.frontier(null);
        var items = frontier.tickets().stream().map(t -> ticket(t, "on the frontier of " + t.map())).toList();
        var agentDriven = items.stream().filter(NextItem::agentDriven).findFirst();
        if (agentDriven.isPresent()) {
            return new HandOut(agentDriven.get());
        }
        var data = new LinkedHashMap<String, Object>();
        StopReason reason = StopReason.WAITING_FOR_HUMAN;
        if (!items.isEmpty()) {
            data.put(WAITING_FOR_HUMAN, trees(items));
        } else if (frontier.finished()) {
            reason = StopReason.DONE;
        } else if (!frontier.claimed().isEmpty()) {
            reason = StopReason.BUSY;
            data.put(CLAIMED, frontier.claimed());
        } else {
            data.put(WAITING_FOR_HUMAN, trees(roadmap.activeMaps().stream().map(NextUp::map).toList()));
            putUnlessEmpty(data, "blocked", frontier.blocked());
        }
        putUnlessEmpty(data, "skipped", frontier.skipped());
        return new Stop(reason, data);
    }

    private static NextItem map(Roadmap.Node map) {
        return new NextItem(Kind.MAP, map.handle(), map.title(), NextItem.HUMAN, "the Task List is empty and no "
                + "ticket is takeable: graduate fog into tickets, derive the next phase, or reach the Map");
    }

    private static NextItem ticket(Roadmap.Takeable ticket, String reason) {
        return new NextItem(Kind.TICKET, ticket.handle(), ticket.title(), ticket.driver(), reason);
    }

    private static List<Map<String, Object>> trees(List<NextItem> items) {
        return items.stream().map(NextItem::toTree).toList();
    }

    private static void putUnlessEmpty(Map<String, Object> data, String key, List<?> values) {
        if (!values.isEmpty()) {
            data.put(key, values);
        }
    }

    /** What the tickets that concern the Tasks come down to, through their own blockers. */
    private final class Concerning {

        private final Roadmap.Frontier frontier;
        private final Map<String, String> takeable = new LinkedHashMap<>();
        private final List<NextItem> stuck = new ArrayList<>();
        private final Set<String> claimed = new LinkedHashSet<>();
        private final Set<String> seen = new LinkedHashSet<>();

        Concerning(Roadmap.Frontier frontier) {
            this.frontier = frontier;
        }

        void visit(Map<String, String> tickets) {
            tickets.forEach(this::visit);
        }

        /** Whether the ticket or Map is still to be waited for. */
        private boolean visit(String handle, String reason) {
            if (seen.contains(handle)) {
                return true;
            }
            var found = roadmap.find(handle);
            if (found.isEmpty() || found.get().state() == State.CLOSED) {
                return false;
            }
            seen.add(handle);
            if (found.get().state() == State.CLAIMED) {
                claimed.add(handle);
                return true;
            }
            if (frontier.tickets().stream().anyMatch(t -> t.handle().equals(handle))) {
                takeable.put(handle, reason);
                return true;
            }
            boolean waits = false;
            for (var blocker : blockers(found.get())) {
                waits |= visit(blocker, "blocks " + handle + ", " + reason);
            }
            if (!waits) {
                // Nothing left that could free it: a Detail ticket, a missing blocker, a Map without a frontier.
                stuck.add(new NextItem(found.get().map() ? Kind.MAP : Kind.TICKET, handle, found.get().title(),
                        NextItem.HUMAN, reason));
            }
            return true;
        }

        /** What a ticket depends on; an active Map waits for its tickets. */
        private List<String> blockers(Roadmap.Node node) {
            if (!node.map()) {
                return node.dependsOn();
            }
            var own = roadmap.frontier(node.handle());
            return own.tickets().isEmpty() ? own.claimed()
                    : own.tickets().stream().map(Roadmap.Takeable::handle).toList();
        }

        /** In the frontier's order. */
        private List<NextItem> items() {
            return frontier.tickets().stream().filter(t -> takeable.containsKey(t.handle()))
                    .map(t -> ticket(t, takeable.get(t.handle()))).toList();
        }

        /** The first one, or {@code null}. */
        NextItem agentDriven() {
            return items().stream().filter(NextItem::agentDriven).findFirst().orElse(null);
        }

        /** All that no Agent gets now, an agent-driven ticket only where none is handed out. */
        List<NextItem> left() {
            var left = new ArrayList<>(items());
            left.addAll(stuck);
            return left;
        }
    }
}
