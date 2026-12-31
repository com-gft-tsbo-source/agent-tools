package com.gft.tsbo.agenttools.promptrunner.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.promptrunner.domain.LoopLimits;
import com.gft.tsbo.agenttools.promptrunner.domain.NextItem;
import com.gft.tsbo.agenttools.promptrunner.domain.NextItem.Kind;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome.Status;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.domain.RunUsage;
import com.gft.tsbo.agenttools.promptrunner.domain.TokenUsage;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/** The loop over scripted answers of {@code next}; a scripted answer that runs out is the last one again. */
class RunLoopTest {

    private static final RunUsage USAGE = new RunUsage(Duration.ofSeconds(2),
            Optional.of(new TokenUsage(1, 2, 3, 4)), Optional.of(new BigDecimal("0.1")));

    private final List<Supplier<NextUp.Outcome>> answers = new ArrayList<>();
    private final List<String> calls = new ArrayList<>();
    private final List<String> events = new ArrayList<>();
    private final List<Map<String, Object>> data = new ArrayList<>();
    private RunOutcome outcome = RunOutcome.of(Status.FINISHED);
    private RunUsage usage = USAGE;
    private LoopLimits limits = LoopLimits.NONE;
    private Optional<String> group = Optional.empty();
    private RuntimeException refusal;
    private RuntimeException crash;
    private boolean atLimit;
    private boolean requested;
    private boolean interruptedInRun;
    /** The call that is refused since the runner is asked to end; 0 for none. */
    private int interruptedInRefusal;
    private Instant now = Instant.parse("2026-12-31T00:00:00Z");

    private final RunLoop.Steps steps = new RunLoop.Steps() {
        @Override
        public Held task(String handle, RunStarted listener) {
            return run(RunSubject.task("T-ID", handle, "execute"), listener);
        }

        @Override
        public Held ticket(String handle, RunStarted listener) {
            return run(RunSubject.ticket("TICKET-ID", handle), listener);
        }

        @Override
        public String approve(String handle) {
            calls.add("approve " + handle);
            refuse();
            return "open";
        }

        @Override
        public boolean holds(String handle, String run) {
            throw new AssertionError("Only one Run is active at a time.");
        }
    };

    private void refuse() {
        if (refusal != null) {
            requested |= calls.size() == interruptedInRefusal;
            throw refusal;
        }
    }

    private Held run(RunSubject subject, RunStarted listener) {
        calls.add("run " + subject.handle());
        refuse();
        String run = "RUN-000" + calls.size();
        listener.started(run, subject);
        now = now.plusSeconds(3);
        if (crash != null) {
            throw crash;
        }
        requested |= interruptedInRun;
        return new Held(run, subject, outcome, "open", "runs/x.md", List.of(), usage, atLimit);
    }

    private final Interruption interruption = new Interruption() {
        @Override
        public <T> T guard(Supplier<T> work) {
            return work.get();
        }

        @Override
        public boolean requested() {
            return requested;
        }

        @Override
        public void request() {
            requested = true;
        }

        @Override
        public Runnable onRequest(Runnable action) {
            return () -> { };
        }
    };

    private final Clock clock = new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    };

    private void next(Kind kind, String handle, Map<String, String> more) {
        answers.add(() -> new NextUp.HandOut(new NextItem(kind, handle, "A title", "agent", "why", more)));
    }

    private void execute() {
        next(Kind.TASK, "T-0001", Map.of("stage", "execute"));
    }

    private void done() {
        answers.add(() -> new NextUp.Stop(StopReason.DONE, Map.of()));
    }

    private NextUp.Stop loop() {
        return assertTimeoutPreemptively(Duration.ofSeconds(20), () -> new RunLoop(
                () -> (answers.size() > 1 ? answers.removeFirst() : answers.getFirst()).get(), steps,
                new RunLoop.Scope(RunLoop.Bounds.of(2, 2), limits, group, 1), (event, tree) -> {
                    events.add(event);
                    data.add(tree);
                }, interruption, clock, quiet()).run());
    }

    private static Logger quiet() {
        var logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    private NextUp.Stop assertStops(StopReason reason, String cause, String detail) {
        var stop = loop();
        assertEquals(reason, stop.reason(), stop.data().toString());
        assertEquals(List.of(cause, detail), List.of(stop.data().get("cause"), stop.data().get("detail")));
        return stop;
    }

    @Test
    void doesOneStepPerItemAndReportsThemAll() {
        next(Kind.TASK, "T-0001", Map.of("action", "approve"));
        execute();
        next(Kind.TASK, "T-0001", Map.of("action", "review"));
        next(Kind.TICKET, "TICKET-0001", Map.of());
        answers.add(() -> new NextUp.Stop(StopReason.WAITING_FOR_HUMAN, Map.of("waiting-for-human", List.of("x"))));

        var stop = loop();

        assertEquals(List.of("approve T-0001", "run T-0001", "run T-0001", "run TICKET-0001"), calls);
        assertEquals(List.of("approved", "run-started", "run-ended", "run-started", "run-ended", "run-started",
                "run-ended"), events);
        assertEquals(Map.of("task", "T-0001", "title", "A title", "task-status", "open"), data.get(0));
        assertEquals(Map.of("run", "RUN-0002", "task", "T-0001", "stage", "execute", "title", "A title"), data.get(1));
        assertEquals(Map.of("run", "RUN-0004", "ticket", "TICKET-0001", "title", "A title"), data.get(5));
        assertEquals(StopReason.WAITING_FOR_HUMAN, stop.reason());
        assertEquals("next", stop.data().get("cause"));
        assertEquals(List.of("x"), stop.data().get("waiting-for-human"));
        assertEquals(List.of(data.get(2), data.get(4), data.get(6)), stop.data().get("runs"));
        assertEquals(List.of("finished", 2000L, 0.1, "A title"), List.of(data.get(2).get("outcome"),
                data.get(2).get("duration-ms"), data.get(2).get("cost-usd"), data.get(2).get("title")));
        assertEquals(Map.of("runs", 3, "duration-ms", 9000L, "tokens", Map.of("input", 3L, "output", 6L, "cache-read",
                9L, "cache-write", 12L), "cost-usd", 0.3, "runs-without-cost", 0), stop.data().get("totals"));
    }

    @Test
    void aRunThatReportsNoCostCountsAsNothing() {
        usage = new RunUsage(Duration.ofSeconds(2), Optional.empty(), Optional.empty());
        execute();
        done();

        var stop = loop();

        assertFalse(data.get(1).containsKey("cost-usd") || data.get(1).containsKey("tokens"), data.toString());
        assertEquals(List.of(0.0, 1), List.of(total(stop, "cost-usd"), total(stop, "runs-without-cost")));
    }

    private static Object total(NextUp.Stop stop, String key) {
        return ((Map<?, ?>) stop.data().get("totals")).get(key);
    }

    private static LoopLimits limits(Map<String, ?> given) {
        return LoopLimits.of(given, key -> key);
    }

    @Test
    void stopsBeforeTheRunAboveTheNumberOfRuns() {
        limits = limits(Map.of("max-runs", 2));
        outcome = new RunOutcome(Status.FAILED, "timeout");
        execute();

        assertStops(StopReason.ITERATION_LIMIT, "max-runs",
                "The limit max-runs 2 is reached; T-0001 execute was not started.");
        assertEquals(2, calls.size());
    }

    /** Each Run takes 3 s, so the second one begins below the limit and is held to its end. */
    @Test
    void stopsBeforeTheRunAfterTheTimeIsUp() {
        limits = limits(Map.of("max-duration", "4s"));
        execute();

        assertStops(StopReason.BUDGET_LIMIT, "max-duration",
                "The limit max-duration 4s is reached; T-0001 execute was not started.");
        assertEquals(List.of("run-started", "run-ended", "run-started", "run-ended"), events);
        assertEquals("finished", data.getLast().get("outcome"));
    }

    @Test
    void stopsBeforeTheRunOnceTheCostIsReachedExactly() {
        limits = limits(Map.of("max-cost-usd", 0.3));
        execute();

        assertStops(StopReason.BUDGET_LIMIT, "max-cost-usd",
                "The limit max-cost-usd 0.3 is reached; T-0001 execute was not started.");
        assertEquals(3, calls.size());
    }

    @Test
    void aRunWithoutACostDoesNotReachTheCostButIsCounted() {
        limits = limits(Map.of("max-cost-usd", 0.1));
        usage = new RunUsage(Duration.ofSeconds(2), Optional.empty(), Optional.empty());
        execute();
        answers.add(() -> {
            usage = USAGE;
            return new NextUp.HandOut(new NextItem(Kind.TASK, "T-0002", "A title", "agent", "why"));
        });
        execute();

        var stop = loop();

        assertEquals("max-cost-usd", stop.data().get("cause"));
        assertEquals(List.of(2, 0.1, 1), List.of(total(stop, "runs"), total(stop, "cost-usd"),
                total(stop, "runs-without-cost")));
    }

    @Test
    void theFirstOfSeveralLimitsReachedGivesTheReason() {
        limits = limits(Map.of("max-runs", 1, "max-duration", 1, "max-cost-usd", 0.01));
        execute();

        assertEquals(StopReason.ITERATION_LIMIT, loop().reason());
    }

    @Test
    void aLimitReachedByTheLastRunDoesNotHideThatNothingIsLeft() {
        limits = limits(Map.of("max-runs", 1));
        execute();
        done();

        assertStops(StopReason.DONE, "next", "Nothing is left to do.");
    }

    @Test
    void anApprovalIsStillGivenAtALimit() {
        limits = limits(Map.of("max-runs", 1));
        execute();
        next(Kind.TASK, "T-0002", Map.of("action", "approve"));
        next(Kind.TASK, "T-0002", Map.of("action", "review"));

        assertStops(StopReason.ITERATION_LIMIT, "max-runs",
                "The limit max-runs 1 is reached; T-0002 review was not started.");
        assertEquals(List.of("run T-0001", "approve T-0002"), calls);
    }

    @Test
    void namesTheGroupItIsLimitedTo() {
        group = Optional.of("p1");
        done();

        assertStops(StopReason.DONE, "next", "Nothing is left to do in the Group p1.");
        assertEquals("p1", loop().data().get("group"));
    }

    @Test
    void aGroupToCreateIsTheHumans() {
        next(Kind.GROUP, "p8", Map.of("plan", "PLAN-0001"));

        var stop = loop();

        assertEquals(StopReason.WAITING_FOR_HUMAN, stop.reason());
        assertEquals("group", stop.data().get("cause"));
        assertEquals(List.of(Map.of("kind", "group", "handle", "p8", "title", "A title", "driver", "human", "reason",
                "why", "plan", "PLAN-0001")), stop.data().get("waiting-for-human"));
    }

    @Test
    void goesOnAfterAFailedRunAndOneThatIsBlockedOrConsults() {
        outcome = new RunOutcome(Status.FAILED, "timeout");
        execute();
        execute();
        done();

        assertStops(StopReason.DONE, "next", "Nothing is left to do.");
        assertEquals(2, calls.size());
    }

    @Test
    void anAbortedRunStopsAtOnce() {
        outcome = new RunOutcome(Status.ABORTED, "no such CLI");
        execute();

        assertStops(StopReason.WAITING_FOR_HUMAN, "aborted-run", "RUN-0001 (T-0001 execute) was aborted: no such CLI");
        assertEquals(1, calls.size());
        assertFalse(data.getLast().containsKey("usage-limit"), data.toString());
    }

    @Test
    void theUsageLimitHasItsOwnReason() {
        outcome = new RunOutcome(Status.ABORTED, "limit reached");
        atLimit = true;
        execute();

        assertStops(StopReason.BUDGET_LIMIT, "aborted-run", "RUN-0001 (T-0001 execute) was aborted: limit reached");
        assertEquals(true, data.getLast().get("usage-limit"));
    }

    @Test
    void anInterruptionEndsItWithTheRunReported() {
        outcome = new RunOutcome(Status.ABORTED, "interrupted");
        interruptedInRun = true;
        execute();

        var stop = loop();

        assertEquals(ExitCode.INTERRUPTED, stop.reason().exit());
        assertEquals("interrupted", stop.data().get("cause"));
        assertEquals(1, ((List<?>) stop.data().get("runs")).size());
    }

    @Test
    void anInterruptionWhileNextIsAskedStartsNothing() {
        answers.add(() -> {
            requested = true;
            return new NextUp.HandOut(new NextItem(Kind.TASK, "T-0001", "A title", "agent", "why"));
        });

        assertStops(StopReason.INTERRUPTED, "interrupted", "The loop was interrupted.");
        assertEquals(List.of(), calls);
    }

    @Test
    void anInterruptionBeforeItHasBegunAsksForNothing() {
        requested = true;
        answers.add(() -> {
            throw new AssertionError("asked");
        });

        assertStops(StopReason.INTERRUPTED, "interrupted", "The loop was interrupted.");
    }

    /** The Run is refused then, which is no reason to stop of its own, not even the second time. */
    @Test
    void anInterruptionBeforeTheRunIsHeldComesBeforeTheRefusal() {
        refusal = new ToolException(Problem.conflict("T-0001 has revision 3."));
        execute();
        answers.add(() -> new NextUp.HandOut(new NextItem(Kind.TASK, "T-0001", "A title", "agent", "why",
                Map.of("stage", "execute"))));
        interruptedInRefusal = 2;

        assertStops(StopReason.INTERRUPTED, "interrupted", "The loop was interrupted.");
        assertEquals(2, calls.size());
    }

    @Test
    void anInterruptionAfterAFinishedRunStartsNoOther() {
        interruptedInRun = true;
        execute();

        assertStops(StopReason.INTERRUPTED, "interrupted", "The loop was interrupted.");
        assertEquals(1, calls.size());
    }

    @Test
    void aStepRefusedOnceIsAskedAgain() {
        refusal = new ToolException(Problem.conflict("T-0001 has revision 3."));
        execute();
        answers.add(() -> {
            refusal = null;
            return new NextUp.HandOut(new NextItem(Kind.TASK, "T-0001", "A title", "agent", "why",
                    Map.of("stage", "execute")));
        });
        done();

        assertStops(StopReason.DONE, "next", "Nothing is left to do.");
        assertEquals(List.of("run-started", "run-ended"), events);
    }

    @Test
    void aStepRefusedAgainStops() {
        refusal = new ToolException(Problem.rejected("The Prompt does not render."));
        next(Kind.TASK, "T-0001", Map.of("action", "review"));

        var stop = assertStops(StopReason.WAITING_FOR_HUMAN, "refused",
                "T-0001 review was refused again: The Prompt does not render.");
        assertEquals(2, calls.size());
        assertEquals("T-0001", stop.data().get("task"));
    }

    @Test
    void twoStepsRefusedInTurnStopToo() {
        refusal = new ToolException(Problem.rejected("No."));
        execute();
        next(Kind.TASK, "T-0002", Map.of("action", "approve"));
        execute();

        assertStops(StopReason.WAITING_FOR_HUMAN, "refused", "T-0001 execute was refused again: No.");
    }

    @Test
    void aFailureOfTheRunnerWithinARunIsAnAbortedRun() {
        crash = new ToolException(Problem.conflict("The record cannot be written."));
        execute();

        assertStops(StopReason.WAITING_FOR_HUMAN, "aborted-run", "RUN-0001 (T-0001 execute) was aborted: the "
                + "prompt-runner failed: The record cannot be written.");
        assertEquals(List.of("run-started", "run-ended"), events);
        assertEquals("aborted", data.get(1).get("outcome"));
    }

    @Test
    void aTicketWhoseRunsFailStopsAfterAsManyAsATaskMayHave() {
        outcome = new RunOutcome(Status.FAILED, "not resolved");
        next(Kind.TICKET, "TICKET-0001", Map.of());

        var stop = assertStops(StopReason.WAITING_FOR_HUMAN, "repeated",
                "TICKET-0001 is next again after 3 times in this loop.");
        assertEquals(3, calls.size());
        assertEquals("TICKET-0001", stop.data().get("ticket"));
        assertFalse(stop.data().containsKey("task"), stop.toString());
    }

    /** A Preflight that is due again each time, which sets the attempts of the failed Execute Runs back to 0. */
    @Test
    void aTaskGoingRoundWithoutABlockerStops() {
        for (int i = 0; i < 100; i++) {
            next(Kind.TASK, "T-0001", Map.of("stage", "preflight"));
            next(Kind.TASK, "T-0001", Map.of("action", "approve"));
            execute();
        }

        assertStops(StopReason.WAITING_FOR_HUMAN, "repeated",
                "T-0001 preflight is next again after 9 times in this loop.");
    }

    @Test
    void anErrorOfNextKeepsItsExitCodeAndReportsTheRuns() {
        execute();
        answers.add(() -> {
            throw new ToolException(Problem.rejected("legacy pin"));
        });

        var problem = assertThrows(ToolException.class, this::loop).problem();

        assertEquals(ExitCode.REJECTED, problem.exit());
        assertEquals(1, ((List<?>) problem.extensions().get("runs")).size());
        assertTrue(problem.extensions().containsKey("totals"));
    }

    /** Without other Runs too it ends as an error with what was done, which the Stop Summary needs. */
    @Test
    void anErrorOfTheJvmKeepsTheRuns() {
        execute();
        answers.add(() -> {
            throw new StackOverflowError("deep");
        });

        var problem = assertThrows(ToolException.class, this::loop).problem();

        assertEquals(List.of(ExitCode.INTERNAL, "StackOverflowError: deep"), List.of(problem.exit(), problem.detail()));
        assertEquals(1, ((List<?>) problem.extensions().get("runs")).size());
        assertTrue(problem.extensions().containsKey("totals"));
    }

    /** {@code next} is asked once more after such a stop, for the Blocker a Run raised. */
    @Test
    void aFaultWhileTheBlockersAreReadKeepsTheStop() {
        outcome = RunOutcome.of(Status.BLOCKED);
        execute();
        for (int i = 0; i < 2; i++) {
            answers.add(() -> {
                refusal = new ToolException(Problem.rejected("No."));
                return new NextUp.HandOut(new NextItem(Kind.TASK, "T-0002", "A title", "agent", "why"));
            });
        }
        answers.add(() -> {
            throw new IllegalStateException("boom");
        });

        var stop = assertStops(StopReason.WAITING_FOR_HUMAN, "refused", "T-0002 was refused again: No.");

        assertEquals(1, ((List<?>) stop.data().get("runs")).size());
        assertEquals(1, total(stop, "runs"));
    }

    @Test
    void aFaultOfTheToolIsAnInternalError() {
        refusal = new IllegalStateException("boom");
        execute();

        var problem = assertThrows(ToolException.class, this::loop).problem();

        assertEquals(ExitCode.INTERNAL, problem.exit());
        assertTrue(problem.detail().contains("boom"), problem.detail());
    }
}
