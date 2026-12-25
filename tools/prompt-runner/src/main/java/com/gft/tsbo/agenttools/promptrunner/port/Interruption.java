package com.gft.tsbo.agenttools.promptrunner.port;

import java.util.function.Supplier;

/** Ctrl-C, or another request that the prompt-runner end, while a Run is on. */
public interface Interruption {

    /**
     * Does {@code work}; when the runner is asked to end meanwhile, {@link #requested()} turns true, what
     * {@link #onRequest} was given runs, and the runner ends only once {@code work} has.
     */
    <T> T guard(Supplier<T> work);

    boolean requested();

    /** Runs {@code action} once when the runner is asked to end; at once when it was already. */
    void onRequest(Runnable action);

    /** One that never comes. */
    static Interruption none() {
        return new Interruption() {
            @Override
            public <T> T guard(Supplier<T> work) {
                return work.get();
            }

            @Override
            public boolean requested() {
                return false;
            }

            @Override
            public void onRequest(Runnable action) {
                // it never comes
            }
        };
    }
}
