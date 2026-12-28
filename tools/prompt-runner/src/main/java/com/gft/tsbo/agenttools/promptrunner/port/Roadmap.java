package com.gft.tsbo.agenttools.promptrunner.port;

import java.util.List;
import java.util.Optional;

/** The Maps and their tickets as {@code next} reads them. */
public interface Roadmap {

    /**
     * The frontier of every active Map, or of one.
     *
     * @param map a Map's Handle, or {@code null} for all active Maps
     */
    Frontier frontier(String map);

    /** A ticket or Map; empty when there is none of that Handle. */
    Optional<Node> find(String handle);

    /** The active Maps in creation order. */
    List<Node> activeMaps();

    /**
     * The takeable tickets, or why there are none.
     *
     * @param claimed  the claimed tickets everything waits for
     * @param blocked  the open tickets blocked from outside, as the Roadmap reports them
     * @param finished whether no Map is active, or the one asked for is reached
     * @param skipped  the tickets whose expired Lease could not be released, as the Roadmap reports them
     */
    record Frontier(List<Takeable> tickets, List<String> claimed, List<Object> blocked, boolean finished,
                    List<Object> skipped) {
    }

    record Takeable(String handle, String title, String driver, String map) {
    }

    /**
     * @param map       whether it is a Map
     * @param state     where it stands
     * @param dependsOn the Handles of the tickets and Maps that block it
     */
    record Node(String handle, String title, boolean map, State state, List<String> dependsOn) {
    }

    /** {@code OPEN} is an open ticket or an active Map, {@code CLOSED} a decided ticket or a reached Map. */
    enum State { OPEN, CLAIMED, CLOSED }
}
