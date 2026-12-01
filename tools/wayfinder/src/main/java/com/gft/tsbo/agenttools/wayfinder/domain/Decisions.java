package com.gft.tsbo.agenttools.wayfinder.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * A map's Decisions so far: one {@code - [title](ticket): gist} line per resolved ticket. It is generated in the
 * roadmap store, so what it holds besides those lines is kept elsewhere: comments and blank lines are dropped, any
 * other paragraph and any bullet not linking a ticket of the chart are left over.
 *
 * @param gists      the gist of each ticket by its key, the text after {@code ): } on its line
 * @param twice      the keys of tickets with more than one line
 * @param leftover   the other paragraphs and bullets as written, separated by blank lines; empty if none
 */
public record Decisions(Map<String, String> gists, Set<String> twice, String leftover) {

    private static final Pattern COMMENT = Pattern.compile("(?s)<!--.*?-->");
    private static final Pattern LINE = Pattern.compile("^\\s*[-*+]\\s+\\[[^\\]]*\\]\\(([^)\\s]+)[^)]*\\)(.*)$");

    /**
     * The text without its lines linking a ticket of the chart, everything else as written; for a map's Out of scope,
     * whose ticket lines the roadmap store generates (Ruled-out lines in the scratch import).
     *
     * @param ticket the key of the chart's ticket a link destination names, if it names one
     */
    public static String without(String text, Function<String, Optional<String>> ticket) {
        var kept = new ArrayList<String>();
        for (var line : Markdown.lines(text)) {
            var m = LINE.matcher(line);
            if (!m.matches() || ticket.apply(m.group(1)).isEmpty()) {
                kept.add(line);
            }
        }
        return Markdown.strip(kept);
    }

    /** @param ticket the key of the chart's ticket a link destination names, if it names one */
    public static Decisions parse(String text, Function<String, Optional<String>> ticket) {
        var gists = new LinkedHashMap<String, String>();
        var twice = new LinkedHashSet<String>();
        var blocks = new ArrayList<String>();
        var block = new ArrayList<String>();
        for (var line : Markdown.lines(COMMENT.matcher(text).replaceAll(""))) {
            var m = LINE.matcher(line);
            var key = m.matches() ? ticket.apply(m.group(1)) : Optional.<String>empty();
            if (line.isBlank() || key.isPresent()) {
                if (!block.isEmpty()) {
                    blocks.add(String.join("\n", block));
                    block.clear();
                }
                key.ifPresent(k -> {
                    if (gists.putIfAbsent(k, m.group(2).replaceFirst("^:\\s*", "").strip()) != null) {
                        twice.add(k);
                    }
                });
            } else {
                block.add(line);
            }
        }
        if (!block.isEmpty()) {
            blocks.add(String.join("\n", block));
        }
        return new Decisions(gists, twice, String.join("\n\n", blocks));
    }
}
