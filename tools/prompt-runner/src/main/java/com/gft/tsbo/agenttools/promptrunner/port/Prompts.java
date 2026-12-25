package com.gft.tsbo.agenttools.promptrunner.port;

/** Renders the Prompt of a Task's current Stage. */
@FunctionalInterface
public interface Prompts {

    /** @param template the Prompt Template file it was rendered from */
    record Prompt(String text, String template) {
    }

    Prompt ofTask(String task);
}
