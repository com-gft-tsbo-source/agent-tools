package com.gft.tsbo.agenttools.task.domain;

import java.util.Locale;

/** The stored states of a Task (Task model); {@code ready} and {@code blocked} are derived, never stored. */
public enum TaskState {
    OPEN, IN_PROGRESS, IN_REVIEW, DONE, CANCELLED;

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
