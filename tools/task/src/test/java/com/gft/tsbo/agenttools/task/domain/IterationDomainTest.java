package com.gft.tsbo.agenttools.task.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class IterationDomainTest {

    private final GsonJsonCodec json = new GsonJsonCodec();

    @Test
    void linesAreSplitByNewlineOrNulAndCrLfIsNormalised() {
        assertEquals(List.of(Map.of("value", "a.py"), Map.of("value", "b c.py")),
                Items.parse("a.py\r\n\r\nb c.py\n", "lines", "newline", json::parse));
        assertEquals(List.of(Map.of("value", "a b"), Map.of("value", "c\nd")),
                Items.parse("a b\0c\r\nd\0", "lines", "null", json::parse));
    }

    @Test
    void jsonlYieldsObjects() {
        assertEquals(List.of(Map.of("path", "a", "size", 3L)),
                Items.parse("{\"path\": \"a\", \"size\": 3}\n\n", "jsonl", null, json::parse));
        assertThrows(IllegalArgumentException.class, () -> Items.parse("[1]", "jsonl", null, json::parse));
    }

    @Test
    void roundsHoldABatchEach() {
        var items = List.<Map<String, Object>>of(Map.of("value", "1"), Map.of("value", "2"), Map.of("value", "3"));
        assertEquals(2, Items.rounds(items, 2).size());
        assertEquals(1, Items.rounds(items, 2).get(1).size());
        assertEquals(3, Items.rounds(items, 0).size());
    }

    @Test
    void outputsOverlapOnTheSameDocumentOrTheSameFile() {
        assertTrue(Overlap.overlaps(List.of(Map.of("id", "SPEC-1", "mode", "enrich")), List.of(Map.of("id", "SPEC-1"))));
        assertTrue(Overlap.overlaps(List.of(Map.of("path", "src/a.c")), List.of(Map.of("path", "src/a.c"))));
        assertFalse(Overlap.overlaps(List.of(Map.of("path", "src/a.c")), List.of(Map.of("path", "src/b.c"))));
        assertFalse(Overlap.overlaps(List.of(Map.of("type", "finding")), List.of(Map.of("type", "finding"))));
    }

    @Test
    void anOutputNamesAFileADocumentOrAnEnrichedDraft() {
        for (var shaped : List.<Map<String, Object>>of(Map.of("path", "a.md"), Map.of("type", "finding"),
                Map.of("type", "finding", "kind", "note"), Map.of("id", "SPEC-0001", "mode", "enrich"))) {
            assertTrue(Outputs.problem(shaped).isEmpty(), shaped.toString());
        }
        for (var broken : List.<Map<String, Object>>of(Map.of("glob", "src/**"), Map.of("path", "a", "type", "b"),
                Map.of("id", "SPEC-0001", "mode", "replace"), Map.of("kind", "note"), Map.of("path", ""))) {
            assertTrue(Outputs.problem(broken).isPresent(), broken.toString());
        }
    }
}
