package com.gft.tsbo.agenttools.roadmap.domain;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Who drives a ticket, by its kind (The Build Roadmap as Documents item 10; Detailing the roadmap store item 7):
 * {@code research} an Agent, {@code prototype}, {@code grilling} and {@code detail} a human (An uninterrupted Task
 * List item 4); an {@code errand} names its {@code driver}.
 */
public final class TicketKind {

    public static final String ERRAND = "errand";
    /** A Detail ticket: the decisions of one Detailing, naming its Tasks; never on the frontier. */
    public static final String DETAIL = "detail";

    private static final Map<String, String> DERIVED = Map.of("research", "agent", "prototype", "human",
            "grilling", "human", DETAIL, "human");

    /** The kinds that decide something, so that each says what it amends or that it amends nothing. */
    private static final Set<String> DECLARING = Set.of("grilling", "prototype");

    private TicketKind() {
    }

    /** The driver of a ticket of this kind: the derived one, else the stored one of an errand. */
    public static Optional<String> driver(String kind, Object stored) {
        if (DERIVED.containsKey(kind)) {
            return Optional.of(DERIVED.get(kind));
        }
        return stored instanceof String s ? Optional.of(s) : Optional.empty();
    }

    /**
     * Whether a ticket of this kind declares what it amends, by an {@code amends} ref or {@code amends-none} (Open
     * tickets that amend a Task's inputs item 12).
     */
    public static boolean declares(Object kind) {
        return DECLARING.contains(String.valueOf(kind));
    }

    /** Why {@code driver} does not fit {@code kind}, or empty: required for an errand, refused for the others. */
    public static Optional<String> driverProblem(Object kind, Object driver) {
        if (ERRAND.equals(kind) && driver == null) {
            return Optional.of("an errand names its driver (agent or human)");
        }
        if (!ERRAND.equals(kind) && driver != null) {
            return Optional.of("only an errand names a driver; a " + kind + " ticket's is derived ("
                    + DERIVED.getOrDefault(String.valueOf(kind), "?") + ")");
        }
        return Optional.empty();
    }
}
