package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.promptrunner.domain.LoopLimits;
import com.gft.tsbo.agenttools.promptrunner.domain.NextItem;
import com.gft.tsbo.agenttools.promptrunner.domain.NextItem.Kind;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.domain.RunUsage;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code loop} (The loop of at-prompt-runner items 1, 2, 4 to 6, 8, 10 and 12): asks {@code next} and does one step,
 * until something stops it. A failed Run lets it go on, since {@code at-task} counts the attempts up to a Blocker; an
 * aborted one, which costs no attempt, stops it. What nothing else counts ends at this loop's own bound (The loop's
 * bound on repeated steps); the limits are looked at only before a Run starts, so they never cut one short. One object
 * holds one call.
 *
 * <p>In Parallel Mode the scope has several places, each for one Run on a thread of its own. This object's own state
 * belongs to the thread that called {@link #run}, which asks, approves and takes the ended Runs one by one. It asks
 * again before each start; an answer that starts no Run of a Task counts only once no Run is active. {@code at-task}
 * reckons with a Run until its Agent ends the work on the Task; while such an Agent is still on, no Run starts. After
 * what stops the loop nothing new starts either, and the active Runs finish first; only an interruption ends them, and
 * an {@link Error} on this thread, after which nothing is certain to look after them.
 */
public final class RunLoop {

    private static final String WAITING_FOR_HUMAN = "waiting-for-human";
    private static final String ACTION = "action";
    private static final String TITLE = "title";

    /**
     * The steps the loop does; each throws when it is refused. With several places a Run is held on a thread of its
     * own, beside other Runs and beside {@code next}.
     */
    public interface Steps {

        /** Holds a Run of the Task: its current Stage, or its review. */
        Held task(String handle, RunStarted listener);

        Held ticket(String handle, RunStarted listener);

        /** Approves the Task; its status afterwards. */
        String approve(String handle);

        /** Whether the Task, or its review, is still held by the Run, which its Agent may have ended already. */
        boolean holds(String handle, String run);
    }

    /** Where the events go; the last one, {@code stopped}, is what {@link #run} returns. */
    @FunctionalInterface
    public interface Events {
        void emit(String event, Map<String, Object> data);
    }

    /**
     * How often one call does the same step.
     *
     * @param ticket the Runs of a ticket, whose failed Runs {@code at-roadmap} does not count
     * @param task   how often a Task goes through the same Stage, approval or review: the most {@code at-task} allows
     */
    public record Bounds(long ticket, long task) {

        /** From {@code at-task}'s limits, above which it raises a Blocker. */
        public static Bounds of(long attemptsLimit, long reworkLimit) {
            long attempts = Math.max(0, attemptsLimit) + 1;
            return new Bounds(attempts, attempts * (Math.max(0, reworkLimit) + 1));
        }
    }

    /**
     * What one call of the loop is held to.
     *
     * @param group  the key of the Group {@code next} is limited to; empty for all
     * @param places how many Runs may be active at once; above 1 only in Parallel Mode, where {@code next} answers
     *               with what can run beside the active ones
     */
    public record Scope(Bounds bounds, LoopLimits limits, Optional<String> group, int places) {
    }

    /** Why the loop stopped, the {@code cause} of its last event; a limit is its own cause. */
    private enum Cause {
        NEXT("next"), GROUP("group"), ABORTED_RUN("aborted-run"), REPEATED("repeated"), REFUSED("refused"),
        INTERRUPTED("interrupted");

        private final String key;

        Cause(String key) {
            this.key = key;
        }
    }

    /** What stopped the loop; the Runs are added once none is active. */
    private record Stopping(StopReason reason, String cause, String detail, Map<String, Object> reported) {
    }

    private final Supplier<NextUp.Outcome> next;
    private final Steps steps;
    private final Scope scope;
    private final Events events;
    private final Interruption interruption;
    private final Clock clock;
    private final Logger logger;

    private final List<ActiveRun> active = new ArrayList<>();
    private final BlockingQueue<ActiveRun> ended = new LinkedBlockingQueue<>();
    /** The ended Runs, in the order in which they ended. */
    private final List<Map<String, Object>> runs = new ArrayList<>();
    private final Map<String, Long> done = new HashMap<>();
    /** The steps refused since the last one that was done. */
    private final Set<String> refused = new HashSet<>();
    private RunUsage used = RunUsage.NONE;
    private Instant started;
    private Stopping stopping;
    private ToolException error;

    public RunLoop(Supplier<NextUp.Outcome> next, Steps steps, Scope scope, Events events, Interruption interruption,
            Clock clock, Logger logger) {
        this.next = next;
        this.steps = steps;
        this.scope = scope;
        this.events = events;
        this.interruption = interruption;
        this.clock = clock;
        this.logger = logger;
    }

    /**
     * @return the stop with its data: {@code cause}, {@code detail}, what {@code next} reported, {@code runs} and
     *         {@code totals}
     * @throws ToolException when {@code next} fails or the Tool itself; its problem has {@code runs} and
     *                       {@code totals} too
     */
    public NextUp.Stop run() {
        started = clock.instant();
        return interruption.guard(() -> {
            while (!over() || !active.isEmpty()) {
                try {
                    if (!over()) {
                        fill();
                    }
                    if (!active.isEmpty()) {
                        ended(nextToEnd());
                    }
                } catch (ToolException e) {
                    fail(e);
                } catch (RuntimeException e) {
                    logger.log(Level.SEVERE, "Internal error", e);
                    fail(new ToolException(Problem.internal(message(e)), e));
                } catch (Error e) {
                    broken(e);
                }
            }
            if (error != null) {
                throw new ToolException(error.problem().with("runs", runs).with("totals", totals()), error);
            }
            return stopped();
        });
    }

    /** Whether nothing new starts any more. */
    private boolean over() {
        return stopping != null || error != null;
    }

    private void fail(ToolException e) {
        if (over()) {
            logger.log(Level.WARNING, "A further error while the loop ends", e);
        } else {
            error = e;
        }
    }

    /** Comes before every other end; the active Runs are waited for as after an interruption. */
    private void broken(Error e) {
        if (error == null || !(error.getCause() instanceof Error)) {
            error = new ToolException(Problem.internal(message(e)), e);
        }
        interruption.request();
        logger.log(Level.SEVERE, "Internal error, which ends the active Runs", e);
    }

    /** Asks and starts until every place is taken, nothing more can start now or the loop is over. */
    private void fill() {
        boolean more = true;
        while (more && !over() && active.size() < scope.places() && active.stream().noneMatch(ActiveRun::ofTicket)) {
            if (interruption.requested()) {
                interrupted();
                return;
            }
            more = switch (next.get()) {
                case NextUp.Stop stop -> whenIdle(() -> stop(stop.reason(), Cause.NEXT, switch (stop.reason()) {
                    case DONE -> "Nothing is left to do" + scope.group().map(g -> " in the Group " + g).orElse("")
                            + ".";
                    case BUSY -> "What is left is being worked on elsewhere.";
                    default -> "Only the human can go on.";
                }, stop.data()));
                case NextUp.HandOut(var item) when interruption.requested() -> interrupted();
                case NextUp.HandOut(var item) when item.kind() == Kind.GROUP -> whenIdle(() -> stop(
                        StopReason.WAITING_FOR_HUMAN, Cause.GROUP, "The Group " + item.handle()
                                + " has to be created first.",
                        Map.of(WAITING_FOR_HUMAN, List.of(new NextItem(item.kind(), item.handle(), item.title(),
                                NextItem.HUMAN, item.reason(), item.more()).toTree()))));
                case NextUp.HandOut(var item) -> step(item);
            };
        }
    }

    /** Stops the loop, or, while Runs are active, waits for one to end: its end may change the answer. */
    private boolean whenIdle(Runnable stop) {
        if (active.isEmpty()) {
            stop.run();
        }
        return false;
    }

    /** One step; whether to ask for another one now. */
    private boolean step(NextItem item) {
        String name = name(item);
        // The Task of an active Run comes again when its Agent has ended its work on it, or its Lease ran out.
        if (!active.isEmpty() && (item.kind() == Kind.TICKET
                || active.stream().anyMatch(run -> run.item.handle().equals(item.handle())))) {
            return false;
        }
        long times = done.getOrDefault(name, 0L);
        if (times >= (item.kind() == Kind.TICKET ? scope.bounds().ticket() : scope.bounds().task())) {
            return stop(StopReason.WAITING_FOR_HUMAN, Cause.REPEATED, name + " is next again after " + times
                    + " times in this loop.", subject(item));
        }
        if ("approve".equals(item.more().get(ACTION))) {
            return approve(item, name);
        }
        var reached = scope.limits().reached((long) runs.size() + active.size(), took(),
                used.costUsd().orElse(BigDecimal.ZERO));
        if (reached.isPresent()) {
            var limit = reached.get();
            return whenIdle(() -> stopping = new Stopping(limit.reason(), limit.key(), "The limit " + limit.key() + " "
                    + limit.value() + " is reached; " + name + " was not started.", Map.of()));
        }
        // Looked at after next was asked: a Run that holds its Task now did so then, and next has reckoned with it.
        if (!active.stream().allMatch(run -> steps.holds(run.item.handle(), String.valueOf(run.data.get("run"))))) {
            return false;
        }
        return start(new ActiveRun(item, name));
    }

    /** What the step is called, and counted by: {@code TICKET-0001}, {@code T-0001 execute}, {@code T-0001 approve}. */
    private static String name(NextItem item) {
        Object what = item.more().get(item.more().containsKey(ACTION) ? ACTION : "stage");
        return what == null ? item.handle() : item.handle() + " " + what;
    }

    /** The Task or ticket of the step that stops the loop, which the Stop Summary shows. */
    private static Map<String, Object> subject(NextItem item) {
        return Map.of((item.kind() == Kind.TICKET ? RunSubject.Kind.TICKET : RunSubject.Kind.TASK).field(),
                item.handle());
    }

    private boolean approve(NextItem item, String name) {
        String status;
        try {
            status = steps.approve(item.handle());
        } catch (ToolException e) {
            return refused(item, name, e);
        }
        var data = new LinkedHashMap<String, Object>();
        data.put("task", item.handle());
        data.put(TITLE, item.title());
        data.put("task-status", status);
        events.emit("approved", data);
        done(name);
        return true;
    }

    /** Returns once the Run is held or refused; with a single place, once it has ended. */
    private boolean start(ActiveRun run) {
        active.add(run);
        if (scope.places() == 1) {
            run.hold();
        } else {
            try {
                Thread.ofPlatform().daemon().name(run.name).start(run::hold);
            } catch (Error e) {
                // Without its thread the Run never ends, and the loop would wait for it.
                active.remove(run);
                throw e;
            }
        }
        run.begun.join();
        if (!run.refused()) {
            return true;
        }
        active.remove(run);
        return switch (run.failure) {
            case ToolException e -> refused(run.item, run.name, e);
            case RuntimeException e -> throw e;
            default -> throw new IllegalStateException(message(run.failure), run.failure);
        };
    }

    private void done(String name) {
        refused.clear();
        done.merge(name, 1L, Long::sum);
    }

    /** The item changed since {@code next} showed it, which asking again tells; or it is refused for good. */
    private boolean refused(NextItem item, String name, ToolException e) {
        String why = message(e);
        logger.info(() -> name + " was refused: " + why);
        if (interruption.requested()) {
            return interrupted();
        }
        return refused.add(name) || stop(StopReason.WAITING_FOR_HUMAN, Cause.REFUSED,
                name + " was refused again: " + why, subject(item));
    }

    /** Waits for the next active Run to end. */
    private ActiveRun nextToEnd() {
        boolean wasInterrupted = false;
        try {
            while (true) {
                try {
                    return ended.take();
                } catch (InterruptedException e) {
                    // Only the Runs end this waiting: leaving it would leave their Agents alone.
                    wasInterrupted = true;
                }
            }
        } finally {
            if (wasInterrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void ended(ActiveRun run) {
        active.remove(run);
        var tree = new LinkedHashMap<String, Object>();
        if (run.failure != null) {
            // There is no record of it, and going on could repeat it forever.
            logger.log(Level.WARNING, "The prompt-runner failed in " + run.data.get("run"), run.failure);
            String reason = "the prompt-runner failed: " + message(run.failure);
            tree.putAll(run.data);
            tree.remove(TITLE);
            tree.put("outcome", RunOutcome.Status.ABORTED.key());
            tree.put("reason", reason);
            tree.put(TITLE, run.item.title());
            report(tree);
            aborted(run, reason, false);
        } else {
            var held = run.held;
            used = used.plus(held.usage());
            tree.putAll(held.toTree());
            tree.put(TITLE, run.item.title());
            tree.putAll(held.usage().toTree());
            if (held.atLimit()) {
                tree.put("usage-limit", true);
            }
            report(tree);
            done(run.name);
            if (held.outcome().status() == RunOutcome.Status.ABORTED) {
                aborted(run, held.outcome().reason(), held.atLimit());
            }
        }
        if (interruption.requested()) {
            interrupted();
        }
    }

    private void report(Map<String, Object> tree) {
        runs.add(tree);
        events.emit("run-ended", tree);
    }

    private void aborted(ActiveRun run, String reason, boolean atLimit) {
        stop(atLimit ? StopReason.BUDGET_LIMIT : StopReason.WAITING_FOR_HUMAN, Cause.ABORTED_RUN,
                run.data.get("run") + " (" + run.step() + ") was aborted: " + reason, Map.of());
    }

    /** Comes before every other stop: who ended the loop knows why. */
    private boolean interrupted() {
        stopping = new Stopping(StopReason.INTERRUPTED, Cause.INTERRUPTED.key, "The loop was interrupted.", Map.of());
        return false;
    }

    /** Only the first one counts. */
    private boolean stop(StopReason reason, Cause cause, String detail, Map<String, Object> reported) {
        if (!over()) {
            stopping = new Stopping(reason, cause.key, detail, reported);
        }
        return false;
    }

    private NextUp.Stop stopped() {
        var data = new LinkedHashMap<String, Object>();
        data.put("cause", stopping.cause());
        data.put("detail", stopping.detail());
        scope.group().ifPresent(g -> data.put("group", g));
        data.putAll(stopping.reported());
        data.putAll(blockers());
        data.put("runs", runs);
        data.put("totals", totals());
        return new NextUp.Stop(stopping.reason(), data);
    }

    /**
     * What {@code next} reports of a Blocker that a Run raised when another one, active beside it, or a refused or
     * repeated step stopped the loop: it would otherwise not be told. No failure here takes the stop away.
     */
    private Map<String, Object> blockers() {
        if (!Set.of(Cause.ABORTED_RUN.key, Cause.REPEATED.key, Cause.REFUSED.key).contains(stopping.cause())
                || runs.stream().noneMatch(r -> RunOutcome.Status.BLOCKED.key().equals(r.get("outcome")))) {
            return Map.of();
        }
        try {
            return next.get() instanceof NextUp.Stop stop && stop.reason() == StopReason.WAITING_FOR_HUMAN
                    ? stop.data() : Map.of();
        } catch (RuntimeException | Error e) {
            logger.log(Level.WARNING, "The open Blockers could not be read", e);
            return Map.of();
        }
    }

    /** How long the loop has run, not the sum of its Runs. */
    private Duration took() {
        return Duration.between(started, clock.instant());
    }

    private Map<String, Object> totals() {
        var totals = new LinkedHashMap<String, Object>();
        totals.put("runs", runs.size());
        totals.putAll(new RunUsage(took(), used.tokens(), used.costUsd()).toTree());
        totals.put("runs-without-cost", (int) runs.stream().filter(r -> !r.containsKey("cost-usd")).count());
        return totals;
    }

    private static String message(Throwable e) {
        return e instanceof ToolException t ? t.problem().detail() : e.getClass().getSimpleName() + ": "
                + e.getMessage();
    }

    /**
     * A Run from its start on. {@link #hold} fills it on the Run's thread; the loop reads it once {@link #begun} is
     * complete or the Run is among the {@link RunLoop#ended}.
     */
    private final class ActiveRun implements RunStarted {

        private final NextItem item;
        private final String name;
        /** Complete once the Run is held or refused. */
        private final CompletableFuture<Void> begun = new CompletableFuture<>();
        private Map<String, Object> data;
        private Held held;
        private Throwable failure;

        ActiveRun(NextItem item, String name) {
            this.item = item;
            this.name = name;
        }

        boolean ofTicket() {
            return item.kind() == Kind.TICKET;
        }

        /** Whether no Run was held. */
        boolean refused() {
            return failure != null && data == null;
        }

        /** The step it turned out to be, which is a Preflight when the preconditions changed since the last one. */
        String step() {
            return data.containsKey("stage") ? item.handle() + " " + data.get("stage") : item.handle();
        }

        void hold() {
            try {
                held = ofTicket() ? steps.ticket(item.handle(), this) : steps.task(item.handle(), this);
            } catch (RuntimeException | Error e) {
                // An Error too: the loop would wait for this Run forever.
                failure = e;
            }
            if (!refused()) {
                ended.add(this);
            }
            begun.complete(null);
        }

        /** Told on the Run's thread; the loop waits for {@link #begun} meanwhile, so the events keep their order. */
        @Override
        public void started(String run, RunSubject subject) {
            var tree = new LinkedHashMap<String, Object>();
            tree.put("run", run);
            tree.put(subject.kind().field(), subject.handle());
            if (subject.stage() != null) {
                tree.put("stage", subject.stage());
            }
            tree.put(TITLE, item.title());
            data = tree;
            try {
                events.emit("run-started", tree);
            } finally {
                begun.complete(null);
            }
        }
    }
}
