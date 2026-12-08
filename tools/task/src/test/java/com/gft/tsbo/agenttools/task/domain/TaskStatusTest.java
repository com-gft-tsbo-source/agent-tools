package com.gft.tsbo.agenttools.task.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TaskStatusTest {

    private static final String PREFLIGHT = Preflight.STAGE;
    private static final String EXECUTE = Preflight.EXECUTE;
    private static final String QUALITY_CHECK = QualityCheck.STAGE;

    /** A Task with a prompt, so with the default Preflight unless {@code preflight} is {@code false}. */
    private static Map<String, Object> task(String status, String stage, boolean preflight) {
        var fm = new LinkedHashMap<String, Object>();
        fm.put("type", "task");
        fm.put("status", status);
        if (stage != null) {
            fm.put(TaskStatus.FIELD, stage);
        }
        if (!preflight) {
            fm.put(Preflight.FIELD, Preflight.NONE);
        }
        return fm;
    }

    private static Map<String, Object> task(String status, String stage) {
        return task(status, stage, true);
    }

    private static TaskStatus value(TaskState status, String stage) {
        return new TaskStatus(status, stage);
    }

    @Nested
    class Reading {

        @ParameterizedTest
        @ValueSource(strings = {"", "preflight", "execute"})
        void aDraftIsThePreflightWithOneAndNoStageWithout(String stored) {
            String stage = stored.isEmpty() ? null : stored;
            assertEquals(value(TaskState.DRAFT, PREFLIGHT), TaskStatus.of(task("draft", stage)));
            assertEquals(value(TaskState.DRAFT, null), TaskStatus.of(task("draft", stage, false)));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "preflight", "execute"})
        void openIsExecuteWhateverElseIsStored(String stored) {
            assertEquals(value(TaskState.OPEN, EXECUTE), TaskStatus.of(task("open", stored.isEmpty() ? null : stored)));
        }

        @Test
        void openWithTheQualityCheckStoredIsAPendingQualityCheck() {
            assertEquals(value(TaskState.OPEN, QUALITY_CHECK), TaskStatus.of(task("open", QUALITY_CHECK)));
            assertEquals(value(TaskState.IN_PROGRESS, QUALITY_CHECK), TaskStatus.of(task("in-progress", QUALITY_CHECK)));
            assertNull(TaskStatus.of(task("cancelled", QUALITY_CHECK)).stage());
            assertNull(TaskStatus.of(task("awaiting-approval", QUALITY_CHECK)).stage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"awaiting-approval", "in-review", "done", "cancelled"})
        void theStatusesAfterHaveNoStageWhateverIsStored(String status) {
            for (String stored : new String[] {null, PREFLIGHT, EXECUTE}) {
                assertEquals(value(TaskState.of(status), null), TaskStatus.of(task(status, stored)));
            }
        }

        @Test
        void inProgressTakesTheStoredStageAndExecuteWithoutOne() {
            assertEquals(value(TaskState.IN_PROGRESS, PREFLIGHT), TaskStatus.of(task("in-progress", PREFLIGHT)));
            assertEquals(value(TaskState.IN_PROGRESS, EXECUTE), TaskStatus.of(task("in-progress", EXECUTE)));
            assertEquals(value(TaskState.IN_PROGRESS, EXECUTE), TaskStatus.of(task("in-progress", null)));
        }
    }

    @Nested
    class Moves {

        @Test
        void aNewTaskIsADraftWhenAskedForOrWithAPreflight() {
            assertEquals(value(TaskState.DRAFT, PREFLIGHT), TaskStatus.created(false, true));
            assertEquals(value(TaskState.DRAFT, PREFLIGHT), TaskStatus.created(true, true));
            assertEquals(value(TaskState.DRAFT, null), TaskStatus.created(true, false));
            assertEquals(value(TaskState.OPEN, EXECUTE), TaskStatus.created(false, false));
        }

        @Test
        void aStartClaimsTheStageItsStatusIsTheEntryOf() {
            assertEquals(value(TaskState.IN_PROGRESS, PREFLIGHT), TaskStatus.toDraft(true).start());
            assertEquals(value(TaskState.IN_PROGRESS, EXECUTE), TaskStatus.reopen().start());
            assertEquals(value(TaskState.IN_PROGRESS, QUALITY_CHECK), TaskStatus.qualityCheck().start());
            assertThrows(IllegalStateException.class, () -> TaskStatus.toDraft(false).start());
            assertThrows(IllegalStateException.class, () -> value(TaskState.DONE, null).start());
        }

        @Test
        void backReturnsToTheEntryStatusOfTheStage() {
            assertEquals(value(TaskState.DRAFT, PREFLIGHT), value(TaskState.IN_PROGRESS, PREFLIGHT).back());
            assertEquals(value(TaskState.OPEN, EXECUTE), value(TaskState.IN_PROGRESS, EXECUTE).back());
            assertEquals(TaskStatus.qualityCheck(), value(TaskState.IN_PROGRESS, QUALITY_CHECK).back());
            assertThrows(IllegalStateException.class, () -> TaskStatus.reopen().back());
        }

        @Test
        void approveOpensADraftOrATaskAwaitingApproval() {
            assertEquals(TaskStatus.reopen(), TaskStatus.toDraft(false).approve());
            assertEquals(TaskStatus.reopen(), value(TaskState.AWAITING_APPROVAL, null).approve());
            assertThrows(IllegalStateException.class, () -> TaskStatus.reopen().approve());
        }

        @Test
        void theEndOfAPreflightAwaitsApprovalOrOpens() {
            var running = value(TaskState.IN_PROGRESS, PREFLIGHT);
            assertEquals(value(TaskState.AWAITING_APPROVAL, null), running.endPreflight(true));
            assertEquals(value(TaskState.OPEN, EXECUTE), running.endPreflight(false));
            assertThrows(IllegalStateException.class, () -> value(TaskState.IN_PROGRESS, EXECUTE).endPreflight(false));
        }

        @Test
        void finishEndsAnExecuteRunInADueQualityCheckInReviewOrDone() {
            var running = value(TaskState.IN_PROGRESS, EXECUTE);
            assertEquals(TaskStatus.qualityCheck(), running.finish(true, true));
            assertEquals(value(TaskState.IN_REVIEW, null), running.finish(false, true));
            assertEquals(value(TaskState.DONE, null), running.finish(false, false));
            assertThrows(IllegalStateException.class,
                    () -> value(TaskState.IN_PROGRESS, PREFLIGHT).finish(false, false));
            assertThrows(IllegalStateException.class,
                    () -> value(TaskState.IN_PROGRESS, QUALITY_CHECK).finish(false, false));
        }

        @Test
        void aPassedQualityCheckGoesToReviewOrDone() {
            var running = value(TaskState.IN_PROGRESS, QUALITY_CHECK);
            assertEquals(value(TaskState.IN_REVIEW, null), running.passQualityCheck(true));
            assertEquals(value(TaskState.DONE, null), running.passQualityCheck(false));
            assertThrows(IllegalStateException.class, () -> TaskStatus.qualityCheck().passQualityCheck(false));
        }

        @Test
        void aReviewTakesADoneOrOpenTaskAndAcceptsItAsDone() {
            assertEquals(value(TaskState.IN_REVIEW, null), value(TaskState.DONE, null).review());
            assertEquals(value(TaskState.IN_REVIEW, null), TaskStatus.reopen().review());
            assertEquals(value(TaskState.DONE, null), value(TaskState.IN_REVIEW, null).accept());
            assertThrows(IllegalStateException.class, () -> value(TaskState.DONE, null).accept());
        }

        @Test
        void reopenDoneAndCancelTakeAnyTask() {
            assertEquals(value(TaskState.OPEN, EXECUTE), TaskStatus.reopen());
            assertEquals(value(TaskState.DONE, null), TaskStatus.done());
            assertEquals(value(TaskState.CANCELLED, null), TaskStatus.cancel());
        }
    }

    @Nested
    class Writing {

        @Test
        void aPendingQualityCheckStoresItsStage() {
            var fm = task("in-progress", QUALITY_CHECK);
            TaskStatus.qualityCheck().write(fm);
            assertEquals("open", fm.get("status"));
            assertEquals(QUALITY_CHECK, fm.get(TaskStatus.FIELD));
        }

        @Test
        void onlyInProgressAndAwaitingHumanStoreTheStage() {
            var fm = task("done", EXECUTE);
            value(TaskState.IN_PROGRESS, PREFLIGHT).write(fm);
            assertEquals("in-progress", fm.get("status"));
            assertEquals(PREFLIGHT, fm.get(TaskStatus.FIELD));
            for (var status : TaskState.values()) {
                if (status == TaskState.IN_PROGRESS || status == TaskState.AWAITING_HUMAN) {
                    continue;
                }
                var written = task("in-progress", PREFLIGHT);
                TaskStatus.of(task(status.text(), null)).write(written);
                assertEquals(status.text(), written.get("status"));
                assertFalse(written.containsKey(TaskStatus.FIELD), status.text());
            }
        }

        @Test
        void aMoveWritesTheValueItGivesAndWriteDraftLeavesNoStage() {
            var fm = task("in-progress", PREFLIGHT);
            TaskStatus.move(fm, s -> s.endPreflight(false));
            assertEquals("open", fm.get("status"));
            assertFalse(fm.containsKey(TaskStatus.FIELD));
            TaskStatus.writeDraft(fm);
            assertEquals("draft", fm.get("status"));
            assertFalse(fm.containsKey(TaskStatus.FIELD));
        }
    }

    @Nested
    class TheFinalPass {

        @Test
        void aClaimStartsTheStageOfTheStatusItCameFrom() {
            var fm = task("draft", null);
            fm.put("status", "in-progress"); // what the Lease writes
            TaskStatus.settle(task("draft", null), fm);
            assertEquals(PREFLIGHT, fm.get(TaskStatus.FIELD));
            fm = task("open", EXECUTE);
            fm.put("status", "in-progress");
            TaskStatus.settle(task("open", EXECUTE), fm);
            assertEquals(EXECUTE, fm.get(TaskStatus.FIELD));
        }

        @Test
        void aReleasedPreflightRunGoesBackToDraftAndAnExecuteRunStaysOpen() {
            var fm = task("open", PREFLIGHT); // the Lease released it, the stored Stage left in place
            TaskStatus.settle(task("in-progress", PREFLIGHT), fm);
            assertEquals("draft", fm.get("status"));
            assertFalse(fm.containsKey(TaskStatus.FIELD));
            fm = task("open", EXECUTE);
            TaskStatus.settle(task("in-progress", EXECUTE), fm);
            assertEquals("open", fm.get("status"));
            assertFalse(fm.containsKey(TaskStatus.FIELD));
        }

        @Test
        void aReleasedQualityCheckRunGoesBackToItsPendingQualityCheck() {
            var fm = task("open", QUALITY_CHECK);
            TaskStatus.settle(task("in-progress", QUALITY_CHECK), fm);
            assertEquals("open", fm.get("status"));
            assertEquals(QUALITY_CHECK, fm.get(TaskStatus.FIELD));
        }

        @Test
        void aClaimOfAPendingQualityCheckStartsIt() {
            var fm = task("in-progress", null);
            TaskStatus.settle(task("open", QUALITY_CHECK), fm);
            assertEquals(QUALITY_CHECK, fm.get(TaskStatus.FIELD));
        }

        @Test
        void theEndOfAPreflightIsNoRelease() {
            var fm = task("in-progress", PREFLIGHT);
            TaskStatus.move(fm, s -> s.endPreflight(false));
            TaskStatus.settle(task("in-progress", PREFLIGHT), fm);
            assertEquals("open", fm.get("status"));
        }

        @Test
        void anyOtherWriteRepairsAFileOffTheRule() {
            var done = task("done", EXECUTE);
            TaskStatus.settle(task("done", EXECUTE), done);
            assertFalse(done.containsKey(TaskStatus.FIELD));
            var draft = task("draft", PREFLIGHT, false);
            TaskStatus.settle(task("draft", PREFLIGHT, false), draft);
            assertFalse(draft.containsKey(TaskStatus.FIELD));
            var legacyOpen = task("open", PREFLIGHT);
            TaskStatus.settle(task("open", PREFLIGHT), legacyOpen);
            assertEquals("open", legacyOpen.get("status"));
            assertFalse(legacyOpen.containsKey(TaskStatus.FIELD));
            var running = task("in-progress", null);
            TaskStatus.settle(task("in-progress", null), running);
            assertEquals(EXECUTE, running.get(TaskStatus.FIELD));
        }
    }

    @Nested
    class ManualQualityCheck {

        private Map<String, Object> running(String returnsTo) {
            var fm = task("in-progress", QUALITY_CHECK);
            fm.put(TaskStatus.CHECK_RETURN, returnsTo);
            return fm;
        }

        @ParameterizedTest
        @ValueSource(strings = {"in-review", "done"})
        void inReviewAndDoneStoreAPendingCheck(String status) {
            var state = TaskState.of(status);
            assertEquals(value(state, QUALITY_CHECK), TaskStatus.of(task(status, QUALITY_CHECK)));
            assertEquals(value(state, QUALITY_CHECK), value(state, null).requestQualityCheck());
            var fm = task(status, null);
            TaskStatus.move(fm, TaskStatus::requestQualityCheck);
            assertEquals(QUALITY_CHECK, fm.get(TaskStatus.FIELD));
            assertTrue(TaskStatus.of(fm).isManualQualityCheck());
        }

        @Test
        void openGetsTheQualityCheckDueAndOthersAreRefused() {
            assertEquals(TaskStatus.qualityCheck(), TaskStatus.reopen().requestQualityCheck());
            assertThrows(IllegalStateException.class, () -> TaskStatus.qualityCheck().requestQualityCheck());
            assertThrows(IllegalStateException.class, () -> value(TaskState.DONE, QUALITY_CHECK)
                    .requestQualityCheck());
            assertThrows(IllegalStateException.class, () -> TaskStatus.toDraft(true).requestQualityCheck());
            assertThrows(IllegalStateException.class, () -> TaskStatus.cancel().requestQualityCheck());
        }

        @ParameterizedTest
        @ValueSource(strings = {"in-review", "done"})
        void startKeepsTheStatusInCheckReturnAndTheEndsReturnThere(String status) {
            var state = TaskState.of(status);
            var started = value(state, QUALITY_CHECK).start();
            assertEquals(new TaskStatus(TaskState.IN_PROGRESS, QUALITY_CHECK, state), started);
            assertEquals(started, TaskStatus.of(running(status)));
            assertEquals(value(state, null), started.passQualityCheck(false));
            assertEquals(value(state, null), started.passQualityCheck(true));
            assertEquals(value(state, QUALITY_CHECK), started.back());

            var fm = running(status);
            started.passQualityCheck(false).write(fm);
            assertFalse(fm.containsKey(TaskStatus.CHECK_RETURN));
            assertFalse(fm.containsKey(TaskStatus.FIELD));
        }

        @Test
        void aReleaseGoesBackToThePendingCheckAndAReopenDropsCheckReturn() {
            var released = running("done");
            released.put("status", "open");
            TaskStatus.settle(running("done"), released);
            assertEquals("done", released.get("status"));
            assertEquals(QUALITY_CHECK, released.get(TaskStatus.FIELD));
            assertFalse(released.containsKey(TaskStatus.CHECK_RETURN));

            var reopened = running("done");
            TaskStatus.reopen().write(reopened);
            TaskStatus.settle(running("done"), reopened);
            assertEquals("open", reopened.get("status"));
            assertFalse(reopened.containsKey(TaskStatus.FIELD));
            assertFalse(reopened.containsKey(TaskStatus.CHECK_RETURN));
        }

        @Test
        void checkReturnIsReadOnlyOnARunningQualityCheck() {
            assertNull(TaskStatus.of(running("open")).checkReturn());
            var execute = task("in-progress", EXECUTE);
            execute.put(TaskStatus.CHECK_RETURN, "done");
            assertNull(TaskStatus.of(execute).checkReturn());
            assertTrue(TaskStatus.offRule(execute).orElseThrow().contains("stores check-return done"));
            var done = task("done", QUALITY_CHECK);
            done.put(TaskStatus.CHECK_RETURN, "done");
            assertTrue(TaskStatus.offRule(done).orElseThrow().contains("stores check-return done"));
            assertTrue(TaskStatus.offRule(running("in-review")).isEmpty());
            assertTrue(TaskStatus.offRule(task("done", QUALITY_CHECK)).isEmpty());
        }
    }

    @Nested
    class OffRule {

        @Test
        void aStoredStageTheStatusImpliesAndAMissingOneOnInProgressAreReported() {
            assertTrue(TaskStatus.offRule(task("done", EXECUTE)).orElseThrow().contains("stage execute"));
            assertTrue(TaskStatus.offRule(task("draft", PREFLIGHT)).isPresent());
            assertTrue(TaskStatus.offRule(task("open", EXECUTE)).isPresent());
            assertTrue(TaskStatus.offRule(task("in-progress", null)).orElseThrow().contains("without a stage"));
            assertTrue(TaskStatus.offRule(task("in-progress", PREFLIGHT)).isEmpty());
            assertTrue(TaskStatus.offRule(task("in-progress", QUALITY_CHECK)).isEmpty());
            assertTrue(TaskStatus.offRule(task("open", QUALITY_CHECK)).isEmpty());
            assertTrue(TaskStatus.offRule(task("in-review", QUALITY_CHECK)).isEmpty());
            assertTrue(TaskStatus.offRule(task("cancelled", QUALITY_CHECK)).orElseThrow()
                    .contains("which its status cancelled does not carry"));
            assertTrue(TaskStatus.offRule(task("draft", null)).isEmpty());
            assertNull(TaskStatus.of(task("cancelled", null)).stage());
        }
    }

    @Nested
    class AwaitingHuman {

        @Test
        void consultMovesAPreflightOrExecuteRunThereKeepingItsStage() {
            assertEquals(value(TaskState.AWAITING_HUMAN, PREFLIGHT),
                    value(TaskState.IN_PROGRESS, PREFLIGHT).consult());
            assertEquals(value(TaskState.AWAITING_HUMAN, EXECUTE), value(TaskState.IN_PROGRESS, EXECUTE).consult());
            assertThrows(IllegalStateException.class, () -> value(TaskState.IN_PROGRESS, QUALITY_CHECK).consult());
            assertThrows(IllegalStateException.class, () -> value(TaskState.OPEN, EXECUTE).consult());
        }

        @Test
        void itStoresItsStageAndReadsExecuteWithoutOne() {
            assertEquals(PREFLIGHT, TaskStatus.of(task("awaiting-human", PREFLIGHT)).stage());
            assertEquals(EXECUTE, TaskStatus.of(task("awaiting-human", EXECUTE)).stage());
            assertEquals(EXECUTE, TaskStatus.of(task("awaiting-human", null)).stage());
            var fm = task("in-progress", PREFLIGHT);
            TaskStatus.move(fm, TaskStatus::consult);
            assertEquals("awaiting-human", fm.get("status"));
            assertEquals(PREFLIGHT, fm.get(TaskStatus.FIELD));
            assertTrue(TaskStatus.offRule(fm).isEmpty());
            assertTrue(TaskStatus.offRule(task("awaiting-human", null)).orElseThrow().contains("without a stage"));
        }

        @Test
        void resumeReturnsToTheEntryStatusOfItsStage() {
            assertEquals(TaskStatus.toDraft(true), value(TaskState.AWAITING_HUMAN, PREFLIGHT).resume());
            assertEquals(TaskStatus.reopen(), value(TaskState.AWAITING_HUMAN, EXECUTE).resume());
            assertThrows(IllegalStateException.class, () -> value(TaskState.IN_PROGRESS, EXECUTE).resume());
            var fm = task("awaiting-human", EXECUTE);
            TaskStatus.move(fm, TaskStatus::resume);
            assertEquals("open", fm.get("status"));
            assertFalse(fm.containsKey(TaskStatus.FIELD));
        }

        @Test
        void aWriteKeepsItWithItsStage() {
            var before = task("awaiting-human", EXECUTE);
            var fm = new LinkedHashMap<>(before);
            TaskStatus.settle(before, fm);
            assertEquals("awaiting-human", fm.get("status"));
            assertEquals(EXECUTE, fm.get(TaskStatus.FIELD));
        }
    }
}
