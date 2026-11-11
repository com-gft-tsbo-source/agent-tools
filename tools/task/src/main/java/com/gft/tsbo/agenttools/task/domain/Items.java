package com.gft.tsbo.agenttools.task.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * A Set's items (Sets and iteration): generator output split by {@code format} ({@code lines} yields
 * {@code {value: …}}, {@code jsonl} yields objects) and, for lines, {@code separator} ({@code newline} or
 * {@code null} for {@code \0}). {@code \r\n} always becomes {@code \n}; empty items are dropped.
 */
public final class Items {

    private Items() {
    }

    /**
     * @param json parses one JSON line into a tree
     * @throws IllegalArgumentException for a {@code jsonl} line that is not a JSON object
     */
    public static List<Map<String, Object>> parse(String output, String format, String separator,
            Function<String, Object> json) {
        String text = output.replace("\r\n", "\n");
        var items = new ArrayList<Map<String, Object>>();
        if ("jsonl".equals(format)) {
            int number = 0;
            for (var line : text.split("\n")) {
                number++;
                if (line.isBlank()) {
                    continue;
                }
                if (!(json.apply(line) instanceof Map<?, ?> map)) {
                    throw new IllegalArgumentException("line " + number + " is not a JSON object");
                }
                var item = new LinkedHashMap<String, Object>();
                map.forEach((k, v) -> item.put(String.valueOf(k), v));
                items.add(item);
            }
            return items;
        }
        String split = "null".equals(separator) ? "\0" : "\n";
        for (var value : text.split(split, -1)) {
            String trimmed = "null".equals(separator) ? value : value.strip();
            if (!trimmed.isEmpty()) {
                items.add(Map.of("value", trimmed));
            }
        }
        return items;
    }

    /** Rounds of at most {@code batch} items; {@code batch <= 0} means one item per round. */
    public static List<List<Map<String, Object>>> rounds(List<Map<String, Object>> items, int batch) {
        var rounds = new ArrayList<List<Map<String, Object>>>();
        int size = batch <= 0 ? 1 : batch;
        for (int i = 0; i < items.size(); i += size) {
            rounds.add(List.copyOf(items.subList(i, Math.min(items.size(), i + size))));
        }
        return rounds;
    }
}
