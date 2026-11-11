package com.gft.tsbo.agenttools.common.domain.document;

import java.util.List;

/**
 * A reference kind ({@code rel}). The five built-ins are valid on every type; others are declared by a type
 * schema or Type Extension under {@code x-rels} and valid only on that type.
 *
 * @param targets the Document Types the rel may point to; empty means any
 */
public record RelDefinition(String name, String description, List<String> targets) {

    public static final List<String> BUILT_IN = List.of("derives-from", "implements", "supersedes", "reviews",
            "depends-on");

    public RelDefinition {
        targets = List.copyOf(targets);
    }
}
