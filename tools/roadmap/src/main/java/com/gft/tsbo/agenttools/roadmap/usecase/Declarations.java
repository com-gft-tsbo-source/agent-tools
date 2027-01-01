package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.roadmap.domain.TicketKind;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What a ticket declares to amend (Open tickets that amend a Task's inputs item 12): a {@code grilling} or
 * {@code prototype} ticket has an {@code amends} ref or {@code amends-none}, never both; the other kinds need neither
 * and take no {@code amends-none}.
 */
final class Declarations {

    /** How a write is told to declare. */
    private static final String HOW = "--ref amends=<ticket> for each ticket whose decision it changes or fills a gap "
            + "in, or --amends-none";

    private Declarations() {
    }

    static boolean amends(List<Map<String, Object>> refs) {
        return refs.stream().anyMatch(r -> RoadmapPolicy.AMENDS.equals(r.get("rel")));
    }

    static boolean none(Map<String, Object> fm) {
        return Boolean.TRUE.equals(fm.get(RoadmapPolicy.AMENDS_NONE));
    }

    /** Whether the ticket's kind asks for a declaration it does not have. */
    static boolean missing(Object kind, boolean none, List<Map<String, Object>> refs) {
        return TicketKind.declares(kind) && !none && !amends(refs);
    }

    /** What is wrong with a stored {@code amends-none}: its kind takes none, or an {@code amends} ref is beside it. */
    static Optional<String> problem(Map<String, Object> fm) {
        if (!none(fm)) {
            return Optional.empty();
        }
        if (!TicketKind.declares(fm.get("kind"))) {
            return Optional.of(kindProblem(fm.get("kind")));
        }
        return amends(RoadmapPolicy.refs(fm)) ? Optional.of("amends-none stands beside an amends ref; a ticket has one "
                + "or the other") : Optional.empty();
    }

    /**
     * @param refs the refs the same call gives
     * @throws ToolException usage (exit 2) for {@code --amends-none} beside an {@code amends} ref; rejected (exit 5)
     *                       for it on a kind that takes none
     */
    static void checkNone(Object kind, List<Map<String, Object>> refs) {
        if (amends(refs)) {
            throw ToolException.usage("--amends-none says that the ticket amends nothing; give it without --ref "
                    + "amends=<ticket>, or the refs without it.");
        }
        if (!TicketKind.declares(kind)) {
            throw new ToolException(Problem.rejected(kindProblem(kind) + ". Nothing was written."));
        }
    }

    /** The refusal (exit 5) of a ticket without a declaration, naming both ways to declare. */
    static ToolException undeclared(String what, Object kind) {
        return new ToolException(Problem.rejected(what + " does not say what it amends; a " + kind + " ticket is given "
                + HOW + ". Nothing was written."));
    }

    private static String kindProblem(Object kind) {
        return "only a grilling or prototype ticket takes amends-none; " + ("errand".equals(kind) ? "an " : "a ") + kind
                + " ticket declares nothing";
    }
}
