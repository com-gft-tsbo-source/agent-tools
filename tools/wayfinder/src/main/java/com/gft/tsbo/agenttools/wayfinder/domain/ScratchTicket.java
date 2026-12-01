package com.gft.tsbo.agenttools.wayfinder.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A ticket of upstream wayfinder's local tracker ({@code issues/NN-slug.md}): its H1, the {@code Type:},
 * {@code Status:} and {@code Blocked by:} lines above its first {@code ##} section, and the body without them, its
 * {@code ## Answer} renamed {@code ## Resolution} (Detailing the scratch import items 4, 5 and 8).
 *
 * @param headers the header lines by key, each as first given
 * @param twice   the keys given more than once
 * @param title   the H1's text above the first section, {@code null} when there is none
 * @param answer  whether the ticket has a {@code ## Answer}
 * @param body    the body without the header lines, {@code ## Answer} renamed
 */
public record ScratchTicket(Map<String, String> headers, Set<String> twice, String title, boolean answer,
        String body) {

    public static final String TYPE = "Type";
    public static final String STATUS = "Status";
    public static final String BLOCKED_BY = "Blocked by";

    private static final Pattern HEADER = Pattern.compile(
            "^(?:\\*\\*(Type|Status|Blocked by):\\*\\*|(Type|Status|Blocked by):)\\s*(.*?)\\s*$");

    public ScratchTicket {
        headers = Map.copyOf(headers);
        twice = Set.copyOf(twice);
    }

    public static ScratchTicket parse(String text) {
        var lines = Markdown.lines(text.startsWith("﻿") ? text.substring(1) : text);
        var headers = new LinkedHashMap<String, String>();
        var twice = new LinkedHashSet<String>();
        String title = null;
        boolean answer = false;
        var out = new ArrayList<String>();
        boolean head = true;
        boolean fenced = false;
        for (var line : lines) {
            fenced ^= Markdown.isFence(line);
            if (!fenced && line.startsWith("## ")) {
                head = false;
                if (line.strip().equals("## Answer")) {
                    answer = true;
                    line = "## Resolution";
                }
            }
            var m = HEADER.matcher(line);
            if (head && !fenced && m.matches()) {
                var key = m.group(1) != null ? m.group(1) : m.group(2);
                if (headers.putIfAbsent(key, m.group(3)) != null) {
                    twice.add(key);
                }
                continue;
            }
            if (head && !fenced && title == null && line.startsWith("# ")) {
                title = line.substring(2).strip();
            }
            if (head && line.isBlank() && !out.isEmpty() && out.get(out.size() - 1).isBlank()) {
                continue;
            }
            out.add(line);
        }
        return new ScratchTicket(headers, twice, title, answer, Markdown.strip(out));
    }
}
