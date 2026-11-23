package com.gft.tsbo.agenttools.common.domain.document;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;

/** The revision check every write of a Document makes before it changes anything (Detailing the neutral store). */
public final class Revisions {

    private Revisions() {
    }

    /**
     * @param current  the Document's stored revision
     * @param expected the revision the caller last read
     * @throws ToolException conflict (exit 4) when they differ, with the stored revision as {@code revision}
     */
    public static void require(Handle handle, long current, long expected) {
        if (current != expected) {
            throw new ToolException(Problem.conflict(handle + " is at revision " + current + ", not " + expected
                    + "; read it again.").with("revision", current));
        }
    }
}
