package com.gft.tsbo.agenttools.facts.port;

import com.gft.tsbo.agenttools.facts.domain.Scan;

/** The Fact Base of a Workspace, {@code <ws>/facts/}. */
public interface ScanStore {

    /**
     * Writes the Scan and makes it the current one, all or nothing: after a failure the previous Scan is current and
     * nothing of the new one is left.
     */
    void write(Scan scan);
}
