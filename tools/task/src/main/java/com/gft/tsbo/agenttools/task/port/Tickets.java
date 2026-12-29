package com.gft.tsbo.agenttools.task.port;

import java.util.List;

/**
 * The Workspace's decision tickets and Maps ({@code roadmap/}), which {@code at-roadmap} owns: the Task List reads
 * their History only through this port, to tell whether one changed since a Preflight Pin, and the Detail tickets
 * naming a Task, which its Pin holds (A Detail ticket naming a Task as a precondition). Their status and revision
 * come through the shared ref resolution.
 */
public interface Tickets {

    /** The body of a ticket or of a Map, which an input may select too, its History included. */
    String body(String ref);

    /** The Handles of the Detail tickets naming {@code task} in their {@code tasks}, in every status. */
    List<String> details(String task);
}
