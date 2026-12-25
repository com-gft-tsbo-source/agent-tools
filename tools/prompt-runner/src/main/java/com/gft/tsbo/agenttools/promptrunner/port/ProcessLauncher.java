package com.gft.tsbo.agenttools.promptrunner.port;

import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Runs a process to its end. */
@FunctionalInterface
public interface ProcessLauncher {

    /**
     * @param command     the argument vector, passed without a shell
     * @param environment variables added to this process' own
     * @param stdin       written as UTF-8, then stdin is closed
     */
    ProcessResult run(List<String> command, Path workingDirectory, Map<String, String> environment, String stdin);
}
