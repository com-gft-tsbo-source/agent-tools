package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.DocumentFormatException;
import com.gft.tsbo.agenttools.common.domain.MarkdownOutline;
import com.gft.tsbo.agenttools.common.port.MarkdownParser;
import com.gft.tsbo.agenttools.common.port.YamlCodec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes Documents: a {@code ---} fenced YAML frontmatter followed by a Markdown body.
 * A text that does not start with {@code ---} is a Document without frontmatter.
 */
public final class DocumentCodec {

    private static final String FENCE = "---";
    private static final List<String> REF_KEYS = List.of("id", "rel", "name");
    private static final List<String> IO_KEYS = List.of("name", "id", "path", "glob", "type", "kind", "mode",
            "min-status");

    private final YamlCodec yaml;
    private final MarkdownParser markdown;

    public DocumentCodec(YamlCodec yaml, MarkdownParser markdown) {
        this.yaml = yaml;
        this.markdown = markdown;
    }

    /** @throws DocumentFormatException when the frontmatter is unclosed, not YAML, or not a mapping */
    public Document parse(String text) {
        if (text.startsWith("﻿")) {
            text = text.substring(1);
        }
        int firstEnd = lineEnd(text, 0);
        if (!line(text, 0, firstEnd).equals(FENCE)) {
            return new Document(Map.of(), text);
        }
        int start = next(text, firstEnd);
        for (int pos = start; pos < text.length(); ) {
            int end = lineEnd(text, pos);
            if (line(text, pos, end).equals(FENCE)) {
                return new Document(frontmatter(text.substring(start, pos)), text.substring(next(text, end)));
            }
            pos = end + 1;
        }
        throw new DocumentFormatException("The frontmatter opened by '---' on line 1 is never closed.");
    }

    public String format(Document document) {
        if (document.frontmatter().isEmpty()) {
            return document.body();
        }
        return FENCE + "\n" + yaml.write(ordered(document.frontmatter())) + FENCE + "\n" + document.body();
    }

    /** The frontmatter with the keys of each {@code refs}, {@code inputs} and {@code outputs} entry in their fixed order. */
    private static Map<String, Object> ordered(Map<String, Object> frontmatter) {
        var out = new LinkedHashMap<String, Object>(frontmatter);
        out.computeIfPresent("refs", (k, v) -> entries(v, REF_KEYS));
        out.computeIfPresent("inputs", (k, v) -> entries(v, IO_KEYS));
        out.computeIfPresent("outputs", (k, v) -> entries(v, IO_KEYS));
        return out;
    }

    private static Object entries(Object value, List<String> keys) {
        if (!(value instanceof List<?> list)) {
            return value;
        }
        var out = new ArrayList<Object>(list.size());
        for (var item : list) {
            if (item instanceof Map<?, ?> map) {
                var entry = new LinkedHashMap<Object, Object>();
                keys.stream().filter(map::containsKey).forEach(key -> entry.put(key, map.get(key)));
                map.forEach(entry::putIfAbsent);
                out.add(entry);
            } else {
                out.add(item);
            }
        }
        return out;
    }

    public MarkdownOutline outline(Document document) {
        return markdown.outline(document.body());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> frontmatter(String text) {
        Object tree;
        try {
            tree = yaml.parse(text);
        } catch (IllegalArgumentException e) {
            throw new DocumentFormatException("The frontmatter is not valid YAML: " + e.getMessage(), e);
        }
        if (tree == null) {
            return Map.of();
        }
        if (!(tree instanceof Map<?, ?> map)) {
            throw new DocumentFormatException("The frontmatter is not a YAML mapping.");
        }
        return new LinkedHashMap<>((Map<String, Object>) map);
    }

    /** Index of the line break ending the line that starts at {@code pos}, or the text length. */
    private static int lineEnd(String text, int pos) {
        int nl = text.indexOf('\n', pos);
        return nl < 0 ? text.length() : nl;
    }

    private static int next(String text, int lineEnd) {
        return Math.min(lineEnd + 1, text.length());
    }

    private static String line(String text, int start, int end) {
        var line = text.substring(start, end);
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }
}
