package com.gft.tsbo.agenttools.template.port;

import java.util.Map;

/** The tickets of the roadmap store, read through their owner. */
public interface Tickets {

    /** A ticket as its owner shows it: its frontmatter, its driver (derived or stored) and its body. */
    record Ticket(Map<String, Object> frontmatter, String driver, String body) {
    }

    /** A Map, by what a Prompt names of it. */
    record RoadmapMap(String handle, String title) {
    }

    /**
     * @param ref the ticket's Handle or Document ID
     * @throws com.gft.tsbo.agenttools.common.domain.ToolException the owner's failure: not found (exit 3) for no
     *         such ticket, usage (exit 2) for a Map
     */
    Ticket ticket(String ref);

    /** @param ref the Map's Document ID or Handle */
    RoadmapMap map(String ref);
}
