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
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code loop} (The loop of at-prompt-runner items 1, 2, 4 to 6 and 8): asks {@code next} and does one step, until
 * something stops it. A failed Run lets it go on, since {@code at-task} counts the attempts up to a Blocker; an
 * aborted one, which costs no attempt, stops it. What nothing else counts ends at this loop's own bound (The loop's
 * bound on repeated steps); the limits are looked at only before a Run starts, so they never cut one short. One object
 * holds one call.
 */
public final class RunLoop {

    private static final String WAITING_FOR_HUMAN = "waiting-for-human";
    private static final String ACTION = "action";
    private static final String TITLE = "title";

    /** The steps the loop does; each throws when it is refused. */
    public interface Steps {

        /** Holds a Run of the Task: its current Stage, or its review. */
        Held task(String handle, RunStarted listener);

        Held ticket(String handle, RunStarted listener);

        /** Approves the Task; its status afterwards. */
        String approve(String handle);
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
     * @param group the key of the Group {@code next} is limited to; empty for all
     */
    public record Scope(Bounds bounds, LoopLimits limits, Optional<String> group) {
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

    private final Supplier<NextUp.Outcome> next;
    private final Steps steps;
    private final Scope scope;
    private final Events events;
    private final Interruption interruption;
    private final Clock clock;
    private final Logger logger;

    private final List<Map<String, Object>> runs = new ArrayList<>();
    private final Map<String, Long> done = new HashMap<>();
    /** The steps refused since the last one that was done. */
    private final Set<String> refused = new HashSet<>();
    private RunUsage used = RunUsage.NONE;
    private Instant started;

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
            try {
                var stop = Optional.<NextUp.Stop>empty();
                while (stop.isEmpty()) {
                    stop = step();
                }
                return stop.get();
            } catch (ToolException e) {
                throw new ToolException(accounted(e.problem()), e);
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "Internal error", e);
                throw new ToolException(accounted(Problem.internal(e.getClass().getSimpleName() + ": "
                        + e.getMessage())), e);
            }
        });
    }

    /** One step; the stop, when it is the last. */
    private Optional<NextUp.Stop> step() {
        if (interruption.requested()) {
            return interrupted();
        }
        return switch (next.get()) {
            case NextUp.Stop stop -> stop(stop.reason(), Cause.NEXT, switch (stop.reason()) {
                case DONE -> "Nothing is left to do" + scope.group().map(g -> " in the Group " + g).orElse("") + ".";
                case BUSY -> "What is left is being worked on elsewhere.";
                default -> "Only the human can go on.";
            }, stop.data());
            case NextUp.HandOut(var item) when interruption.requested() -> interrupted();
            case NextUp.HandOut(var item) when item.kind() == Kind.GROUP -> stop(StopReason.WAITING_FOR_HUMAN,
                    Cause.GROUP, "The Group " + item.handle() + " has to be created first.",
                    Map.of(WAITING_FOR_HUMAN, List.of(new NextItem(item.kind(), item.handle(), item.title(),
                            NextItem.HUMAN, item.reason(), item.more()).toTree())));
            case NextUp.HandOut(var item) -> step(item);
        };
    }

    private Optional<NextUp.Stop> step(NextItem item) {
        String name = name(item);
        long times = done.getOrDefault(name, 0L);
        if (times >= (item.kind() == Kind.TICKET ? scope.bounds().ticket() : scope.bounds().task())) {
            return waiting(Cause.REPEATED, name + " is next again after " + times + " times in this loop.");
        }
        boolean approval = "approve".equals(item.more().get(ACTION));
        if (!approval) {
            var reached = scope.limits().reached(runs.size(), took(), used.costUsd().orElse(BigDecimal.ZERO));
            if (reached.isPresent()) {
                var limit = reached.get();
                return stop(limit.reason(), limit.key(), "The limit " + limit.key() + " " + limit.value()
                        + " is reached; " + name + " was not started.", Map.of());
            }
        }
        var begun = new Begun(item);
        try {
            if (approval) {
                approve(item);
                return done(name);
            }
            var run = item.kind() == Kind.TICKET ? steps.ticket(item.handle(), begun)
                    : steps.task(item.handle(), begun);
            used = used.plus(run.usage());
            var data = begun.ended(run.toTree());
            data.putAll(run.usage().toTree());
            ended(data);
            done(name);
            return run.outcome().status() == RunOutcome.Status.ABORTED
                    ? aborted(run.run(), name, run.outcome().reason(), run.atLimit()) : Optional.empty();
        } catch (RuntimeException e) {
            if (begun.data != null) {
                logger.log(Level.WARNING, "The prompt-runner failed in " + begun.data.get("run"), e);
                return failed(begun, name, message(e));
            }
            if (!(e instanceof ToolException)) {
                throw e;
            }
            return refused(name, message(e));
        }
    }

    /** What the step is called, and counted by: {@code TICKET-0001}, {@code T-0001 execute}, {@code T-0001 approve}. */
    private static String name(NextItem item) {
        Object what = item.more().get(item.more().containsKey(ACTION) ? ACTION : "stage");
        return what == null ? item.handle() : item.handle() + " " + what;
    }

    private void approve(NextItem item) {
        String status = steps.approve(item.handle());
        var data = new LinkedHashMap<String, Object>();
        data.put("task", item.handle());
        data.put(TITLE, item.title());
        data.put("task-status", status);
        events.emit("approved", data);
    }

    private Optional<NextUp.Stop> done(String name) {
        refused.clear();
        done.merge(name, 1L, Long::sum);
        return Optional.empty();
    }

    /** The item changed since {@code next} showed it, which asking again tells; or it is refused for good. */
    private Optional<NextUp.Stop> refused(String name, String why) {
        logger.info(() -> name + " was refused: " + why);
        return refused.add(name) ? Optional.empty()
                : waiting(Cause.REFUSED, name + " was refused again: " + why);
    }

    private void ended(Map<String, Object> data) {
        runs.add(data);
        events.emit("run-ended", data);
    }

    /** The prompt-runner itself failed in a Run: there is no record of it, and going on could repeat it forever. */
    private Optional<NextUp.Stop> failed(Begun begun, String name, String why) {
        String reason = "the prompt-runner failed: " + why;
        var tree = new LinkedHashMap<>(begun.data);
        tree.remove(TITLE);
        tree.put("outcome", RunOutcome.Status.ABORTED.key());
        tree.put("reason", reason);
        ended(begun.ended(tree));
        return aborted(String.valueOf(begun.data.get("run")), name, reason, false);
    }

    private Optional<NextUp.Stop> aborted(String run, String name, String reason, boolean atLimit) {
        if (interruption.requested()) {
            return interrupted();
        }
        return stop(atLimit ? StopReason.BUDGET_LIMIT : StopReason.WAITING_FOR_HUMAN, Cause.ABORTED_RUN,
                run + " (" + name + ") was aborted: " + reason, Map.of());
    }

    private Optional<NextUp.Stop> interrupted() {
        return stop(StopReason.INTERRUPTED, Cause.INTERRUPTED, "The loop was interrupted.", Map.of());
    }

    private Optional<NextUp.Stop> waiting(Cause cause, String detail) {
        return stop(StopReason.WAITING_FOR_HUMAN, cause, detail, Map.of());
    }

    private Optional<NextUp.Stop> stop(StopReason reason, Cause cause, String detail, Map<String, Object> reported) {
        return stop(reason, cause.key, detail, reported);
    }

    private Optional<NextUp.Stop> stop(StopReason reason, String cause, String detail, Map<String, Object> reported) {
        var data = new LinkedHashMap<String, Object>();
        data.put("cause", cause);
        data.put("detail", detail);
        scope.group().ifPresent(g -> data.put("group", g));
        data.putAll(reported);
        data.put("runs", runs);
        data.put("totals", totals());
        return Optional.of(new NextUp.Stop(reason, data));
    }

    private Problem accounted(Problem problem) {
        return problem.with("runs", runs).with("totals", totals());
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

    private static String message(RuntimeException e) {
        return e instanceof ToolException t ? t.problem().detail() : e.getClass().getSimpleName() + ": "
                + e.getMessage();
    }

    /** Emits {@code run-started} and remembers that the Run of a step is held. */
    private final class Begun implements RunStarted {

        private final NextItem item;
        private Map<String, Object> data;

        Begun(NextItem item) {
            this.item = item;
        }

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
            events.emit("run-started", tree);
        }

        Map<String, Object> ended(Map<String, Object> tree) {
            var ended = new LinkedHashMap<>(tree);
            ended.put(TITLE, item.title());
            return ended;
        }
    }
}
