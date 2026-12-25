package com.gft.tsbo.agenttools.promptrunner.domain;

/** The tokens of one Run, as the adapter reports them. */
public record TokenUsage(long input, long output, long cacheRead, long cacheWrite) {
}
