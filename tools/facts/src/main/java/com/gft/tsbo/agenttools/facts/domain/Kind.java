package com.gft.tsbo.agenttools.facts.domain;

import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import java.util.List;

/**
 * A kind of Fact an Extractor declares.
 *
 * @param relation whether its Facts are relations, else entities
 * @param attrs    the schema of the {@code attrs} of its Facts, or {@code null} when they are free
 * @param from     the entity kinds a relation may go out from; empty for an entity
 * @param to       the entity kinds a relation may go to; empty for an entity
 */
public record Kind(String name, boolean relation, String description, Schema attrs, List<String> from,
                   List<String> to) {

    public static final String FILE = "file";
    public static final String DIRECTORY = "directory";
    public static final String BUILD_UNIT = "build-unit";
    public static final String CONTAINS = "contains";
    public static final String DEPENDS_ON = "depends-on";

    public Kind {
        from = List.copyOf(from);
        to = List.copyOf(to);
    }
}
