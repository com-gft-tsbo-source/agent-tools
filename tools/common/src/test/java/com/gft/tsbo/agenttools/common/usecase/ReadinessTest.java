package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.usecase.Readiness.OpenTarget;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadinessTest {

    /** A Document as a Tool sees it: ID, Handle, type, status and the refs it is blocked by. */
    record Node(String id, String handle, String type, String status, List<String> blockedBy) {
    }

    private static Node node(String handle, String type, String status, String... blockedBy) {
        return new Node("ID-" + handle, handle, type, status, List.of(blockedBy));
    }

    /** Nodes by Document ID and by Handle, as a Tool's lookup holds them. */
    private static Map<String, Node> nodes(Node... nodes) {
        var byIdOrHandle = new HashMap<String, Node>();
        for (var n : nodes) {
            byIdOrHandle.put(n.id(), n);
            byIdOrHandle.put(n.handle(), n);
        }
        return byIdOrHandle;
    }

    private static final Readiness<Node> DONE = new Readiness<>(Node::id, Node::blockedBy,
            n -> "done".equals(n.status()));

    @Nested
    class OpenTargets {

        @Test
        void readyWhenEveryTargetIsClosed() {
            var a = node("T-1", "task", "done");
            var b = node("T-2", "task", "done");
            var c = node("T-3", "task", "open", "ID-T-1", "T-2");
            var all = nodes(a, b, c);

            assertEquals(List.of(), DONE.open(c, all));
            assertTrue(DONE.ready(c, all));
        }

        @Test
        void aNodeWithoutTargetsIsReady() {
            var a = node("T-1", "task", "open");

            assertTrue(DONE.ready(a, nodes(a)));
        }

        @Test
        void openTargetsComeInTheOrderOfTheRefs() {
            var a = node("T-1", "task", "open");
            var b = node("T-2", "task", "done");
            var c = node("T-3", "task", "in-progress");
            var d = node("T-4", "task", "open", "T-3", "ID-T-2", "ID-T-1");
            var all = nodes(a, b, c, d);

            assertEquals(List.of(new OpenTarget<>("T-3", Optional.of(c)), new OpenTarget<>("ID-T-1", Optional.of(a))),
                    DONE.open(d, all));
            assertFalse(DONE.ready(d, all));
        }

        @Test
        void aMissingTargetIsOpenAndKeepsItsRawRef() {
            var a = node("T-1", "task", "open", "T-9");
            var all = nodes(a);

            assertEquals(List.of(new OpenTarget<Node>("T-9", Optional.empty())), DONE.open(a, all));
            assertFalse(DONE.ready(a, all));
        }

        @Test
        void theToolDecidesWhatClosedMeans() {
            var a = node("T-1", "task", "in-progress");
            var b = node("T-2", "task", "open", "T-1");
            var startedCounts = new Readiness<Node>(Node::id, Node::blockedBy, n -> !"open".equals(n.status()));

            assertTrue(startedCounts.ready(b, nodes(a, b)));
        }
    }

    @Nested
    class ByStatus {

        private final Readiness<Node> roadmap = Readiness.byStatus(Node::id, Node::blockedBy, Node::type,
                Node::status, Map.of("ticket", Set.of("resolved", "out-of-scope", "withdrawn"),
                        "map", Set.of("reached")));

        @Test
        void eachTypeClosesWithItsOwnStatuses() {
            var resolved = node("TICKET-1", "ticket", "resolved");
            var ruledOut = node("TICKET-2", "ticket", "out-of-scope");
            var withdrawn = node("TICKET-3", "ticket", "withdrawn");
            var claimed = node("TICKET-4", "ticket", "claimed");
            var next = node("TICKET-5", "ticket", "open", "TICKET-1", "TICKET-2", "TICKET-3", "TICKET-4");
            var all = nodes(resolved, ruledOut, withdrawn, claimed, next);

            assertEquals(List.of(new OpenTarget<>("TICKET-4", Optional.of(claimed))), roadmap.open(next, all));
        }

        @Test
        void aMapIsClosedOnlyOnceReached() {
            var active = node("MAP-1", "map", "active");
            var reached = node("MAP-2", "map", "reached");
            var onActive = node("TICKET-1", "ticket", "open", "MAP-1");
            var onReached = node("TICKET-2", "ticket", "open", "MAP-2");
            var all = nodes(active, reached, onActive, onReached);

            assertFalse(roadmap.ready(onActive, all));
            assertTrue(roadmap.ready(onReached, all));
        }

        @Test
        void aStatusOfAnotherTypeDoesNotClose() {
            var resolvedMap = node("MAP-1", "map", "resolved");
            var unknownType = node("X-1", "other", "reached");
            var ticket = node("TICKET-1", "ticket", "open", "MAP-1", "X-1");
            var all = nodes(resolvedMap, unknownType, ticket);

            assertEquals(2, roadmap.open(ticket, all).size());
        }
    }

    @Nested
    class Cycles {

        @Test
        void aSelfEdgeClosesACycle() {
            var a = node("T-1", "task", "open");

            assertTrue(DONE.closesCycle(a, a, nodes(a)));
        }

        @Test
        void aDirectBackEdgeClosesACycle() {
            var a = node("T-1", "task", "open");
            var b = node("T-2", "task", "open", "ID-T-1");

            assertTrue(DONE.closesCycle(a, b, nodes(a, b)));
        }

        @Test
        void aTransitiveBackEdgeClosesACycle() {
            var a = node("T-1", "task", "open");
            var b = node("T-2", "task", "open", "T-1");
            var c = node("T-3", "task", "open", "ID-T-2");

            assertTrue(DONE.closesCycle(a, c, nodes(a, b, c)));
        }

        @Test
        void anEdgeAlongTheDependenciesClosesNone() {
            var a = node("T-1", "task", "open");
            var b = node("T-2", "task", "open", "T-1");
            var c = node("T-3", "task", "open", "T-2");
            var d = node("T-4", "task", "open", "T-1");

            assertFalse(DONE.closesCycle(c, a, nodes(a, b, c, d)));
            assertFalse(DONE.closesCycle(d, b, nodes(a, b, c, d)));
        }

        @Test
        void aMissingNodeEndsThePath() {
            var a = node("T-1", "task", "open");
            var b = node("T-2", "task", "open", "T-9");

            assertFalse(DONE.closesCycle(a, b, nodes(a, b)));
        }

        @Test
        void anExistingCycleDoesNotLoopForever() {
            var a = node("T-1", "task", "open", "T-2");
            var b = node("T-2", "task", "open", "T-1");
            var c = node("T-3", "task", "open");

            assertFalse(DONE.closesCycle(c, a, nodes(a, b, c)));
        }
    }
}
