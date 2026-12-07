package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.filter.FieldKind;
import java.util.List;
import java.util.Locale;

/**
 * The stored states of a Task (Task model, Drafts and Consult Levels); {@code ready} and {@code blocked} are derived,
 * never stored.
 */
public enum TaskState {
    DRAFT, OPEN, IN_PROGRESS, AWAITING_APPROVAL, AWAITING_HUMAN, IN_REVIEW, DONE, CANCELLED;

    /**
     * The order of the Virtual Field {@code state} in Filter Expressions: a Task's status, whose open sub-states
     * share the rank of {@code open}; {@code draft} ranks first, {@code awaiting-approval} and {@code awaiting-human}
     * with {@code in-progress} (Drafts and Consult Levels item 17).
     */
    public static final FieldKind KIND = FieldKind.ranked(List.of(List.of("draft"),
            List.of("waiting", "ready", "blocked", "open"), List.of("in-progress", "awaiting-approval", "awaiting-human"),
            List.of("in-review"), List.of("done"), List.of("cancelled")));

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
