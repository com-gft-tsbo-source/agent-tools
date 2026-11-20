package com.gft.tsbo.agenttools.common.adapter.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@code --format md}: the readable output every Tool gets without formatting code. */
class RendererTest {

    private final Renderer renderer = new Renderer(new GsonJsonCodec());

    private String md(Object body) {
        return renderer.render(body, OutputFormat.MD);
    }

    private static Map<String, Object> row(Object... keyValues) {
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put((String) keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    @Test
    void aListOfObjectsIsAPaddedTableWithListsAndSmallObjectsInCells() {
        var rows = List.of(row("handle", "T-0001", "labels", List.of("a", "b"), "states", row("open", 2)),
                row("handle", "T-0002", "title", "Pipe | and\nnewline"));
        assertEquals("""
                | handle | labels | states  | title                  |
                | ------ | ------ | ------- | ---------------------- |
                | T-0001 | a, b   | open: 2 |                        |
                | T-0002 |        |         | Pipe \\| and<br>newline |
                """, md(rows));
    }

    @Test
    void objectsCarryingTablesBecomeSectionsUnderAWrapper() {
        var body = Map.of("groups", List.of(
                row("handle", "G-0001", "key", "p2", "total", 1, "tasks", List.of(row("handle", "T-0001"))),
                row("handle", "G-0002", "key", "p3", "total", 0, "tasks", List.of())));
        assertEquals("""
                ## G-0001 · p2 · 1

                | handle |
                | ------ |
                | T-0001 |

                ## G-0002 · p3 · 0

                _none_

                """, md(body));
    }

    @Test
    void aMultiLineFieldOfAnObjectGetsItsOwnHeadingAndIsPrintedRaw() {
        var body = row("handle", "SPEC-0001", "body", "# Title\n\n| a | b |\n", "status", "draft");
        assertEquals("""
                | field  | value     |
                | ------ | --------- |
                | handle | SPEC-0001 |
                | status | draft     |

                ## body

                # Title

                | a | b |

                """, md(body));
    }

    @Test
    void jsonLinesGivesOneLinePerItemOfTheResponsesList() {
        var body = row("total", 2, "documents", List.of(row("handle", "SPEC-0001"), row("handle", "ADR-0001")));
        assertEquals("{\"handle\":\"SPEC-0001\"}\n{\"handle\":\"ADR-0001\"}\n",
                renderer.render(body, OutputFormat.JSONL));
    }

    @Test
    void jsonLinesFlattensTheListOfEachItemThatXCliLinesNames() {
        var body = Map.of("groups", List.of(
                row("handle", "G-0001", "tasks", List.of(row("handle", "T-0001", "group", "p2"),
                        row("handle", "T-0002", "group", "p2"))),
                row("handle", "G-0002", "tasks", List.of())));
        assertEquals("{\"handle\":\"T-0001\",\"group\":\"p2\"}\n{\"handle\":\"T-0002\",\"group\":\"p2\"}\n",
                renderer.render(body, OutputFormat.JSONL, "tasks"));
    }

    @Test
    void jsonLinesKeepsItemsCarryingOneListOfObjectsWithoutXCliLines() {
        var body = row("total", 2, "documents", List.of(
                row("handle", "SPEC-0001", "refs", List.of(row("id", "ADR-0001", "rel", "derives-from"))),
                row("handle", "SPEC-0002", "refs", List.of())));
        assertEquals("{\"handle\":\"SPEC-0001\",\"refs\":[{\"id\":\"ADR-0001\",\"rel\":\"derives-from\"}]}\n"
                        + "{\"handle\":\"SPEC-0002\",\"refs\":[]}\n",
                renderer.render(body, OutputFormat.JSONL));
    }

    @Test
    void jsonLinesPrintsAnObjectWithoutASingleListOnOneLine() {
        assertEquals("{\"handle\":\"T-0001\",\"labels\":[\"a\"],\"refs\":[]}\n",
                renderer.render(row("handle", "T-0001", "labels", List.of("a"), "refs", List.of()),
                        OutputFormat.JSONL));
    }

    @Test
    void anObjectShowsItsFieldsAsATableAndTheRestAsSections() {
        var body = row("handle", "T-0003", "status", "open", "depends-on", List.of("T-0001", "T-0002"),
                "vars", row("phase", "P2"), "history", List.of("09:00 created", "09:05 started"));
        assertEquals("""
                | field      | value          |
                | ---------- | -------------- |
                | handle     | T-0003         |
                | status     | open           |
                | depends-on | T-0001, T-0002 |

                ## vars

                - **phase**: P2

                ## history

                - 09:00 created
                - 09:05 started

                """, md(body));
    }

    @Test
    void textShowsListsOfIdentifiersOnOneLine() {
        var body = row("handle", "T-0003", "depends-on", List.of("T-0001", "T-0002"),
                "history", List.of("09:00 created"));
        assertEquals("""
                handle: T-0003
                depends-on: T-0001, T-0002
                history:
                  - 09:00 created
                """, renderer.render(body, OutputFormat.TEXT));
    }
}
