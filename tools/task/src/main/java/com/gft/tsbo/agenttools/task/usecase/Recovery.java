package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.document.History.Operation;
import com.gft.tsbo.agenttools.common.usecase.Lease;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Operations;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Recovering from aborted Runs: {@code release} returns a running Task to {@code open}; one whose review a Run holds
 * stays {@code in-review}, its review due again (The loop of at-prompt-runner item 3). An {@code aborted} Run
 * (cause outside the Task) costs no attempt; a {@code failed} one counts, with a Blocker above the attempts
 * limit. Tasks whose Lease expired are released as aborted by {@code next}, {@code ready} and {@code start}, or
 * explicitly by {@code recover}; no daemon is needed. The Lease itself is {@code common}'s.
 */
final class Recovery {

    private final TaskListContext context;
    private final ReadModel read;

    Recovery(TaskListContext context, ReadModel read) {
        this.context = context;
        this.read = read;
    }

    Map<String, Object> release(String ref, String run, String outcome, String reason) {
        return release(Operations.RELEASE, ref, run, outcome, reason);
    }

    /** @param operation what releases it: {@code release} or {@code redo} */
    Map<String, Object> release(Operation operation, String ref, String run, String outcome, String reason) {
        Lease.requireOutcome(outcome);
        var t = context.task(ref);
        // An in-review Task no Run holds is refused as not in-progress.
        var lease = t.reviewClaimed() ? TaskListContext.leaseOf(t) : TaskListContext.LEASE;
        lease.checkRelease(t.handle().toString(), t.fm(), run);
        return read.detail(releaseNow(t, operation, outcome, reason == null ? "no reason given" : reason));
    }

    /** Releases every running Task and claimed review whose Lease has expired; returns their Handles. */
    List<String> releaseExpired() {
        return releaseExpired(Operations.EXPIRE);
    }

    private List<String> releaseExpired(Operation operation) {
        var released = new ArrayList<String>();
        Instant now = context.clock().instant();
        for (var t : context.order().tasks()) {
            if (t.running() && TaskListContext.leaseOf(t).expired(t.fm(), now)) {
                releaseNow(t, operation, "aborted", Lease.EXPIRED);
                released.add(t.handle().toString());
            }
        }
        return released;
    }

    Map<String, Object> recover() {
        return Map.of("released", releaseExpired(Operations.RECOVER));
    }

    private String releaseNow(Entry t, Operation operation, String outcome, String reason) {
        long limit = context.settings().attemptsLimit();
        String run = t.string("run").orElse(null);
        return context.change(t, t.revision(), operation, Lease.releaseLine(outcome, reason), fm -> {
            // The release of a Stage's Run writes open; edited settles a released Preflight Run back into draft.
            var released = TaskListContext.leaseOf(t).release(fm, outcome, limit);
            if (released.overLimit()) {
                fm.put("blockers", context.withBlocker(Entry.maps(fm.get("blockers")), "at-task",
                        "Failed " + released.attempts() + " times" + (run == null ? "" : "; last Run " + run) + ": "
                                + reason));
            }
        }, null, false);
    }
}
