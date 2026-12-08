package com.gft.tsbo.agenttools.task.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.History;
import java.util.List;
import org.junit.jupiter.api.Test;

class DialogueTest {

    private static final String BODY = "Build it.\n\n## History\n\n- t1 r1 a create content — created\n";

    private static String consulted() {
        return Dialogue.consulted(BODY, "t2", "preflight", "consult (grilling)", "Which store?\n", "Half done.");
    }

    @Test
    void consultOpensTheSectionAboveTheHistoryWithTheQuestionsAndTheProgress() {
        assertEquals("""
                Build it.

                ## Dialogue

                ### D1 — t2 preflight consult (grilling)

                #### Questions

                Which store?

                #### Progress

                Half done.

                ## History

                - t1 r1 a create content — created
                """, consulted());
    }

    @Test
    void roundsAndDecisionsGoIntoTheOpenEntryWhichDecisionsClose() {
        String body = Dialogue.added(consulted(), "t3", "preflight", "human:h", "The file store.", false);
        body = Dialogue.added(body, "t4", "preflight", "agent:a", "Use the file store.", true);
        assertTrue(body.contains("""
                Half done.

                #### Round 1 — t3 human:h

                The file store.

                #### Decisions

                Use the file store.

                ## History
                """), body);
        var entries = Dialogue.entries(body);
        assertEquals(1, entries.size());
        var d1 = entries.get(0);
        assertEquals(1, d1.number());
        assertEquals("preflight", d1.stage());
        assertEquals("consult (grilling)", d1.opened());
        assertEquals("Which store?", d1.questions());
        assertEquals("Half done.", d1.progress());
        assertEquals(List.of(new Dialogue.Round(1, "t3", "human:h", "The file store.")), d1.rounds());
        assertEquals("Use the file store.", d1.decisions());
        assertFalse(d1.open());
        assertTrue(Dialogue.open(body).isEmpty());
    }

    @Test
    void withoutAnOpenEntryADialogueOpensOneWithoutQuestions() {
        String closed = Dialogue.added(consulted(), "t3", "preflight", "agent:a", "Done.", true);
        String body = Dialogue.added(closed, "t5", "execute", "agent:a", "Asked in session.", false);
        assertTrue(body.contains("""
                #### Decisions

                Done.

                ### D2 — t5 execute dialogue

                #### Round 1 — t5 agent:a

                Asked in session.

                ## History
                """), body);
        var d2 = Dialogue.open(body).orElseThrow();
        assertEquals(2, d2.number());
        assertNull(d2.questions());
        assertNull(d2.progress());
        assertEquals("execute", Dialogue.entries(body).get(1).stage());
        String first = Dialogue.added(BODY, "t2", "preflight", "agent:a", "Settled at once.", true);
        assertEquals("Settled at once.", Dialogue.entries(first).get(0).decisions());
        assertTrue(Dialogue.entries(first).get(0).rounds().isEmpty());
    }

    @Test
    void anAbandonedOrResumedEntryIsClosedWithoutDecisions() {
        String abandoned = Dialogue.abandoned(consulted(), "cancelled: no longer needed");
        assertTrue(abandoned.contains("""
                Half done.

                #### Abandoned

                cancelled: no longer needed

                ## History
                """), abandoned);
        var d1 = Dialogue.entries(abandoned).get(0);
        assertEquals("cancelled: no longer needed", d1.abandoned());
        assertNull(d1.decisions());
        assertFalse(d1.open());
        assertTrue(Dialogue.open(abandoned).isEmpty());
        String next = Dialogue.added(abandoned, "t5", "execute", "agent:a", "Asked anew.", false);
        assertEquals(2, Dialogue.open(next).orElseThrow().number(), "a later round opens a new entry");

        String resumed = Dialogue.resumed(consulted(), "the human answered by phone");
        var r1 = Dialogue.entries(resumed).get(0);
        assertEquals("the human answered by phone", r1.resumed());
        assertFalse(r1.open());
        assertTrue(resumed.contains("#### Resumed\n\nthe human answered by phone\n\n## History"), resumed);
    }

    @Test
    void onlyAnOpenEntryIsClosed() {
        String decided = Dialogue.added(consulted(), "t3", "preflight", "agent:a", "Done.", true);
        assertEquals(decided, Dialogue.abandoned(decided, "cancelled"));
        assertEquals(BODY, Dialogue.resumed(BODY, "x"));
    }

    @Test
    void theDescriptionLeavesTheSectionOutAndANewOneKeepsIt() {
        String body = consulted();
        assertEquals("Build it.\n", Dialogue.description(body));
        String changed = Dialogue.withDescription(body, "Build it twice.");
        assertTrue(changed.startsWith("Build it twice.\n\n## Dialogue\n\n### D1"), changed);
        assertEquals(History.entries(body), History.entries(changed));
        assertEquals(Dialogue.entries(body), Dialogue.entries(changed));
        assertEquals("Only text.\n", Dialogue.withDescription("Old.\n", "Only text."));
        assertEquals("Build it.\n", Dialogue.description(BODY));
        assertTrue(Dialogue.entries(BODY).isEmpty());
    }

    @Test
    void textThatWouldBreakTheSectionIsAProblem() {
        assertTrue(Dialogue.problem("A plain answer.\n### A heading of its own\n").isEmpty());
        assertTrue(Dialogue.problem("x\n## History\n").isPresent());
        assertTrue(Dialogue.problem("## Dialogue").isPresent());
        assertTrue(Dialogue.problem("#### Decisions").isPresent());
        assertTrue(Dialogue.problem("#### Abandoned").isPresent());
        assertTrue(Dialogue.problem("#### Resumed").isPresent());
        assertTrue(Dialogue.problem("#### Round 2 — t a").isPresent());
        assertTrue(Dialogue.problem("### D3 — t execute dialogue").isPresent());
    }

    @Test
    void anEntryShowsAsAMap() {
        var shown = Dialogue.entries(consulted()).get(0).toMap();
        assertEquals("D1", shown.get("entry"));
        assertEquals(true, shown.get("open"));
        assertEquals("Which store?", shown.get("questions"));
        assertEquals(List.of(), shown.get("rounds"));
        assertEquals("", shown.get("decisions"), "every key is there for a template");
        assertEquals("", shown.get("abandoned"));
        assertEquals("", shown.get("resumed"));
    }
}
