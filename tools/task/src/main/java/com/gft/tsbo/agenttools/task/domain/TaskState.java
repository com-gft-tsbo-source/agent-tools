package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.filter.FieldKind;
import java.util.List;
import java.util.Locale;

/** The stored states of a Task (Task model); {@code ready} and {@code blocked} are derived, never stored. */
public enum TaskState {
    OPEN, IN_PROGRESS, IN_REVIEW, DONE, CANCELLED;

    /**
     * The order of the Virtual Field {@code state} in Filter Expressions: a Task's status, whose open sub-states
     * share the rank of {@code open}.
     */
    public static final FieldKind KIND = FieldKind.ranked(List.of(
            List.of("waiting", "ready", "blocked", "open"), List.of("in-progress"), List.of("in-review"),
            List.of("done"), List.of("cancelled")));

    public static TaskState of(String text) {
        return valueOf(text.toUpperCase(Locale.ROOT).replace('-', '_'));
    }

    public String text() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public boolean isFinal() {
        return this == DONE || this == CANCELLED;
    }
}
