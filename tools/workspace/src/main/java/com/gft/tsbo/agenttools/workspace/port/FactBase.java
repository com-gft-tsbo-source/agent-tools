package com.gft.tsbo.agenttools.workspace.port;

import com.gft.tsbo.agenttools.workspace.domain.Drift;
import java.util.Optional;

/** The Facts extracted from the Workspace's sources. */
public interface FactBase {

    /** How the sources drifted from the current Scan; empty before the first one. */
    Optional<Drift> drift();
}
