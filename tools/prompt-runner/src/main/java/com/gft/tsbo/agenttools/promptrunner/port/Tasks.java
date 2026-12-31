package com.gft.tsbo.agenttools.promptrunner.port;

import com.gft.tsbo.agenttools.promptrunner.domain.RunTarget;

/** The Task List, as the prompt-runner reads and moves it. */
public interface Tasks {

    /** The Task as it is now. */
    RunTarget read(String task);

    /**
     * Starts the Task for {@code run}.
     *
     * @param leaseMinutes how long the Lease lasts
     * @return the Task as started, in the Stage of this Run
     * @throws StalePreflight when its preconditions changed and it went back to {@code draft}
     */
    RunTarget start(String task, long revision, String run, long leaseMinutes) throws StalePreflight;

    /**
     * Claims the review of an {@code in-review} Task for {@code run}; the Task stays in review.
     *
     * @param leaseMinutes how long the Lease lasts
     */
    void claimReview(String task, long revision, String run, long leaseMinutes);

    /** Whether {@code run} still holds the Task or its review: neither its Agent nor anybody else has ended it. */
    boolean holds(String task, String run);

    /** Releases the Task or its claimed review from {@code run}, {@code aborted} or {@code failed}. */
    void release(String task, String run, String outcome, String reason);

    /**
     * Confirms a Task awaiting approval whose approval an Agent may give, which it checks whoever calls it.
     *
     * @return the Task's status afterwards
     */
    String approve(String task);

    /** Adds a line to the Task's History. */
    void log(String task, String message);

    /** Ends the Run of a Command Task; its outputs are checked, and a failed check ends the Run as failed. */
    void finish(String task, String summary);

    /** The Preflight Pin was stale; the Task waits for its Preflight now. */
    final class StalePreflight extends Exception {

        private static final long serialVersionUID = 1L;

        public StalePreflight(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
