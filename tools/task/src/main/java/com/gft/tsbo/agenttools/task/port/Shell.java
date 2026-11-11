package com.gft.tsbo.agenttools.task.port;

import java.nio.file.Path;
import java.time.Duration;

/**
 * Runs a script in a shell (Sets and iteration: Set {@code command} generators, Loop filter commands, Command
 * Tasks called by a Set). Every command is allowed; it is recorded in the History (accepted risk).
 */
public interface Shell {

    /** @param timedOut the time limit ended the script; {@code exit} is then meaningless */
    record Outcome(int exit, String stdout, String stderr, boolean timedOut) {

        public boolean succeeded() {
            return !timedOut && exit == 0;
        }
    }

    /**
     * @param shell    {@code bash}, {@code sh}, {@code cmd}, {@code powershell}, … (configured as {@code task.shell})
     * @param timeout  {@code null} for none
     */
    Outcome run(String shell, String script, Path workingDirectory, Duration timeout);
}
