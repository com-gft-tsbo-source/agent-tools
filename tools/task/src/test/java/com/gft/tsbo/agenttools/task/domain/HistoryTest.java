package com.gft.tsbo.agenttools.task.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        String failed = "## History\n\n- t1 agent:coder — started\n- t2 agent:coder — failed run: No file matching x."
                + "\n- t3 agent:meta — updated depends-on\n";
        assertTrue(History.lastRunFailed(failed));
        assertFalse(History.lastRunFailed(failed + "- t4 agent:coder run RUN-1 — started\n"));
        assertFalse(History.lastRunFailed("## History\n\n- t1 a — created\n"));
        assertFalse(History.lastRunFailed("No history.\n"));
    }

    @Test
    void aDeeperHeadingIsNotTheHistory() {
        String body = "### History of the module\n\nText.\n";
        assertEquals(body, History.description(body));
        assertEquals(0, History.entries(body).size());
    }
}
