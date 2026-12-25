package com.gft.tsbo.agenttools.promptrunner.port;

import com.gft.tsbo.agenttools.promptrunner.domain.TicketTarget;
import java.util.OptionalLong;

/** The Roadmap's tickets, as the prompt-runner reads and moves them. */
public interface Tickets {

    /** The ticket as it is now. */
    TicketTarget read(String ticket);

    /**
     * Claims the ticket for {@code run}.
     *
     * @param leaseMinutes how long the Lease lasts at least; empty for the length of the ticket's kind
     */
    void claim(String ticket, long revision, String run, OptionalLong leaseMinutes);

    /** Releases the ticket from {@code run}, {@code aborted} or {@code failed}. */
    void release(String ticket, String run, String outcome, String reason);
}
