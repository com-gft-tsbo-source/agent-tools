package com.gft.tsbo.agenttools.workspace.domain;

import java.util.Locale;

/** What a Transformation turns into what; it decides what a new Workspace is seeded with. */
public enum TransformationKind {
    MIGRATION, CREATION, DOCUMENTATION;

    public static TransformationKind of(String name) {
        return valueOf(name.toUpperCase(Locale.ROOT));
    }

    /** The value of {@code vars.kind} and of the Brief's {@code kind}. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether there is source code to analyse first. */
    public boolean hasSource() {
        return this != CREATION;
    }

    /** Whether there is a target architecture to decide. */
    public boolean hasTarget() {
        return this != DOCUMENTATION;
    }
}
