package com.gft.tsbo.agenttools.promptrunner.domain;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * One headless call of an AI CLI (Headless AI CLI invocation).
 *
 * @param prompt                the rendered Prompt; the runner writes it to stdin
 * @param workingDirectory      the Workspace root
 * @param additionalDirectories more directories the Agent may use
 * @param model                 empty for the CLI's own default
 * @param resumeSessionId       the session to go on with; empty starts a new one
 * @param maxTurns              ignored by a CLI without {@link Capability#MAX_TURNS}
 * @param maxBudgetUsd          ignored by a CLI without {@link Capability#BUDGET_CAP}
 * @param timeout               the runner's to enforce; no CLI has one
 * @param environment           variables added to the process environment
 */
public record RunRequest(String prompt, Path workingDirectory, List<Path> additionalDirectories,
                         Optional<String> model, AccessLevel accessLevel, Optional<String> resumeSessionId,
                         Optional<Integer> maxTurns, Optional<BigDecimal> maxBudgetUsd, Duration timeout,
                         Map<String, String> environment) {

    public RunRequest {
        Objects.requireNonNull(prompt);
        Objects.requireNonNull(workingDirectory);
        Objects.requireNonNull(accessLevel);
        additionalDirectories = List.copyOf(additionalDirectories);
        environment = Map.copyOf(environment);
    }

    /** A new session without limits. */
    public static RunRequest of(String prompt, Path workingDirectory, AccessLevel accessLevel, Duration timeout) {
        return new RunRequest(prompt, workingDirectory, List.of(), Optional.empty(), accessLevel, Optional.empty(),
                Optional.empty(), Optional.empty(), timeout, Map.of());
    }

    public RunRequest withModel(Optional<String> name) {
        return new RunRequest(prompt, workingDirectory, additionalDirectories, name, accessLevel, resumeSessionId,
                maxTurns, maxBudgetUsd, timeout, environment);
    }

    public RunRequest withEnvironment(Map<String, String> variables) {
        return new RunRequest(prompt, workingDirectory, additionalDirectories, model, accessLevel, resumeSessionId,
                maxTurns, maxBudgetUsd, timeout, variables);
    }

    public RunRequest resuming(String sessionId) {
        return new RunRequest(prompt, workingDirectory, additionalDirectories, model, accessLevel,
                Optional.of(sessionId), maxTurns, maxBudgetUsd, timeout, environment);
    }
}
