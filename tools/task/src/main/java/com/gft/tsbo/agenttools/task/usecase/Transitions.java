package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.History.Operation;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.domain.document.Revisions;
import com.gft.tsbo.agenttools.common.domain.filter.FieldData;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.usecase.Lease;
import com.gft.tsbo.agenttools.task.domain.Consult;
import com.gft.tsbo.agenttools.task.domain.Decision;
import com.gft.tsbo.agenttools.task.domain.Dialogue;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Interaction;
import com.gft.tsbo.agenttools.task.domain.InteractionMode;
import com.gft.tsbo.agenttools.task.domain.ObservedInputs;
import com.gft.tsbo.agenttools.task.domain.Operations;
import com.gft.tsbo.agenttools.task.domain.Outputs;
import com.gft.tsbo.agenttools.task.domain.Overlap;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.QualityCheck;
import com.gft.tsbo.agenttools.task.domain.TaskHistory;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.domain.TaskStatus;
import com.gft.tsbo.agenttools.task.port.Documents;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/** The Agent Commands and the transitions of a Task: the stop rules, Runs, Blockers and Reviews. */
final class Transitions {

    /** The {@code action} of an approval an Agent does. */
    private static final String APPROVE = "approve";

    private final TaskListContext context;
    private final TaskReadiness readiness;
    private final ReadModel read;
    private final Recovery recovery;
    private final Iteration iteration;
    private final PreflightPins pins;

    Transitions(TaskListContext context, TaskReadiness readiness, ReadModel read, Recovery recovery,
            Iteration iteration) {
        this.context = context;
        this.readiness = readiness;
        this.read = read;
        this.recovery = recovery;
        this.iteration = iteration;
        this.pins = new PreflightPins(context);
    }

    /**
     * Lease cleanup and render check over the whole Task List, stop the line, the Agent steps, then the Sets and Loops
     * in {@code scope}; empty when Tasks may be handed out.
     */
    private Optional<Result> prepare(boolean busy, Predicate<Entry> scope, Supplier<Optional<Result>> agentStep) {
        recovery.releaseExpired();
        blockUnrenderable();
        return stopped(busy, scope).or(agentStep).or(() -> iteration.advance(scope)).or(() -> stopped(busy, scope));
    }

    /** The entries {@code next} and {@code ready} look at: those of the Group, all when it is {@code null}. */
    private Predicate<Entry> scope(String groupRef) {
        if (groupRef == null) {
            return e -> true;
        }
        String group = context.group(groupRef).group();
        return e -> e.group().equals(group);
    }

    /** @param groupRef the Group {@code next} is limited to; {@code null} for the whole Task List */
    Result next(boolean claim, String run, String groupRef) {
        var scope = scope(groupRef);
        var before = prepare(true, scope, () -> agentStep(scope));
        if (before.isPresent()) {
            return before.get();
        }
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        for (var t : order.tasks()) {
            if (!scope.test(t) || !t.isTask() || !t.readyStatus()) {
                continue;
            }
            var turn = readiness.turn(t, byId, order);
            if (turn.filter(triage -> !triage.isEmpty()).isPresent()) {
                return triage(turn.get(), order);
            }
            if (turn.isPresent() && selectable(t)) {
                refuseLegacyPin(t);
                // Only the Task handed out is checked; a stale one goes out for its Preflight. The Pin protects
                // Execute only, so a pending Quality check goes out as it is.
                var stale = t.taskStatus().isQualityCheck() ? List.<String>of() : pins.stale(t);
                if (!stale.isEmpty()) {
                    t = backToPreflight(t, stale);
                }
                if (claim) {
                    start(t.id(), t.revision(), run, null);
                }
                return read.shown(t.id(), stale.isEmpty() ? Map.of() : Map.of("stale", stale));
            }
        }
        // An Agent step left over is of a disabled Group, which the stop names; it waits for no human.
        return stopped(false, scope).orElseGet(() -> nothingReady(order,
                scope.and(t -> agentAction(t, byId, order).isEmpty()), scope, Map.of()));
    }

    /**
     * The stop at a Task whose turn it is, held back only by undecided tickets that amend what it builds on: the human
     * triages them first, and no other Ready Task is handed out (Open tickets that amend a Task's inputs item 2).
     */
    private Result triage(List<Amendments.Amendment> due, PlannedOrder order) {
        return Result.stopped(StopReason.WAITING_FOR_HUMAN, Map.of("waiting-for-human",
                readiness.amendments().waiting(due, order)));
    }

    /**
     * The first Task in Planned Order whose approval or review an Agent does, with its {@code action} (Interaction
     * Modes in the Tools item 11); nothing is started, and a disabled Group hands out none.
     */
    private Optional<Result> agentStep(Predicate<Entry> scope) {
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        return agentSteps(scope, context.byIdOrHandle(entries), order).findFirst()
                .map(step -> read.shown(step.task().id(), Map.of("action", step.action())));
    }

    /** A Task due for its next step; {@code action} is {@code null} for a Ready Task, which is started. */
    private record Step(Entry task, String action) {
    }

    /** The approvals and reviews an Agent does, in Planned Order; a disabled Group has none. */
    private Stream<Step> agentSteps(Predicate<Entry> scope, Map<String, Entry> byId, PlannedOrder order) {
        return order.tasks().stream().filter(scope)
                .filter(t -> order.group(t.group()).filter(Entry::disabled).isEmpty())
                .flatMap(t -> agentAction(t, byId, order).map(action -> new Step(t, action)).stream());
    }

    /**
     * {@code approve} or {@code review} when that is the Task's next step and an Agent may do it; no review that
     * {@code review claim} would refuse, since a Run holds it or a running Task changes its outputs.
     */
    private Optional<String> agentAction(Entry t, Map<String, Entry> byId, PlannedOrder order) {
        if (!t.isTask()) {
            return Optional.empty();
        }
        return switch (t.state()) {
            case AWAITING_APPROVAL -> context.interaction(t, byId, order).human() ? Optional.empty()
                    : Optional.of(APPROVE);
            case IN_REVIEW -> context.agentReviews(t, byId, order) && !t.reviewClaimed()
                    && readiness.overlapping(t, order).isEmpty() ? Optional.of("review") : Optional.empty();
            default -> Optional.empty();
        };
    }

    /**
     * A Task that still has the legacy {@code preflight-pin} is refused until {@code at-migrate preflight-pins} has
     * converted it (The legacy Preflight Pin while P5b is built item 1).
     *
     * @throws ToolException rejected (exit 5)
     */
    private static void refuseLegacyPin(Entry t) {
        if (t.fm().containsKey(Preflight.PIN)) {
            throw new ToolException(Problem.rejected(t.handle() + " still has the legacy " + Preflight.PIN
                    + "; a human converts it with at-migrate preflight-pins.").with("task", t.handle().toString()));
        }
    }

    /**
     * An open Task whose Preflight Pin is stale goes to {@code draft}, its Preflight's entry status, the changes in
     * its History line (Enforcing Preflight and ticket waits in at-task item 7).
     */
    private Entry backToPreflight(Entry t, List<String> stale) {
        context.change(t, t.revision(), Operations.STALE, "preconditions changed since the Preflight: "
                + String.join("; ", stale), TaskStatus::writeDraft, null, false);
        return context.entry(t.id());
    }

    /**
     * What can be started at once (Recovering from aborted Runs item 8, The loop of at-prompt-runner items 11 and 13):
     * the approvals and reviews an Agent does, with their {@code action}, then the Ready Tasks, both in Planned Order.
     * What conflicts with an active Run or with one before it is skipped and stays due. The Ready Tasks end before the
     * first one whose amending tickets the human has to triage; when it comes first, that is the stop (Open tickets
     * that amend a Task's inputs item 6).
     *
     * @param groupRef the Group it is limited to; {@code null} for the whole Task List
     */
    Result ready(String groupRef) {
        var scope = scope(groupRef);
        var stop = prepare(false, scope, Optional::empty);
        if (stop.isPresent()) {
            return stop.get();
        }
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        var due = new ArrayList<>(agentSteps(scope, byId, order).toList());
        List<Amendments.Amendment> triage = List.of();
        for (var t : order.tasks()) {
            if (!scope.test(t) || !t.isTask() || !t.readyStatus()) {
                continue;
            }
            var turn = readiness.turn(t, byId, order);
            if (turn.isPresent() && !turn.get().isEmpty()) {
                triage = turn.get();
                break;
            }
            if (turn.isPresent() && selectable(t)) {
                due.add(new Step(t, null));
            }
        }

        var views = new ArrayList<Object>();
        var fields = new ArrayList<FieldData>();
        var held = new HashMap<String, Map<String, String>>();
        var set = new RunSet();
        for (var step : due) {
            var t = step.task();
            // An approval is no Run, so nothing conflicts with it.
            if (!APPROVE.equals(step.action())) {
                var by = readiness.heldBack(t, order);
                if (!by.isEmpty()) {
                    held.put(t.id(), by);
                    continue;
                }
                if (!set.add(readiness.outputs(t, order), readiness.runsAlone(t, order))) {
                    continue;
                }
            }
            var view = read.summary(t, byId, order);
            if (step.action() != null) {
                view.put("action", step.action());
            }
            views.add(view);
            fields.add(read.fields(t, byId, order, () -> view.get("state")));
        }
        if (!views.isEmpty()) {
            return Result.ok(views, read.objects(ReadModel.LISTED, fields));
        }
        var running = stopped(true, scope);
        if (running.isPresent()) {
            return running.get();
        }
        return !triage.isEmpty() ? triage(triage, order) : nothingReady(order, scope.and(
                t -> held.containsKey(t.id()) || agentAction(t, byId, order).isEmpty()), scope, held);
    }

    /** The Runs {@code ready} returns together: no two with overlapping outputs, and one that runs alone only alone. */
    private static final class RunSet {

        private final List<Map<String, Object>> outputs = new ArrayList<>();
        private boolean empty = true;
        private boolean closed;

        /** Whether the Run joined the set; otherwise the set is unchanged. */
        boolean add(List<Map<String, Object>> itsOutputs, boolean alone) {
            if (closed || alone && !empty || Overlap.overlaps(itsOutputs, outputs)) {
                return false;
            }
            outputs.addAll(itsOutputs);
            empty = false;
            closed = alone;
            return true;
        }
    }

    /**
     * Raises a Blocker on every open Task that no longer renders (Templated Task definitions), before the stop
     * check, so the line stops on it.
     */
    private void blockUnrenderable() {
        var order = context.order();
        for (var t : order.tasks()) {
            if (t.state() != TaskState.OPEN || !t.openBlockers().isEmpty()) {
                continue;
            }
            try {
                var stored = context.tasks().read(t.id());
                context.render(stored.document().frontmatter(), stored.document().body(), order);
            } catch (RenderException e) {
                raiseBlocker(t, "at-task", "The Task no longer renders: " + e.getMessage());
            }
        }
    }

    /**
     * Stop the line: an open Blocker anywhere (exit 10), each listed as kind {@code blocked} of
     * {@code waiting-for-human} with the first ticket its question names (phase 1 of the two-phase stop, ADR 0010);
     * with {@code busy}, a running Task or claimed review in {@code scope} (exit 14).
     */
    private Optional<Result> stopped(boolean busy, Predicate<Entry> scope) {
        var all = context.order().tasks();
        var blocked = new ArrayList<Map<String, Object>>();
        for (var t : all) {
            for (var b : t.openBlockers()) {
                String question = String.valueOf(b.get("question"));
                var entry = Entry.ordered("task", t.handle().toString(), "kind", "blocked", "blocker",
                        String.valueOf(b.get("id")), "reason", question);
                TicketWaits.named(question).ifPresent(ticket -> entry.put("ticket", ticket));
                blocked.add(entry);
            }
        }
        if (!blocked.isEmpty()) {
            return Optional.of(Result.stopped(StopReason.WAITING_FOR_HUMAN, Map.of("waiting-for-human", blocked)));
        }
        var running = all.stream().filter(scope).filter(Entry::running).toList();
        if (busy && !running.isEmpty()) {
            return Optional.of(Result.stopped(StopReason.BUSY, Map.of("running", handles(running))));
        }
        return Optional.empty();
    }

    /**
     * Nothing is Ready: exit 11 once no draft, Task awaiting approval, in review or open is left, else exit 10 with
     * what waits for a human (Drafts and Consult Levels item 14, Detailing T-0069 item 4).
     *
     * @param listed the Tasks {@code waiting-for-human} may list, within {@code scope}
     * @param scope  the Tasks and Groups looked at
     * @param held   by Document ID, what a Task waits for beyond {@link TaskReadiness#outside}, in the same form
     */
    private Result nothingReady(PlannedOrder order, Predicate<Entry> listed, Predicate<Entry> scope,
            Map<String, Map<String, String>> held) {
        // A Loop in progress waits for its instances, which are listed themselves.
        boolean left = order.tasks().stream().filter(scope).anyMatch(t -> switch (t.state()) {
            case DRAFT, AWAITING_APPROVAL, AWAITING_HUMAN, IN_REVIEW -> true;
            case OPEN -> !t.callable();
            default -> false;
        });
        if (!left) {
            return Result.stopped(StopReason.DONE, Map.of());
        }
        var data = new LinkedHashMap<String, Object>();
        data.put("waiting-for-human", waitingForHuman(order, listed, scope, held));
        var disabled = order.groups().stream().filter(scope).filter(Entry::disabled).toList();
        if (!disabled.isEmpty()) {
            data.put("disabled-groups", handles(disabled));
        }
        return Result.stopped(StopReason.WAITING_FOR_HUMAN, data);
    }

    /**
     * One entry per Task a human can act on, in Planned Order: {@code {task, kind, reason}}, for a Task awaiting-human
     * with its {@code stage} and its {@code dialogue} entry (Drafts and Consult Levels item 14), and one of kind
     * {@code awaits} per Task and unresolved ticket it awaits or an input glob matches (Detailing P3 item 8). A
     * draft or waiting Task whose predecessors are not done is left out, since no human can act on it yet. An open
     * Blocker has stopped the line before ({@link #stopped}). An entry that waits for one outside {@code scope}, the
     * Group the call is limited to, is of kind {@code waiting} and names it in {@code waits-for} (Interaction Modes
     * in the Tools item 10).
     */
    private List<Map<String, Object>> waitingForHuman(PlannedOrder order, Predicate<Entry> listed,
            Predicate<Entry> scope, Map<String, Map<String, String>> held) {
        var byId = context.byIdOrHandle(context.entries());
        var waiting = new ArrayList<Map<String, Object>>();
        for (var t : order.tasks()) {
            if (!listed.test(t)) {
                continue;
            }
            var outside = readiness.outside(t, byId, order, scope);
            held.getOrDefault(t.id(), Map.of()).forEach(outside::putIfAbsent);
            if (!outside.isEmpty()) {
                waiting.add(Entry.ordered("task", t.handle().toString(), "kind", "waiting", "waits-for",
                        List.copyOf(outside.keySet()), "reason", String.join("; ", outside.values())));
            }
            if (t.isTask() && t.readyStatus() && TaskReadiness.dependencies(order).open(t, byId).isEmpty()) {
                for (var w : ticketWaits(t, order)) {
                    waiting.add(Entry.ordered("task", t.handle().toString(), "kind", "awaits", "ticket", w.ticket(),
                            "reason", w.cause()));
                }
            }
            if (t.state() == TaskState.AWAITING_HUMAN) {
                String stage = t.taskStatus().stage();
                var entries = Dialogue.entries(context.tasks().read(t.id()).document().body());
                var entry = Entry.ordered("task", t.handle().toString(), "kind", t.status(), "stage", stage);
                if (!entries.isEmpty()) {
                    entry.put("dialogue", entries.get(entries.size() - 1).name());
                }
                entry.put("reason", "a Dialogue in its " + stage + " waits for the human: Work on " + t.handle());
                waiting.add(entry);
                continue;
            }
            String reason = switch (t.state()) {
                case DRAFT -> !t.hasPreflight() && TaskReadiness.dependencies(order).open(t, byId).isEmpty()
                        ? "a draft without a Preflight: detail it, then release it with approve" : null;
                case AWAITING_APPROVAL -> "its Preflight changed it: approve it";
                // An Agent's review that waits for a running Task is listed as waiting above.
                case IN_REVIEW -> outside.isEmpty() ? "waits for its review" : null;
                default -> null;
            };
            if (reason != null) {
                waiting.add(Entry.ordered("task", t.handle().toString(), "kind", t.status(), "reason", reason));
            }
        }
        return waiting;
    }

    /** The unresolved tickets a Task awaits or an input glob of it matches; none when it does not render. */
    private List<TicketWaits.Wait> ticketWaits(Entry t, PlannedOrder order) {
        try {
            var inputs = context.render(t.fm(), "", order).maps("inputs");
            return readiness.waits().of(t, inputs).stream()
                    .filter(w -> w.via() != TicketWaits.Via.BLOCKER).toList();
        } catch (RenderException e) {
            return List.of();
        }
    }

    /**
     * What next and ready hand out: open Tasks and drafts with a Preflight; Sets, Loops and Update Tasks are handled
     * by advance.
     */
    private static boolean selectable(Entry t) {
        return t.isTask() && t.readyStatus() && t.string("update").isEmpty();
    }

    private static List<String> handles(List<Entry> entries) {
        return entries.stream().map(e -> e.handle().toString()).toList();
    }

    /** @param leaseMinutes how long the Lease lasts; {@code null} for {@code task.lease-minutes} */
    Map<String, Object> start(String ref, long revision, String run, Long leaseMinutes) {
        recovery.releaseExpired();
        var t = context.task(ref);
        Revisions.require(t.handle(), t.revision(), revision);
        refuseLegacyPin(t);
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        List<String> reasons;
        try {
            reasons = readiness.notReady(t, context.byIdOrHandle(entries), order);
        } catch (RenderException e) {
            raiseBlocker(t, "at-task", "The Task no longer renders: " + e.getMessage());
            throw new ToolException(Problem.rejected(t.handle() + " does not render; a Blocker was raised."));
        }
        if (!reasons.isEmpty()) {
            throw new ToolException(Problem.rejected(t.handle() + " is not ready.").with("reasons", reasons));
        }
        // The Prompt the Agent rendered is the Execute one; it must render the Preflight's. A pending Quality check
        // checks no Pin.
        boolean qualityCheck = t.taskStatus().isQualityCheck();
        var stale = qualityCheck ? List.<String>of() : pins.stale(t);
        if (!stale.isEmpty()) {
            var moved = backToPreflight(t, stale);
            throw new ToolException(Problem.conflict(t.handle() + "'s preconditions changed since its Preflight: "
                    + String.join("; ", stale) + ". It is back in draft at revision " + moved.revision()
                    + " for a new Preflight; render its Prompt again: at-template render --task " + t.handle())
                    .with("stale", stale).with("revision", moved.revision()));
        }
        // One instant for both, so the snapshot's key can be found again from started.
        Instant now = context.clock().instant();
        String started = Timestamps.format(now);
        var enriched = t.state() != TaskState.OPEN || qualityCheck ? Map.<String, Object>of()
                : snapshotEnriched(t, run != null ? run : t.handle() + "-" + started.replaceAll("[-:]", ""), order);
        // The revisions before the first start; a later Run only needs the targets to exist (Outputs as a contract).
        // A Preflight start from draft records none: it produces no outputs.
        boolean record = t.state() == TaskState.OPEN && !t.fm().containsKey("enriched") && !enriched.isEmpty()
                && !TaskHistory.finishedOnce(context.tasks().read(t.id()).document().body());
        String history = qualityCheck ? TaskHistory.QUALITY_CHECK_STARTED : "started";
        String mode = context.interaction(t, context.byIdOrHandle(entries), order).mode().text();
        var observed = pins.observe(t).toTree();
        return change(t, revision, Operations.START, history, fm -> {
            if (record) {
                fm.put("enriched", enriched);
            }
            // finish follows the mode of the Run; a change of the mode reaches the next one only.
            fm.put(InteractionMode.RUN_FIELD, mode);
            // finish pins this state, or names what changed since (An input that changes during its Task's Preflight).
            fm.put(ObservedInputs.FIELD, observed);
            // The claim writes in-progress; edited settles it into the Stage the Task's status is the entry of.
            TaskListContext.LEASE.claim(fm, run, now, Duration.ofMinutes(
                    leaseMinutes != null ? leaseMinutes : context.settings().leaseMinutes()));
        });
    }

    /**
     * What {@code log} writes: a plain entry, or a decision when {@code decidedBy} and {@code session} are given. Each
     * part is {@code null} when it is not.
     */
    record LogEntry(String message, String decidedBy, String session, String question, String reason,
                    String proposed) {

        private boolean isDecision() {
            return decidedBy != null || session != null;
        }
    }

    /**
     * Appends an entry to the History, or records a decision as a Clarification, to which the History then points, in
     * one write (Clarifications in the Task file items 2 to 4). Neither raises a revision.
     */
    Map<String, Object> log(String ref, LogEntry entry) {
        if (entry.isDecision()) {
            checkDecision(entry);
        } else {
            checkPlain(entry);
        }
        var t = context.task(ref);
        var stored = context.tasks().amend(t.id(), doc -> {
            String run = doc.frontmatter().get("run") instanceof String r ? r : null;
            String now = context.now();
            String body = doc.body();
            String message = entry.message();
            if (entry.isDecision()) {
                var decision = Decision.of(now, t.stage().orElse(null), entry.decidedBy(), entry.session(),
                        entry.question(), message, entry.reason(), entry.proposed()).next(body);
                body = decision.appendedTo(body);
                message = decision.pointer();
            }
            return new Document(doc.frontmatter(), History.append(body, now, null, context.settings().author(), run,
                    Operations.LOG, message));
        });
        return read.detail(stored.entry().id().toString());
    }

    /** A plain entry that would read as a decision is refused, since its line could not be told from one. */
    private static void checkPlain(LogEntry entry) {
        for (var part : parts(entry).entrySet()) {
            if (part.getValue() != null) {
                throw ToolException.usage(part.getKey() + " belongs to a decision; give --decided-by and --session "
                        + "with it.");
            }
        }
        if (Decision.isDecision(entry.message())) {
            throw ToolException.usage("--message starts like a recorded decision; record one with --decided-by and "
                    + "--session and leave the prefix out.");
        }
    }

    private static void checkDecision(LogEntry entry) {
        if (entry.decidedBy() == null || entry.session() == null) {
            throw ToolException.usage("--decided-by and --session go together; "
                    + (entry.session() == null ? "--session" : "--decided-by") + " is missing.");
        }
        if (!Decision.fits(entry.decidedBy(), entry.session())) {
            throw ToolException.usage("--decided-by user does not fit --session detailing, the session without the "
                    + "human.");
        }
        if (entry.question() == null) {
            throw ToolException.usage("--question is missing; a decision is recorded with the question it answers.");
        }
        if (entry.reason() == null && Decision.DETAILING.equals(entry.session())) {
            throw ToolException.usage("--reason is missing; --session detailing needs the reason of the decision.");
        }
        boolean user = Decision.USER.equals(entry.decidedBy());
        if (user && entry.proposed() == null) {
            throw ToolException.usage("--proposed is missing; --decided-by user needs the proposal the human did not "
                    + "take.");
        }
        if (!user && entry.proposed() != null) {
            throw ToolException.usage("--proposed does not fit --decided-by agent: the proposal is the answer.");
        }
        if (entry.message().isBlank()) {
            throw ToolException.usage("--message is blank; it holds the answer.");
        }
        parts(entry).forEach((flag, value) -> {
            if (value != null && value.isBlank()) {
                throw ToolException.usage(flag + " is blank.");
            }
        });
    }

    /** The flags only a decision has. */
    private static Map<String, String> parts(LogEntry entry) {
        var parts = new LinkedHashMap<String, String>();
        parts.put("--question", entry.question());
        parts.put("--reason", entry.reason());
        parts.put("--proposed", entry.proposed());
        return parts;
    }

    Map<String, Object> finish(String ref, String summary) {
        var t = context.task(ref);
        if (t.state() != TaskState.IN_PROGRESS) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + ", not in-progress."));
        }
        if (!t.taskStatus().isQualityCheck()) {
            requireDialogue(t);
        }
        if (Preflight.STAGE.equals(t.taskStatus().stage())) {
            return finishPreflight(t, summary);
        }
        if (t.taskStatus().isQualityCheck()) {
            return finishQualityCheck(t, summary);
        }
        var order = context.order();
        var stored = context.tasks().read(t.id());
        var rendered = context.render(stored.document().frontmatter(), stored.document().body(), order);
        var violations = new ArrayList<String>();
        var findings = new LinkedHashMap<String, Documents.Item>();
        String body = stored.document().body();
        // Until the first successful finish every output must be produced since the first start; then it only
        // has to exist (Outputs as a contract).
        Instant since = TaskHistory.finishedOnce(body) ? null
                : TaskHistory.firstStart(body).map(Instant::parse).orElse(Instant.EPOCH);
        // Draft Findings count from the start of the current round (Detailing which Findings finish counts).
        Instant round = TaskHistory.roundStart(body).map(Instant::parse).orElse(Instant.EPOCH);
        for (var output : rendered.maps("outputs")) {
            checkOutput(t, output, since, round, violations, findings);
        }
        if (!findings.isEmpty()) {
            context.documents().lint(findings.values().stream().map(Documents.Item::handle).toList()).stream()
                    .filter(Documents.Issue::isError).forEach(i -> violations.add(i.document() + ": " + i.message()));
        }
        if (!violations.isEmpty()) {
            failedRun(t, violations);
        }
        // An at-doc error ends finish here, the Task still in progress; a repeated finish skips the approved ones.
        findings.values().stream().filter(f -> !"approved".equals(f.status()))
                .forEach(f -> context.documents().approve(f.handle(), f.revision()));
        boolean review = !"none".equals(rendered.review());
        // A due Quality check follows the output checks (Stages and Dialogues in the one value item 1).
        boolean qualityCheck = QualityCheck.due(t.index().type(), stored.document().frontmatter(),
                TaskHistory.finishedOnce(body));
        // Named for the reviewer, before the ending TaskHistory reads; no rework follows (An input that changes during
        // its Task's Preflight item 3).
        var changed = pins.changedSinceStart(t);
        String history = "finished" + (summary == null ? "" : ": " + summary)
                + (changed.isEmpty() ? "" : "; inputs changed since the start: " + String.join(", ", changed))
                + (qualityCheck ? TaskHistory.QUALITY_CHECK_DUE : review ? "; waiting for review" : "");
        // What the Task's own Runs wrote moves into the Pin (A Task's own writes and its Preflight Pin).
        var pin = pins.advanced(t);
        return change(t, t.revision(), Operations.FINISH, history, fm -> {
            TaskStatus.move(fm, s -> s.finish(qualityCheck, review));
            fm.put("attempts", 0L); // a successful Stage; the Quality check and the review get their own
            TaskListContext.LEASE.end(fm);
            fm.remove("enriched");
            pin.ifPresent(refs -> fm.put("refs", refs));
        });
    }

    /**
     * Under the Consult Level {@code required} a Stage ends only after a Dialogue since the Task last entered it: a
     * {@code consult} or a {@code dialogue}, not a {@code log} (Drafts and Consult Levels item 7, Stages and Dialogues
     * in the one value item 5). A Run without the human needs none (Consult Levels without the human).
     */
    private void requireDialogue(Entry t) {
        if (!Interaction.humanInRun(t)) {
            return;
        }
        var doc = context.tasks().read(t.id()).document();
        String stage = t.taskStatus().stage();
        if (Consult.REQUIRED.equals(Consult.level(doc.frontmatter(), stage))
                && !TaskHistory.dialogueInStage(doc.body())) {
            throw new ToolException(Problem.rejected(t.handle() + "'s Consult Level for the " + stage + " is "
                    + "required: hold a Dialogue before finish, with consult, or record the grilling of this session "
                    + "with dialogue."));
        }
    }

    /**
     * {@code consult} (Drafts and Consult Levels item 8): ends a Preflight or Execute Run in {@code awaiting-human}
     * with the Stage kept, counting no attempt, and opens a new entry of the Task's {@code ## Dialogue} section with
     * the questions and the progress. Refused under {@code forbidden}, under {@code tentative} without a condition, for
     * a {@code when:<n>} without that sentence, and at the consult limit per entry into the Stage; under every level
     * in a Run without the human (Consult Levels without the human).
     */
    Map<String, Object> consult(String ref, String run, String questions, String progress, String condition) {
        var t = context.task(ref);
        refuseStructure(questions, "--questions");
        refuseStructure(progress, "--progress");
        var parsed = Consult.condition(condition).orElseThrow(() -> ToolException.usage("--condition is grilling, "
                + "when:<n> or prompt:\"<quote>\", not '" + condition + "'."));
        TaskListContext.LEASE.checkRelease(t.handle().toString(), t.fm(), run);
        if (t.taskStatus().isQualityCheck()) {
            throw new ToolException(Problem.rejected(t.handle() + " is in its Quality check, which has no Dialogue; "
                    + "only a Preflight or Execute Run consults."));
        }
        if (!Interaction.humanInRun(t)) {
            throw new ToolException(Problem.rejected(t.handle() + "'s Run is without the human (run-mode "
                    + t.string(InteractionMode.RUN_FIELD).orElseThrow() + "): decide and record it with log, or raise "
                    + "a Blocker with blocker add for what you may not decide."));
        }
        var doc = context.tasks().read(t.id()).document();
        String stage = t.taskStatus().stage();
        String level = Consult.level(doc.frontmatter(), stage);
        switch (level) {
            case Consult.FORBIDDEN -> throw new ToolException(Problem.rejected(t.handle() + "'s Consult Level for "
                    + "the " + stage + " is forbidden: decide and record your assumption with log, or raise a Blocker "
                    + "if you cannot go on."));
            case Consult.TENTATIVE -> {
                if (condition == null) {
                    throw new ToolException(Problem.rejected(t.handle() + "'s Consult Level for the " + stage
                            + " is tentative: name the condition that applies with --condition grilling, when:<n> "
                            + "or prompt:\"<quote>\"."));
                }
            }
            default -> {
            }
        }
        if (parsed.when() > 0) {
            var when = Consult.when(doc.frontmatter(), stage);
            if (parsed.when() > when.size()) {
                throw new ToolException(Problem.rejected(t.handle() + "'s " + stage + " has " + when.size()
                        + " when sentences; there is no when:" + parsed.when() + "."));
            }
        }
        long limit = context.settings().consultLimit();
        if (TaskHistory.consultsInStage(doc.body()) >= limit) {
            throw new ToolException(Problem.rejected(t.handle() + " has reached the consult limit of " + limit
                    + " in this entry into its " + stage + "; decide and record your assumption with log, or raise "
                    + "a Blocker."));
        }
        String why = condition != null ? " (" + condition + ")" : Consult.REQUIRED.equals(level) ? " (required)" : "";
        int number = Dialogue.entries(doc.body()).size() + 1;
        return read.detail(context.change(t, t.revision(), Operations.CONSULT, "consulted the human" + why
                + ": Dialogue D" + number, fm -> {
                    TaskStatus.move(fm, TaskStatus::consult);
                    TaskListContext.LEASE.end(fm);
                }, body -> Dialogue.consulted(body, context.now(), stage, "consult" + why, questions, progress)));
    }

    /**
     * {@code dialogue} (Planned dialogues with the human item 5, Stages and Dialogues in the one value item 5): a round
     * of the open Dialogue entry, or with {@code decisions} its Decisions; without an open entry it opens one in the
     * Stage, as an in-session grilling records itself. During a Preflight or Execute Run and on
     * {@code awaiting-human}; like {@code log} no revision and no precondition.
     */
    Map<String, Object> dialogue(String ref, String text, boolean decisions) {
        var t = context.task(ref);
        refuseStructure(text, "--entry");
        var status = t.taskStatus();
        boolean running = t.state() == TaskState.IN_PROGRESS && !status.isQualityCheck();
        if (!running && t.state() != TaskState.AWAITING_HUMAN) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + t.stage().map(s -> " · " + s)
                    .orElse("") + "; a Dialogue is held during a Preflight or Execute Run or while awaiting-human."));
        }
        String author = context.settings().author();
        var stored = context.tasks().amend(t.id(), doc -> {
            String now = context.now();
            String body = Dialogue.added(doc.body(), now, status.stage(), author, text, decisions);
            var entries = Dialogue.entries(body);
            var entry = entries.get(entries.size() - 1);
            String message = "Dialogue " + entry.name() + (decisions ? ", Decisions"
                    : ", round " + entry.rounds().size());
            String run = doc.frontmatter().get("run") instanceof String r ? r : null;
            return new Document(doc.frontmatter(), History.append(body, now, null, author, run, Operations.DIALOGUE,
                    message));
        });
        return read.detail(stored.entry().id().toString());
    }

    /**
     * {@code resume} (Drafts and Consult Levels item 11): back from {@code awaiting-human} to the entry status of the
     * Stage that consulted, {@code draft} or {@code open} (Stages and Dialogues in the one value item 3). It needs the
     * Decisions of the last Dialogue entry unless a human gives {@code reason}, which closes an open entry as
     * resumed; an Agent gives none. Not a Run: no Lease, no attempt. A Task whose Dialogue {@code cancel} or
     * {@code redo} abandoned is no longer {@code awaiting-human}, so it is refused.
     */
    Map<String, Object> resume(String ref, long revision, String reason, boolean asAgent) {
        if (asAgent && reason != null) {
            throw new ToolException(Problem.rejected("Only a human resumes a Task without Decisions (--reason); "
                    + "record the Decisions with dialogue --decisions, then resume."));
        }
        var t = context.task(ref);
        Revisions.require(t.handle(), t.revision(), revision);
        if (t.state() != TaskState.AWAITING_HUMAN) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + "; resume takes a Task "
                    + "awaiting-human."));
        }
        var entries = Dialogue.entries(context.tasks().read(t.id()).document().body());
        var last = entries.isEmpty() ? null : entries.get(entries.size() - 1);
        boolean decided = last != null && last.decisions() != null;
        if (!decided && reason == null) {
            throw new ToolException(Problem.rejected(t.handle() + "'s Dialogue has no Decisions yet; record them "
                    + "with dialogue --decisions, then resume."));
        }
        String stage = Preflight.STAGE.equals(t.taskStatus().stage()) ? "the Preflight" : "the Execute";
        String history = decided ? "resumed " + stage + " with the Decisions of " + last.name()
                + (reason == null ? "" : ": " + reason) : "resumed " + stage + " without Decisions: " + reason;
        return read.detail(context.change(t, revision, Operations.RESUME, history,
                fm -> TaskStatus.move(fm, TaskStatus::resume),
                decided ? UnaryOperator.identity() : body -> Dialogue.resumed(body, reason)));
    }

    private static void refuseStructure(String text, String flag) {
        Dialogue.problem(text).ifPresent(p -> {
            throw ToolException.usage(flag + ": " + p);
        });
    }

    /**
     * The end of a Quality-check Run: its output is every {@code quality-check} Finding deriving from the Task written
     * since the Run's start, draft or approved; none, or one {@code at-doc lint} finds errors in, is a Failed Run.
     * They are approved. An {@code error} item in any sends the Task back to Execute (to {@code draft} under a
     * Preflight with {@code always: true}) with {@code rework} + 1, a Blocker above the rework limit, and the Finding
     * as its input {@code quality-check}; notes only let it go on to review or done. A successful Stage resets
     * {@code attempts} (Preflight and Quality check items 5 and 6).
     */
    private Map<String, Object> finishQualityCheck(Entry t, String summary) {
        var stored = context.tasks().read(t.id());
        var root = context.workspace().root();
        Instant since = TaskHistory.lastStart(stored.document().body()).map(Instant::parse).orElse(Instant.EPOCH);
        var findings = context.documents().derivingFrom(t.id(), t.handle().toString()).stream()
                .filter(d -> "finding".equals(d.type()) && QualityCheck.STAGE.equals(d.kind())
                        && ("draft".equals(d.status()) || "approved".equals(d.status()))
                        && context.files().modified(root.resolve(d.path())).map(m -> m.isAfter(since)).orElse(false))
                .toList();
        var violations = new ArrayList<String>();
        if (findings.isEmpty()) {
            violations.add("No quality-check Finding written since the start of this Run has a derives-from "
                    + "reference to " + t.handle() + ".");
        } else {
            context.documents().lint(findings.stream().map(Documents.Item::handle).toList()).stream()
                    .filter(Documents.Issue::isError).forEach(i -> violations.add(i.document() + ": " + i.message()));
        }
        if (!violations.isEmpty()) {
            failedRun(t, violations);
        }
        findings.stream().filter(f -> !"approved".equals(f.status()))
                .forEach(f -> context.documents().approve(f.handle(), f.revision()));
        var withErrors = findings.stream().filter(f -> Entry.maps(context.documents().read(f.handle()).frontmatter()
                .get("items")).stream().anyMatch(QualityCheck::isError)).toList();
        var rendered = context.render(stored.document().frontmatter(), stored.document().body(), context.order());
        boolean review = !"none".equals(rendered.review());
        var pin = pins.advanced(t);
        String finished = "finished the Quality check" + (summary == null ? "" : ": " + summary);
        var returnsTo = t.taskStatus().checkReturn();
        if (withErrors.isEmpty()) {
            String next = returnsTo != null ? "; back to " + returnsTo.text() : review ? "; waiting for review" : "";
            return change(t, t.revision(), Operations.FINISH, finished + next,
                    fm -> {
                        TaskStatus.move(fm, s -> s.passQualityCheck(review));
                        fm.put("attempts", 0L);
                        TaskListContext.LEASE.end(fm);
                        pin.ifPresent(refs -> fm.put("refs", refs));
                    });
        }
        long rework = t.counter("rework") + 1;
        boolean toDraft = Preflight.always(stored.document().frontmatter());
        String finding = withErrors.get(withErrors.size() - 1).id();
        return change(t, t.revision(), Operations.FINISH, finished + "; errors, back to "
                + (toDraft ? "draft" : "execute"), fm -> {
            reopen(fm, toDraft, rework, QualityCheck.STAGE, Entry.ordered("name", QualityCheck.STAGE, "id", finding),
                    "The Quality check found errors " + rework + " times; decide how to go on.");
            fm.put("attempts", 0L);
            TaskListContext.LEASE.end(fm);
            pin.ifPresent(refs -> fm.put("refs", refs));
        });
    }

    /**
     * A rework entry into {@code open} (Execute), or into {@code draft} when asked or under a Preflight with
     * {@code always: true}: {@code rework} raised, the input {@code name} replaced by {@code input}, a Blocker
     * above the rework limit.
     */
    private void reopen(Map<String, Object> fm, boolean toDraft, long rework, String name, Map<String, Object> input,
            String question) {
        if (toDraft || Preflight.always(fm)) {
            TaskStatus.writeDraft(fm);
        } else {
            TaskStatus.reopen().write(fm);
        }
        fm.put("rework", rework);
        var inputs = new ArrayList<Object>(Entry.maps(fm.get("inputs")).stream()
                .filter(i -> !name.equals(i.get("name"))).toList());
        inputs.add(input);
        fm.put("inputs", inputs);
        if (rework > context.settings().reworkLimit()) {
            fm.put("blockers", withBlocker(Entry.maps(fm.get("blockers")), "at-task", question));
        }
    }

    /**
     * The end of a Preflight Run checks no outputs: the Task goes to {@code awaiting-approval} when a {@code refine}
     * changed it since the Run's start under {@code approve: human}, otherwise to {@code open} for Execute; a
     * successful Stage resets {@code attempts} (Detailing P3 item 5). Either way it writes the Preflight
     * Pin at the revision of this write, so the Run's own {@code refine} lies within it: the Pins in the refs and the
     * Preflight Validation Record, which replaces a legacy {@code preflight-pin} (Reference-native Preflight Pins).
     * The inputs are pinned as {@code start} observed them, so a change by somebody else meanwhile is found by the next
     * {@code start}; it never refuses {@code finish}. When an
     * observed target is gone it writes no record, so the Task has no Pin (Inputs a Preflight adds, creates or loses
     * item 2).
     */
    private Map<String, Object> finishPreflight(Entry t, String summary) {
        var written = pins.pin(t, t.revision() + 1);
        var entries = History.parsed(context.tasks().read(t.id()).document().body());
        int start = 0;
        for (int i = 0; i < entries.size(); i++) {
            if (TaskState.IN_PROGRESS.text().equals(entries.get(i).to())) {
                start = i;
            }
        }
        boolean refined = entries.subList(start, entries.size()).stream()
                .anyMatch(e -> Operations.REFINE.name().equals(e.operation()));
        boolean approval = refined && Preflight.humanApproves(t.fm());
        String history = "finished the Preflight" + (summary == null ? "" : ": " + summary)
                + (written.gone().isEmpty() ? "" : "; no Preflight Pin, gone since the start: "
                        + String.join(", ", written.gone()))
                + (approval ? "; waiting for approval" : "");
        return change(t, t.revision(), Operations.FINISH, history, fm -> {
            TaskStatus.move(fm, s -> s.endPreflight(approval));
            fm.put("attempts", 0L);
            fm.put("refs", written.refs());
            if (written.validation() != null) {
                fm.put(Preflight.VALIDATION, written.validation());
            } else {
                fm.remove(Preflight.VALIDATION);
            }
            fm.remove(Preflight.PIN);
            TaskListContext.LEASE.end(fm);
        });
    }

    /**
     * Where {@code start} keeps the state of each enriched Document before the Run: under the Run, or without one
     * under the Handle and the start, so no start overwrites an earlier one (Snapshot keys and the end of a Run).
     */
    private Path before(String key, String targetHandle) {
        return context.workspace().root().resolve("runs").resolve(key).resolve("before").resolve(targetHandle + ".md");
    }

    /**
     * Snapshots every {@code enrich} target, so a person can see what a Run changed.
     *
     * @return each target's revision before the Run, by Document ID, for {@code enriched}
     */
    private Map<String, Object> snapshotEnriched(Entry t, String key, PlannedOrder order) {
        var enriched = new LinkedHashMap<String, Object>();
        for (var output : readiness.outputs(t, order)) {
            if (output.get("mode") != null && output.get("id") instanceof String id) {
                var target = context.documents().find(id).orElseThrow(() -> new ToolException(
                        Problem.rejected("The enrich target " + id + " of " + t.handle() + " does not exist.")));
                var text = context.files().read(context.workspace().root().resolve(target.path())).orElse("");
                context.files().write(before(key, target.handle()), text);
                enriched.put(target.id(), target.revision());
            }
        }
        return enriched;
    }

    /**
     * @param since    the Task's first start while every output must still be produced; {@code null} after the
     *                 first successful finish, when each output only has to exist
     * @param round    the start of the current round, since when a draft Finding counts
     * @param findings collects the Findings that count for a {@code finding} output, by Document ID
     */
    private void checkOutput(Entry t, Map<String, Object> output, Instant since, Instant round,
            List<String> violations, Map<String, Documents.Item> findings) {
        var files = context.files();
        var root = context.workspace().root();
        var documents = context.documents();
        var shape = Outputs.problem(output);
        if (shape.isPresent()) {
            violations.add(shape.get());
        } else if (output.get("mode") != null) {
            checkEnriched(t, output, since, violations);
        } else if (output.get("path") instanceof String path) {
            var modified = files.modified(root.resolve(path));
            if (modified.isEmpty()) {
                violations.add("The output " + path + " does not exist.");
            } else if (since != null && !modified.get().isAfter(since)) {
                violations.add("The output " + path + " has not changed since the Task's first start.");
            }
        } else if (output.get("type") instanceof String type) {
            var produced = documents.derivingFrom(t.id(), t.handle().toString()).stream()
                    .filter(d -> type.equals(d.type())).toList();
            if (!"finding".equals(type)) {
                if (produced.isEmpty()) {
                    violations.add("No " + type + " Document has a derives-from reference to " + t.handle() + ".");
                }
                return;
            }
            // Findings are approved on finish: the drafts written since the start of the current round and the
            // approved ones count.
            String kind = output.get("kind") instanceof String k ? k : null;
            var counted = produced.stream().filter(d -> "approved".equals(d.status()) || "draft".equals(d.status())
                    && files.modified(root.resolve(d.path())).map(m -> m.isAfter(round)).orElse(false)).toList();
            if (counted.isEmpty()) {
                violations.add("No finding Document written since " + (since == null ? "the start of this round"
                        : "the first start") + " has a derives-from reference to " + t.handle() + ".");
            }
            for (var d : counted) {
                if (kind != null && !kind.equals(d.kind())) {
                    violations.add(d.handle() + ": its kind is '" + d.kind() + "', the output expects '" + kind
                            + "'.");
                }
                findings.put(d.id(), d);
            }
        }
    }

    /**
     * An enriched Document derives from the Task; until the first successful finish its revision also rose since
     * the first start, which recorded it in {@code enriched}.
     */
    private void checkEnriched(Entry t, Map<String, Object> output, Instant since, List<String> violations) {
        var found = context.documents().find(String.valueOf(output.get("id")));
        if (found.isEmpty()) {
            violations.add("The enrich target " + output.get("id") + " does not exist.");
            return;
        }
        var target = found.get();
        long before = Entry.map(t.fm().get("enriched")).get(target.id()) instanceof Number n ? n.longValue()
                : Long.MAX_VALUE;
        if (since != null && target.revision() <= before) {
            violations.add(target.handle() + " was not extended since the Task's first start (revision "
                    + target.revision() + ").");
        }
        if (!target.refersTo("derives-from", t.id(), t.handle().toString())) {
            violations.add(target.handle() + " has no derives-from reference to " + t.handle() + ".");
        }
    }

    /**
     * A Failed Run: attempts raised, back to open (the release of the Lease, which {@code edited} settles), the
     * violations in the History; a Blocker above the limit.
     */
    private void failedRun(Entry t, List<String> violations) {
        long limit = context.settings().attemptsLimit();
        var released = new Lease.Released[1];
        context.tasks().update(t.id(), t.revision(), context.edited(t, Operations.FAIL, List.of(),
                "failed run: " + String.join(" ", violations), fm -> {
                    released[0] = TaskListContext.LEASE.release(fm, "failed", limit);
                    if (released[0].overLimit()) {
                        fm.put("blockers", withBlocker(Entry.maps(fm.get("blockers")), "at-task",
                                "Failed " + released[0].attempts() + " times; last: " + String.join(" ", violations)));
                    }
                }, null, false));
        var problem = Problem.rejected("The outputs of " + t.handle() + " fail their checks; this Run failed.")
                .with("violations", violations).with("attempts", released[0].attempts());
        throw new ToolException(released[0].overLimit() ? problem.with("blocked", true) : problem);
    }

    private List<Map<String, Object>> withBlocker(List<Map<String, Object>> blockers, String raisedBy,
            String question) {
        return context.withBlocker(blockers, raisedBy, question);
    }

    private void raiseBlocker(Entry t, String raisedBy, String question) {
        context.tasks().update(t.id(), t.revision(), context.edited(t, Operations.BLOCKER_ADD, List.of(),
                "blocker raised: " + question, fm -> {
            fm.put("blockers", withBlocker(Entry.maps(fm.get("blockers")), raisedBy, question));
            if (TaskListContext.LEASE.claimed(fm)) {
                TaskStatus.move(fm, TaskStatus::back);
                TaskListContext.LEASE.end(fm);
            } else if (t.reviewClaimed()) {
                TaskListContext.leaseOf(t).end(fm);
            }
        }, null, false));
    }

    Map<String, Object> addBlocker(String ref, String question) {
        var t = context.task(ref);
        if (t.state().isFinal()) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + "."));
        }
        raiseBlocker(t, context.settings().author(), question);
        return read.detail(t.id());
    }

    /**
     * Resolves a Blocker; without an answer ({@code null}) the History says only "resolved" and the Prompt data
     * leaves the Blocker out (Drafts and Consult Levels item 16).
     */
    Map<String, Object> resolveBlocker(String ref, String blockerId, String answer) {
        if (answer != null && answer.isBlank()) {
            throw ToolException.usage("--answer is blank; to resolve without an answer, leave it out.");
        }
        var t = context.task(ref);
        var blocker = t.blockers().stream().filter(b -> blockerId.equals(b.get("id"))).findFirst()
                .orElseThrow(() -> new ToolException(Problem.notFound(t.handle() + " has no Blocker " + blockerId
                        + ".")));
        if (blocker.get("resolved") != null) {
            throw new ToolException(Problem.rejected(blockerId + " of " + t.handle() + " is already resolved."));
        }
        String history = "blocker " + blockerId + " resolved" + (answer == null ? "" : ": " + answer);
        return change(t, t.revision(), Operations.BLOCKER_RESOLVE, history, fm -> {
            var list = new ArrayList<Map<String, Object>>();
            for (var b : Entry.maps(fm.get("blockers"))) {
                var copy = new LinkedHashMap<>(b);
                if (blockerId.equals(b.get("id"))) {
                    if (answer != null) {
                        copy.put("answer", answer);
                    }
                    copy.put("resolved-by", context.settings().author());
                    copy.put("resolved", context.now());
                }
                list.add(copy);
            }
            fm.put("blockers", list);
        });
    }

    /**
     * Puts a done Task, or an open one whose last Run failed only its output checks, in review without a Run
     * (Reviewing a done Task); the outputs of its last Run stand.
     */
    Map<String, Object> requestReview(String ref, long revision, String review, String reason) {
        var t = context.task(ref);
        Revisions.require(t.handle(), t.revision(), revision);
        refusePendingCheck(t);
        boolean done = t.state() == TaskState.DONE;
        boolean failed = t.state() == TaskState.OPEN
                && TaskHistory.lastRunFailed(context.tasks().read(t.id()).document().body());
        if (!done && !failed) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + "; a review can be "
                    + "requested only for a done Task, or an open one whose last Run failed its output checks."));
        }
        if (t.blockers().stream().anyMatch(b -> b.get("resolved") == null)) {
            throw new ToolException(Problem.rejected(t.handle() + " has an open Blocker; resolve it first."));
        }
        String history = "review requested (" + review + ")" + (reason == null ? "" : ": " + reason);
        return change(t, revision, Operations.REVIEW_REQUEST, history, fm -> {
            TaskStatus.move(fm, TaskStatus::review);
            fm.put("review", review);
            fm.put("attempts", 0L); // the review gets its own
            fm.remove("agent-approval");
        });
    }

    /**
     * {@code review claim} (The loop of at-prompt-runner item 3): a Run takes the review of an {@code in-review} Task
     * an Agent may review, under a Lease while the status stays, so no second Run takes it. A session reviews without
     * a claim. The review follows the mode that applies at its end, so none is recorded.
     *
     * @param leaseMinutes how long the Lease lasts; {@code null} for {@code task.lease-minutes}
     */
    Map<String, Object> claimReview(String ref, long revision, String run, Long leaseMinutes) {
        recovery.releaseExpired();
        var t = context.task(ref);
        if (t.reviewClaimed()) {
            String holder = t.string("run").orElseThrow();
            throw new ToolException(Problem.conflict("The review of " + t.handle() + " is held by " + holder
                    + t.string(Lease.LEASE_UNTIL).map(u -> " until " + u).orElse("") + ".").with("run", holder));
        }
        Revisions.require(t.handle(), t.revision(), revision);
        if (t.state() != TaskState.IN_REVIEW) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + ", not in-review."));
        }
        refusePendingCheck(t);
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var reasons = new ArrayList<String>();
        if (!context.agentReviews(t, context.byIdOrHandle(entries), order)) {
            reasons.add("its review is the human's.");
        }
        if (!t.openBlockers().isEmpty()) {
            reasons.add(t.handle() + " has an open Blocker.");
        }
        order.group(t.group()).filter(Entry::disabled)
                .ifPresent(g -> reasons.add("Group " + g.handle() + " is disabled."));
        readiness.overlapping(t, order).forEach(r -> reasons.add(TaskReadiness.overlap(r) + "."));
        if (!reasons.isEmpty()) {
            throw new ToolException(Problem.rejected("The review of " + t.handle() + " cannot be claimed.")
                    .with("reasons", reasons));
        }
        return change(t, revision, Operations.REVIEW_CLAIM, "claimed the review", fm -> TaskListContext.leaseOf(t)
                .claim(fm, run, context.clock().instant(), Duration.ofMinutes(leaseMinutes != null ? leaseMinutes
                        : context.settings().leaseMinutes())));
    }

    /**
     * Ends the claim of a Run on the review, whatever the verdict; the attempts of the next Stage start anew.
     *
     * @param run            the Run that submits; another one than holds the review is refused, {@code null} for none
     * @param reportRevision the Review Report's revision its caller read
     * @param reopenTo       {@code draft} or {@code open} for this call in place of the Report's {@code reopen-to},
     *                       or null
     */
    Map<String, Object> submitReview(String ref, String run, String reportRef, long reportRevision, String reopenTo) {
        var t = context.task(ref);
        if (t.state() != TaskState.IN_REVIEW) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + ", not in-review."));
        }
        refusePendingCheck(t);
        if (t.reviewClaimed()) {
            TaskListContext.leaseOf(t).checkRelease("The review of " + t.handle(), t.fm(), run);
        }
        var report = context.documents().find(reportRef).orElseThrow(() -> new ToolException(
                Problem.notFound("No Review Report " + reportRef + ".")));
        if (!"review-report".equals(report.type())) {
            throw new ToolException(Problem.rejected(report.handle() + " is a " + report.type()
                    + ", not a review-report."));
        }
        if (!report.refersTo("reviews", t.id(), t.handle().toString())) {
            throw new ToolException(Problem.rejected(report.handle() + " has no 'reviews' reference to "
                    + t.handle() + "."));
        }
        checkSubmitted(report);
        Revisions.require(Handle.parse(report.handle()).orElseThrow(), report.revision(), reportRevision);
        checkPin(t, report);
        String verdict = String.valueOf(report.verdict());
        boolean byHuman = String.valueOf(report.author()).startsWith("human:");
        var entries = context.entries();
        String review = context.review(t, context.byIdOrHandle(entries), new PlannedOrder(entries));
        String reportId = report.id();
        if ("approved".equals(verdict)) {
            if (reopenTo != null) {
                throw new ToolException(Problem.rejected("--reopen-to goes with changes requested; " + report.handle()
                        + " is approved, and only changes-requested sends a Task back."));
            }
            boolean bothNeeded = review.equals("agent+human");
            if (!byHuman && (bothNeeded || review.equals("human"))) {
                if (!bothNeeded) {
                    throw new ToolException(Problem.rejected(t.handle() + " needs a human's review; "
                            + report.handle() + " is by " + report.author() + "."));
                }
                return change(t, t.revision(), Operations.REVIEW_SUBMIT, TaskHistory.APPROVED_BY_AGENT_IN
                        + report.handle() + "; waiting for the human", f -> {
                    f.put("agent-approval", reportId);
                    endReview(t, f);
                });
            }
            if (bothNeeded && t.string("agent-approval").isEmpty()) {
                throw new ToolException(Problem.rejected(t.handle() + " is reviewed by an Agent, then by the human; "
                        + "no Agent has approved it yet."));
            }
            return change(t, t.revision(), Operations.REVIEW_SUBMIT, TaskHistory.APPROVED_IN + report.handle(),
                    f -> {
                        TaskStatus.move(f, TaskStatus::accept);
                        endReview(t, f);
                    });
        }
        if (!"changes-requested".equals(verdict)) {
            throw new ToolException(Problem.rejected(report.handle() + " has the verdict '" + verdict
                    + "', not approved or changes-requested."));
        }
        long rework = t.counter("rework") + 1;
        // reopen-to: draft sends the Task back to be detailed again (Drafts and Consult Levels item 6), as a
        // Preflight with always: true does.
        boolean toDraft = "draft".equals(reopenTo != null ? reopenTo : report.reopenTo())
                || Preflight.always(context.tasks().read(t.id()).document().frontmatter());
        String history = TaskHistory.CHANGES_REQUESTED_IN + report.handle() + (toDraft ? "; back to draft" : "");
        return change(t, t.revision(), Operations.REVIEW_SUBMIT, history, f -> {
            reopen(f, toDraft, rework, "review", Entry.ordered("name", "review", "id", reportId, "min-status",
                    "draft"), "Changes were requested " + rework + " times; decide how to go on.");
            f.remove("agent-approval");
            endReview(t, f);
        });
    }

    /** A review that ended with a verdict: its Run, if it had one, is over, and its failed Runs count no longer. */
    private static void endReview(Entry t, Map<String, Object> fm) {
        TaskListContext.leaseOf(t).end(fm);
        fm.put("attempts", 0L);
    }

    /**
     * The human's {@code quality-check} (Preflight and Quality check item 7, Stages and Dialogues in the one value
     * item 4), for a Task with a Quality-check block: on {@code open} after a successful Execute with nothing since it
     * makes the Quality check due; on {@code in-review} and {@code done} it keeps the status and stores the Stage, so
     * dependants do not wait again, and {@code start} keeps the status in {@code check-return}. An Agent is refused.
     */
    Map<String, Object> requestQualityCheck(String ref, long revision, String reason, boolean asAgent) {
        if (asAgent) {
            throw new ToolException(Problem.rejected("Only a human asks for a Quality check (quality-check)."));
        }
        var t = context.task(ref);
        Revisions.require(t.handle(), t.revision(), revision);
        if (!QualityCheck.has(t.index().type(), t.fm())) {
            throw new ToolException(Problem.rejected(t.handle() + " has no Quality check; give it a quality-check "
                    + "block first."));
        }
        refusePendingCheck(t);
        if (t.reviewClaimed()) {
            throw new ToolException(Problem.rejected(t.string("run").orElseThrow() + " holds the review of "
                    + t.handle() + "; let it end first."));
        }
        if (t.state() == TaskState.OPEN) {
            if (t.taskStatus().isQualityCheck()) {
                throw new ToolException(Problem.rejected(t.handle() + "'s Quality check is already due."));
            }
            if (!TaskHistory.lastChangeFinished(context.tasks().read(t.id()).document().body())) {
                throw new ToolException(Problem.rejected(t.handle() + " is open for Execute; quality-check takes an "
                        + "open Task only after its last Execute finished, with no rework or Failed Run since."));
            }
        } else if (t.state() != TaskState.IN_REVIEW && t.state() != TaskState.DONE) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + "; quality-check takes an "
                    + "open Task after Execute, or one in review or done."));
        }
        String history = "quality check requested" + (reason == null ? "" : ": " + reason);
        return change(t, revision, Operations.QUALITY_CHECK, history,
                fm -> TaskStatus.move(fm, TaskStatus::requestQualityCheck));
    }

    /** A Quality check a human asked for on an {@code in-review} or {@code done} Task comes first. */
    static void refusePendingCheck(Entry t) {
        if (t.pendingManualCheck()) {
            throw new ToolException(Problem.rejected("A Quality check is pending on " + t.handle() + " (" + t.status()
                    + " · quality-check); let it run first."));
        }
    }

    /**
     * {@code approve}: confirms a Task awaiting approval after its Preflight, or releases a draft without
     * a Preflight; either goes to {@code open} for Execute (Drafts and Consult Levels item 2, The
     * Preflight in P3 item 3). A draft with a Preflight passes it first (Enforcing Preflight and ticket waits in
     * at-task item 3). An Agent only confirms a Task awaiting approval, and only without the human by the mode that
     * applies now, as a formality (Interaction Modes in the Tools item 6).
     */
    Map<String, Object> approve(String ref, long revision, boolean asAgent) {
        var t = context.task(ref);
        if (asAgent && (t.state() != TaskState.AWAITING_APPROVAL || context.withHuman(t))) {
            throw new ToolException(Problem.rejected("Only a human approves " + t.handle() + "; an Agent approves only "
                    + "a Task awaiting-approval whose Interaction Mode is without the human."));
        }
        Revisions.require(t.handle(), t.revision(), revision);
        if (t.state() != TaskState.AWAITING_APPROVAL && t.state() != TaskState.DRAFT) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + "; approve releases a draft "
                    + "or confirms a Task awaiting approval."));
        }
        if (t.state() == TaskState.DRAFT && t.hasPreflight()) {
            throw new ToolException(Problem.rejected(t.handle() + " is a draft with a Preflight; approve releases "
                    + "no such draft, its Preflight Run does."));
        }
        return change(t, revision, Operations.APPROVE, "approved", fm -> TaskStatus.move(fm, TaskStatus::approve));
    }

    /**
     * Only a Review Report in review or approved carries a verdict (Refusing an unsubmitted Review Report); at-task
     * never changes it. The hint for a draft names at-review submit: only it checks the report's reviews Pin before it
     * submits, so a stale report is not frozen first (Pinning what a ref was read at, Detailing the review submit Pin
     * check); at-doc submit would skip that check.
     */
    private void checkSubmitted(Documents.Item report) {
        String status = String.valueOf(report.status());
        if ("review".equals(status) || "approved".equals(status)) {
            return;
        }
        String detail = switch (status) {
            case "draft" -> report.handle() + " is a draft; submit it first: at-review submit " + report.handle()
                    + " --revision " + report.revision();
            case "superseded" -> report.handle() + " is superseded; its verdict has been replaced, link its "
                    + "successor instead.";
            default -> report.handle() + " is " + status + ", not review or approved.";
        };
        throw new ToolException(Problem.rejected(detail));
    }

    /**
     * The report's {@code reviews} Pin must be the Task's revision: a verdict decides only the state its reviewer
     * read (Pinning what a ref was read at). No Pin is rejected (exit 5); another revision is a conflict (exit 4)
     * listing the History lines since the Pin. Either way the hint to renew it follows the report's status (Renewing
     * a stale review Pin).
     */
    private void checkPin(Entry t, Documents.Item report) {
        var pin = report.refs().stream()
                .filter(r -> "reviews".equals(r.get("rel"))
                        && (t.id().equals(r.get("id")) || t.handle().toString().equals(r.get("id"))))
                .findFirst().flatMap(Pins::pinOf);
        long current = t.revision();
        String renew = renewal(report, current);
        if (pin.isEmpty()) {
            throw new ToolException(Problem.rejected(report.handle() + " has no Pin on its reviews ref to "
                    + t.handle() + "; " + renew).with("revision", report.revision()));
        }
        long pinned = pin.get();
        if (pinned != current) {
            var history = History.since(context.tasks().read(t.id()).document().body(), pinned);
            throw new ToolException(Problem.conflict(report.handle() + " is pinned at " + t.handle() + " revision "
                    + pinned + ", which is now at " + current + "; read what changed, " + renew)
                    .with("pinned", pinned).with("current", current).with("history", history));
        }
    }

    /** How to renew the Pin of a report in its status: only a draft can be revised. */
    private static String renewal(Documents.Item report, long current) {
        String handle = report.handle();
        String pin = "\"revision: " + current + "\"";
        return switch (String.valueOf(report.status())) {
            case "draft" -> "add " + pin + " to its reviews ref, then: at-review revise " + handle + " --revision "
                    + report.revision();
            case "review" -> "send it back to draft with at-review rework " + handle + " --revision "
                    + report.revision() + ", add " + pin + " to its reviews ref, then: at-review revise " + handle;
            default -> "start a successor with at-review supersede " + handle + " --revision " + report.revision()
                    + " and renew the Pin (" + pin + ") there";
        };
    }

    /** A transition: no new description, no test render (the definition is unchanged). */
    private Map<String, Object> change(Entry e, long revision, Operation operation, String history,
            Consumer<Map<String, Object>> edit) {
        return read.detail(context.change(e, revision, operation, history, edit, null, false));
    }
}
