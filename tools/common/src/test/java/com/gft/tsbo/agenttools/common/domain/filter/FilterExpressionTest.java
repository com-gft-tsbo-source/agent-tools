package com.gft.tsbo.agenttools.common.domain.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FilterExpressionTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-17T12:00:00Z"), ZoneOffset.UTC);

    private static final Schema TIMESTAMP = new Schema("string", null, Map.of(), List.of(), null, List.of(), null,
            null, false, "date-time", false);

    private static Schema enumOf(String... values) {
        return new Schema("string", null, Map.of(), List.of(), null, List.<Object>of((Object[]) values), null, null,
                false);
    }

    private static Schema object(Map<String, Schema> properties) {
        return new Schema("object", null, properties, List.of(), null, List.of(), null, null, false);
    }

    private static Schema arrayOf(Schema items) {
        return new Schema("array", null, Map.of(), List.of(), items, List.of(), null, null, false);
    }

    private static final Schema TASK = object(Map.of(
            "title", Schema.ofType("string"),
            "status", enumOf("open", "in-progress", "in-review", "done", "cancelled"),
            "order", Schema.ofType("number"),
            "updated", TIMESTAMP,
            "labels", arrayOf(Schema.ofType("string")),
            "lease-until", TIMESTAMP,
            "refs", arrayOf(object(Map.of("id", Schema.ofType("string"), "rel", Schema.ofType("string")))),
            "vars", Schema.ofType("object"),
            "callable", Schema.ofType("boolean")));

    private static final Schema LOOP = object(Map.of("status", Schema.ofType("string"),
            "title", Schema.ofType("string")));

    /** A Virtual Field whose open sub-states share the rank of {@code open}, as a Tool gives it. */
    private static final FieldKind STATE = FieldKind.ranked(List.of(List.of("waiting", "ready", "blocked", "open"),
            List.of("in-progress"), List.of("in-review"), List.of("done"), List.of("cancelled")));

    private static final List<FilterType> SCOPE = List.of(
            new FilterType("task", TASK, Map.of("state", STATE, "path", FieldKind.TEXT)),
            new FilterType("loop", LOOP, Map.of("path", FieldKind.TEXT)));

    private static Subject task(Map<String, Object> frontmatter) {
        var virtuals = new LinkedHashMap<String, Supplier<Object>>();
        virtuals.put("state", () -> frontmatter.getOrDefault("x-state", frontmatter.get("status")));
        virtuals.put("path", () -> "tasks/T-0001.md");
        return new FieldData("task", frontmatter, virtuals);
    }

    private static final Subject OPEN = task(Map.of("title", "Parse the loop", "status", "open", "x-state", "ready",
            "order", 3, "updated", "2026-11-17T06:00:00.000000000Z", "labels", List.of("p2", "core"),
            "refs", List.of(Map.of("id", "T-1", "rel", "depends-on"), Map.of("id", "ADR-1", "rel", "implements")),
            "vars", Map.of("phase", "P2"), "callable", false));

    private static final Subject DONE = task(Map.of("title", "and", "status", "done", "order", 10,
            "updated", "2026-10-01T00:00:00Z"));

    private static boolean matches(String expression, Subject subject) {
        return FilterExpression.of(List.of(expression), SCOPE, CLOCK).matches(subject);
    }

    private static ToolException usage(String expression) {
        var e = assertThrows(ToolException.class, () -> FilterExpression.of(List.of(expression), SCOPE, CLOCK));
        assertEquals(ExitCode.USAGE, e.problem().exit());
        return e;
    }

    @Nested
    class Syntax {

        @Test
        void notBindsTighterThanAndTighterThanOr() {
            assertTrue(matches("status = done or status = open and order = 3", OPEN));
            assertFalse(matches("(status = done or status = open) and order = 4", OPEN));
            assertTrue(matches("not status = done and order = 3", OPEN));
            assertFalse(matches("not (status = open and order = 3)", OPEN));
        }

        @Test
        void testsSideBySideAreCombinedWithAnd() {
            assertTrue(matches("status = open order = 3", OPEN));
            assertFalse(matches("status = open order = 4", OPEN));
        }

        @Test
        void quotedValuesMayHoldSpacesAndKeywords() {
            assertTrue(matches("title = 'Parse the loop'", OPEN));
            assertTrue(matches("title = \"and\"", DONE));
            assertTrue(matches("title ~ \"Parse*\"", OPEN));
        }

        @Test
        void severalExpressionsAreCombinedWithAnd() {
            var filter = FilterExpression.of(List.of("status = open", "order > 5"), SCOPE, CLOCK);
            assertFalse(filter.matches(OPEN));
            assertTrue(FilterExpression.of(List.of(), SCOPE, CLOCK).matches(OPEN));
        }

        @Test
        void aSyntaxErrorNamesItsPosition() {
            assertTrue(usage("status = open and").problem().detail().contains("position 18"));
            assertTrue(usage("(status = open").problem().detail().contains("position 15"));
            assertTrue(usage("status open").problem().detail().contains("position 8"));
            assertTrue(usage("title = and").problem().detail().contains("quote"));
            assertTrue(usage("title = 'open").problem().detail().contains("position 9"));
        }
    }

    @Nested
    class Fields {

        @Test
        void aListMatchesWhenAnyElementMatches() {
            assertTrue(matches("labels = core", OPEN));
            assertTrue(matches("labels ~ 'p*'", OPEN));
            assertFalse(matches("labels != core", OPEN));
            assertTrue(matches("labels != ui", OPEN));
        }

        @Test
        void dotPathsWalkObjectsAndListsOfObjects() {
            assertTrue(matches("refs.rel = implements", OPEN));
            assertTrue(matches("vars.phase = P2", OPEN));
            assertTrue(matches("vars.anything != x", OPEN));
        }

        @Test
        void anAbsentFieldMatchesOnlyNotEquals() {
            assertFalse(matches("labels = core", DONE));
            assertTrue(matches("labels != core", DONE));
            assertFalse(matches("lease-until < 1d", DONE));
            assertFalse(matches("exists(labels)", DONE));
            assertTrue(matches("exists(labels)", OPEN));
            assertTrue(matches("not exists(lease-until)", OPEN));
        }

        @Test
        void virtualFieldsAreAddressedLikeStoredOnes() {
            assertTrue(matches("state = ready", OPEN));
            assertTrue(matches("path ~ 'tasks/*'", OPEN));
        }

        @Test
        void anUndeclaredFieldIsAUsageError() {
            assertTrue(usage("colour = red").problem().detail().contains("colour"));
            usage("refs.colour = red");
            usage("exists(colour)");
        }

        @Test
        void onlyScalarsCanBeCompared() {
            usage("refs = T-1");
        }

        @Test
        void theDataMapHoldsStoredAndVirtualFields() {
            var data = ((FieldData) OPEN).data();
            assertEquals("open", data.get("status"));
            assertEquals("ready", data.get("state"));
            assertEquals("tasks/T-0001.md", data.get("path"));
        }
    }

    @Nested
    class Comparisons {

        @Test
        void numbersCompareNumerically() {
            assertTrue(matches("order < 10", OPEN));
            assertTrue(matches("order = 3.0", OPEN));
            assertTrue(matches("order >= 10", DONE));
            usage("order < ten");
        }

        @Test
        void timestampsCompareChronologicallyAndDurationsByAge() {
            assertTrue(matches("updated > 2026-11-01", OPEN));
            assertFalse(matches("updated > 2026-11-01", DONE));
            assertTrue(matches("updated < 2026-11-17T07:00:00Z", OPEN));
            assertTrue(matches("updated < 1d", OPEN));
            assertFalse(matches("updated < 1h", OPEN));
            assertTrue(matches("updated > 2w", DONE));
            usage("updated < yesterday");
        }

        @Test
        void enumsCompareByTheirSchemaOrder() {
            assertTrue(matches("status < done", OPEN));
            assertTrue(matches("status <= in-review", OPEN));
            assertFalse(matches("status <= in-review", DONE));
            assertTrue(matches("status >= done", DONE));
        }

        @Test
        void theOpenSubStatesOfStateShareOpensRank() {
            assertTrue(matches("state < in-progress", OPEN));
            assertFalse(matches("state < ready", OPEN));
            assertTrue(matches("state <= waiting", OPEN));
            assertTrue(matches("state > blocked", DONE));
        }

        @Test
        void rankedGroupsShareARankAndRankAsListed() {
            assertEquals(Map.of("a", 0, "b", 0, "c", 1), FieldKind.ranked(List.of(List.of("a", "b"),
                    List.of("c"))).ranks());
            assertTrue(FieldKind.ranked(List.of(List.of("a"))).ordered());
        }

        @Test
        void aValueNoTypeKnowsIsAUsageError() {
            assertTrue(usage("status = opne").problem().detail().contains("opne"));
            usage("status != opne");
        }

        @Test
        void anObjectWhoseTypeHasNoOrderForTheFieldDoesNotMatch() {
            var loop = new FieldData("loop", Map.of("status", "done", "title", "x"), Map.of());
            assertFalse(matches("status <= done", loop));
            assertTrue(matches("status = done", loop));
        }

        @Test
        void orderingAFieldWithoutOrderIsAUsageError() {
            usage("title < b");
            usage("callable < true");
            usage("vars.phase > P1");
        }
    }
}
