package com.gft.tsbo.agenttools.facts.domain;

import java.util.List;

/**
 * One Scan as it is written, immutable from then on (Source inventory facts item 5).
 *
 * @param entities  sorted by {@link Entity#ORDER}
 * @param relations sorted by {@link Relation#ORDER}
 */
public record Scan(ScanManifest manifest, List<Entity> entities, List<Relation> relations) {

    public Scan {
        entities = entities.stream().sorted(Entity.ORDER).toList();
        relations = relations.stream().sorted(Relation.ORDER).toList();
    }
}
