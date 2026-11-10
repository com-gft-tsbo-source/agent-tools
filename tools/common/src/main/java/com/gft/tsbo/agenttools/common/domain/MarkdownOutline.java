package com.gft.tsbo.agenttools.common.domain;

import java.util.List;

/** The structure of a Markdown body that Tools check: its headings and its links, in document order. */
public record MarkdownOutline(List<Heading> headings, List<Link> links) {

    public MarkdownOutline {
        headings = List.copyOf(headings);
        links = List.copyOf(links);
    }

    public record Heading(int level, String text) {
    }

    public record Link(String destination, String text) {
    }
}
