package com.gft.tsbo.agenttools.facts.domain;

import java.util.List;

/**
 * One Scan as it is written, immutable from then on (Source inventory facts item 5).
 *
 * @param id         a ULID
 * @param created    when it was made
 * @param roots      the scan roots, relative to the Workspace root
 * @param exclude    the globs left out
 * @param extractors the Extractors whose Facts it holds
 * @param entities   sorted by id
 * @param relations  sorted by kind, from, to and attributes
 */
public record Scan(String id, String created, List<String> roots, List<String> exclude, List<Extractor> extractors,
                   List<Entity> entities, List<Relation> relations) {

    public Scan {
        roots = List.copyOf(roots);
        exclude = List.copyOf(exclude);
        extractors = List.copyOf(extractors);
        entities = List.copyOf(entities);
        relations = List.copyOf(relations);
    }
}
