package com.gft.tsbo.agenttools.common.domain;

import java.util.List;

/**
 * The part of a list a command returns (Limiting list output): all of it unless {@code --limit} is given; with it,
 * at most {@code limit} elements after skipping {@code offset}. Every Tool limits its lists this way.
 *
 * @param limit  the most elements returned, or {@code null} for all
 * @param offset the elements skipped; only with a limit
 */
public record Page(Long limit, long offset) {

    public static final Page ALL = new Page(null, 0);

    /** @throws ToolException usage (exit 2) for an offset without a limit, or a negative value */
    public static Page of(Long limit, Long offset) {
        if (offset != null && limit == null) {
            throw ToolException.usage("--offset needs --limit.");
        }
        if ((limit != null && limit < 0) || (offset != null && offset < 0)) {
            throw ToolException.usage("--limit and --offset must not be negative.");
        }
        return new Page(limit, offset == null ? 0 : offset);
    }

    /** Whether the element at {@code index} (from 0) of the full list is on this page. */
    public boolean includes(long index) {
        return index >= offset && (limit == null || index < offset + limit);
    }

    public <T> List<T> apply(List<T> items) {
        int from = (int) Math.min(offset, items.size());
        int to = limit == null ? items.size() : (int) Math.min(from + limit, items.size());
        return items.subList(from, to);
    }
}
