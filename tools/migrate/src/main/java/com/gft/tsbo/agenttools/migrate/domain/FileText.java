package com.gft.tsbo.agenttools.migrate.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A Document file as text: its frontmatter cut into the blocks of its top-level fields, each with its lines as they
 * are, and its body. The migration's guard compares two of them byte by byte, field by field.
 *
 * @param blocks the top-level fields in file order
 * @param body   everything after the closing {@code ---} line
 */
public record FileText(List<Block> blocks, String body) {

    private static final String FENCE = "---";
    /** A line that starts a top-level field: its key at column 0, then a colon. */
    private static final Pattern KEY = Pattern.compile("^([A-Za-z0-9_-]+):(?: .*)?$");

    /**
     * One top-level field.
     *
     * @param text its lines, the key line first, each ending with a line break
     */
    public record Block(String key, String text) {
    }

    public FileText {
        blocks = List.copyOf(blocks);
    }

    /** The file cut into blocks and body; a file without a frontmatter is all body. */
    public static FileText of(String text) {
        var lines = text.split("\n", -1);
        if (lines.length < 2 || !FENCE.equals(lines[0])) {
            return new FileText(List.of(), text);
        }
        var blocks = new ArrayList<Block>();
        String key = null;
        var current = new StringBuilder();
        int i = 1;
        for (; i < lines.length; i++) {
            if (FENCE.equals(lines[i])) {
                break;
            }
            var m = KEY.matcher(lines[i]);
            if (m.matches()) {
                if (key != null) {
                    blocks.add(new Block(key, current.toString()));
                }
                key = m.group(1);
                current = new StringBuilder();
            }
            current.append(lines[i]).append('\n');
        }
        if (i >= lines.length) {
            return new FileText(List.of(), text);
        }
        if (key != null) {
            blocks.add(new Block(key, current.toString()));
        }
        var body = new StringBuilder();
        for (int j = i + 1; j < lines.length; j++) {
            body.append(lines[j]);
            if (j < lines.length - 1) {
                body.append('\n');
            }
        }
        return new FileText(blocks, body.toString());
    }

    /** The block of a field, as it is in the file. */
    public Optional<Block> block(String key) {
        return blocks.stream().filter(b -> b.key().equals(key)).findFirst();
    }

    /** Whether the text holds a U+FFFD replacement character. */
    public static boolean hasReplacementCharacter(String text) {
        return text.indexOf('\uFFFD') >= 0;
    }
}
