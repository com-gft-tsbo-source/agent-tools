package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.filter.FieldData;
import com.gft.tsbo.agenttools.common.domain.filter.FilterExpression;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QueryDomainTest {

    private static final Set<String> SUPERSEDED = Set.of("superseded");

    private static final Map<String, Object> FRONTMATTER = Map.of(
            "status", "draft",
            "labels", List.of("parser", "core"),
            "refs", List.of(Map.of("id", "SPEC-1", "rel", "depends-on"), Map.of("id", "ADR-1", "rel", "implements")),
            "evidence", List.of(Map.of("path", "src/a/parser.c", "lines", "10-20"), Map.of("path", "README.md")));

    @Test
    void coverageOverlapsLinesAndTreatsAnAnchorWithoutLinesAsTheWholeFile() {
        assertTrue(Coverage.parse("src/**").orElseThrow().matches(FRONTMATTER));
        assertTrue(Coverage.parse("src/a/parser.c:5-10").orElseThrow().matches(FRONTMATTER));
        assertFalse(Coverage.parse("src/a/parser.c:21").orElseThrow().matches(FRONTMATTER));
        assertTrue(Coverage.parse("README.md:999").orElseThrow().matches(FRONTMATTER));
        assertEquals(Optional.empty(), Coverage.parse("src/a.c:9-1"));
    }

    @Test
    void theQueryLeavesOutSupersededUnlessAllAndFollowsReferences() {
        var none = FilterExpression.of(List.of(), List.of(), Clock.systemUTC());
        var query = new DocumentQuery(Set.of(), none, false, SUPERSEDED, Set.of("ADR-1"), "implements", null, null);
        assertTrue(query.matches("SPEC-9", "SPEC-0009", fields(FRONTMATTER)));
        var superseded = fields(Map.of("status", "superseded"));
        assertFalse(new DocumentQuery(Set.of(), none, false, SUPERSEDED, null, null, null, null)
                .matches("S", "S-1", superseded));
        assertTrue(new DocumentQuery(Set.of(), none, true, SUPERSEDED, null, null, null, null)
                .matches("S", "S-1", superseded));
    }

    @Test
    void theHiddenStatusesAreTheCallersAndAllShowsThem() {
        var none = FilterExpression.of(List.of(), List.of(), Clock.systemUTC());
        var withdrawn = fields(Map.of("status", "withdrawn"));
        var hidden = Set.of("withdrawn");
        assertFalse(new DocumentQuery(Set.of(), none, false, hidden, null, null, null, null)
                .matches("W", "W-1", withdrawn));
        assertTrue(new DocumentQuery(Set.of(), none, true, hidden, null, null, null, null)
                .matches("W", "W-1", withdrawn));
        assertTrue(new DocumentQuery(Set.of(), none, false, hidden, null, null, null, null)
                .matches("S", "S-1", fields(Map.of("status", "superseded"))), "superseded is not hidden here");
    }

    private static FieldData fields(Map<String, Object> frontmatter) {
        return new FieldData("spec", frontmatter, Map.of());
    }
}
