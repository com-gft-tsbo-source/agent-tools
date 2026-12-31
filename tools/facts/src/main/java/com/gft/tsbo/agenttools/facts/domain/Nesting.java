package com.gft.tsbo.agenttools.facts.domain;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;

/**
 * Where the body of a container ends in one file (Detailing the Extractors for source languages): found by braces or by
 * indentation, both without what the Extractor ignores.
 */
public final class Nesting {

    /** How an Extractor finds the bodies. */
    public enum By {
        BRACES, INDENTATION;

        /** As a declaration names it; {@code null} when it names none. */
        static By of(Object key) {
            return key == null ? null : valueOf(String.valueOf(key).toUpperCase(Locale.ROOT));
        }
    }

    /** The body of a container, the characters {@code [start, end)}. */
    public record Body(int start, int end) {

        public boolean contains(int offset) {
            return start <= offset && offset < end;
        }
    }

    private final String text;
    private final NavigableMap<Integer, Integer> ignored;
    /** The closing brace of each opening one; {@code null} when indentation counts. */
    private final Map<Integer, Integer> braces;

    /** @param ignored the regions to ignore, by their start, with their end */
    public Nesting(By by, String text, NavigableMap<Integer, Integer> ignored) {
        this.text = text;
        this.ignored = ignored;
        this.braces = by == By.BRACES ? braces() : null;
    }

    /** The pairs of braces; {@code null} when they do not balance, so that indentation has to do. */
    private Map<Integer, Integer> braces() {
        var pairs = new HashMap<Integer, Integer>();
        var open = new ArrayDeque<Integer>();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            var region = ignored.get(i);
            if (region != null) {
                i = region - 1;
            } else if (c == '{') {
                open.push(i);
            } else if (c == '}') {
                if (open.isEmpty()) {
                    return null;
                }
                pairs.put(open.pop(), i);
            }
        }
        return open.isEmpty() ? pairs : null;
    }

    /**
     * The body of a container whose head is {@code [start, end)}. With braces the head ends in the opening one, and one
     * that does not has no body; else the body is all that is indented deeper than the head's first line.
     *
     * @return {@code null} without a body
     */
    public Body body(int start, int end) {
        if (braces != null) {
            var close = text.charAt(end - 1) == '{' ? braces.get(end - 1) : null;
            return close == null ? null : new Body(end, close);
        }
        int head = indentation(text.lastIndexOf('\n', start - 1) + 1);
        int line = text.indexOf('\n', end - 1) + 1;
        while (line > 0 && line < text.length()) {
            int next = text.indexOf('\n', line);
            int first = line;
            while (first < text.length() && isBlank(text.charAt(first))) {
                first++;
            }
            boolean empty = first == text.length() || text.charAt(first) == '\n' || text.charAt(first) == '\r';
            if (!empty && !isIgnored(first) && indentation(line) <= head) {
                return new Body(end, line);
            }
            line = next + 1;
        }
        return new Body(end, text.length());
    }

    private boolean isIgnored(int offset) {
        var region = ignored.floorEntry(offset);
        return region != null && region.getValue() > offset;
    }

    /** As Python counts: a tab goes to the next multiple of eight. */
    private int indentation(int line) {
        int column = 0;
        for (int i = line; i < text.length() && isBlank(text.charAt(i)); i++) {
            column = text.charAt(i) == '\t' ? (column / 8 + 1) * 8 : column + 1;
        }
        return column;
    }

    private static boolean isBlank(char c) {
        return c == ' ' || c == '\t' || c == '\f';
    }
}
