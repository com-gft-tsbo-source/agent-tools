package com.gft.tsbo.agenttools.facts.domain;

import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** A text file as the rules of Extractors see it: CRLF read as LF, UTF-8 or else ISO 8859-1. */
public final class SourceText {

    private final byte[] bytes;
    private final String text;
    /** Where each line starts, in {@link #bytes} and in {@link #text}. */
    private final int[] byteStarts;
    private final int[] textStarts;

    public SourceText(byte[] bytes) {
        this.bytes = bytes;
        var decoded = decode(bytes).replace("\r\n", "\n");
        // A byte order mark would keep ^ from matching the first word.
        this.text = decoded.startsWith("\uFEFF") ? decoded.substring(1) : decoded;
        int lines = 1;
        for (byte b : bytes) {
            lines += b == '\n' ? 1 : 0;
        }
        byteStarts = new int[lines];
        for (int i = 0, line = 1; i < bytes.length; i++) {
            if (bytes[i] == '\n') {
                byteStarts[line++] = i + 1;
            }
        }
        textStarts = new int[lines];
        for (int line = 1; line < lines; line++) {
            textStarts[line] = text.indexOf('\n', textStarts[line - 1]) + 1;
        }
    }

    private static String decode(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }
    }

    public String text() {
        return text;
    }

    /** The location of the characters {@code [start, end)}, at least one, in the lines they are on. */
    public Location location(String path, int start, int end) {
        int first = line(start);
        int last = line(end - 1);
        var lines = first == last ? String.valueOf(first) : first + "-" + last;
        // Hashing only these lines: hashing a range of the whole file reads all of it for every Fact.
        var slice = Arrays.copyOfRange(bytes, byteStarts[first - 1],
                last < byteStarts.length ? byteStarts[last] : bytes.length);
        int count = last - first + 1;
        return new Location(path, lines, EvidenceAnchor.hash(slice, count == 1 ? "1" : "1-" + count)
                .or(() -> EvidenceAnchor.hash(bytes, lines)).orElseThrow());
    }

    /** The number of the line with the character at {@code offset}, from 1. */
    public int line(int offset) {
        int found = Arrays.binarySearch(textStarts, offset);
        return found >= 0 ? found + 1 : -found - 1;
    }
}
