package com.gft.tsbo.agenttools.common.domain.document;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RelativeLinksTest {

    private final Path ws = Path.of("/ws").toAbsolutePath();
    private final Path from = ws.resolve("architecture/adr");
    private final Path to = ws.resolve("docs/adr");

    private String relocate(String body) {
        return RelativeLinks.relocate(body, from, to, Map.of(from.resolve("0002-cli.md"),
                to.resolve("ADR-0002-the-cli.md")));
    }

    @Test
    void aLinkToAFileThatMovesTooFollowsIt() {
        assertEquals("See [ADR 0002](ADR-0002-the-cli.md#why).\n", relocate("See [ADR 0002](0002-cli.md#why).\n"));
    }

    @Test
    void anyOtherRelativeLinkKeepsPointingAtTheSameFile() {
        assertEquals("[Task model](../../architecture/roadmap/tickets/007-task-model.md \"t\") and "
                        + "![d](../../architecture/adr/d.png)\n",
                relocate("[Task model](../roadmap/tickets/007-task-model.md \"t\") and ![d](d.png)\n"));
    }

    @Test
    void referenceDefinitionsAreRelocatedToo() {
        assertEquals("[x][t]\n\n[t]: ../../architecture/roadmap/t.md \"T\"\n",
                relocate("[x][t]\n\n[t]: ../roadmap/t.md \"T\"\n"));
    }

    @Test
    void urlsAnchorsAbsolutePathsAndCodeStayAsTheyAre() {
        String body = """
                [web](https://example.com/a.md), [here](#context), [root](/etc/x.md), `[c](code.md)`
                ```
                [fenced](0002-cli.md)
                ```
                """;
        assertEquals(body, relocate(body));
    }

    @Test
    void nothingChangesWhenTheDirectoryStays() {
        assertEquals("[a](b/c.md)\n", RelativeLinks.relocate("[a](b/c.md)\n", from, from, Map.of()));
    }

    @Test
    void rewriteHandsEveryDestinationOutsideCodeToTheRewriter() {
        String body = """
                [a](a.md#x) `[b](b.md)` ![c](c.png "C")
                ```
                [d](d.md)
                ```
                [e]: e.md
                """;
        assertEquals("""
                [a](A:a.md#x) `[b](b.md)` ![c](A:c.png "C")
                ```
                [d](d.md)
                ```
                [e]: A:e.md
                """, RelativeLinks.rewrite(body, d -> "A:" + d));
    }
}
