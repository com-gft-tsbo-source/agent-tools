package com.gft.tsbo.agenttools.common.domain.listing;

import java.util.List;
import java.util.Set;

/**
 * The Markdown view of a list next to its JSON result: the {@code total}, an optional section heading and one table
 * of rows of cells. The {@code Renderer} draws it for {@code --format md} only; the JSON stays as it is.
 *
 * @param total   the count shown in the {@code total} table at the top
 * @param section the heading above the table ({@code documents}), or {@code null} for none
 * @param columns the column names; a column of {@link Halves} is named {@code <left>/<right>}
 */
public record Listing(long total, String section, List<String> columns, List<List<Cell>> rows) {

    public Listing {
        columns = List.copyOf(columns);
        rows = rows.stream().map(List::copyOf).toList();
    }

    /** One cell of a row. */
    public sealed interface Cell {
    }

    /** A value shown as the generic Markdown shows it; {@code null} is an empty cell. */
    public record Plain(Object value) implements Cell {
    }

    /**
     * Two values around a slash, such as {@code type/kind} or {@code status/state}.
     *
     * @param right {@code null} when the row has no second half
     */
    public record Halves(String left, String right) implements Cell {
    }

    /** The refs that matter to a human, in the order of the refs. */
    public record Refs(List<Ref> refs) implements Cell {

        public Refs {
            refs = List.copyOf(refs);
        }
    }

    /** One ref by its target's Handle and how far the target has come. */
    public record Ref(String handle, Mark mark) {
    }

    /** What a ref's target status means to a reader. */
    public enum Mark {
        PLAIN, DONE, DROPPED, UNRESOLVED;

        private static final Set<String> FINISHED = Set.of("done", "resolved", "superseded", "reached");
        private static final Set<String> GIVEN_UP = Set.of("cancelled", "out-of-scope", "withdrawn");

        /** The mark of a found target with this status: done with, dropped, or plain otherwise. */
        public static Mark of(String status) {
            if (FINISHED.contains(status)) {
                return DONE;
            }
            return GIVEN_UP.contains(status) ? DROPPED : PLAIN;
        }
    }
}
