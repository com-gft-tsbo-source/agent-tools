package com.gft.tsbo.agenttools.common.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Layered configuration: one section per Tool plus {@code common}. Layers are merged low to high;
 * mappings merge key by key, every other value is replaced by the higher layer.
 */
public final class Config {

    public static final String COMMON = "common";

    private final Map<String, Object> tree;

    private Config(Map<String, Object> tree) {
        this.tree = tree;
    }

    public static Config empty() {
        return new Config(Map.of());
    }

    /** Merges the layers, lowest precedence first. */
    public static Config layered(List<Map<String, Object>> layers) {
        var merged = new LinkedHashMap<String, Object>();
        for (var layer : layers) {
            mergeInto(merged, layer);
        }
        return new Config(merged);
    }

    /** A value by section and dotted key, e.g. {@code get("common", "format")}. */
    public Optional<Object> get(String section, String dottedKey) {
        Object node = tree.get(section);
        for (var part : dottedKey.split("\\.")) {
            if (!(node instanceof Map<?, ?> map)) {
                return Optional.empty();
            }
            node = map.get(part);
        }
        return Optional.ofNullable(node);
    }

    public Optional<String> getString(String section, String dottedKey) {
        return get(section, dottedKey).map(String::valueOf);
    }

    public Map<String, Object> toTree() {
        return tree;
    }

    @SuppressWarnings("unchecked")
    private static void mergeInto(Map<String, Object> target, Map<String, Object> layer) {
        for (var entry : layer.entrySet()) {
            var existing = target.get(entry.getKey());
            if (existing instanceof Map<?, ?> existingMap && entry.getValue() instanceof Map<?, ?> layerMap) {
                var copy = new LinkedHashMap<>((Map<String, Object>) existingMap);
                mergeInto(copy, (Map<String, Object>) layerMap);
                target.put(entry.getKey(), copy);
            } else {
                target.put(entry.getKey(), entry.getValue());
            }
        }
    }
}
