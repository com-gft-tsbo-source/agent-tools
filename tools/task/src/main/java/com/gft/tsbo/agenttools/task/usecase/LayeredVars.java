package com.gft.tsbo.agenttools.task.usecase;

import java.util.AbstractMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The merged {@code vars} (or their sources): the Workspace config, the Brief above it, the Group, Task and iteration
 * values on top. Looking up a key the top layer holds never fetches the Brief; any other lookup, and listing the
 * entries, fetches it once. Read-only.
 */
final class LayeredVars<V> extends AbstractMap<String, V> {

    private final Map<String, V> config;
    private final Supplier<Map<String, V>> briefSource;
    private final Map<String, V> top;
    private Map<String, V> brief;

    /** @param top the upper layers already merged; read, never copied */
    LayeredVars(Map<String, V> config, Supplier<Map<String, V>> brief, Map<String, V> top) {
        this.config = config;
        this.briefSource = brief;
        this.top = top;
    }

    @Override
    public boolean containsKey(Object key) {
        return top.containsKey(key) || brief().containsKey(key) || config.containsKey(key);
    }

    @Override
    public V get(Object key) {
        if (top.containsKey(key)) {
            return top.get(key);
        }
        return brief().containsKey(key) ? brief().get(key) : config.get(key);
    }

    @Override
    public Set<Entry<String, V>> entrySet() {
        var merged = new LinkedHashMap<>(config);
        merged.putAll(brief());
        merged.putAll(top);
        return merged.entrySet();
    }

    private Map<String, V> brief() {
        if (brief == null) {
            brief = briefSource.get();
        }
        return brief;
    }
}
