package com.gft.tsbo.agenttools.workspace.port;

import java.util.Map;

/** What comes next over the Task List and the Roadmap. */
public interface NextItem {

    /** The item handed out, or {@code stopped} with the reason and the data of the stop. */
    Map<String, Object> next();
}
