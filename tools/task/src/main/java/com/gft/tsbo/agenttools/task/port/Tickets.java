package com.gft.tsbo.agenttools.task.port;

import java.util.List;

/**
 * The Workspace's decision tickets ({@code roadmap/}), which {@code at-roadmap} owns: the Task List reads a ticket's
 * History only through this port, to tell whether it changed since a Preflight Pin (Detailing T-0071), and the Detail
 * tickets naming a Task, which its Pin holds (A Detail ticket naming a Task as a precondition). Their status and
 * revision come through the shared ref resolution.
 */
public interface Tickets {

    /** The body of a ticket, its History included. */
    String body(String ref);

    /** The Handles of the Detail tickets naming {@code task} in their {@code tasks}, in every status. */
    List<String> details(String task);
}
