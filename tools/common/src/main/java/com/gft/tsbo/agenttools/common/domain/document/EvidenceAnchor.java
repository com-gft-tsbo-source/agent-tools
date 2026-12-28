package com.gft.tsbo.agenttools.common.domain.document;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * An {@code evidence} entry: a location in Legacy or Target Source a Document's claims rest on.
 *
 * @param name  optional; cited in the body as {@code [text][name]}
 * @param path  relative to the Workspace root
 * @param lines {@code "42"} or {@code "10-42"}, 1-based and inclusive; {@code null} means the whole file
 * @param hash  {@code sha256:<hex>} of the anchored bytes, CRLF read as LF; filled in by the Tool
 */
public record EvidenceAnchor(String name, String path, String lines, String hash) {

    private static final Pattern LINES = Pattern.compile("([1-9][0-9]*)(?:-([1-9][0-9]*))?");

    /** {@code [first, last]}, or empty when {@code lines} is malformed. */
    public static Optional<int[]> range(String lines) {
        var m = LINES.matcher(lines);
        if (!m.matches()) {
            return Optional.empty();
        }
        int first = Integer.parseInt(m.group(1));
        int last = m.group(2) == null ? first : Integer.parseInt(m.group(2));
        return first <= last ? Optional.of(new int[] {first, last}) : Optional.empty();
    }

    /**
     * The hash of the anchored lines of a file, whatever its encoding (Scans and build units item 3).
     *
     * @param lines {@code null} for the whole file
     * @return empty when the range is malformed or lies outside the file; a binary file has no lines
     */
    public static Optional<String> hash(byte[] file, String lines) {
        return lines == null ? Optional.of(AnchoredContent.of(file).hash())
                : range(lines).flatMap(range -> AnchoredContent.hash(file, range));
    }

    /**
     * The hash of the anchored lines of {@code text}.
     *
     * @return empty when the range is malformed or lies outside the text
     */
    public static Optional<String> hash(String text, String lines) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        return lines == null ? AnchoredContent.hashText(bytes, null)
                : range(lines).flatMap(range -> AnchoredContent.hashText(bytes, range));
    }
}
