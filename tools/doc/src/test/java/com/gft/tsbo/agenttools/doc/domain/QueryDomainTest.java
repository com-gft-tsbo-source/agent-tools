package com.gft.tsbo.agenttools.doc.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QueryDomainTest {

    private static final Map<String, Object> FRONTMATTER = Map.of(
            "status", "draft",
            "labels", List.of("parser", "core"),
            "refs", List.of(Map.of("id", "SPEC-1", "rel", "depends-on"), Map.of("id", "ADR-1", "rel", "implements")),
            "evidence", List.of(Map.of("path", "src/a/parser.c", "lines", "10-20"), Map.of("path", "README.md")));

    @Test
    void globsMatchWithinAndAcrossSegments() {
        assertTrue(Glob.of("src/*/parser.c").matches("src/a/parser.c"));
        assertFalse(Glob.of("src/*.c").matches("src/a/parser.c"));
        assertTrue(Glob.of("src/**/*.c").matches("src/a/parser.c"));
        assertTrue(Glob.of("**/README.md").matches("README.md"));
        assertTrue(Glob.of("{ADR,SPEC}-?").matches("ADR-1"));
        assertTrue(Glob.of("a.b(c)").matches("a.b(c)"));
    }

    @Test
    void fieldPathsWalkListsAndTheSchema() {
        assertEquals(List.of("depends-on", "implements"), FieldPath.values(FRONTMATTER, "refs.rel"));
        assertEquals(List.of(), FieldPath.values(FRONTMATTER, "refs.missing"));
        var rel = Schema.ofType("string");
        var refs = new Schema("array", null, Map.of(), List.of(), new Schema("object", null, Map.of("rel", rel),
                List.of(), null, List.of(), null, null, false), List.of(), null, null, false);
        var schema = new Schema("object", null, Map.of("refs", refs, "vars", Schema.ofType("object")), List.of(),
                null, List.of(), null, null, false);
        assertTrue(FieldPath.declared(schema, "refs.rel"));
        assertFalse(FieldPath.declared(schema, "refs.colour"));
        assertTrue(FieldPath.declared(schema, "vars.anything"));
    }

    @Test
    void conditionsParseAndMatchListsAnyElement() {
        assertEquals(Optional.empty(), Condition.parse("no operator"));
        assertTrue(Condition.parse("labels=core").orElseThrow().matches(FRONTMATTER));
        assertFalse(Condition.parse("labels!=core").orElseThrow().matches(FRONTMATTER));
        assertTrue(Condition.parse("labels!=ui").orElseThrow().matches(FRONTMATTER));
        assertTrue(Condition.parse("refs.rel~impl*").orElseThrow().matches(FRONTMATTER));
        assertTrue(Condition.parse("kind!=note").orElseThrow().matches(FRONTMATTER));
        assertEquals("a=b", Condition.parse("title=a=b").orElseThrow().value());
    }

    @Test
    void coverageOverlapsLinesAndTreatsAnAnchorWithoutLinesAsTheWholeFile() {
        assertTrue(Coverage.parse("src/**").orElseThrow().matches(FRONTMATTER));
        assertTrue(Coverage.parse("src/a/parser.c:5-10").orElseThrow().matches(FRONTMATTER));
        assertFalse(Coverage.parse("src/a/parser.c:21").orElseThrow().matches(FRONTMATTER));
        assertTrue(Coverage.parse("README.md:999").orElseThrow().matches(FRONTMATTER));
        assertEquals(Optional.empty(), Coverage.parse("src/a.c:9-1"));
    }

    @Test
    void theQueryLeavesOutSupersededUnlessAskedAndFollowsReferences() {
        var query = new DocumentQuery(Set.of(), Set.of(), List.of(), Set.of("ADR-1"), "implements", null, null);
        assertTrue(query.matches("SPEC-9", "SPEC-0009", "spec", FRONTMATTER));
        var superseded = Map.<String, Object>of("status", "superseded");
        assertFalse(new DocumentQuery(Set.of(), Set.of(), List.of(), null, null, null, null)
                .matches("S", "S-1", "spec", superseded));
        assertTrue(new DocumentQuery(Set.of(), Set.of("superseded"), List.of(), null, null, null, null)
                .matches("S", "S-1", "spec", superseded));
    }
}
