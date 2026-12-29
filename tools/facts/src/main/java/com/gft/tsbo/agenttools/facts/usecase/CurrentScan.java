package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.facts.domain.Scan;
import com.gft.tsbo.agenttools.facts.port.ScanStore;

/** The Scan that questions about the Fact Base are answered from. */
final class CurrentScan {

    private CurrentScan() {
    }

    /** @throws ToolException not found (exit 3) before the first Scan */
    static Scan of(ScanStore store) {
        return store.current().orElseThrow(() -> new ToolException(Problem.notFound(
                "The Workspace has no Scan yet; make one with at-source-inventory scan.")));
    }
}
