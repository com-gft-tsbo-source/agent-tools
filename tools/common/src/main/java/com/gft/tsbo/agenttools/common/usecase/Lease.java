package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Claiming a Document for a Run under a Lease and releasing it (Recovering from aborted Runs). It works on a Document's
 * frontmatter, inside the Tool's own edit step, and neither reads nor writes Documents; each Tool keeps the write, the
 * History and the consequences of a release (a Blocker above the attempts limit). The claimed and released statuses and the field holding the start come per type; {@code run},
 * {@code lease-until} and {@code attempts} are the same for all.
 */
public final class Lease {

    public static final String RUN = "run";
    public static final String LEASE_UNTIL = "lease-until";
    public static final String ATTEMPTS = "attempts";

    /** How a Run ends without finishing: {@code aborted} (cause outside, no attempt) or {@code failed} (counted). */
    public static final List<String> OUTCOMES = List.of("aborted", "failed");

    /** The reason of a release when the Lease expired. */
    public static final String EXPIRED = "lease expired";

    /**
     * @param claimedStatus  the status of a claimed Document ({@code in-progress} for a Task)
     * @param releasedStatus the status a release returns it to
     * @param startField     the field holding when it was claimed ({@code started} for a Task)
     */
    public record Fields(String claimedStatus, String releasedStatus, String startField) {

        public Fields {
            Objects.requireNonNull(claimedStatus);
            Objects.requireNonNull(releasedStatus);
            Objects.requireNonNull(startField);
        }
    }

    /**
     * @param attempts  the attempts after the release
     * @param overLimit a failed Run took the attempts above the limit; the Tool draws the consequence
     */
    public record Released(long attempts, boolean overLimit) {
    }

    private final Fields fields;

    public Lease(Fields fields) {
        this.fields = Objects.requireNonNull(fields);
    }

    /** {@code --outcome} is one of {@link #OUTCOMES}; a usage error otherwise. */
    public static void requireOutcome(String outcome) {
        if (!OUTCOMES.contains(outcome)) {
            throw ToolException.usage("--outcome must be one of " + OUTCOMES + ", not '" + outcome + "'.");
        }
    }

    /** The History line of a release. */
    public static String releaseLine(String outcome, String reason) {
        return "released (" + outcome + "): " + reason;
    }

    public boolean claimed(Map<String, Object> fm) {
        return fields.claimedStatus().equals(fm.get("status"));
    }

    /** Claims for {@code run} (none: removed) until {@code now} plus {@code length}. */
    public void claim(Map<String, Object> fm, String run, Instant now, Duration length) {
        fm.put("status", fields.claimedStatus());
        fm.put(fields.startField(), Timestamps.format(now));
        fm.put(LEASE_UNTIL, Timestamps.format(now.plus(length)));
        if (run != null) {
            fm.put(RUN, run);
        } else {
            fm.remove(RUN);
        }
    }

    /** A claimed Document whose Lease ended at or before {@code now}; an unreadable Lease has expired. */
    public boolean expired(Map<String, Object> fm, Instant now) {
        if (!claimed(fm) || !(fm.get(LEASE_UNTIL) instanceof String until)) {
            return false;
        }
        try {
            return !now.isBefore(Instant.parse(until));
        } catch (DateTimeParseException e) {
            return true;
        }
    }

    /**
     * Refuses a release of a Document that is not claimed (exit 5), or that runs in another Run than {@code run}
     * (exit 4); without {@code run}, or without a recorded one, any Run may release.
     */
    public void checkRelease(String handle, Map<String, Object> fm, String run) {
        if (!claimed(fm)) {
            throw new ToolException(Problem.rejected(handle + " is " + fm.get("status") + ", not "
                    + fields.claimedStatus() + "."));
        }
        if (run != null && fm.get(RUN) instanceof String current && !current.equals(run)) {
            throw new ToolException(Problem.conflict(handle + " runs in " + current + ", not " + run + "."));
        }
    }

    /** Back to the released status, the Run ended; a {@code failed} outcome counts an attempt. */
    public Released release(Map<String, Object> fm, String outcome, long limit) {
        boolean failed = "failed".equals(outcome);
        long attempts = (fm.get(ATTEMPTS) instanceof Number n ? n.longValue() : 0) + (failed ? 1 : 0);
        fm.put("status", fields.releasedStatus());
        fm.put(ATTEMPTS, attempts);
        end(fm);
        return new Released(attempts, failed && attempts > limit);
    }

    /** Ends the Run: removes {@code run}, the start and the Lease; the status is the caller's. */
    public void end(Map<String, Object> fm) {
        fm.remove(RUN);
        fm.remove(fields.startField());
        fm.remove(LEASE_UNTIL);
    }

    /**
     * Renews the Lease of a claimed Document to {@code now} plus {@code length}, expired or not; else nothing. One that
     * runs longer already stays (The Lease of a ticket Run).
     */
    public void renew(Map<String, Object> fm, Instant now, Duration length) {
        if (claimed(fm) && (!(fm.get(LEASE_UNTIL) instanceof String) || expired(fm, now.plus(length)))) {
            fm.put(LEASE_UNTIL, Timestamps.format(now.plus(length)));
        }
    }
}
