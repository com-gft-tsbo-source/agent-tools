package com.gft.tsbo.agenttools.wayfinder.port;

import java.util.Optional;

/** The ADRs of the Workspace's doc store. */
public interface Adrs {

    /** The file of the ADR with this Handle, relative to the Workspace root; empty when there is none. */
    Optional<String> path(String handle);
}
