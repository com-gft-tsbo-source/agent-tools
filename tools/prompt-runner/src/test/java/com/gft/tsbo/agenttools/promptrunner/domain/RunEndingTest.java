package com.gft.tsbo.agenttools.promptrunner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult.End;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome.Status;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RunEndingTest {

    private static final String AT = "- 2026-12-25T10:00:00.000000000Z ";
    private static final String STARTED = AT + "r2 human:me run RUN-0002 [open → in-progress] start lifecycle — started\n";

    private static Optional<RunOutcome> recorded(String... lines) {
        return RunEnding.recorded(History.parsed("## History\n\n" + String.join("", lines)), "RUN-0002");
    }

    private static RunResult result(End end, int exit, String error, Integer status) {
        return new RunResult("", Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.ofNullable(error), Optional.ofNullable(status),
                new ProcessResult(exit, "", "", Duration.ofSeconds(1), end));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            [in-progress → in-review] finish lifecycle        | FINISHED |
            [in-progress → open] blocker add lifecycle        | BLOCKED  |
            [in-progress → awaiting-human] consult lifecycle  | CONSULT  |
            [in-progress → open] fail lifecycle               | FAILED   | why
            [in-progress → open] redo lifecycle               | ABORTED  | redo: why
            [in-progress → cancelled] cancel lifecycle        | ABORTED  | cancel: why
            [in-progress → open] expire lifecycle             | ABORTED  | expire: why
            """)
    void theLineThatEndsTheRunDecides(String line, Status status, String reason) {
        assertEquals(Optional.of(new RunOutcome(status, reason)),
                recorded(STARTED, AT + "r3 agent:coder run RUN-0002 " + line + " — why\n"));
    }

    @Test
    void onlyLinesOfThisRunCountAndTheFirstOfThem() {
        assertEquals(Optional.empty(), recorded(
                AT + "r2 human:me run RUN-0001 [in-progress → open] release lifecycle — released\n", STARTED,
                AT + "agent:coder run RUN-0002 log lifecycle — half way\n"));
        assertEquals(Optional.of(RunOutcome.of(Status.FINISHED)), recorded(STARTED,
                AT + "r3 agent:coder run RUN-0002 [in-progress → open] finish lifecycle — finished\n",
                AT + "r4 agent:coder [open → in-progress] start lifecycle — started\n",
                AT + "r5 agent:coder [in-progress → open] blocker add lifecycle — blocker raised: x\n"));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "INTERRUPTED, 143, killed, -,   ABORTED, interrupted",
        "TIMED_OUT,   143, killed, -,   FAILED,  timeout",
        "EXITED,      127, gone,   -,   ABORTED, gone",
        "NOT_STARTED, 127, gone,   -,   ABORTED, gone",
        "EXITED,      1,   broken, -,   FAILED,  broken",
        "EXITED,      1,   refused, 404, ABORTED, refused",
        "EXITED,      1,   refused, 529, ABORTED, refused",
        "EXITED,      1,   refused, 400, FAILED,  refused",
        "EXITED,      1,   refused, 413, FAILED,  refused",
        "EXITED,      0,   -,      -,   FAILED,  'the Agent ended without finish, blocker add or consult'"})
    void withoutSuchALineTheAiCliDecides(End end, int exit, String error, Integer status, Status expected,
            String reason) {
        assertEquals(new RunOutcome(expected, reason), RunEnding.unended(result(end, exit, error, status)));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "INTERRUPTED, 143, ABORTED, interrupted",
        "TIMED_OUT,   143, FAILED,  timeout",
        "NOT_STARTED, 127, ABORTED, no shell",
        "EXITED,      127, FAILED,  exit 127",
        "EXITED,      3,   FAILED,  exit 3",
        "EXITED,      0,   -,       -"})
    void aCommandIsJudgedByItsExit(End end, int exit, Status expected, String reason) {
        assertEquals(Optional.ofNullable(expected).map(s -> new RunOutcome(s, reason)), RunEnding.problemOfCommand(
                new ProcessResult(exit, "", "no shell", Duration.ofSeconds(1), end)));
    }

    @ParameterizedTest
    @CsvSource({"429, true", "402, true", "404, false", "500, false"})
    void theLimitIsTheUsageOrTheCredits(int status, boolean limit) {
        assertEquals(limit, RunEnding.atLimit(result(End.EXITED, 1, "refused", status)));
    }

    @Test
    void anAnswerThatSucceededIsNoLimit() {
        assertEquals(List.of(false, false), List.of(RunEnding.atLimit(result(End.EXITED, 0, null, 429)),
                RunEnding.atLimit(result(End.TIMED_OUT, 143, "killed", 429))));
    }

    private static Optional<RunOutcome> ofReview(String... lines) {
        return RunEnding.recordedOfReview(History.parsed("## History\n\n" + String.join("", lines)), "RUN-0002");
    }

    private static final String REVIEW_CLAIMED = AT + "r5 human:me run RUN-0002 review claim lifecycle — claimed the review\n";

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            [in-review → done] review submit lifecycle — approved in REVIEW-0001             | FINISHED |
            [in-review → open] review submit lifecycle — changes requested in REVIEW-0001    | FINISHED |
            review submit lifecycle — approved by an Agent in REVIEW-0001                    | FINISHED |
            blocker add lifecycle — blocker raised: x                                        | BLOCKED  |
            release lifecycle — released (aborted): asleep       | ABORTED  | release: released (aborted): asleep
            release lifecycle — released (failed): wrong         | FAILED   | release: released (failed): wrong
            expire lifecycle — released (aborted): lease expired | ABORTED  | expire: released (aborted): lease expired
            redo lifecycle — released (aborted): redone          | ABORTED  | redo: released (aborted): redone
            [in-review → cancelled] cancel lifecycle — cancelled | ABORTED  | cancel: cancelled
            """)
    void aReviewEndsWithTheLineThatEndsItsClaim(String line, Status status, String reason) {
        assertEquals(Optional.of(new RunOutcome(status, reason)), ofReview(REVIEW_CLAIMED,
                AT + "agent:reviewer run RUN-0002 log lifecycle — half way\n",
                AT + "r6 agent:reviewer run RUN-0002 " + line + "\n",
                AT + "r7 agent:reviewer run RUN-0002 blocker add lifecycle — blocker raised: later\n"));
    }

    @Test
    void ofAReviewOnlyWhatFollowsItsOwnClaimCounts() {
        assertEquals(Optional.empty(), ofReview(
                AT + "r3 agent:reviewer run RUN-0002 [in-review → open] review submit lifecycle — changes requested\n",
                REVIEW_CLAIMED,
                AT + "r6 agent:reviewer run RUN-0003 [in-review → done] review submit lifecycle — approved\n"));
    }

    @Test
    void aReviewWithoutAVerdictFailsUnlessTheAiCliSaysWhy() {
        assertEquals(new RunOutcome(Status.FAILED, "the Agent ended without review submit or blocker add"),
                RunEnding.unreviewed(result(End.EXITED, 0, null, null)));
        assertEquals(new RunOutcome(Status.FAILED, "timeout"),
                RunEnding.unreviewed(result(End.TIMED_OUT, 143, "killed", null)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "[claimed → resolved] ticket resolve content — resolved | FINISHED",
        "[claimed → out-of-scope] rule-out content — ruled out: no | FINISHED",
        "[claimed → open] release lifecycle — released (failed): no source | FAILED",
        "[claimed → open] release lifecycle — released (aborted): asleep | ABORTED",
        "[claimed → open] expire lifecycle — released (aborted): lease expired | ABORTED"})
    void ofATicketIsWhatFirstLeftClaimed(String line, Status status) {
        var history = History.parsed("""
                ## History

                - 2026-12-25T10:00:00.000000000Z r2 a run RUN-0001 [open → claimed] claim lifecycle — claimed
                - 2026-12-25T10:01:00.000000000Z r3 a run RUN-0001 %s
                - 2026-12-25T10:02:00.000000000Z r5 a run RUN-0002 [claimed → resolved] ticket resolve content — resolved
                """.formatted(line));

        assertEquals(status, RunEnding.recordedOfTicket(history, "RUN-0001").orElseThrow().status());
        assertEquals(Optional.empty(), RunEnding.recordedOfTicket(history.subList(0, 1), "RUN-0001"));
    }
}
