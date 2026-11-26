package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.History.Change;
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
    void aTransitionMarksItsStateChangeBeforeTheDash() {
        String body = History.append("", "t1", 2L, "agent:coder", "RUN-1", "open", "in-progress", "started");
        body = History.append(body, "t2", null, "agent:coder", null, "started"); // a log entry

        assertEquals(List.of("t1 r2 agent:coder run RUN-1 [open → in-progress] — started",
                "t2 agent:coder — started"), History.entries(body));
        assertEquals(List.of(new Change("t1", "open", "in-progress", "started")), History.changes(body));
    }

    @Test
    void anUnchangedStatusAndALogEntryWriteNoMarker() {
        String body = History.append("Text.\n", "t1", 3L, "human:a", null, "open", "open", "updated title");
        body = History.append(body, "t2", null, "human:a", null, "halfway\nthere");

        assertEquals(List.of("t1 r3 human:a — updated title", "t2 human:a — halfway there"), History.entries(body));
        assertEquals(List.of(), History.changes(body));
        assertEquals("Text.\n", History.description(body));
    }

    @Test
    void aLineRecordsTheRevisionItWroteAndALogLineNone() {
        assertEquals(7L, History.revisionOf("t r7 agent:coder — x").orElseThrow());
        assertTrue(History.revisionOf("t agent:coder — x").isEmpty());
        assertTrue(History.revisionOf("t r7x agent:coder — x").isEmpty());
        assertTrue(History.revisionOf("t human:r7 — x").isEmpty());
    }

    @Test
    void theLinesSinceARevisionFollowTheLastLineMarkedAtOrBelowIt() {
        String body = "## History\n\n- t1 a — old, before the marker\n- t2 r5 a — five\n- t3 a — a log\n"
                + "- t4 r6 a — six\n- t5 a — another log\n- t6 r7 a — seven\n";

        assertEquals(List.of("t3 a — a log", "t4 r6 a — six", "t5 a — another log", "t6 r7 a — seven"),
                History.since(body, 5));
        assertEquals(List.of("t5 a — another log", "t6 r7 a — seven"), History.since(body, 6));
        assertEquals(List.of(), History.since(body, 7));
        assertEquals(History.entries(body), History.since(body, 4)); // nothing marked at or below: every line
    }

    @Test
    void anUnmarkedLineIsNoChange() {
        String unmarked = "## History\n\n- t1 a — started\n- t2 a — finished: s; waiting for review\n"
                + "- t3 a — started\n- t4 a — failed run: x\n";
        assertEquals(0, History.changes(unmarked).size());
        assertEquals(List.of(new Change("t5", "open", "in-progress", "started")),
                History.changes(unmarked + "- t5 a [open → in-progress] — started\n"));
    }

    @Test
    void aDeeperHeadingIsNotTheHistory() {
        String body = "### History of the module\n\nText.\n";
        assertEquals(body, History.description(body));
        assertEquals(0, History.entries(body).size());
    }
}
