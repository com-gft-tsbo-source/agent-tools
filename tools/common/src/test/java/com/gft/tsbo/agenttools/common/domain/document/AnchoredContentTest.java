package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AnchoredContentTest {

    @Test
    void theHashOfUtf8IsTheOneOfItsTextWithLf() throws Exception {
        for (var text : List.of("", "a", "a\n", "a\r\nb\r\n", "a\r\r\nb\r", "\u00e4\u2713\n", "x\r\n".repeat(9000))) {
            var expected = sha256(text.replace("\r\n", "\n").getBytes(StandardCharsets.UTF_8));
            assertEquals(expected, AnchoredContent.of(bytes(text)).hash());
            assertEquals(Optional.of(expected), EvidenceAnchor.hash(bytes(text), null));
            assertEquals(Optional.of(expected), EvidenceAnchor.hash(text, null));
        }
    }

    @Test
    void aRangeIsHashedAsItsLinesEachEndingInLf() throws Exception {
        for (var text : List.of("a\nb\nc\n", "a\nb\nc", "a\r\nb\r\nc")) {
            assertEquals(Optional.of(sha256(bytes("b\nc\n"))), EvidenceAnchor.hash(bytes(text), "2-3"));
            assertEquals(Optional.of(sha256(bytes("a\n"))), EvidenceAnchor.hash(bytes(text), "1"));
            assertEquals(Optional.empty(), EvidenceAnchor.hash(bytes(text), "3-4"));
        }
        assertEquals(Optional.empty(), EvidenceAnchor.hash(bytes("a\n"), "0"));
    }

    @Test
    void aFileThatIsNotUtf8HasLinesAndAHash() throws Exception {
        byte[] latin1 = "Gr\u00fc\u00dfe\r\nzwei\n".getBytes(StandardCharsets.ISO_8859_1);

        var content = AnchoredContent.of(latin1);

        assertEquals(sha256("Gr\u00fc\u00dfe\nzwei\n".getBytes(StandardCharsets.ISO_8859_1)), content.hash());
        assertEquals(2, content.lines());
        assertEquals(latin1.length, content.size());
        assertEquals(Optional.of(sha256(bytes("zwei\n"))), EvidenceAnchor.hash(latin1, "2"));
    }

    @Test
    void aBinaryFileIsHashedAsItIsAndHasNoLines() throws Exception {
        byte[] binary = bytes("a\r\n\0b\r\n");

        var content = AnchoredContent.of(binary);

        assertTrue(content.binary());
        assertNull(content.lines());
        assertEquals(sha256(binary), content.hash());
        assertEquals(Optional.empty(), EvidenceAnchor.hash(binary, "1"));
        assertEquals(false, AnchoredContent.of(bytes("x".repeat(8000) + "\0")).binary(), "the NUL comes too late");
    }

    @Test
    void linesCountALastOneWithoutALineEnd() {
        assertEquals(List.of(0L, 1L, 1L, 2L), List.of(AnchoredContent.of(bytes("")).lines(),
                AnchoredContent.of(bytes("a")).lines(), AnchoredContent.of(bytes("a\n")).lines(),
                AnchoredContent.of(bytes("a\nb")).lines()));
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String sha256(byte[] bytes) throws Exception {
        return "sha256:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
