package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.usecase.Lease;
import com.gft.tsbo.agenttools.task.domain.Entry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Recovering from aborted Runs: {@code release} returns a running Task to {@code open}. An {@code aborted} Run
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
        Lease.requireOutcome(outcome);
        var t = context.task(ref);
        TaskListContext.LEASE.checkRelease(t.handle().toString(), t.fm(), run);
        return read.detail(releaseNow(t, outcome, reason == null ? "no reason given" : reason));
    }

    /** Releases every in-progress Task whose Lease has expired; returns their Handles. */
    List<String> releaseExpired() {
        var released = new ArrayList<String>();
        Instant now = context.clock().instant();
        for (var t : context.order().tasks()) {
            if (TaskListContext.LEASE.expired(t.fm(), now)) {
                releaseNow(t, "aborted", Lease.EXPIRED);
                released.add(t.handle().toString());
            }
        }
        return released;
    }

    Map<String, Object> recover() {
        return Map.of("released", releaseExpired());
    }

    private String releaseNow(Entry t, String outcome, String reason) {
        long limit = context.settings().attemptsLimit();
        String run = t.string("run").orElse(null);
        return context.change(t, t.revision(), Lease.releaseLine(outcome, reason), fm -> {
            var released = TaskListContext.LEASE.release(fm, outcome, limit);
            if (released.overLimit()) {
                fm.put("blockers", context.withBlocker(Entry.maps(fm.get("blockers")), "at-task",
                        "Failed " + released.attempts() + " times" + (run == null ? "" : "; last Run " + run) + ": "
                                + reason));
            }
        }, null, false);
    }
}
