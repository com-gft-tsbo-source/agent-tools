package com.gft.tsbo.agenttools.common.domain.document;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * An {@code evidence} entry: a location in Legacy or Target Source a Document's claims rest on.
 *
 * @param name  optional; cited in the body as {@code [text][name]}
 * @param path  relative to the Workspace root
 * @param lines {@code "42"} or {@code "10-42"}, 1-based and inclusive; {@code null} means the whole file
 * @param hash  {@code sha256:<hex>} of the anchored lines, LF-normalised; filled in by the Tool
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
     * The hash of the anchored text in {@code fileText}.
     *
     * @return empty when the range lies outside the file
     */
    public static Optional<String> hash(String fileText, String lines) {
        String text = fileText.replace("\r\n", "\n");
        if (lines != null) {
            var range = range(lines);
            if (range.isEmpty()) {
                return Optional.empty();
            }
            String[] all = text.split("\n", -1);
            int count = text.endsWith("\n") ? all.length - 1 : all.length;
            if (range.get()[1] > count) {
                return Optional.empty();
            }
            var sb = new StringBuilder();
            for (int i = range.get()[0] - 1; i < range.get()[1]; i++) {
                sb.append(all[i]).append('\n');
            }
            text = sb.toString();
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return Optional.of("sha256:" + HexFormat.of().formatHex(digest));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every JDK", e);
        }
    }
}
