package com.gft.tsbo.agenttools.promptrunner.port;

/** Renders the Prompt of a Task's current Stage, or of a ticket. */
@FunctionalInterface
public interface Prompts {

    /** @param template the Prompt Template file it was rendered from */
    record Prompt(String text, String template) {
    }

    /** @param subject the Handle of the Task or the ticket */
    Prompt of(String subject);
}
