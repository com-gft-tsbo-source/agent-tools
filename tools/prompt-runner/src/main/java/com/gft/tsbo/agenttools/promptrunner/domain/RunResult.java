package com.gft.tsbo.agenttools.promptrunner.domain;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * What an adapter read from the output of its AI CLI (Headless AI CLI invocation). It tells how the CLI ended; the
 * outcome of the Run also depends on what the Agent did.
 *
 * @param text      the Agent's final answer; empty text when there is none
 * @param model     the model the CLI says it used
 * @param costUsd   as reported: for a resumed session the cost of the whole session so far
 * @param error     why the call failed; empty when it succeeded
 * @param apiErrorStatus the HTTP status of the API error it failed with; empty for any other failure
 * @param process   the exit code, the raw streams and the duration
 */
public record RunResult(String text, Optional<String> sessionId, Optional<String> model, Optional<TokenUsage> tokens,
                        Optional<BigDecimal> costUsd, Optional<String> error,
                        Optional<Integer> apiErrorStatus, ProcessResult process) {

    public boolean succeeded() {
        return error.isEmpty();
    }
}
