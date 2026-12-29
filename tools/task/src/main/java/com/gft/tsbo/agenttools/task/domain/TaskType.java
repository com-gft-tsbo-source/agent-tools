package com.gft.tsbo.agenttools.task.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What a special Task is, its field {@code task-type}; an ordinary Task has none (Interaction Modes item 8,
 * Interaction Modes in the Tools item 3).
 */
public enum TaskType {
    /** The Task that derives a Group's Tasks. */
    GROUP_DETAIL("group-detail"),
    GROUP_REVIEW("group-review"),
    GROUP_CLOSE("group-close"),
    /** A Task that is itself a session on the Map. */
    ROADMAP("roadmap");

    public static final String FIELD = "task-type";
    /** The types a Group has one Task of. */
    public static final List<TaskType> OF_A_GROUP = List.of(GROUP_DETAIL, GROUP_REVIEW, GROUP_CLOSE);

    private final String text;

    TaskType(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }

    /** The type of a Task; empty for an ordinary one. */
    public static Optional<TaskType> of(Entry task) {
        return Arrays.stream(values()).filter(t -> t.text.equals(task.fm().get(FIELD))).findFirst();
    }

    /**
     * Whether {@code task} details another Group than its own: a {@code group-detail} Task that depends on a Task of
     * its own Group. A Group's own one comes first in it; before Interaction Modes a Group ended with the detailing
     * of the next.
     *
     * @param byId the entries by ID and Handle
     */
    public static boolean detailsAnotherGroup(Entry task, Map<String, Entry> byId) {
        return of(task).filter(GROUP_DETAIL::equals).isPresent() && task.dependsOn().stream().map(byId::get)
                .anyMatch(d -> d != null && d.group().equals(task.group()));
    }
}
