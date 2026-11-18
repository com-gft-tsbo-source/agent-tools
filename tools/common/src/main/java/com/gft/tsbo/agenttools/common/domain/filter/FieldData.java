package com.gft.tsbo.agenttools.common.domain.filter;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The fields of one object (Filter Expressions): its stored frontmatter plus the Virtual Fields, computed only
 * when asked for. Filters and print templates read the same names.
 *
 * @param virtuals the Virtual Fields by name
 */
public record FieldData(String type, Map<String, Object> frontmatter, Map<String, Supplier<Object>> virtuals)
        implements Subject {

    public static final String DESCRIPTION = "description";
    public static final String STATE = "state";
    public static final String PATH = "path";
    public static final String MTIME = "mtime";
    public static final String CTIME = "ctime";
    public static final String FTIME = "ftime";

    public FieldData {
        virtuals = Collections.unmodifiableMap(new LinkedHashMap<>(virtuals));
    }

    /**
     * The Virtual Fields every stored object has: {@code path}, {@code mtime} and {@code ctime} (its
     * {@code updated} and {@code created}) and {@code ftime}, the file's modification time.
     */
    public static Map<String, Supplier<Object>> common(Map<String, Object> frontmatter, String path, String ftime) {
        var virtuals = new LinkedHashMap<String, Supplier<Object>>();
        virtuals.put(PATH, () -> path);
        virtuals.put(MTIME, () -> frontmatter.get("updated"));
        virtuals.put(CTIME, () -> frontmatter.get("created"));
        virtuals.put(FTIME, () -> ftime);
        return virtuals;
    }

    /** The kinds of {@link #common} Virtual Fields. */
    public static Map<String, FieldKind> commonKinds() {
        var kinds = new LinkedHashMap<String, FieldKind>();
        kinds.put(PATH, FieldKind.TEXT);
        kinds.put(MTIME, FieldKind.TIMESTAMP);
        kinds.put(CTIME, FieldKind.TIMESTAMP);
        kinds.put(FTIME, FieldKind.TIMESTAMP);
        return kinds;
    }

    @Override
    public List<Object> values(String path) {
        if (virtuals.containsKey(path)) {
            var out = new ArrayList<Object>();
            var value = virtuals.get(path).get();
            if (value instanceof List<?> list) {
                out.addAll(list);
            } else if (value != null) {
                out.add(value);
            }
            return out;
        }
        return FieldPath.values(frontmatter, path);
    }

    /** One map of every field: the frontmatter, then each Virtual Field that has a value. */
    public Map<String, Object> data() {
        var data = new LinkedHashMap<>(frontmatter);
        virtuals.forEach((name, value) -> {
            var v = value.get();
            if (v != null) {
                data.put(name, v);
            }
        });
        return data;
    }

    /**
     * The map a Print Template reads: every field {@code type} declares ({@code null} when absent), the other stored
     * fields and the Virtual Fields, each computed only when read. A name not among them is missing, so the
     * template engine's {@code missingkey=error} catches a typo.
     */
    public Map<String, Object> data(FilterType type) {
        var keys = new LinkedHashSet<>(type.schema().properties().keySet());
        keys.addAll(frontmatter.keySet());
        keys.addAll(virtuals.keySet());
        return new AbstractMap<>() {
            @Override
            public boolean containsKey(Object key) {
                return keys.contains(key);
            }

            @Override
            public Object get(Object key) {
                var virtual = virtuals.get(key);
                return virtual != null ? virtual.get() : frontmatter.get(key);
            }

            @Override
            public Set<Entry<String, Object>> entrySet() {
                var entries = new LinkedHashSet<Entry<String, Object>>();
                keys.forEach(key -> entries.add(new SimpleImmutableEntry<>(key, get(key))));
                return entries;
            }
        };
    }
}
