package com.gft.tsbo.agenttools.facts.domain;

import java.util.Map;

/**
 * Where a Fact is, in the syntax of an Evidence Anchor, so it can be copied into a Document's {@code evidence}
 * (Source inventory facts item 4).
 *
 * @param path  relative to the Workspace root
 * @param lines {@code "42"} or {@code "10-42"}; {@code null} for all of {@code path}
 * @param hash  of the anchored bytes; {@code null} exactly when {@code path} is a directory
 */
public record Location(String path, String lines, String hash) {

    /** The location of a Fact as it is written; {@code null} when it has none. */
    static Location of(Map<?, ?> tree) {
        return tree.get("path") == null ? null
                : new Location((String) tree.get("path"), (String) tree.get("lines"), (String) tree.get("hash"));
    }

    void addTo(Map<String, Object> tree) {
        tree.put("path", path);
        if (lines != null) {
            tree.put("lines", lines);
        }
        if (hash != null) {
            tree.put("hash", hash);
        }
    }
}
