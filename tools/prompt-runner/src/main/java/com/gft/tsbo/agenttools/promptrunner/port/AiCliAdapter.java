package com.gft.tsbo.agenttools.promptrunner.port;

import com.gft.tsbo.agenttools.promptrunner.domain.Capability;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One AI CLI (Headless AI CLI invocation): builds its command line and reads its output. It starts no process; the
 * runner owns that, stdin and the raw streams.
 */
public interface AiCliAdapter {

    /** The name in the configuration, e.g. {@code claude}. */
    String name();

    /** Why there is nothing to start on this machine; the Run then ends as one whose process could not be started. */
    default Optional<String> cannotStart() {
        return Optional.empty();
    }

    /** The argument vector; the process gets {@link RunRequest#prompt()} on stdin. */
    List<String> command(RunRequest request);

    /**
     * How a session with the human starts.
     *
     * @param command   the argument vector
     * @param sessionId the session it will have, when the CLI lets the runner name it
     */
    record Session(List<String> command, Optional<String> sessionId) {
    }

    /**
     * Starts a session in the terminal that begins with {@code message}, in place of {@link #command}.
     *
     * @param message one line; the Prompt itself lies in a file it names, since stdin is the terminal
     */
    default Session session(RunRequest request, String message) {
        throw new UnsupportedOperationException(name() + " holds no interactive session");
    }

    /** Reads how the process ended; output it cannot read is a failure, never an exception. */
    RunResult parse(ProcessResult process);

    Set<Capability> capabilities();
}
