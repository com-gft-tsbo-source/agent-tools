package com.gft.tsbo.agenttools.promptrunner.port;

import java.util.function.Supplier;

/** Ctrl-C, or another request that the prompt-runner end, while a Run is on. */
public interface Interruption {

    /**
     * Does {@code work}; when the runner is asked to end meanwhile, {@link #requested()} turns true, what
     * {@link #onRequest} was given runs, and the runner ends only once {@code work} has. A guard within another
     * leaves the waiting to the outer one. When the runner is ending already, nobody waits: {@link #requested()} is
     * true from the start, and {@code work} must begin nothing.
     */
    <T> T guard(Supplier<T> work);

    boolean requested();

    /**
     * Asks the runner to end, as Ctrl-C does, and returns once what {@link #onRequest} was given has run: for a
     * failure after which nobody would look after the active Runs.
     */
    void request();

    /**
     * Runs {@code action} once when the runner is asked to end; at once when it was already.
     *
     * @return takes the action back, for when what it ends has ended by itself
     */
    Runnable onRequest(Runnable action);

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
            public void request() {
            }

            @Override
            public Runnable onRequest(Runnable action) {
                return () -> { };
            }
        };
    }
}
