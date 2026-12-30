package com.gft.tsbo.agenttools.doc.port;

import java.util.Map;
import java.util.Set;

/**
 * The Task List, which {@code at-task} owns: {@code at-review} reads the reviewed Task's state and hands the verdict
 * of a Review Report to it only through this port (The review Executable).
 */
public interface Tasks {

    /** One Task as {@code at-task show} gives it; {@code revision} is what a {@code reviews} Pin is compared with. */
    record Task(String id, String handle, String state, long revision) {

        public boolean inReview() {
            return "in-review".equals(state);
        }
    }

    /**
     * @param ref a Handle or Document ID
     * @throws com.gft.tsbo.agenttools.common.domain.ToolException when there is no such Task
     */
    Task show(String ref);

    /**
     * The Handles of the Review Reports {@code at-task review submit} has linked to the Task, whatever their verdict:
     * they no longer count as open (The human's report after an Agent's approval).
     *
     * @param task a Handle or Document ID; one {@code at-task} does not know has none
     */
    Set<String> linkedReports(String task);

    /**
     * Links the Review Report to the Task; its verdict decides done or rework ({@code at-task review submit}).
     *
     * @param revision the Review Report's revision
     * @return the Task as {@code at-task} returns it
     * @throws com.gft.tsbo.agenttools.common.domain.ToolException with {@code at-task}'s exit code when it refuses
     */
    Map<String, Object> submitReview(String task, String report, long revision);
}
