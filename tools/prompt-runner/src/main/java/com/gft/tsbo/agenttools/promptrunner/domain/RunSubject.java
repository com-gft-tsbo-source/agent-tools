package com.gft.tsbo.agenttools.promptrunner.domain;

import java.util.Objects;

/**
 * What a Run works on: a Task in one of its Stages, the review of a Task, or a ticket, which has no Stage.
 *
 * @param id     the Document ID
 * @param handle the Handle, for the record's title
 * @param stage  {@code preflight}, {@code execute}, {@code quality-check} or {@link #REVIEW}; {@code null} for a
 *               ticket
 */
public record RunSubject(Kind kind, String id, String handle, String stage) {

    /** The {@code stage} of a review Run, though a review is no Stage of the Task (The loop of at-prompt-runner). */
    public static final String REVIEW = "review";

    public enum Kind {
        TASK("task"), TICKET("ticket");

        private final String field;

        Kind(String field) {
            this.field = field;
        }

        /** The Run record's field naming the subject. */
        public String field() {
            return field;
        }
    }

    public RunSubject {
        Objects.requireNonNull(kind);
        Objects.requireNonNull(id);
        Objects.requireNonNull(handle);
    }

    public static RunSubject task(String id, String handle, String stage) {
        return new RunSubject(Kind.TASK, id, handle, Objects.requireNonNull(stage));
    }

    public static RunSubject ticket(String id, String handle) {
        return new RunSubject(Kind.TICKET, id, handle, null);
    }

    /** The Run record's title, e.g. {@code T-0125 execute}. */
    public String title() {
        return stage == null ? handle : handle + " " + stage;
    }
}
