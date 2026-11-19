package com.gft.tsbo.agenttools.task.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class HistoryTest {

    @Test
    void aNewDescriptionKeepsTheHistoryVerbatim() {
        String body = "Old.\n\n## History\n\n- t a — hand edited line without the usual shape\n";
        assertEquals("New.\n\n## History\n\n- t a — hand edited line without the usual shape\n",
                History.withDescription(body, "New.\n"));
        assertEquals("## History\n\n- x\n", History.withDescription("## History\n\n- x\n", ""));
        assertEquals("Only.\n", History.withDescription("Before.\n", "Only."));
    }

    @Test
    void theLastRunFailedWhenNoStartFollowsTheLastFailedRun() {
        String failed = "## History\n\n- t1 agent:coder [open → in-progress] — started\n"
                + "- t2 agent:coder [in-progress → open] — failed run: No file matching x.\n"
                + "- t3 agent:meta — updated depends-on\n";
        assertTrue(History.lastRunFailed(failed));
        assertFalse(History.lastRunFailed(failed + "- t4 agent:coder run RUN-1 [open → in-progress] — started\n"));
        assertFalse(History.lastRunFailed("## History\n\n- t1 a — created\n"));
        assertFalse(History.lastRunFailed("No history.\n"));
    }

    @Test
    void aTransitionMarksItsStateChangeBeforeTheDash() {
        String body = History.append("", "t1", "agent:coder", "RUN-1", "open", "in-progress", "started");
        body = History.append(body, "t2", "agent:coder", null, "started"); // a log entry

        assertEquals(List.of("t1 agent:coder run RUN-1 [open → in-progress] — started", "t2 agent:coder — started"),
                History.entries(body));
        assertEquals(1, History.changes(body).size());
    }

    @Test
    void theFirstStartAndTheFirstSuccessfulFinishComeFromTheMarkers() {
        String body = "## History\n\n- t1 a — created\n- t2 a [open → in-progress] — started\n"
                + "- t3 a [in-progress → open] — failed run: x\n- t4 a [open → in-progress] — started\n"
                + "- t5 a — finished: fake, logged by hand\n";

        assertEquals("t2", History.firstStart(body).orElseThrow());
        assertFalse(History.finishedOnce(body));
        assertTrue(History.finishedOnce(body + "- t6 a [in-progress → in-review] — finished; waiting for review\n"));
    }

    @Test
    void anUnmarkedLineIsNoStateChange() {
        String unmarked = "## History\n\n- t1 a — started\n- t2 a — finished: s; waiting for review\n"
                + "- t3 a — started\n- t4 a — failed run: x\n";
        assertEquals(0, History.changes(unmarked).size());
        assertTrue(History.firstStart(unmarked).isEmpty());
        assertFalse(History.finishedOnce(unmarked));
        assertFalse(History.lastRunFailed(unmarked));

        String thenMarked = unmarked + "- t5 a [open → in-progress] — started\n";
        assertEquals("t5", History.firstStart(thenMarked).orElseThrow());
        assertFalse(History.finishedOnce(thenMarked));
    }

    @Test
    void aDeeperHeadingIsNotTheHistory() {
        String body = "### History of the module\n\nText.\n";
        assertEquals(body, History.description(body));
        assertEquals(0, History.entries(body).size());
    }
}
