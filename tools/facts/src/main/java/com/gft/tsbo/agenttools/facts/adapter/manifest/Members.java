package com.gft.tsbo.agenttools.facts.adapter.manifest;

import com.gft.tsbo.agenttools.common.domain.filter.Glob;
import com.gft.tsbo.agenttools.facts.domain.Paths;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** The members of a workspace, found by the globs over directories its manifest lists. */
final class Members {

    private final String directory;
    private final String manifest;
    private final Collection<String> manifests;
    private final Map<String, Integer> lines = new LinkedHashMap<>();

    /**
     * @param root      the manifest listing the globs
     * @param manifest  the file name of a member's manifest
     * @param manifests the manifests that may be members
     */
    Members(String root, String manifest, Collection<String> manifests) {
        this.directory = Paths.parent(root).orElseThrow();
        this.manifest = manifest;
        this.manifests = manifests;
    }

    /** Adds the members {@code glob} matches, or takes them away again when it starts with {@code !}. */
    void add(String glob, int line) {
        boolean away = glob.startsWith("!");
        var pattern = Paths.resolve(directory, (away ? glob.substring(1) : glob) + "/" + manifest);
        if (pattern.isEmpty()) {
            return;
        }
        var matcher = Glob.of(pattern.get());
        manifests.stream().filter(matcher::matches).forEach(path -> {
            if (away) {
                lines.remove(path);
            } else {
                lines.putIfAbsent(path, line);
            }
        });
    }

    /** The manifest of each member with the line that names it. */
    Map<String, Integer> lines() {
        return lines;
    }
}
