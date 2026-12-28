package com.gft.tsbo.agenttools.common.domain.document;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;

/**
 * The content of a source file as an Evidence Anchor sees it, whatever its encoding (Scans and build units item 3):
 * its hash is taken over its bytes with CRLF read as LF. A file with a NUL byte in its first {@value #PROBE} bytes is
 * binary: hashed as it is, without lines.
 *
 * @param hash   {@code sha256:<hex>}
 * @param size   in bytes, as stored
 * @param lines  the number of lines, a last one without a line end included; {@code null} for a binary file
 * @param binary whether the file is binary
 */
public record AnchoredContent(String hash, long size, Long lines, boolean binary) {

    private static final int PROBE = 8000;

    /** Reads {@code in} to its end, without keeping the content, and leaves it open. */
    public static AnchoredContent of(InputStream in) throws IOException {
        byte[] head = in.readNBytes(PROBE);
        if (isBinary(head)) {
            var digest = sha256();
            digest.update(head);
            long size = head.length;
            var buffer = new byte[8192];
            for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
                digest.update(buffer, 0, n);
                size += n;
            }
            return new AnchoredContent(format(digest), size, null, true);
        }
        var text = new Lines(null);
        text.add(head, head.length);
        var buffer = new byte[8192];
        for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
            text.add(buffer, n);
        }
        text.end();
        return new AnchoredContent(format(text.digest), text.size, text.size == 0 ? 0 : text.count(), false);
    }

    /**
     * The hash of the lines {@code [first, last]} of a file.
     *
     * @return empty when the range lies outside the file, as every range of a binary file does
     */
    static Optional<String> hash(byte[] file, int[] range) {
        return isBinary(Arrays.copyOf(file, Math.min(file.length, PROBE))) ? Optional.empty() : hashText(file, range);
    }

    /** The hash of {@code [first, last]} of what is known to be text; {@code null} for all of it. */
    static Optional<String> hashText(byte[] text, int[] range) {
        var lines = new Lines(range);
        lines.add(text, text.length);
        lines.end();
        return range != null && range[1] > lines.count() ? Optional.empty() : Optional.of(format(lines.digest));
    }

    static AnchoredContent of(byte[] file) {
        try {
            return of(new ByteArrayInputStream(file));
        } catch (IOException e) {
            throw new UncheckedIOException("Reading from memory", e);
        }
    }

    private static boolean isBinary(byte[] head) {
        for (byte b : head) {
            if (b == 0) {
                return true;
            }
        }
        return false;
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every JDK", e);
        }
    }

    private static String format(MessageDigest digest) {
        return "sha256:" + HexFormat.of().formatHex(digest.digest());
    }

    /** Digests bytes with CRLF as LF, all of them or the lines of a range, each of which ends in LF. */
    private static final class Lines {

        private final MessageDigest digest = sha256();
        private final int[] range;
        private final byte[] pending = new byte[8192];
        private int filled;
        private long size;
        private long line = 1;
        private boolean carriageReturn;
        private boolean ended;

        Lines(int[] range) {
            this.range = range;
        }

        void add(byte[] bytes, int length) {
            size += length;
            for (int i = 0; i < length; i++) {
                byte b = bytes[i];
                if (carriageReturn && b != '\n') {
                    put((byte) '\r');
                }
                carriageReturn = b == '\r';
                if (!carriageReturn) {
                    put(b);
                }
            }
        }

        /** Ends a last line without a line end, when the range has it. */
        void end() {
            if (carriageReturn) {
                put((byte) '\r');
            }
            if (range != null && !ended && inRange()) {
                append((byte) '\n');
            }
            digest.update(pending, 0, filled);
        }

        long count() {
            return ended ? line - 1 : line;
        }

        private void put(byte b) {
            if (inRange()) {
                append(b);
            }
            ended = b == '\n';
            if (ended) {
                line++;
            }
        }

        private boolean inRange() {
            return range == null || line >= range[0] && line <= range[1];
        }

        private void append(byte b) {
            if (filled == pending.length) {
                digest.update(pending);
                filled = 0;
            }
            pending[filled++] = b;
        }
    }
}
