package com.gft.tsbo.agenttools.common.domain.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FieldPathAndGlobTest {

    private static final Map<String, Object> FRONTMATTER = Map.of(
            "labels", List.of("parser", "core"),
            "refs", List.of(Map.of("id", "SPEC-1", "rel", "depends-on"), Map.of("id", "ADR-1", "rel", "implements")));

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
        assertEquals(rel, FieldPath.schema(schema, "refs.rel").orElseThrow());
        assertTrue(FieldPath.schema(schema, "vars.anything").isEmpty());
    }
}
