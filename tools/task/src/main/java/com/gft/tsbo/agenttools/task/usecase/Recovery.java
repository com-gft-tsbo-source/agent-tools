package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Recovering from aborted Runs: {@code release} returns a running Task to {@code open}. An {@code aborted} Run
 * (cause outside the Task) costs no attempt; a {@code failed} one counts, with a Blocker above the attempts
 * limit. Tasks whose Lease expired are released as aborted by {@code next}, {@code ready} and {@code start}, or
 * explicitly by {@code recover}; no daemon is needed.
 */
final class Recovery {

    static final List<String> OUTCOMES = List.of("aborted", "failed");

    private final TaskListContext context;
    private final ReadModel read;

    Recovery(TaskListContext context, ReadModel read) {
        this.context = context;
        this.read = read;
    }

    Map<String, Object> release(String ref, String run, String outcome, String reason) {
        if (!OUTCOMES.contains(outcome)) {
            throw ToolException.usage("--outcome must be one of " + OUTCOMES + ", not '" + outcome + "'.");
        }
        var t = context.task(ref);
        if (t.state() != TaskState.IN_PROGRESS) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + ", not in-progress."));
        }
        var current = t.string("run");
        if (run != null && current.isPresent() && !current.get().equals(run)) {
            throw new ToolException(Problem.conflict(t.handle() + " runs in " + current.get() + ", not " + run
                    + "."));
        }
        return read.detail(releaseNow(t, outcome, reason == null ? "no reason given" : reason));
    }

    /** Releases every in-progress Task whose Lease has expired; returns their Handles. */
    List<String> releaseExpired() {
        var released = new ArrayList<String>();
        Instant now = context.clock().instant();
        for (var t : context.order().tasks()) {
            if (t.state() == TaskState.IN_PROGRESS && expired(t, now)) {
                releaseNow(t, "aborted", "lease expired");
                released.add(t.handle().toString());
            }
        }
        return released;
    }

    Map<String, Object> recover() {
        return Map.of("released", releaseExpired());
    }

    private static boolean expired(Entry t, Instant now) {
        try {
            return t.string("lease-until").map(Instant::parse).map(lease -> !now.isBefore(lease)).orElse(false);
        } catch (DateTimeParseException e) {
            return true;
        }
    }

    private String releaseNow(Entry t, String outcome, String reason) {
        boolean failed = "failed".equals(outcome);
        long attempts = t.counter("attempts") + (failed ? 1 : 0);
        long limit = context.settings().attemptsLimit();
        String run = t.string("run").orElse(null);
        return context.change(t, t.revision(), "released (" + outcome + "): " + reason, fm -> {
            fm.put("status", TaskState.OPEN.text());
            fm.put("attempts", attempts);
            fm.remove("run");
            fm.remove("started");
            fm.remove("lease-until");
            fm.remove("enriched");
            if (failed && attempts > limit) {
                fm.put("blockers", context.withBlocker(Entry.maps(fm.get("blockers")), "at-task",
                        "Failed " + attempts + " times" + (run == null ? "" : "; last Run " + run) + ": " + reason));
            }
        }, null, false);
    }
}
