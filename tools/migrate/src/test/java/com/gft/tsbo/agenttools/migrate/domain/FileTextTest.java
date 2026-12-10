package com.gft.tsbo.agenttools.migrate.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FileTextTest {

    @Test
    void cutsTheFrontmatterIntoItsTopLevelFieldsAndKeepsTheBodyAsItIs() {
        var text = FileText.of("---\nid: T-1\nrefs:\n  - id: X\n    rel: input\nlabels: []\n---\n# Body\n\nText.\n");

        assertEquals(List.of(new FileText.Block("id", "id: T-1\n"),
                new FileText.Block("refs", "refs:\n  - id: X\n    rel: input\n"),
                new FileText.Block("labels", "labels: []\n")), text.blocks());
        assertEquals("# Body\n\nText.\n", text.body());
    }

    @Test
    void aFileWithoutAFrontmatterIsAllBody() {
        assertEquals(new FileText(List.of(), "# Only\n"), FileText.of("# Only\n"));
        assertEquals(new FileText(List.of(), "---\nid: T-1\n"), FileText.of("---\nid: T-1\n"));
    }

    @Test
    void findsAReplacementCharacter() {
        assertTrue(FileText.hasReplacementCharacter("a \uFFFD b"));
        assertFalse(FileText.hasReplacementCharacter("a b"));
    }
}
