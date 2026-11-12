package com.gft.tsbo.agenttools.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Limiting list output: everything unless {@code --limit}; {@code --offset} only with it. */
class PageTest {

    private static final List<Integer> ITEMS = List.of(1, 2, 3, 4, 5);

    @Test
    void withoutALimitEverythingIsReturned() {
        assertEquals(ITEMS, Page.of(null, null).apply(ITEMS));
        assertTrue(Page.ALL.includes(1000));
    }

    @Test
    void aLimitCapsAndAnOffsetSkips() {
        assertEquals(List.of(1, 2), Page.of(2L, null).apply(ITEMS));
        assertEquals(List.of(3, 4), Page.of(2L, 2L).apply(ITEMS));
        assertEquals(List.of(5), Page.of(2L, 4L).apply(ITEMS));
        assertEquals(List.of(), Page.of(2L, 9L).apply(ITEMS));
        assertFalse(Page.of(2L, 2L).includes(1));
        assertTrue(Page.of(2L, 2L).includes(3));
        assertFalse(Page.of(2L, 2L).includes(4));
    }

    @Test
    void anOffsetWithoutALimitOrANegativeValueIsAUsageError() {
        var e = assertThrows(ToolException.class, () -> Page.of(null, 3L));
        assertEquals(ExitCode.USAGE, e.problem().exit());
        assertTrue(e.problem().detail().contains("--offset needs --limit"));
        assertThrows(ToolException.class, () -> Page.of(-1L, null));
        assertThrows(ToolException.class, () -> Page.of(1L, -1L));
    }
}
