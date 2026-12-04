package com.gft.tsbo.agenttools.common.domain.contract;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SchemaValidationTest {

    private static Schema schema(boolean closed) {
        return SchemaTrees.toSchema(Map.of("type", "object", "additionalProperties", !closed,
                "properties", Map.of("title", Map.of("type", "string"))));
    }

    @Test
    void aClosedObjectRefusesKeysItDoesNotDeclare() {
        assertEquals(List.of("body has no [bogus, items]; it takes [title]."),
                SchemaValidation.validate(schema(true),
                        new TreeMap<>(Map.of("title", "T", "bogus", 1L, "items", List.of())), "body"));
    }

    @Test
    void anOpenObjectTakesAnyKey() {
        assertEquals(List.of(), SchemaValidation.validate(schema(false), Map.of("title", "T", "bogus", 1L), "body"));
    }

    @Nested
    class MinItems {

        private final Schema tags = SchemaTrees.toSchema(Map.of("type", "array", "minItems", 2L,
                "items", Map.of("type", "string")));

        @Test
        void anArrayShorterThanMinItemsIsRefused() {
            assertEquals(List.of("body.tags must have at least 2 items, not 0."),
                    SchemaValidation.validate(tags, List.of(), "body.tags"));
            assertEquals(List.of("body.tags must have at least 2 items, not 1."),
                    SchemaValidation.validate(tags, List.of("a"), "body.tags"));
        }

        @Test
        void anArrayOfMinItemsOrMorePasses() {
            assertEquals(List.of(), SchemaValidation.validate(tags, List.of("a", "b"), "body.tags"));
            assertEquals(List.of(), SchemaValidation.validate(tags, List.of("a", "b", "c"), "body.tags"));
        }

        @Test
        void oneItemIsNamedInTheSingular() {
            var one = SchemaTrees.toSchema(Map.of("type", "array", "minItems", 1L));
            assertEquals(List.of("body must have at least 1 item, not 0."),
                    SchemaValidation.validate(one, List.of(), "body"));
        }

        @Test
        void nestedArraysAreCheckedAtAnyDepth() {
            var nested = SchemaTrees.toSchema(Map.of("type", "object", "properties", Map.of("groups",
                    Map.of("type", "array", "items", Map.of("type", "array", "minItems", 1L)))));
            assertEquals(List.of("body.groups[1] must have at least 1 item, not 0."),
                    SchemaValidation.validate(nested, Map.of("groups", List.of(List.of("a"), List.of())), "body"));
        }
    }

    @Nested
    class AnyOf {

        private final Schema source = SchemaTrees.toSchema(Map.of("type", "object",
                "properties", Map.of("url", Map.of("type", "string"), "path", Map.of("type", "string")),
                "anyOf", List.of(Map.of("required", List.of("url")), Map.of("required", List.of("path")))));

        @Test
        void anObjectMatchingNoBranchIsRefusedNamingEachBranch() {
            assertEquals(List.of("body matches none of its anyOf schemas: body.url is required; "
                    + "body.path is required."), SchemaValidation.validate(source, Map.of(), "body"));
        }

        @Test
        void anObjectMatchingOneOrBothBranchesPasses() {
            assertEquals(List.of(), SchemaValidation.validate(source, Map.of("url", "https://x"), "body"));
            assertEquals(List.of(), SchemaValidation.validate(source, Map.of("path", "a.md"), "body"));
            assertEquals(List.of(), SchemaValidation.validate(source, Map.of("url", "https://x", "path", "a.md"),
                    "body"));
        }

        @Test
        void theOwnRulesStillApplyBesideAnyOf() {
            assertEquals(List.of("body.url must be a string, not 1."),
                    SchemaValidation.validate(source, Map.of("url", 1L), "body"));
        }

        @Test
        void branchesAreCheckedForArrayItems() {
            var sources = SchemaTrees.toSchema(Map.of("type", "array", "items", Map.of("type", "object",
                    "anyOf", List.of(Map.of("required", List.of("url")), Map.of("required", List.of("path"))))));
            assertEquals(List.of("body[1] matches none of its anyOf schemas: body[1].url is required; "
                    + "body[1].path is required."),
                    SchemaValidation.validate(sources, List.of(Map.of("url", "u"), Map.of("title", "t")), "body"));
        }

        @Test
        void refsInsideABranchAreResolved() {
            var root = Map.of("$defs", Map.of("needs-url", Map.of("required", List.of("url"))),
                    "type", "object", "anyOf", List.of(Map.of("$ref", "#/$defs/needs-url")));
            var violations = new java.util.ArrayList<String>();
            var schema = SchemaTrees.toSchema(SchemaTrees.resolveRefs(root, violations));
            assertEquals(List.of(), violations);
            assertEquals(List.of("body matches none of its anyOf schemas: body.url is required."),
                    SchemaValidation.validate(schema, Map.of(), "body"));
        }
    }

    @Nested
    class IfThen {

        /** A field allowed only beside one value of another, as reopen-to beside verdict changes-requested. */
        private final Schema report = SchemaTrees.toSchema(Map.of("type", "object",
                "properties", Map.of("verdict", Map.of("type", "string"), "reopen-to", Map.of("type", "string")),
                "if", Map.of("required", List.of("reopen-to")),
                "then", Map.of("properties", Map.of("verdict", Map.of("enum", List.of("changes-requested"))))));

        @Test
        void aValueMatchingIfMustMatchThen() {
            assertEquals(List.of("body.verdict must be one of [changes-requested], not approved."),
                    SchemaValidation.validate(report, Map.of("verdict", "approved", "reopen-to", "draft"), "body"));
        }

        @Test
        void aValueMatchingThenOrNotIfPasses() {
            assertEquals(List.of(), SchemaValidation.validate(report,
                    Map.of("verdict", "changes-requested", "reopen-to", "draft"), "body"));
            assertEquals(List.of(), SchemaValidation.validate(report, Map.of("verdict", "approved"), "body"));
        }
    }

    @Nested
    class RequiredFrom {

        /** A note whose sources are required, and not empty, from review on. */
        private final Schema note = SchemaTrees.toSchema(Map.of("type", "object",
                "properties", Map.of(
                        "status", Map.of("type", "string", "enum", List.of("draft", "review", "approved")),
                        "sources", Map.of("type", "array", "minItems", 1L, "x-required-from", "review",
                                "items", Map.of("type", "object", "required", List.of("title")))),
                "required", List.of("sources")));

        @Test
        void isKeptFromTheTree() {
            assertEquals("review", note.properties().get("sources").requiredFrom());
            assertEquals(null, note.properties().get("status").requiredFrom());
        }

        @Test
        void beforeTheStatusTheFieldMayBeMissingOrEmpty() {
            assertEquals(List.of(), SchemaValidation.validate(note, Map.of("status", "draft"), "fm"));
            assertEquals(List.of(), SchemaValidation.validate(note,
                    Map.of("status", "draft", "sources", List.of()), "fm"));
        }

        @Test
        void aStatusOutsideTheEnumOrNoneCountsAsBefore() {
            assertEquals(List.of(), SchemaValidation.validate(note, Map.of(), "fm"));
            assertEquals(List.of("fm.status must be one of [draft, review, approved], not open."),
                    SchemaValidation.validate(note, Map.of("status", "open"), "fm"));
        }

        @Test
        void atAndAfterTheStatusRequiredAndMinItemsApply() {
            assertEquals(List.of("fm.sources is required."),
                    SchemaValidation.validate(note, Map.of("status", "review"), "fm"));
            assertEquals(List.of("fm.sources must have at least 1 item, not 0."),
                    SchemaValidation.validate(note, Map.of("status", "approved", "sources", List.of()), "fm"));
            assertEquals(List.of(), SchemaValidation.validate(note,
                    Map.of("status", "review", "sources", List.of(Map.of("title", "T"))), "fm"));
        }

        @Test
        void theRulesOfItemsStillApplyBeforeTheStatus() {
            assertEquals(List.of("fm.sources[0].title is required."), SchemaValidation.validate(note,
                    Map.of("status", "draft", "sources", List.of(Map.of())), "fm"));
        }
    }
}
