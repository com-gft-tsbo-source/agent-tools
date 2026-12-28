package com.gft.tsbo.agenttools.workspace.port;

import com.gft.tsbo.agenttools.workspace.domain.Created;
import com.gft.tsbo.agenttools.workspace.domain.NewTicket;
import java.util.List;

/** The Maps and tickets of the Workspace. */
public interface Roadmap {

    /** @param frontier the number of takeable tickets */
    record MapState(String handle, String title, int open, int claimed, int frontier) {
    }

    Created createMap(String title, String destination);

    Created createTicket(NewTicket ticket);

    List<MapState> activeMaps();
}
