package com.gft.tsbo.agenttools.common.port;

import com.gft.tsbo.agenttools.common.domain.MarkdownOutline;
import java.util.List;

/** Reads the structure of a CommonMark body. */
public interface MarkdownParser {

    MarkdownOutline outline(String markdown);

    /** The items of the numbered lists at the top level, in document order; none of a list inside another block. */
    List<NumberedItem> numberedItems(String markdown);

    /**
     * An item of a numbered list.
     *
     * @param source its Markdown as written, from its number to its last nested block
     */
    record NumberedItem(int number, String source) {
    }
}
