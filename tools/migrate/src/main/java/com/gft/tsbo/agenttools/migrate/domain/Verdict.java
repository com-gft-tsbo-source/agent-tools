package com.gft.tsbo.agenttools.migrate.domain;

import java.util.List;

/**
 * A Task's Preflight Pin verdict on one path, the legacy or the new one: stale with its changes, valid, or not
 * checked, since only an open Task with a Preflight and no pending Quality check is.
 *
 * @param unchecked why the Task is not checked ({@code done}, {@code pending Quality check}, …); {@code null} when
 *                  it is
 * @param changes   what makes the Pin stale; empty while it holds
 */
public record Verdict(String unchecked, List<String> changes) {

    public Verdict {
        changes = List.copyOf(changes);
    }

    public static Verdict checked(List<String> changes) {
        return new Verdict(null, changes);
    }

    public static Verdict notChecked(String why) {
        return new Verdict(why, List.of());
    }

    public boolean isChecked() {
        return unchecked == null;
    }

    public boolean isStale() {
        return isChecked() && !changes.isEmpty();
    }

    /** Whether two verdicts of one Task differ: one stale and the other valid. A Task not checked never differs. */
    public boolean differsFrom(Verdict other) {
        return isChecked() && other.isChecked() && isStale() != other.isStale();
    }

    /** {@code valid}, {@code stale: <change>; …} or {@code not checked (<why>)}. */
    public String text() {
        if (!isChecked()) {
            return "not checked (" + unchecked + ")";
        }
        return changes.isEmpty() ? "valid" : "stale: " + String.join("; ", changes);
    }
}
