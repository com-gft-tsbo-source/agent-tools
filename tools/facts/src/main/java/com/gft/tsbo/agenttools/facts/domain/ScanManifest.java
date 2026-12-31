package com.gft.tsbo.agenttools.facts.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a Scan was made from (Source inventory facts item 5).
 *
 * @param id         a ULID
 * @param created    when it was made
 * @param basedOn    the Scan whose Facts it took over when an Extractor's were ingested, or {@code null} for one made
 *                   from the sources
 * @param roots      the scan roots, relative to the Workspace root
 * @param exclude    the globs left out
 * @param extractors the Extractors whose rules ran or whose Facts were ingested, the built-in one first
 * @param leftOut    by kind, how many relations the rules found without one certain target
 * @param files      every file with its hash
 */
public record ScanManifest(String id, String created, String basedOn, List<String> roots, List<String> exclude,
                           List<ExtractorId> extractors, Map<String, LeftOut> leftOut, Map<String, String> files) {

    public ScanManifest {
        roots = List.copyOf(roots);
        exclude = List.copyOf(exclude);
        extractors = List.copyOf(extractors);
        leftOut = Collections.unmodifiableMap(new LinkedHashMap<>(leftOut));
        files = Collections.unmodifiableMap(new LinkedHashMap<>(files));
    }
}
