package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.domain.filter.FieldObjects;
import com.gft.tsbo.agenttools.common.domain.filter.FieldSelection;
import com.gft.tsbo.agenttools.common.domain.listing.Listing;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Cell;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Halves;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Plain;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Ref;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Refs;
import com.gft.tsbo.agenttools.common.port.JsonCodec;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Renders a response body in the chosen {@link OutputFormat}. Text and Markdown are derived
 * generically from the JSON tree, so no Tool writes formatting code.
 */
public final class Renderer {

    private final JsonCodec json;

    public Renderer(JsonCodec json) {
        this.json = json;
    }

    /** The rendered body, ending in a newline. */
    public String render(Object body, OutputFormat format) {
        return render(body, format, null);
    }

    /**
     * The rendered body, ending in a newline; {@code nested} is the operation's {@code x-cli-lines} key, or
     * {@code null}.
     */
    public String render(Object body, OutputFormat format, String nested) {
        return switch (format) {
            case JSON -> json.writePretty(body) + "\n";
            case JSONL -> jsonLines(tree(body), nested);
            case TEXT -> text(tree(body));
            case MD -> markdown(tree(body));
        };
    }

    /**
     * One compact JSON value per line: the items of the response's list (an object's single list field, scalars such
     * as {@code total} aside), each as it is; with {@code nested} ({@code x-cli-lines}), the elements of each item's
     * list under that key instead ({@code {groups: [{tasks: […]}]}} → one Task per line). Any other response is one
     * line.
     */
    private String jsonLines(Object tree, String nested) {
        var out = new StringBuilder();
        for (var item : lines(tree, nested)) {
            out.append(json.write(item)).append('\n');
        }
        return out.toString();
    }

    private static List<?> lines(Object tree, String nested) {
        if (tree instanceof Map<?, ?> map) {
            var lists = map.values().stream().filter(v -> v instanceof List).toList();
            if (lists.size() != 1 || map.values().stream().anyMatch(v -> v instanceof Map)) {
                return List.of(tree);
            }
            tree = lists.get(0);
        }
        var items = (List<?>) tree;
        if (nested == null) {
            return items;
        }
        // One level only: the sections of a grouped response, never the lists inside its items.
        return items.stream().flatMap(item -> item instanceof Map<?, ?> map && map.get(nested) instanceof List<?> list
                ? list.stream() : Stream.of(item)).toList();
    }

    /**
     * {@code --format fields:}: a Markdown table with one column per field, as given, and one row per object; lists
     * are comma-separated, line breaks within a text become {@code <br>} (trailing ones are dropped), an absent field
     * is an empty cell.
     */
    public String fields(FieldSelection selection, FieldObjects objects) {
        var out = new StringBuilder();
        var rows = objects.items().stream().map(item -> selection.row(item).stream()
                .map(values -> values == null ? "" : cell(((List<?>) values).stream()
                        .map(v -> v instanceof String s ? s.stripTrailing() : v).toList()))
                .toList()).toList();
        aligned(out, selection.names(), rows);
        return out.toString();
    }

    /**
     * The Markdown view of a list: the {@code total} table, the section heading if any, then one table. A column of
     * {@link Halves} is headed by its left name alone and shows no slash when no row has a right half; otherwise
     * every row shows the slash, lined up: the left halves right-aligned, the right halves left-aligned. Refs are
     * separated by a space and marked by their target: {@code (H)} done with, {@code [H]} dropped, {@code /H/}
     * unresolved.
     */
    public String listing(Listing listing) {
        var out = new StringBuilder();
        aligned(out, List.of("field", "value"), List.of(List.of("total", String.valueOf(listing.total()))));
        out.append('\n');
        if (listing.section() != null) {
            out.append("## ").append(listing.section()).append("\n\n");
        }
        if (listing.rows().isEmpty()) {
            out.append("_none_\n");
        } else {
            var header = new ArrayList<>(listing.columns());
            var columns = new ArrayList<List<String>>();
            for (int i = 0; i < header.size(); i++) {
                int column = i;
                var cells = listing.rows().stream().map(row -> row.get(column)).toList();
                if (cells.stream().allMatch(c -> c instanceof Halves)) {
                    var halves = cells.stream().map(c -> (Halves) c).toList();
                    if (halves.stream().allMatch(h -> h.right() == null)) {
                        header.set(i, header.get(i).split("/", 2)[0]);
                        columns.add(halves.stream().map(h -> cell(h.left())).toList());
                    } else {
                        columns.add(slashed(halves));
                    }
                } else {
                    columns.add(cells.stream().map(this::cellText).toList());
                }
            }
            var rows = new ArrayList<List<String>>();
            for (int r = 0; r < listing.rows().size(); r++) {
                int row = r;
                rows.add(columns.stream().map(c -> c.get(row)).toList());
            }
            aligned(out, header, rows);
        }
        blankLine(out);
        return out.toString();
    }

    /** Each pair as {@code left/right}, padded so that the slashes line up. */
    private static List<String> slashed(List<Halves> halves) {
        int left = halves.stream().mapToInt(h -> width(cell(h.left()))).max().orElse(0);
        int right = halves.stream().mapToInt(h -> width(cell(h.right()))).max().orElse(0);
        return halves.stream().map(h -> {
            var l = cell(h.left());
            var r = cell(h.right());
            return " ".repeat(left - width(l)) + l + "/" + r + " ".repeat(right - width(r));
        }).toList();
    }

    /** A cell outside a column of halves; plain values as the generic Markdown shows them. */
    private String cellText(Cell cell) {
        return switch (cell) {
            case Plain(var value) -> cell(value instanceof String || value instanceof Number || value == null
                    ? value : tree(value));
            case Halves(var left, var right) -> cell(right == null ? left : left + "/" + right);
            case Refs(var refs) -> String.join(" ", refs.stream().map(Renderer::marked).toList());
        };
    }

    private static String marked(Ref ref) {
        return switch (ref.mark()) {
            case PLAIN -> ref.handle();
            case DONE -> "(" + ref.handle() + ")";
            case DROPPED -> "[" + ref.handle() + "]";
            case UNRESOLVED -> "/" + ref.handle() + "/";
        };
    }

    /** One rendering of {@code --format print:}: nothing when empty, else ending in a newline. */
    public static String printed(String rendering) {
        return rendering.isEmpty() || rendering.endsWith("\n") ? rendering : rendering + "\n";
    }

    /** One top-level property of the body, unformatted ({@code x-cli-text}), ending in a newline. */
    public String raw(Object body, String property) {
        var value = tree(body) instanceof Map<?, ?> map ? map.get(property) : null;
        var text = value == null ? "" : value instanceof String s ? s : json.writePretty(value);
        return text.endsWith("\n") ? text : text + "\n";
    }

    /** One NDJSON event line, or a single readable line for text and Markdown. */
    public String event(Map<String, Object> event, OutputFormat format) {
        if (format == OutputFormat.JSON || format == OutputFormat.JSONL) {
            return json.write(event) + "\n";
        }
        var tree = (Map<?, ?>) tree(event);
        var line = new StringBuilder().append(tree.get("ts")).append(' ').append(tree.get("event"));
        if (tree.get("reason") != null) {
            line.append(' ').append(tree.get("reason"));
        }
        var data = tree.get("data");
        if (data instanceof Map<?, ?> map && map.values().stream().allMatch(Renderer::isScalar)) {
            map.forEach((k, v) -> line.append(' ').append(k).append('=').append(scalar(v)));
        } else if (data != null) {
            line.append(' ').append(json.write(data));
        }
        return line.append('\n').toString();
    }

    /** Normalises records, enums and the like to a plain tree. */
    private Object tree(Object body) {
        return json.parse(json.write(body));
    }

    private static String text(Object tree) {
        var out = new StringBuilder();
        if (isScalar(tree)) {
            out.append(scalar(tree)).append('\n');
        } else {
            textBlock(out, tree, "");
        }
        return out.toString();
    }

    private static void textBlock(StringBuilder out, Object node, String indent) {
        if (node instanceof Map<?, ?> map) {
            for (var entry : map.entrySet()) {
                var value = entry.getValue();
                out.append(indent).append(entry.getKey()).append(':');
                if (isScalar(value) || isEmpty(value)) {
                    out.append(' ').append(isEmpty(value) ? "" : scalar(value)).append('\n');
                } else if (isInline(value)) {
                    out.append(' ').append(String.join(", ", ((List<?>) value).stream().map(Renderer::scalar)
                            .toList())).append('\n');
                } else {
                    out.append('\n');
                    textBlock(out, value, indent + "  ");
                }
            }
        } else if (node instanceof List<?> list) {
            for (var item : list) {
                if (isScalar(item)) {
                    out.append(indent).append("- ").append(scalar(item)).append('\n');
                } else {
                    out.append(indent).append("-\n");
                    textBlock(out, item, indent + "  ");
                }
            }
        }
    }

    /**
     * The readable form of any response: lists of objects become tables, lists of objects that carry tables become
     * one section per object (headed by its scalar fields), an object's scalar fields become a field/value table and
     * its other fields sections of their own. A wrapper object with a single non-scalar field shows only its value.
     */
    private static String markdown(Object tree) {
        var out = new StringBuilder();
        markdownBlock(out, unwrap(tree), 2);
        return out.toString();
    }

    private static Object unwrap(Object node) {
        while (node instanceof Map<?, ?> map && map.size() == 1 && !isScalar(map.values().iterator().next())) {
            node = map.values().iterator().next();
        }
        return node;
    }

    private static void markdownBlock(StringBuilder out, Object node, int level) {
        if (isScalar(node)) {
            out.append(scalar(node)).append('\n');
        } else if (isEmpty(node)) {
            out.append("_none_\n");
        } else if (isTable(node)) {
            table(out, (List<?>) node);
        } else if (node instanceof List<?> list && list.stream().allMatch(item -> item instanceof Map)) {
            sections(out, list, level);
        } else if (node instanceof List<?> list) {
            list.forEach(item -> out.append("- ").append(cell(item)).append('\n'));
        } else {
            markdownObject(out, (Map<?, ?>) node, level);
        }
    }

    /**
     * One section per object: a heading from its one-line scalar fields, then its other fields, multi-line text
     * printed raw under its name.
     */
    private static void sections(StringBuilder out, List<?> items, int level) {
        for (var item : items) {
            var map = (Map<?, ?>) item;
            var title = map.values().stream().filter(v -> isScalar(v) && v != null && !isMultiLine(v))
                    .map(Renderer::scalar).toList();
            out.append("#".repeat(Math.min(level, 6))).append(' ').append(String.join(" · ", title)).append("\n\n");
            var rest = map.entrySet().stream().filter(e -> !isScalar(e.getValue()) || isMultiLine(e.getValue()))
                    .toList();
            for (var entry : rest) {
                if (rest.size() > 1 || isMultiLine(entry.getValue())) {
                    out.append("**").append(entry.getKey()).append("**\n\n");
                }
                markdownBlock(out, entry.getValue(), level + 1);
                blankLine(out);
            }
        }
    }

    /** Ends the block with one blank line, also after a nested block that already ended with one. */
    private static void blankLine(StringBuilder out) {
        if (out.length() < 2 || out.charAt(out.length() - 2) != '\n') {
            out.append('\n');
        }
    }

    private static void markdownObject(StringBuilder out, Map<?, ?> map, int level) {
        var fields = map.entrySet().stream().filter(e -> isField(e.getValue())).toList();
        if (!fields.isEmpty()) {
            aligned(out, List.of("field", "value"), fields.stream()
                    .map(e -> List.of(cell(e.getKey()), cell(e.getValue()))).toList());
            out.append('\n');
        }
        for (var entry : map.entrySet()) {
            if (isField(entry.getValue())) {
                continue;
            }
            out.append("#".repeat(Math.min(level, 6))).append(' ').append(entry.getKey()).append("\n\n");
            if (isMultiLine(entry.getValue())) {
                var text = (String) entry.getValue();
                out.append(text).append(text.endsWith("\n") ? "" : "\n");
            } else if (entry.getValue() instanceof Map<?, ?> inner && inner.values().stream().allMatch(Renderer::isScalar)
                    && !inner.isEmpty()) {
                inner.forEach((k, v) -> out.append("- **").append(k).append("**: ").append(cell(v)).append('\n'));
            } else {
                markdownBlock(out, entry.getValue(), level + 1);
            }
            blankLine(out);
        }
    }

    /** A value shown in an object's {@code field | value} table: a one-line scalar or a list of identifiers. */
    private static boolean isField(Object value) {
        return (isScalar(value) && !isMultiLine(value)) || isInline(value);
    }

    /** Text with line breaks, which gets a heading of its own and is printed raw. */
    private static boolean isMultiLine(Object value) {
        return value instanceof String s && s.contains("\n");
    }

    /** A non-empty list of objects whose values all fit in a cell. */
    private static boolean isTable(Object tree) {
        return tree instanceof List<?> list && !list.isEmpty() && list.stream().allMatch(item ->
                item instanceof Map<?, ?> map && map.values().stream().allMatch(Renderer::isCell));
    }

    /**
     * A non-empty list of identifiers (scalars without whitespace, such as Handles or labels): shown on one line,
     * comma-separated, in text and in a field table.
     */
    private static boolean isInline(Object value) {
        return value instanceof List<?> list && !list.isEmpty() && list.stream()
                .allMatch(item -> isScalar(item) && item != null && !scalar(item).matches("(?s).*\\s.*"));
    }

    /** A scalar, a list of scalars, or an object of scalars. */
    private static boolean isCell(Object value) {
        return isScalar(value)
                || (value instanceof List<?> l && l.stream().allMatch(Renderer::isScalar))
                || (value instanceof Map<?, ?> m && m.values().stream().allMatch(Renderer::isScalar));
    }

    private static void table(StringBuilder out, List<?> rows) {
        var columns = new LinkedHashSet<String>();
        rows.forEach(row -> ((Map<?, ?>) row).keySet().forEach(k -> columns.add(String.valueOf(k))));
        var cells = new ArrayList<List<String>>();
        for (var row : rows) {
            cells.add(columns.stream().map(column -> cell(((Map<?, ?>) row).get(column))).toList());
        }
        aligned(out, List.copyOf(columns), cells);
    }

    /** A Markdown table whose columns are padded with spaces to their widest cell, so it reads well unrendered. */
    private static void aligned(StringBuilder out, List<String> header, List<List<String>> rows) {
        var widths = new int[header.size()];
        for (int i = 0; i < header.size(); i++) {
            widths[i] = Math.max(3, width(header.get(i)));
            for (var row : rows) {
                widths[i] = Math.max(widths[i], width(row.get(i)));
            }
        }
        line(out, header, widths);
        var rule = new ArrayList<String>();
        for (int width : widths) {
            rule.add("-".repeat(width));
        }
        line(out, rule, widths);
        rows.forEach(row -> line(out, row, widths));
    }

    private static void line(StringBuilder out, List<String> cells, int[] widths) {
        out.append('|');
        for (int i = 0; i < cells.size(); i++) {
            var text = cells.get(i);
            out.append(' ').append(text).append(" ".repeat(widths[i] - width(text))).append(" |");
        }
        out.append('\n');
    }

    /** The number of characters as shown, counting a surrogate pair once. */
    private static int width(String text) {
        return text.codePointCount(0, text.length());
    }

    /** One line of Markdown: lists joined by commas, objects as {@code key: value}, pipes and newlines escaped. */
    private static String cell(Object value) {
        String text;
        if (value == null) {
            text = "";
        } else if (value instanceof List<?> list) {
            text = String.join(", ", list.stream().map(Renderer::cell).toList());
        } else if (value instanceof Map<?, ?> map) {
            text = String.join(", ", map.entrySet().stream().map(e -> e.getKey() + ": " + cell(e.getValue()))
                    .toList());
        } else {
            text = scalar(value);
        }
        return text.replace("|", "\\|").replace("\r\n", "<br>").replace("\n", "<br>");
    }

    private static boolean isScalar(Object value) {
        return value == null || !(value instanceof Map || value instanceof List);
    }

    private static boolean isEmpty(Object value) {
        return (value instanceof Map<?, ?> m && m.isEmpty()) || (value instanceof List<?> l && l.isEmpty());
    }

    private static String scalar(Object value) {
        return String.valueOf(value);
    }
}
