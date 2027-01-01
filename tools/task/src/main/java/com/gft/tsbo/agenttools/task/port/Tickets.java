package com.gft.tsbo.agenttools.task.port;

import java.util.List;
import java.util.Optional;

/**
 * The Workspace's decision tickets and Maps ({@code roadmap/}), which {@code at-roadmap} owns: the Task List reads
 * their History only through this port, to tell whether one changed since a Preflight Pin, and the Detail tickets
 * naming a Task, which its Pin holds (A Detail ticket naming a Task as a precondition), and what amends what (Open tickets that
 * amend a Task's inputs). Their status and revision otherwise come through the shared ref resolution.
 */
public interface Tickets {

    /**
     * A ticket that amends others, as {@code at-roadmap list} has it.
     *
     * @param resolved the instant of its Resolution, {@code null} without one
     * @param amends   the Handles of the tickets it amends, in the order of its refs
     */
    record Amending(String id, String handle, String title, String path, String status, long revision,
                    String resolved, List<String> amends) {
    }

    /** The body of a ticket or of a Map, which an input may select too, its History included. */
    String body(String ref);

    /** The Handles of the Detail tickets naming {@code task} in their {@code tasks}, in every status. */
    List<String> details(String task);

    /** The tickets that amend another one, in every status. */
    List<Amending> amending();

    /** The path of a ticket, relative to the Workspace; empty when there is none with this Handle. */
    Optional<String> path(String ticket);
}
