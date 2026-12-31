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
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The loop in Parallel Mode. {@link #next} stands in for the stores: it hands out what is due in order, a Task until its
 * Run starts, and stops as busy while Runs are active. What a Run waits for is always an event of another thread.
 */
class ParallelLoopTest {

    /** What a Run does until it ends. */
    private interface Body {
        RunOutcome run() throws Exception;
    }

    private static final RunOutcome FINISHED = RunOutcome.of(Status.FINISHED);

    private final List<NextItem> due = new ArrayList<>();
    private final Map<String, Body> bodies = new LinkedHashMap<>();
    /** Answers of {@code next} that come before what is due, asked with the active Runs. */
    private Supplier<Optional<NextUp.Outcome>> first = Optional::empty;
    private final List<String> log = Collections.synchronizedList(new ArrayList<>());
    private final List<String> active = new ArrayList<>();
    private int most;
    private int asked;
    private int places = 2;
    private boolean atLimit;
    private LoopLimits limits = LoopLimits.NONE;
    private volatile boolean requested;
    private final Map<String, CountDownLatch> events = new LinkedHashMap<>();

    private synchronized NextUp.Outcome next() {
        asked++;
        var answer = first.get();
        if (answer.isPresent()) {
            return answer.get();
        }
        if (!due.isEmpty()) {
            return new NextUp.HandOut(due.getFirst());
        }
        return new NextUp.Stop(active.isEmpty() ? StopReason.DONE : StopReason.BUSY, Map.of());
    }

    private final RunLoop.Steps steps = new RunLoop.Steps() {
        @Override
        public Held task(String handle, RunStarted listener) {
            return hold(RunSubject.task("T-ID", handle, "execute"), listener);
        }

        @Override
        public Held ticket(String handle, RunStarted listener) {
            return hold(RunSubject.ticket("TICKET-ID", handle), listener);
        }

        @Override
        public String approve(String handle) {
            due.removeFirst();
            happened("approve " + handle);
            return "open";
        }

        @Override
        public boolean holds(String handle, String run) {
            assertEquals("RUN-" + handle, run);
            return !letGo.contains(handle);
        }
    };

    private Held hold(RunSubject subject, RunStarted listener) {
        String handle = subject.handle();
        if (refusals.contains(handle)) {
            happened("refuse " + handle);
            throw new ToolException(Problem.conflict("No " + handle + "."));
        }
        synchronized (this) {
            due.removeIf(item -> item.handle().equals(handle));
            active.add(handle);
            most = Math.max(most, active.size());
        }
        String run = "RUN-" + handle;
        try {
            listener.started(run, subject);
            var outcome = bodies.getOrDefault(handle, () -> FINISHED).run();
            return new Held(run, subject, outcome, "open", "runs/x.md", List.of(),
                    new RunUsage(Duration.ofSeconds(1), Optional.empty(), Optional.empty()), atLimit);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            synchronized (this) {
                active.remove(handle);
            }
        }
    }

    private final List<String> refusals = new ArrayList<>();
    /** The Tasks whose Agent has ended the work on them and is still on. */
    private final Set<String> letGo = ConcurrentHashMap.newKeySet();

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
            happened("request");
        }

        @Override
        public Runnable onRequest(Runnable action) {
            return () -> { };
        }
    };

    private synchronized CountDownLatch event(String name) {
        return events.computeIfAbsent(name, n -> new CountDownLatch(1));
    }

    private void happened(String name) {
        log.add(name);
        event(name).countDown();
    }

    /** Waits until it has happened, which the test is stuck without. */
    private void await(String name) throws InterruptedException {
        assertTrue(event(name).await(20, TimeUnit.SECONDS), name + " never happened: " + log);
    }

    private void task(String handle, Body body) {
        due.add(new NextItem(Kind.TASK, handle, "A title", "agent", "why", Map.of("stage", "execute")));
        bodies.put(handle, body);
    }

    private NextUp.Stop loop() {
        var logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return assertTimeoutPreemptively(Duration.ofSeconds(60), () -> new RunLoop(this::next, steps,
                new RunLoop.Scope(RunLoop.Bounds.of(2, 2), limits, Optional.empty(), places), (event, data) ->
                        happened(event + " " + (data.get("task") == null ? data.get("ticket") : data.get("task"))),
                interruption, Clock.systemUTC(), logger).run());
    }

    /** Each ended Run as {@code <subject> <outcome>}. */
    private static List<String> runs(Object runs) {
        return ((List<?>) runs).stream().map(r -> (Map<?, ?>) r)
                .map(r -> (r.get("task") == null ? r.get("ticket") : r.get("task")) + " " + r.get("outcome")).toList();
    }

    private void assertStops(NextUp.Stop stop, StopReason reason, String cause, String... runs) {
        assertEquals(List.of(reason, cause), List.of(stop.reason(), stop.data().get("cause")), log.toString());
        assertEquals(List.of(runs), runs(stop.data().get("runs")));
        assertEquals(runs.length, ((Map<?, ?>) stop.data().get("totals")).get("runs"));
    }

    @Test
    void runsAsManyAtOnceAsGrantedAndNeverMore() {
        places = 3;
        var together = new CyclicBarrier(3);
        for (int i = 1; i <= 9; i++) {
            task("T-000" + i, () -> {
                together.await(20, TimeUnit.SECONDS);
                return FINISHED;
            });
        }

        var stop = loop();

        assertEquals(StopReason.DONE, stop.reason());
        assertEquals(9, runs(stop.data().get("runs")).size());
        assertEquals(3, most);
    }

    @Test
    void fillsAFreePlaceWhileTheOtherRunGoesOn() {
        task("T-0001", () -> {
            await("run-started T-0003");
            return FINISHED;
        });
        task("T-0002", () -> FINISHED);
        task("T-0003", () -> {
            await("run-ended T-0001");
            return FINISHED;
        });

        assertStops(loop(), StopReason.DONE, "next", "T-0002 finished", "T-0001 finished", "T-0003 finished");
        assertEquals(2, most);
    }

    /** One place is the loop without Parallel Mode: the events of a Run stand together. */
    @Test
    void onePlaceHoldsOneRunAfterTheOther() {
        places = 1;
        task("T-0001", () -> FINISHED);
        task("T-0002", () -> FINISHED);

        loop();

        assertEquals(List.of("run-started T-0001", "run-ended T-0001", "run-started T-0002", "run-ended T-0002"), log);
    }

    @Test
    void aTicketRunsOnceNoTaskIsRunningAndNothingBesideIt() {
        places = 3;
        task("T-0001", () -> {
            await("ticket shown");
            return FINISHED;
        });
        due.add(new NextItem(Kind.TICKET, "TICKET-0001", "A title", "agent", "why"));
        var askedBefore = new int[1];
        bodies.put("TICKET-0001", () -> {
            askedBefore[0] = asked;
            return FINISHED;
        });
        first = () -> {
            if (!due.isEmpty() && due.getFirst().kind() == Kind.TICKET && !active.isEmpty()) {
                event("ticket shown").countDown();
            }
            return Optional.empty();
        };

        assertStops(loop(), StopReason.DONE, "next", "T-0001 finished", "TICKET-0001 finished");
        assertEquals(1, most);
        assertEquals(askedBefore[0] + 1, asked, "nothing is asked for beside a ticket");
    }

    @Test
    void anApprovalIsGivenBesideARun() {
        task("T-0001", () -> {
            await("approve T-0002");
            return FINISHED;
        });
        due.add(new NextItem(Kind.TASK, "T-0002", "A title", "agent", "why", Map.of("action", "approve")));

        assertStops(loop(), StopReason.DONE, "next", "T-0001 finished");
    }

    @Test
    void aBlockerLetsTheActiveRunFinishAndStartsNothing() {
        task("T-0001", () -> RunOutcome.of(Status.BLOCKED));
        task("T-0002", () -> {
            await("stop shown");
            return FINISHED;
        });
        task("T-0003", () -> FINISHED);
        first = () -> {
            if (log.contains("run-ended T-0001")) {
                event("stop shown").countDown();
                return Optional.of(new NextUp.Stop(StopReason.WAITING_FOR_HUMAN, Map.of("waiting-for-human",
                        List.of("B1"))));
            }
            return Optional.empty();
        };

        var stop = loop();

        assertStops(stop, StopReason.WAITING_FOR_HUMAN, "next", "T-0001 blocked", "T-0002 finished");
        assertEquals(List.of("B1"), stop.data().get("waiting-for-human"));
        assertFalse(log.contains("run-started T-0003"), log.toString());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void anAbortedRunLetsTheOtherFinishAndKeepsTheReason(boolean limit) {
        atLimit = limit;
        task("T-0001", () -> new RunOutcome(Status.ABORTED, "no such CLI"));
        task("T-0002", () -> {
            await("run-ended T-0001");
            return new RunOutcome(Status.FAILED, "timeout");
        });
        task("T-0003", () -> FINISHED);

        var stop = loop();

        assertStops(stop, limit ? StopReason.BUDGET_LIMIT : StopReason.WAITING_FOR_HUMAN, "aborted-run",
                "T-0001 aborted", "T-0002 failed");
        assertEquals("RUN-T-0001 (T-0001 execute) was aborted: no such CLI", stop.data().get("detail"));
    }

    /** The Stop Summary would otherwise not say what is blocked and why. */
    @Test
    void aBlockerRaisedBesideAnAbortedRunIsReportedToo() {
        task("T-0001", () -> new RunOutcome(Status.ABORTED, "no such CLI"));
        task("T-0002", () -> {
            await("run-ended T-0001");
            return RunOutcome.of(Status.BLOCKED);
        });
        first = () -> log.contains("run-ended T-0002") ? Optional.of(new NextUp.Stop(StopReason.WAITING_FOR_HUMAN,
                Map.of("waiting-for-human", List.of("B1")))) : Optional.empty();

        var stop = loop();

        assertStops(stop, StopReason.WAITING_FOR_HUMAN, "aborted-run", "T-0001 aborted", "T-0002 blocked");
        assertEquals(List.of("B1"), stop.data().get("waiting-for-human"));
    }

    @Test
    void activeRunsCountForTheNumberOfRuns() {
        places = 3;
        limits = LoopLimits.of(Map.of("max-runs", 2), key -> key);
        task("T-0001", () -> {
            await("asked a third time");
            return FINISHED;
        });
        task("T-0002", () -> {
            await("run-ended T-0001");
            return FINISHED;
        });
        task("T-0003", () -> FINISHED);
        first = () -> {
            if (asked == 3) {
                event("asked a third time").countDown();
            }
            return Optional.empty();
        };

        var stop = loop();

        assertStops(stop, StopReason.ITERATION_LIMIT, "max-runs", "T-0001 finished", "T-0002 finished");
        assertEquals("The limit max-runs 2 is reached; T-0003 execute was not started.", stop.data().get("detail"));
    }

    @Test
    void aLimitReachedBesideARunDoesNotHideThatNothingIsLeft() {
        limits = LoopLimits.of(Map.of("max-runs", 2), key -> key);
        task("T-0001", () -> FINISHED);
        task("T-0002", () -> {
            await("run-ended T-0001");
            return FINISHED;
        });

        assertStops(loop(), StopReason.DONE, "next", "T-0001 finished", "T-0002 finished");
    }

    @Test
    void anInterruptionEndsAllActiveRunsAndComesBeforeTheirReason() {
        var together = new CyclicBarrier(2, () -> requested = true);
        Body body = () -> {
            together.await(20, TimeUnit.SECONDS);
            return new RunOutcome(Status.ABORTED, "interrupted");
        };
        task("T-0001", body);
        task("T-0002", body);
        task("T-0003", () -> FINISHED);

        var stop = loop();

        assertEquals(List.of(StopReason.INTERRUPTED, "interrupted"), List.of(stop.reason(), stop.data().get("cause")));
        assertEquals(List.of("T-0001 aborted", "T-0002 aborted"),
                runs(stop.data().get("runs")).stream().sorted().toList());
    }

    @Test
    void anInterruptionWhileTheLastRunFinishesComesBeforeTheFirstStop() {
        task("T-0001", () -> new RunOutcome(Status.ABORTED, "no such CLI"));
        task("T-0002", () -> {
            await("run-ended T-0001");
            requested = true;
            return new RunOutcome(Status.ABORTED, "interrupted");
        });

        assertStops(loop(), StopReason.INTERRUPTED, "interrupted", "T-0001 aborted", "T-0002 aborted");
    }

    @Test
    void anErrorOfNextLetsTheActiveRunFinishAndIsReportedWithIt() {
        task("T-0001", () -> {
            await("error");
            return FINISHED;
        });
        first = () -> {
            if (active.isEmpty()) {
                return Optional.empty();
            }
            event("error").countDown();
            throw new ToolException(Problem.rejected("legacy pin"));
        };

        var problem = assertThrows(ToolException.class, this::loop).problem();

        assertEquals(List.of(ExitCode.REJECTED, "legacy pin"), List.of(problem.exit(), problem.detail()));
        assertEquals(List.of("T-0001 finished"), runs(problem.extensions().get("runs")));
    }

    /** Nothing would end the Agents after it: they are asked to end, and the loop waits for them. */
    @Test
    void anErrorOfTheJvmEndsTheActiveRunsAndIsReportedWithThem() {
        places = 3;
        for (var task : List.of("T-0001", "T-0002")) {
            task(task, () -> {
                boolean asked = event("request").await(3, TimeUnit.SECONDS);
                return new RunOutcome(Status.ABORTED, asked ? "interrupted" : "never asked to end");
            });
        }
        first = () -> {
            if (active.size() < 2) {
                return Optional.empty();
            }
            throw new StackOverflowError("deep");
        };

        var problem = assertThrows(ToolException.class, this::loop).problem();

        assertEquals(List.of(ExitCode.INTERNAL, "StackOverflowError: deep"), List.of(problem.exit(), problem.detail()));
        assertEquals(List.of("T-0001 aborted", "T-0002 aborted"),
                runs(problem.extensions().get("runs")).stream().sorted().toList());
        assertEquals(List.of("interrupted", "interrupted"), ((List<?>) problem.extensions().get("runs")).stream()
                .map(r -> ((Map<?, ?>) r).get("reason")).toList());
        assertEquals(2, ((Map<?, ?>) problem.extensions().get("totals")).get("runs"));
    }

    @Test
    void aStepRefusedAgainStopsOnceTheActiveRunHasEnded() {
        task("T-0001", () -> {
            await("refuse T-0002");
            return FINISHED;
        });
        task("T-0002", () -> FINISHED);
        refusals.add("T-0002");
        task("T-0003", () -> FINISHED);

        var stop = loop();

        assertStops(stop, StopReason.WAITING_FOR_HUMAN, "refused", "T-0001 finished");
        assertEquals("T-0002 execute was refused again: No T-0002.", stop.data().get("detail"));
    }

    /** An Error on a Run's own thread too, or the loop would wait for it forever. */
    @Test
    void aFailureOfTheRunnerWithinARunIsAnAbortedRun() {
        task("T-0001", () -> {
            throw new StackOverflowError("deep");
        });
        task("T-0002", () -> {
            await("run-ended T-0001");
            return FINISHED;
        });

        var stop = loop();

        assertStops(stop, StopReason.WAITING_FOR_HUMAN, "aborted-run", "T-0001 aborted", "T-0002 finished");
        assertTrue(stop.data().get("detail").toString().endsWith("the prompt-runner failed: StackOverflowError: deep"),
                stop.toString());
    }

    /** What T-0002 may write could be what the Agent of T-0001 still writes, which the stores no longer reckon with. */
    @Test
    void nothingStartsBesideAnAgentThatIsStillOnAfterItsFinish() {
        places = 3;
        task("T-0001", () -> {
            await("shown beside");
            return FINISHED;
        });
        task("T-0002", () -> {
            assertTrue(log.contains("run-ended T-0001"), log.toString());
            return FINISHED;
        });
        letGo.add("T-0001");
        first = () -> {
            if (!active.isEmpty()) {
                event("shown beside").countDown();
            }
            return Optional.empty();
        };

        assertStops(loop(), StopReason.DONE, "next", "T-0001 finished", "T-0002 finished");
        assertEquals(1, most);
    }

    /** As its own review, or once its Lease ran out while the machine was suspended. */
    @Test
    void aTaskHandedOutAgainWhileItsRunIsActiveIsNotRunTwice() {
        task("T-0001", () -> {
            await("shown again");
            return FINISHED;
        });
        var item = due.getFirst();
        first = () -> {
            if (active.isEmpty()) {
                return Optional.empty();
            }
            event("shown again").countDown();
            return Optional.of(new NextUp.HandOut(item));
        };

        assertStops(loop(), StopReason.DONE, "next", "T-0001 finished");
        assertEquals(1, most);
    }
}
