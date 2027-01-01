package com.gft.tsbo.agenttools.promptrunner.port;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The Task List, or one Group of it, as {@code next} reads it: what it hands out, or why it hands out nothing. */
public interface TaskQueue {

    /**
     * The Task List's own answer; its housekeeping takes place, no Task is claimed. In Parallel Mode it is a Task that
     * can run beside the running ones, and {@link Running} only when there is none.
     */
    Answer next();

    /**
     * The unresolved tickets that concern the Tasks not done, in Planned Order; those a Blocker names in every Group,
     * since it stops them all.
     */
    List<Wait> waits();

    /** The titles of Tasks by Handle. */
    Map<String, String> titles(Collection<String> handles);

    /** The keys of all Groups, disabled and finished ones included. */
    Set<String> groups();

    sealed interface Answer {
    }

    /**
     * A Ready Task, or one whose approval or review an Agent does.
     *
     * @param action {@code approve} or {@code review}; {@code null} for a Ready Task
     * @param stale  what changed since its Preflight and sent it to a new one; empty otherwise
     */
    record Ready(String handle, String title, String stage, String action, List<String> stale) implements Answer {
    }

    /** Only the human can go on: open Blockers, or what is left once nothing is ready. */
    record Waiting(List<Entry> entries, List<String> disabledGroups) implements Answer {
    }

    /**
     * A Task whose turn it is waits only for the human to say whether it waits for undecided tickets that amend what it
     * builds on (Open tickets that amend a Task's inputs item 7).
     */
    record Untriaged(List<Triage> tickets) implements Answer {
    }

    /**
     * An undecided ticket to triage.
     *
     * @param status {@code open} or {@code claimed}
     * @param amends the tickets it amends that the Tasks build on
     * @param tasks  all Tasks not done and untriaged for it, in whatever Group
     */
    record Triage(String ticket, String title, String status, List<String> amends, List<String> tasks,
                  String reason) {
    }

    /** Tasks are in progress. */
    record Running(List<String> handles) implements Answer {
    }

    /** The Task List has nothing left. */
    record Empty() implements Answer {
    }

    /**
     * One thing at a Task that waits for the human.
     *
     * @param blocker the id of the open Blocker, else {@code null}
     * @param more    what else is told about it, by name: {@code ticket}, {@code stage}, {@code dialogue},
     *                {@code task-status} for one whose status waits for the human, {@code waits-for} with the Handles of
     *                what it waits for outside the Group
     */
    record Entry(String task, String reason, String blocker, Map<String, ?> more) {
    }

    /** How a ticket concerns a Task. */
    enum Via { AWAITS, INPUT, BLOCKER }

    /** @param source the input glob or the Blocker's id; empty for {@code AWAITS} */
    record Wait(String task, String ticket, Via via, String source) {
    }
}
