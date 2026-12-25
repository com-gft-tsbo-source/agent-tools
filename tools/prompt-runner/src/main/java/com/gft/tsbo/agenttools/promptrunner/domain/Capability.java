package com.gft.tsbo.agenttools.promptrunner.domain;

/** What an AI CLI offers beyond the common ground of all (Headless AI CLI invocation). */
public enum Capability {
    /** Goes on with an earlier session, {@link RunRequest#resumeSessionId()}. */
    RESUME,
    /** Reports the tokens used. */
    TOKENS,
    /** Reports the cost; that of a resumed session is cumulative. */
    COST_USD,
    /** Limits the turns, {@link RunRequest#maxTurns()}. */
    MAX_TURNS,
    /** Limits the spending, {@link RunRequest#maxBudgetUsd()}. */
    BUDGET_CAP
}
