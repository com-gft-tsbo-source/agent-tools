package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.port.ProcessLauncher;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Lets one thread at a time do the prompt-runner's own work in Parallel Mode: asking {@code next}, starting, judging,
 * releasing and recording a Run. The calls of the other Tools in this JVM and the store of the Run records are made
 * for one thread. Only while a process works does its Run give up the turn, so that the Agents work side by side.
 */
public final class Turn {

    private final ReentrantLock lock = new ReentrantLock(true);

    /** Does {@code work} once it is the caller's turn. */
    public <T> T hold(Supplier<T> work) {
        lock.lock();
        try {
            return work.get();
        } finally {
            lock.unlock();
        }
    }

    /** {@code launcher}, giving up the turn, which its caller must {@link #hold}, while the process is on. */
    public ProcessLauncher around(ProcessLauncher launcher) {
        return (List<String> command, Path workingDirectory, Map<String, String> environment, String stdin,
                Duration timeout) -> {
            lock.unlock();
            ProcessResult result;
            try {
                result = launcher.run(command, workingDirectory, environment, stdin, timeout);
            } finally {
                lock.lock();
            }
            return result;
        };
    }
}
