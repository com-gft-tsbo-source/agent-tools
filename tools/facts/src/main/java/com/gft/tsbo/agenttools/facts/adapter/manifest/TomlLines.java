package com.gft.tsbo.agenttools.facts.adapter.manifest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The entries of a TOML file line by line, as far as manifests need them: tables, texts, lists of texts over several
 * lines and the texts of inline tables. Not a TOML parser: it checks nothing and skips what it does not know.
 */
final class TomlLines {

    /** A quoted text and its line. */
    record Text(String value, int line) {
    }

    /**
     * @param table the table it is in, dotted, without quotes; empty at the top
     * @param key   without quotes, dotted keys as written
     * @param raw   the value as written, without comments
     * @param texts the quoted texts in the value
     */
    record Entry(String table, String key, String raw, int line, List<Text> texts) {

        /** The value as a text, or {@code null} when it is none. */
        String text() {
            return texts.size() == 1 && (raw.startsWith("\"") || raw.startsWith("'")) ? texts.getFirst().value() : null;
        }

        /** The text of {@code name} in an inline table, or {@code null}. */
        String inline(String name) {
            var m = Pattern.compile("[{,]\\s*" + name + "\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')").matcher(raw);
            return !raw.startsWith("{") || !m.find() ? null : m.group(1) != null ? m.group(1) : m.group(2);
        }

        /** Whether {@code name} is true in an inline table. */
        boolean inlineTrue(String name) {
            return raw.startsWith("{") && Pattern.compile("[{,]\\s*" + name + "\\s*=\\s*true\\b").matcher(raw).find();
        }
    }

    private static final Pattern TABLE = Pattern.compile("\\[\\[?\\s*([^\\]]+?)\\s*]]?");
    private static final Pattern KEY = Pattern.compile("((?:[A-Za-z0-9_.-]|\"[^\"]*\"|'[^']*'|\\s*\\.\\s*)+?)\\s*=\\s*(.*)",
            Pattern.DOTALL);

    private TomlLines() {
    }

    static List<Entry> of(byte[] toml) {
        var entries = new ArrayList<Entry>();
        var lines = new String(toml, StandardCharsets.UTF_8).split("\n", -1);
        var table = "";
        for (int i = 0; i < lines.length; i++) {
            var line = withoutComment(lines[i]).strip();
            var header = TABLE.matcher(line);
            if (header.matches()) {
                table = unquoted(header.group(1));
                continue;
            }
            var pair = KEY.matcher(line);
            if (!pair.matches()) {
                continue;
            }
            int start = i + 1;
            var texts = new ArrayList<Text>();
            var raw = new StringBuilder(pair.group(2));
            var delimiter = raw.length() < 3 ? "" : raw.substring(0, 3);
            if (delimiter.equals("\"\"\"") || delimiter.equals("'''")) {
                // A text over several lines: no manifest key needed here has one.
                while (raw.indexOf(delimiter, 3) < 0 && i + 1 < lines.length) {
                    raw.append('\n').append(lines[++i]);
                }
                entries.add(new Entry(table, unquoted(pair.group(1)), raw.toString(), start, List.of()));
                continue;
            }
            addTexts(pair.group(2), start, texts);
            while (openBrackets(raw.toString()) > 0 && i + 1 < lines.length) {
                var next = withoutComment(lines[++i]).strip();
                addTexts(next, i + 1, texts);
                raw.append(' ').append(next);
            }
            entries.add(new Entry(table, unquoted(pair.group(1)), raw.toString(), start, List.copyOf(texts)));
        }
        return entries;
    }

    private static String unquoted(String key) {
        return key.replaceAll("[\"']", "").replaceAll("\\s*\\.\\s*", ".").strip();
    }

    private static void addTexts(String part, int line, List<Text> texts) {
        scan(part, (at, end, quoted) -> {
            if (quoted) {
                texts.add(new Text(part.substring(at, end), line));
            }
            return true;
        });
    }

    private static int openBrackets(String raw) {
        var open = new int[1];
        scan(raw, (at, end, quoted) -> {
            if (!quoted) {
                open[0] += raw.charAt(at) == '[' || raw.charAt(at) == '{' ? 1
                        : raw.charAt(at) == ']' || raw.charAt(at) == '}' ? -1 : 0;
            }
            return true;
        });
        return open[0];
    }

    private static String withoutComment(String line) {
        var end = new int[] {line.length()};
        scan(line, (at, to, quoted) -> {
            if (!quoted && line.charAt(at) == '#') {
                end[0] = at;
                return false;
            }
            return true;
        });
        return line.substring(0, end[0]);
    }

    @FunctionalInterface
    private interface Piece {
        /** @return whether to go on */
        boolean take(int start, int end, boolean quoted);
    }

    /** Walks over a line: each character outside quotes, each quoted text without its quotes. */
    private static void scan(String line, Piece piece) {
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            int end = i;
            boolean quoted = c == '"' || c == '\'';
            if (quoted) {
                end = i + 1;
                while (end < line.length() && line.charAt(end) != c) {
                    end += c == '"' && line.charAt(end) == '\\' ? 2 : 1;
                }
                end = Math.min(end, line.length());
            }
            if (!piece.take(quoted ? i + 1 : i, quoted ? end : i + 1, quoted)) {
                return;
            }
            i = Math.max(i, end);
        }
    }
}
