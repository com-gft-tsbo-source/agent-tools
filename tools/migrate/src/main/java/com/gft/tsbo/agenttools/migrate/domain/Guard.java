package com.gft.tsbo.agenttools.migrate.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The guard of the migration (Migrating Tasks with a leftover stage item 2): the Task as it would be written against
 * the Task as stored, leaving out the migration's own fields and the store's, and the normalisation of {@code stage}
 * and {@code check-return} that every write of {@code at-task} applies (item 1). Any other difference, in a field or
 * the body, refuses the Task.
 */
public final class Guard {

    /** The legacy field, the Preflight Validation Record and the refs: what the migration writes. */
    public static final Set<String> OWN = Set.of("preflight-pin", "preflight-validation", "refs");
    /** What every write of the store raises. */
    public static final Set<String> STORE = Set.of("revision", "updated", "content-revision");
    /** What {@code at-task}'s write normalises against the status. */
    public static final List<String> NORMALISED = List.of("stage", "check-return");
    /** The rels of the Materialized References. */
    public static final Set<String> MATERIALIZED = Set.of("input", "detailed-by");
    /** The operation of the migration's History line, as the line spells it. */
    public static final String LINE = " migrate lifecycle — ";

    private static final String PINS = "pins";
    private static final String CONTEXT = "preflight";

    private Guard() {
    }

    /**
     * @param differences   what refuses the Task, one line each
     * @param normalisations the changes of {@code stage} and {@code check-return}, one line each
     */
    public record Checked(List<String> differences, List<String> normalisations) {
    }

    /**
     * @param stored      the file as it is
     * @param written     the file the migration would write
     * @param storedFm    the stored frontmatter, parsed
     * @param writtenFm   the written frontmatter, parsed
     */
    public static Checked check(FileText stored, FileText written, Map<String, Object> storedFm,
            Map<String, Object> writtenFm) {
        var differences = new ArrayList<String>();
        var normalisations = new ArrayList<String>();
        var before = others(stored);
        var after = others(written);
        var keys = new LinkedHashSet<String>();
        before.forEach(b -> keys.add(b.key()));
        after.forEach(b -> keys.add(b.key()));
        for (var key : keys) {
            var was = stored.block(key).map(FileText.Block::text).orElse(null);
            var now = written.block(key).map(FileText.Block::text).orElse(null);
            if (!Objects.equals(was, now)) {
                differences.add("field " + key + " would change");
            }
        }
        if (differences.isEmpty() && !before.stream().map(FileText.Block::key).toList()
                .equals(after.stream().map(FileText.Block::key).toList())) {
            differences.add("the order of the fields would change");
        }
        for (var key : NORMALISED) {
            Object was = storedFm.get(key);
            Object now = writtenFm.get(key);
            if (!Objects.equals(was, now)) {
                normalisations.add(now == null ? key + " " + was + " removed"
                        : was == null ? key + " " + now + " added" : key + " " + was + " → " + now);
            }
        }
        if (!manualRefs(writtenFm, storedFm).equals(plain(storedFm.get("refs")))) {
            differences.add("refs would change beyond the Preflight Pins");
        }
        if (!bodyKept(stored.body(), written.body())) {
            differences.add("the body would change beyond the History line migrate");
        }
        return new Checked(differences, normalisations);
    }

    /** The blocks the migration does not own, the store's and the normalised ones left out too. */
    private static List<FileText.Block> others(FileText text) {
        return text.blocks().stream().filter(b -> !OWN.contains(b.key()) && !STORE.contains(b.key())
                && !NORMALISED.contains(b.key())).toList();
    }

    /**
     * The written refs without what the migration adds: the Materialized References new to the Task and the
     * Preflight Pin on an {@code awaits} ref that had none.
     */
    private static List<Object> manualRefs(Map<String, Object> written, Map<String, Object> stored) {
        var before = refs(stored.get("refs"));
        var keys = before.stream().map(Guard::key).toList();
        var out = new ArrayList<Object>();
        for (var ref : refs(written.get("refs"))) {
            String key = key(ref);
            if (MATERIALIZED.contains(String.valueOf(ref.get("rel"))) && !keys.contains(key)) {
                continue;
            }
            var kept = new LinkedHashMap<String, Object>(ref);
            var was = before.stream().filter(r -> key(r).equals(key)).findFirst().orElse(Map.of());
            if (kept.get(PINS) instanceof Map<?, ?> pins && !(was.get(PINS) instanceof Map<?, ?> old
                    && old.containsKey(CONTEXT))) {
                var rest = new LinkedHashMap<Object, Object>(pins);
                rest.remove(CONTEXT);
                if (rest.isEmpty()) {
                    kept.remove(PINS);
                } else {
                    kept.put(PINS, rest);
                }
            }
            out.add(plain(kept));
        }
        return out;
    }

    /** The written body is the stored one with one History line {@code migrate} added. */
    static boolean bodyKept(String stored, String written) {
        var was = List.of(stored.split("\n", -1));
        var now = List.of(written.split("\n", -1));
        if (now.size() != was.size() + 1) {
            return false;
        }
        int i = 0;
        while (i < was.size() && was.get(i).equals(now.get(i))) {
            i++;
        }
        return now.get(i).startsWith("- ") && now.get(i).contains(LINE)
                && now.subList(i + 1, now.size()).equals(was.subList(i, was.size()));
    }

    private static String key(Map<String, Object> ref) {
        return ref.get("rel") + " " + ref.get("id");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> refs(Object raw) {
        var out = new ArrayList<Map<String, Object>>();
        if (raw instanceof List<?> list) {
            list.stream().filter(Map.class::isInstance).forEach(r -> out.add((Map<String, Object>) r));
        }
        return out;
    }

    /** A value with every number as a {@code long}, so a parsed and a built value compare equal. */
    static Object plain(Object value) {
        if (value instanceof Number n) {
            return n.longValue();
        }
        if (value instanceof Map<?, ?> m) {
            var out = new LinkedHashMap<String, Object>();
            m.forEach((k, v) -> out.put(String.valueOf(k), plain(v)));
            return out;
        }
        if (value instanceof List<?> l) {
            return l.stream().map(Guard::plain).toList();
        }
        return value == null ? List.of() : value;
    }
}
