package com.gft.tsbo.agenttools.task.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** How much the work on Tasks and Groups involves the human (Interaction Modes item 1). */
public enum InteractionMode {
    CO_WORK("co-work"), SUPPORTED("supported"), AUTOMATIC("automatic");

    /** The field of a Task or Group that holds its own mode, and the config key {@code task.interaction-mode}. */
    public static final String FIELD = "interaction-mode";
    /** The mode of the Run in progress, written by {@code start} (Interaction Modes in the Tools item 4). */
    public static final String RUN_FIELD = "run-mode";

    private final String text;

    InteractionMode(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }

    public static List<String> texts() {
        return Arrays.stream(values()).map(InteractionMode::text).toList();
    }

    /** The mode {@code raw} names; empty for anything else. */
    public static Optional<InteractionMode> of(Object raw) {
        return Arrays.stream(values()).filter(m -> m.text.equals(raw)).findFirst();
    }
}
