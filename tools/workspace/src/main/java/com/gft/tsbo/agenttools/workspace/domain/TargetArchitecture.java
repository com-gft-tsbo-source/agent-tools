package com.gft.tsbo.agenttools.workspace.domain;

/** The Brief's {@code target-architecture}. */
public enum TargetArchitecture {
    GIVEN("given"), TO_BE_PROPOSED("to-be-proposed");

    private final String key;

    TargetArchitecture(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static TargetArchitecture of(String key) {
        for (var value : values()) {
            if (value.key.equals(key)) {
                return value;
            }
        }
        throw new IllegalArgumentException("No target architecture '" + key + "'.");
    }
}
