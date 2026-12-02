package com.gft.tsbo.agenttools.task.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.History.Change;
import org.junit.jupiter.api.Test;

class TaskHistoryTest {

    @Test
    void aChangeIsAStartAFinishOrAFailedRunByItsStates() {
        assertTrue(TaskHistory.isStart(new Change("t", "open", "in-progress", "started")));
        assertFalse(TaskHistory.isStart(new Change("t", "in-progress", "open", "failed run: x")));
        assertTrue(TaskHistory.isFinish(new Change("t", "in-progress", "done", "finished")));
        assertTrue(TaskHistory.isFinish(new Change("t", "in-progress", "in-review", "finished")));
        assertFalse(TaskHistory.isFinish(new Change("t", "in-review", "done", "approved")));
        assertTrue(TaskHistory.isFailedRun(new Change("t", "in-progress", "open", "failed run: x")));
        assertFalse(TaskHistory.isFailedRun(new Change("t", "in-progress", "open", "released")));
    }

    @Test
    void theLastRunFailedWhenNoStartFollowsTheLastFailedRun() {
        String failed = "## History\n\n- t1 agent:coder [open → in-progress] — started\n"
                + "- t2 agent:coder [in-progress → open] — failed run: No file matching x.\n"
                + "- t3 agent:meta — updated depends-on\n";
        assertTrue(TaskHistory.lastRunFailed(failed));
        assertFalse(TaskHistory.lastRunFailed(failed
                + "- t4 agent:coder run RUN-1 [open → in-progress] — started\n"));
        assertFalse(TaskHistory.lastRunFailed("## History\n\n- t1 a — created\n"));
        assertFalse(TaskHistory.lastRunFailed("No history.\n"));
    }

    @Test
    void theFirstStartAndTheFirstSuccessfulFinishComeFromTheMarkers() {
        String body = "## History\n\n- t1 a — created\n- t2 a [open → in-progress] — started\n"
                + "- t3 a [in-progress → open] — failed run: x\n- t4 a [open → in-progress] — started\n"
                + "- t5 a — finished: fake, logged by hand\n";

        assertEquals("t2", TaskHistory.firstStart(body).orElseThrow());
        assertFalse(TaskHistory.finishedOnce(body));
        assertTrue(TaskHistory.finishedOnce(body
                + "- t6 a [in-progress → in-review] — finished; waiting for review\n"));
    }

    @Test
    void theRoundStartsAtTheFirstStartAfterTheLastSuccessfulFinish() {
        String created = "## History\n\n- t1 a — created\n";
        assertTrue(TaskHistory.roundStart(created).isEmpty());

        String failedOnce = created + "- t2 a [open → in-progress] — started\n"
                + "- t3 a [in-progress → open] — failed run: x\n- t4 a [open → in-progress] — started\n";
        assertEquals("t2", TaskHistory.roundStart(failedOnce).orElseThrow());

        String finished = failedOnce + "- t5 a [in-progress → in-review] — finished; waiting for review\n";
        assertTrue(TaskHistory.roundStart(finished).isEmpty()); // no round started since the finish

        String reworked = finished + "- t6 h [in-review → open] — rework\n"
                + "- t7 a [open → in-progress] — started\n- t8 a [in-progress → open] — failed run: y\n"
                + "- t9 a [open → in-progress] — started\n";
        assertEquals("t7", TaskHistory.roundStart(reworked).orElseThrow());

        String third = reworked + "- t10 a [in-progress → done] — finished\n- t11 h [done → open] — redo\n"
                + "- t12 a [open → in-progress] — started\n";
        assertEquals("t12", TaskHistory.roundStart(third).orElseThrow());
    }

    @Test
    void anUnmarkedLineIsNoStateChange() {
        String unmarked = "## History\n\n- t1 a — started\n- t2 a — finished: s; waiting for review\n"
                + "- t3 a — started\n- t4 a — failed run: x\n";
        assertTrue(TaskHistory.firstStart(unmarked).isEmpty());
        assertFalse(TaskHistory.finishedOnce(unmarked));
        assertFalse(TaskHistory.lastRunFailed(unmarked));

        String thenMarked = unmarked + "- t5 a [open → in-progress] — started\n";
        assertEquals("t5", TaskHistory.firstStart(thenMarked).orElseThrow());
        assertFalse(TaskHistory.finishedOnce(thenMarked));
    }

    @Test
    void aPreflightStartFromDraftIsNoExecuteStart() {
        String preflight = "## History\n\n- t1 h — created\n- t2 a [draft → in-progress] start lifecycle — started\n"
                + "- t3 a [in-progress → open] finish lifecycle — finished the Preflight\n";
        assertTrue(TaskHistory.firstStart(preflight).isEmpty());
        assertTrue(TaskHistory.roundStart(preflight).isEmpty());
        assertFalse(TaskHistory.finishedOnce(preflight));

        String executed = preflight + "- t4 a [open → in-progress] start lifecycle — started\n";
        assertEquals("t4", TaskHistory.firstStart(executed).orElseThrow());
        assertEquals("t4", TaskHistory.roundStart(executed).orElseThrow());
    }
}
