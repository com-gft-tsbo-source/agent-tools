package com.gft.tsbo.agenttools.promptrunner.port;

import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Runs a process in the runner's own terminal, for a session with the human. */
@FunctionalInterface
public interface Terminal {

    /**
     * Runs {@code command} to its end, without a time limit. Its stdin, stdout and stderr are the terminal's, so the
     * result has no text of them.
     *
     * @param command     the argument vector, passed without a shell
     * @param environment variables added to this process' own
     */
    ProcessResult attach(List<String> command, Path workingDirectory, Map<String, String> environment);
}
