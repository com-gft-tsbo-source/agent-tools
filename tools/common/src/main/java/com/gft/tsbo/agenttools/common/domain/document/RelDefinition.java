package com.gft.tsbo.agenttools.common.domain.document;

import java.util.List;

/**
 * A reference kind ({@code rel}). The five built-ins are valid on every type; others are declared by a type
 * schema or Type Extension under {@code x-rels} and valid only on that type.
 *
 * @param targets   the Document Types the rel may point to; empty means any
 * @param owners    the executables whose types the rel may point to ({@code x-owner}); empty means any
 * @param toolOwned only the type's owner writes refs of the rel: a hand edit of one is refused
 *                  (Reference-native Preflight Pins)
 * @param via       a ref of the rel may carry {@code via}, the selections that chose its target
 */
public record RelDefinition(String name, String description, List<String> targets, List<String> owners,
                            boolean toolOwned, boolean via) {

    public static final List<String> BUILT_IN = List.of("derives-from", "implements", "supersedes", "reviews",
            "depends-on");

    public RelDefinition {
        targets = List.copyOf(targets);
        owners = List.copyOf(owners);
    }

    public RelDefinition(String name, String description, List<String> targets) {
        this(name, description, targets, List.of(), false, false);
    }
}
