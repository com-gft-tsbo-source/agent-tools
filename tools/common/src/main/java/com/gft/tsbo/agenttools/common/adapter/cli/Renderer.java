package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.port.JsonCodec;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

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
        return switch (format) {
            case JSON -> json.writePretty(body) + "\n";
            case TEXT -> text(tree(body));
            case MD -> markdown(tree(body));
        };
    }

    /** One top-level property of the body, unformatted ({@code x-cli-text}), ending in a newline. */
    public String raw(Object body, String property) {
        var value = tree(body) instanceof Map<?, ?> map ? map.get(property) : null;
        var text = value == null ? "" : value instanceof String s ? s : json.writePretty(value);
        return text.endsWith("\n") ? text : text + "\n";
    }

    /** One NDJSON event line, or a single readable line for text and Markdown. */
    public String event(Map<String, Object> event, OutputFormat format) {
        if (format == OutputFormat.JSON) {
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

    private static String markdown(Object tree) {
        var out = new StringBuilder();
        if (isScalar(tree)) {
            out.append(scalar(tree)).append('\n');
        } else if (isTable(tree)) {
            table(out, (List<?>) tree);
        } else {
            markdownList(out, tree, "");
        }
        return out.toString();
    }

    private static void markdownList(StringBuilder out, Object node, String indent) {
        if (node instanceof Map<?, ?> map) {
            for (var entry : map.entrySet()) {
                var value = entry.getValue();
                out.append(indent).append("- **").append(entry.getKey()).append("**:");
                if (isScalar(value) || isEmpty(value)) {
                    out.append(' ').append(isEmpty(value) ? "" : scalar(value)).append('\n');
                } else {
                    out.append('\n');
                    markdownList(out, value, indent + "  ");
                }
            }
        } else if (node instanceof List<?> list) {
            for (var item : list) {
                if (isScalar(item)) {
                    out.append(indent).append("- ").append(scalar(item)).append('\n');
                } else {
                    out.append(indent).append("-\n");
                    markdownList(out, item, indent + "  ");
                }
            }
        }
    }

    /** A non-empty list of objects whose values are all scalars. */
    private static boolean isTable(Object tree) {
        return tree instanceof List<?> list && !list.isEmpty() && list.stream().allMatch(item ->
                item instanceof Map<?, ?> map && map.values().stream().allMatch(v -> isScalar(v) || v == null));
    }

    private static void table(StringBuilder out, List<?> rows) {
        var columns = new LinkedHashSet<String>();
        rows.forEach(row -> ((Map<?, ?>) row).keySet().forEach(k -> columns.add(String.valueOf(k))));
        out.append("| ").append(String.join(" | ", columns)).append(" |\n");
        out.append("|").append("---|".repeat(columns.size())).append('\n');
        for (var row : rows) {
            var cells = new ArrayList<String>();
            for (var column : columns) {
                var value = ((Map<?, ?>) row).get(column);
                cells.add(value == null ? "" : scalar(value).replace("|", "\\|"));
            }
            out.append("| ").append(String.join(" | ", cells)).append(" |\n");
        }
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
