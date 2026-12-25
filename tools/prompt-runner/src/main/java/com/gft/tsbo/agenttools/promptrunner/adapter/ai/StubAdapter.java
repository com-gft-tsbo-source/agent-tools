package com.gft.tsbo.agenttools.promptrunner.adapter.ai;

import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.promptrunner.domain.Capability;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig.AdapterConfig;
import com.gft.tsbo.agenttools.promptrunner.port.AiCliAdapter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A scripted Agent for tests (prompt-runner and source-inventory in P6 item 5): starts {@link StubAgent} in a JVM of
 * its own, with the configured {@code args}, the path of its script. A configured {@code command} replaces the
 * {@code java} to start.
 */
public final class StubAdapter implements AiCliAdapter {

    public static final String NAME = "stub";

    private final AdapterConfig config;
    private final Optional<Path> installation;
    private final ResultJson results;

    /** @param installation where the stub finds the launchers of the Agent Commands, in {@code bin/} */
    public StubAdapter(AdapterConfig config, Optional<Path> installation, JsonCodec json) {
        this.config = config;
        this.installation = installation;
        this.results = new ResultJson(json);
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public List<String> command(RunRequest request) {
        var argv = new ArrayList<String>();
        argv.add(config.command().orElseGet(() -> Path.of(System.getProperty("java.home"), "bin", "java").toString()));
        argv.addAll(List.of("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"));
        installation.ifPresent(home -> argv.add("-D" + StubAgent.HOME + "=" + home));
        argv.addAll(List.of("-cp", System.getProperty("java.class.path"), StubAgent.class.getName()));
        argv.addAll(config.args());
        return List.copyOf(argv);
    }

    @Override
    public Session session(RunRequest request, String message) {
        var argv = new ArrayList<>(command(request));
        argv.add(message);
        return new Session(List.copyOf(argv), Optional.empty());
    }

    @Override
    public RunResult parse(ProcessResult process) {
        return results.parse(process);
    }

    @Override
    public Set<Capability> capabilities() {
        return EnumSet.of(Capability.TOKENS, Capability.COST_USD);
    }
}
