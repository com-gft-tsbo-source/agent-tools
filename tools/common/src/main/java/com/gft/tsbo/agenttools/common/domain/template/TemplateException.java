package com.gft.tsbo.agenttools.common.domain.template;

/**
 * A template failed to parse or to execute. The message follows Go's format, e.g.
 * {@code template: prompt:3:9: executing "prompt" at <.task.titel>: map has no entry for key "titel"}.
 */
public class TemplateException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public enum Phase { PARSE, EXECUTE }

    private final Phase phase;

    TemplateException(Phase phase, String message) {
        super(message);
        this.phase = phase;
    }

    TemplateException(Phase phase, String message, Throwable cause) {
        super(message, cause);
        this.phase = phase;
    }

    public Phase phase() {
        return phase;
    }
}
