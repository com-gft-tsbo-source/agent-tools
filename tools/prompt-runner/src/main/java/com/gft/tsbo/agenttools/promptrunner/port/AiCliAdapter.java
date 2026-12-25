package com.gft.tsbo.agenttools.promptrunner.port;

import com.gft.tsbo.agenttools.promptrunner.domain.Capability;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;

import java.util.List;
import java.util.Set;

/**
 * One AI CLI (Headless AI CLI invocation): builds its command line and reads its output. It starts no process; the
 * runner owns that, stdin and the raw streams.
 */
public interface AiCliAdapter {

    /** The name in the configuration, e.g. {@code claude}. */
    String name();

    /** The argument vector; the process gets {@link RunRequest#prompt()} on stdin. */
    List<String> command(RunRequest request);

    /** Reads how the process ended; output it cannot read is a failure, never an exception. */
    RunResult parse(ProcessResult process);

    Set<Capability> capabilities();
}
