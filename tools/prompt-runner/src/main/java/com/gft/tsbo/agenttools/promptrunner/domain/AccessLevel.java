package com.gft.tsbo.agenttools.promptrunner.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** What an Agent may do in a Run, coarse enough for every AI CLI (Headless AI CLI invocation). */
public enum AccessLevel {
    READ_ONLY, EDIT_FILES, FULL_AUTO;

    /** The name in the configuration, e.g. {@code edit-files}. */
    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Optional<AccessLevel> parse(String key) {
        return Arrays.stream(values()).filter(l -> l.key().equals(key)).findFirst();
    }

    public static List<String> keys() {
        return Arrays.stream(values()).map(AccessLevel::key).toList();
    }
}
