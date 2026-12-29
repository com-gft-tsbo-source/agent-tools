package com.gft.tsbo.agenttools.workspace.domain;

/**
 * How the sources drifted from the current Scan of the Fact Base.
 *
 * @param scan    its id
 * @param created when it was made
 * @param drift   whether any file changed, was added or removed since
 */
public record Drift(String scan, String created, boolean drift, int changed, int added, int removed) {
}
