package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.History.Change;
import com.gft.tsbo.agenttools.common.domain.document.History.Entry;
import com.gft.tsbo.agenttools.common.domain.document.History.Kind;
import com.gft.tsbo.agenttools.common.domain.document.History.Operation;
import java.util.List;
import org.junit.jupiter.api.Nested;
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

    private static final Operation START = Operation.lifecycle("start");
    private static final Operation LOG = Operation.lifecycle("log");
    private static final Operation UPDATE = Operation.content("update");

    @Test
    void aTransitionMarksItsStateChangeBeforeTheOperation() {
        String body = History.append("", "t1", 2L, "agent:coder", "RUN-1", "open", "in-progress", START, List.of(),
                "started");
        body = History.append(body, "t2", null, "agent:coder", null, LOG, "started"); // a log entry

        assertEquals(List.of("t1 r2 agent:coder run RUN-1 [open → in-progress] start lifecycle — started",
                "t2 agent:coder log lifecycle — started"), History.entries(body));
        assertEquals(List.of(new Change("t1", "open", "in-progress", "started")), History.changes(body));
    }

    @Test
    void anUnchangedStatusAndALogEntryWriteNoTransition() {
        String body = History.append("Text.\n", "t1", 3L, "human:a", null, "open", "open", UPDATE,
                List.of("title"), "updated");
        body = History.append(body, "t2", null, "human:a", null, LOG, "halfway\nthere");

        assertEquals(List.of("t1 r3 human:a update content {title} — updated",
                "t2 human:a log lifecycle — halfway there"), History.entries(body));
        assertEquals(List.of(), History.changes(body));
        assertEquals("Text.\n", History.description(body));
    }

    @Nested
    class Writing {

        @Test
        void everyPartHasItsPlace() {
            String body = History.append("", "t1", 7L, "agent:coder", "RUN-1", "in-progress", "open",
                    Operation.lifecycle("blocker add"), List.of(), "blocker raised: why?");
            body = History.append(body, "t2", 8L, "human:a", null, null, null, UPDATE,
                    List.of("description", "depends-on"), "updated");

            assertEquals(List.of(
                    "t1 r7 agent:coder run RUN-1 [in-progress → open] blocker add lifecycle — blocker raised: why?",
                    "t2 r8 human:a update content {description, depends-on} — updated"), History.entries(body));
        }

        @Test
        void anOperationOrAFieldOutsideTheGrammarIsRefused() {
            assertThrows(IllegalArgumentException.class, () -> Operation.content("Update"));
            assertThrows(IllegalArgumentException.class, () -> Operation.content("blocker  add"));
            assertThrows(IllegalArgumentException.class, () -> Operation.content("add content"));
            assertThrows(IllegalArgumentException.class, () -> Operation.lifecycle(""));
            assertThrows(IllegalArgumentException.class,
                    () -> History.append("", "t", 1L, "a", null, null, null, UPDATE, List.of("Bad field"), "x"));
        }
    }

    @Nested
    class Parsing {

        @Test
        void aMarkedLineGivesEveryPart() {
            var entry = History.parse("t1 r7 agent:coder run RUN-1 [in-progress → open] blocker add lifecycle — "
                    + "blocker raised: why?");

            assertEquals(new Entry("t1", 7L, "agent:coder", "RUN-1", "in-progress", "open", "blocker add",
                    Kind.LIFECYCLE, List.of(), "blocker raised: why?"), entry);
            assertTrue(entry.isStructured());
            assertFalse(entry.isContent());
        }

        @Test
        void fieldsFollowTheClass() {
            var entry = History.parse("t2 r8 human:a update content {description, depends-on} — updated");

            assertEquals(new Entry("t2", 8L, "human:a", null, null, null, "update", Kind.CONTENT,
                    List.of("description", "depends-on"), "updated"), entry);
            assertTrue(entry.isContent());
        }

        @Test
        void anOldLineIsUnmarkedAndCountsAsContent() {
            var transition = History.parse("t1 r2 agent:coder run RUN-1 [open → in-progress] — started");
            var log = History.parse("t2 agent:coder run RUN-1 — halfway there");
            var old = History.parse("t3 a — updated description, inputs");

            assertEquals(new Entry("t1", 2L, "agent:coder", "RUN-1", "open", "in-progress", null, null, List.of(),
                    "started"), transition);
            assertEquals(new Entry("t2", null, "agent:coder", "RUN-1", null, null, null, null, List.of(),
                    "halfway there"), log);
            assertEquals(new Entry("t3", null, "a", null, null, null, null, null, List.of(),
                    "updated description, inputs"), old);
            assertFalse(old.isStructured());
            assertTrue(old.isContent());
        }

        @Test
        void anImportedLineIsMarkedImportContent() {
            var dated = History.parse("2026-11-20 agent:author import content — decided in the call");

            assertEquals(new Entry("2026-11-20", null, "agent:author", null, null, null, "import", Kind.CONTENT,
                    List.of(), "decided in the call"), dated);
        }

        @Test
        void aMessageCannotFoolTheParser() {
            assertEquals(new Entry("t1", 3L, "a", null, null, null, "log", Kind.LIFECYCLE, List.of(),
                    "x — y [a → b] content {x}"), History.parse("t1 r3 a log lifecycle — x — y [a → b] content {x}"));
            var old = History.parse("t2 a — moved [open → done] by hand, lifecycle {x}");
            assertNull(old.from());
            assertNull(old.kind());
            assertEquals(List.of(), History.changes("## History\n\n- t2 a — moved [open → done] by hand\n"));
        }

        @Test
        void aHeadOutsideTheGrammarIsUnmarked() {
            assertNull(History.parse("t1 a update content {Bad} — x").kind());
            assertNull(History.parse("t1 a update content junk — x").kind());
            assertNull(History.parse("t1 a content — x").kind()); // no operation
        }

        @Test
        void theBodyIsParsedLineByLine() {
            String body = History.append("", "t1", 1L, "a", null, Operation.content("create"), "created");
            body = History.append(body, "t2", null, "a", null, LOG, "note");

            assertEquals(List.of("create", "log"), History.parsed(body).stream().map(Entry::operation).toList());
        }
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
