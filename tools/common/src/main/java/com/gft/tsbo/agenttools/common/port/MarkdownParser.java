package com.gft.tsbo.agenttools.common.port;

import com.gft.tsbo.agenttools.common.domain.MarkdownOutline;

/** Reads the structure of a CommonMark body. */
public interface MarkdownParser {

    MarkdownOutline outline(String markdown);
}
