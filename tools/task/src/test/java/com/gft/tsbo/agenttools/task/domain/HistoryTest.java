package com.gft.tsbo.agenttools.task.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void aDeeperHeadingIsNotTheHistory() {
        String body = "### History of the module\n\nText.\n";
        assertEquals(body, History.description(body));
        assertEquals(0, History.entries(body).size());
    }
}
