package com.gft.tsbo.agenttools.common.adapter.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.domain.listing.Listing;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Cell;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Halves;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Mark;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Plain;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Ref;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Refs;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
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
    void aSectionsHeadingTakesOnlyOneLineFieldsAndMultiLineTextFollowsUnderItsName() {
        var body = Map.of("entries", List.of(
                row("entry", "D1", "open", false, "decisions", "Line one.\n\nLine two.", "rounds",
                        List.of(row("round", 1, "text", "Yes.")))));
        assertEquals("""
                ## D1 · false

                **decisions**

                Line one.

                Line two.

                **rounds**

                | round | text |
                | ----- | ---- |
                | 1     | Yes. |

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

    /** The Markdown view of a list (Prettify the md lists). */
    @Nested
    class Listings {

        private static final List<String> COLUMNS = List.of("handle", "type/kind", "status/state", "refs", "labels");

        private String md(List<List<Cell>> rows) {
            return renderer.listing(new Listing(rows.size(), "documents", COLUMNS, rows));
        }

        private static List<Cell> row(String handle, String type, String kind, String status, String state,
                Ref... refs) {
            return List.of(new Plain(handle), new Halves(type, kind), new Halves(status, state),
                    new Refs(List.of(refs)), new Plain(null));
        }

        @Test
        void withoutSecondHalvesTheColumnsAreNamedByTheFirstAndShowNoSlash() {
            assertEquals("""
                    | field | value |
                    | ----- | ----- |
                    | total | 2     |

                    ## documents

                    | handle   | type | status   | refs | labels |
                    | -------- | ---- | -------- | ---- | ------ |
                    | ADR-0001 | adr  | approved |      |        |
                    | ADR-0002 | adr  | draft    |      |        |

                    """, md(List.of(row("ADR-0001", "adr", null, "approved", null),
                    row("ADR-0002", "adr", null, "draft", null))));
        }

        @Test
        void mixedRowsAllShowTheSlashLinedUp() {
            assertEquals("""
                    | handle      | type/kind     | status/state   |
                    | ----------- | ------------- | -------------- |
                    | ADR-0001    |    adr/       | approved/      |
                    | TICKET-0001 | ticket/errand |     open/ready |
                    | MAP-0001    |    map/       |   active/      |
                    """, halves(List.of(halves("ADR-0001", "adr", null, "approved", null),
                    halves("TICKET-0001", "ticket", "errand", "open", "ready"),
                    halves("MAP-0001", "map", null, "active", null))));
        }

        @Test
        void bothHalvesEverywhereLineUpAlsoUnderAWiderHeader() {
            assertEquals("""
                    | handle | type/kind | status/state          |
                    | ------ | --------- | --------------------- |
                    | T-0001 | task/x    |        done/done      |
                    | T-0002 | task/x    | in-progress/in-review |
                    """, halves(List.of(halves("T-0001", "task", "x", "done", "done"),
                    halves("T-0002", "task", "x", "in-progress", "in-review"))));
        }

        @Test
        void refsAreMarkedByTheirTargetsStatus() {
            var md = md(List.of(row("SPEC-0001", "spec", null, "draft", null,
                    new Ref("ADR-0001", Mark.of("superseded")), new Ref("T-0001", Mark.of("cancelled")),
                    new Ref("TICKET-0001", Mark.of("open")), new Ref("T-0009", Mark.UNRESOLVED))));
            assertTrue(md.contains("| (ADR-0001) [T-0001] TICKET-0001 /T-0009/ |"), md);
        }

        @Test
        void theMarksFollowTheStatus() {
            for (var done : List.of("done", "resolved", "superseded", "reached")) {
                assertEquals(Mark.DONE, Mark.of(done), done);
            }
            for (var dropped : List.of("cancelled", "out-of-scope", "withdrawn")) {
                assertEquals(Mark.DROPPED, Mark.of(dropped), dropped);
            }
            assertEquals(Mark.PLAIN, Mark.of("open"));
        }

        @Test
        void anEmptyListShowsTheTotalAndNone() {
            assertEquals("""
                    | field | value |
                    | ----- | ----- |
                    | total | 0     |

                    _none_

                    """, renderer.listing(new Listing(0, null, COLUMNS, List.of())));
        }

        /** Only the table of a listing with the columns handle, type/kind and status/state. */
        private String halves(List<List<Cell>> rows) {
            var md = renderer.listing(new Listing(rows.size(), null, List.of("handle", "type/kind", "status/state"),
                    rows));
            return md.substring(md.indexOf("| handle")).stripTrailing() + "\n";
        }

        private static List<Cell> halves(String handle, String type, String kind, String status, String state) {
            return List.of(new Plain(handle), new Halves(type, kind), new Halves(status, state));
        }
    }
}
