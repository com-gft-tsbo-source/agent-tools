package com.gft.tsbo.agenttools.promptrunner.domain;

import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome.Status;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * How a Run ended: first by what the Task's History says about it, since only an Agent Command ends a Run well; else by
 * how the AI CLI ended (Recovering from aborted Runs item 2).
 */
public final class RunEnding {

    private static final String RUNNING = "in-progress";
    private static final String CLAIMED = "claimed";
    /** How the History line of a release as {@code failed} begins ({@code Lease.releaseLine}). */
    private static final String RELEASED_AS_FAILED = "released (failed)";
    /** API errors the Prompt causes: a bad or too large request. */
    private static final Set<Integer> OF_THE_PROMPT = Set.of(400, 413);
    /** The credits or the usage limit are used up. */
    private static final Set<Integer> LIMIT = Set.of(402, 429);

    private RunEnding() {
    }

    /** The outcome the History gives the Run; empty while the Task still runs in it. */
    public static Optional<RunOutcome> recorded(List<History.Entry> history, String run) {
        return history.stream().filter(e -> run.equals(e.run()) && RUNNING.equals(e.from())).findFirst()
                .map(e -> switch (String.valueOf(e.operation())) {
                    case "finish" -> RunOutcome.of(Status.FINISHED);
                    case "blocker add" -> RunOutcome.of(Status.BLOCKED);
                    case "consult" -> RunOutcome.of(Status.CONSULT);
                    case "fail" -> new RunOutcome(Status.FAILED, e.text());
                    default -> new RunOutcome(Status.ABORTED, e.operation() + ": " + e.text());
                });
    }

    /**
     * The outcome a Task's History gives a review Run (The loop of at-prompt-runner item 3): by its first line after
     * its claim that ends the claim, since the status may stay {@code in-review}. A verdict is {@code finished},
     * whichever it is. Empty while the Run still holds the review.
     */
    public static Optional<RunOutcome> recordedOfReview(List<History.Entry> history, String run) {
        var own = history.stream().filter(e -> run.equals(e.run())).toList();
        int claim = own.size() - 1;
        while (claim >= 0 && !"review claim".equals(own.get(claim).operation())) {
            claim--;
        }
        return own.stream().skip(claim + 1L).flatMap(e -> endOfReview(e).stream()).findFirst();
    }

    private static Optional<RunOutcome> endOfReview(History.Entry e) {
        return switch (String.valueOf(e.operation())) {
            case "review submit" -> Optional.of(RunOutcome.of(Status.FINISHED));
            case "blocker add" -> Optional.of(RunOutcome.of(Status.BLOCKED));
            case "release", "expire", "recover", "redo", "cancel" -> Optional.of(released(e));
            default -> Optional.empty();
        };
    }

    /** What somebody else made of the Run. */
    private static RunOutcome released(History.Entry e) {
        return new RunOutcome(e.text().startsWith(RELEASED_AS_FAILED) ? Status.FAILED : Status.ABORTED,
                e.operation() + ": " + e.text());
    }

    /**
     * The outcome a ticket's History gives the Run, by its first line leaving {@code claimed}; empty while the Run
     * still holds the ticket.
     */
    public static Optional<RunOutcome> recordedOfTicket(List<History.Entry> history, String run) {
        return history.stream().filter(e -> run.equals(e.run()) && CLAIMED.equals(e.from())).findFirst()
                .map(e -> switch (String.valueOf(e.operation())) {
                    case "ticket resolve", "rule-out" -> RunOutcome.of(Status.FINISHED);
                    default -> released(e);
                });
    }

    /** The outcome of a headless Run that ended with its ticket still claimed, for which the ticket is released. */
    public static RunOutcome unresolved(RunResult result) {
        return problem(result).orElseGet(() -> new RunOutcome(Status.FAILED,
                "the Agent ended without resolving the ticket"));
    }

    /** As {@link #unresolved} for a session with the human, who may resolve the ticket later: never an attempt. */
    public static RunOutcome unresolvedSession(RunResult result) {
        return new RunOutcome(Status.ABORTED, problem(result).map(RunOutcome::reason)
                .orElse("the session ended without resolving the ticket"));
    }

    /** The outcome of a Run no Agent Command ended, for which the Task is released. */
    public static RunOutcome unended(RunResult result) {
        return problem(result).orElseGet(() -> new RunOutcome(Status.FAILED,
                "the Agent ended without finish, blocker add or consult"));
    }

    /** The outcome of a review Run that ended with neither verdict nor Blocker, for which the review is released. */
    public static RunOutcome unreviewed(RunResult result) {
        return problem(result).orElseGet(() -> new RunOutcome(Status.FAILED,
                "the Agent ended without review submit or blocker add"));
    }

    /** What went wrong with the AI CLI itself; empty when it ended well. */
    public static Optional<RunOutcome> problem(RunResult result) {
        return switch (result.process().end()) {
            case INTERRUPTED -> Optional.of(new RunOutcome(Status.ABORTED, "interrupted"));
            case TIMED_OUT -> Optional.of(new RunOutcome(Status.FAILED, "timeout"));
            case EXITED, NOT_STARTED -> result.error().map(error -> new RunOutcome(result.process().notStarted()
                    || result.apiErrorStatus().filter(s -> !OF_THE_PROMPT.contains(s)).isPresent()
                    ? Status.ABORTED : Status.FAILED, error));
        };
    }

    /**
     * What went wrong with the command of a Command Task; empty when it exited 0. Unlike an AI CLI's, its exit 127 is
     * its own: the shell ran and did not find what the command names.
     */
    public static Optional<RunOutcome> problemOfCommand(ProcessResult process) {
        return switch (process.end()) {
            case INTERRUPTED -> Optional.of(new RunOutcome(Status.ABORTED, "interrupted"));
            case TIMED_OUT -> Optional.of(new RunOutcome(Status.FAILED, "timeout"));
            case NOT_STARTED -> Optional.of(new RunOutcome(Status.ABORTED, process.stderr()));
            case EXITED -> process.exitCode() == 0 ? Optional.empty()
                    : Optional.of(new RunOutcome(Status.FAILED, "exit " + process.exitCode()));
        };
    }

    /** Whether the AI CLI stopped at the usage or credit limit, so that no other Run would get further. */
    public static boolean atLimit(RunResult result) {
        return result.process().end() == ProcessResult.End.EXITED && !result.succeeded()
                && result.apiErrorStatus().filter(LIMIT::contains).isPresent();
    }
}
