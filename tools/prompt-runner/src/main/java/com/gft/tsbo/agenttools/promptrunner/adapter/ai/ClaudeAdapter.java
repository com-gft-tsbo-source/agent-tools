package com.gft.tsbo.agenttools.promptrunner.adapter.ai;

import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.promptrunner.domain.AccessLevel;
import com.gft.tsbo.agenttools.promptrunner.domain.Capability;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig.AdapterConfig;
import com.gft.tsbo.agenttools.promptrunner.port.AiCliAdapter;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Claude Code headless (Headless AI CLI invocation). Sessions are kept, so that one can be resumed. The Agent
 * Commands are allowed at every access level: without them an Agent could not end its Run.
 */
public final class ClaudeAdapter implements AiCliAdapter {

    public static final String NAME = "claude";
    /** The {@code at-*} executables, called from the {@code PATH} or the Workspace's {@code dist/bin}. */
    static final String AGENT_COMMANDS = "Bash(at-*),Bash(dist/bin/at-*)";

    private final AdapterConfig config;
    private final ResultJson results;

    public ClaudeAdapter(AdapterConfig config, JsonCodec json) {
        this.config = config;
        this.results = new ResultJson(json);
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public List<String> command(RunRequest request) {
        var argv = new ArrayList<>(List.of(config.command().orElse("claude"), "-p", "--output-format", "json",
                "--permission-prompts", "none", "--permission-mode", permissionMode(request.accessLevel()),
                "--allowedTools", AGENT_COMMANDS));
        request.model().ifPresent(model -> argv.addAll(List.of("--model", model)));
        request.resumeSessionId().ifPresent(id -> argv.addAll(List.of("--resume", id)));
        request.additionalDirectories().forEach(dir -> argv.addAll(List.of("--add-dir", dir.toString())));
        request.maxTurns().ifPresent(n -> argv.addAll(List.of("--max-turns", n.toString())));
        request.maxBudgetUsd().ifPresent(usd -> argv.addAll(List.of("--max-budget-usd", usd.toPlainString())));
        argv.addAll(config.args());
        return List.copyOf(argv);
    }

    /** The message comes first: after a list option such as {@code --allowedTools} it would be one of its values. */
    @Override
    public Session session(RunRequest request, String message) {
        String id = UUID.randomUUID().toString();
        var argv = new ArrayList<>(List.of(config.command().orElse("claude"), message, "--session-id", id,
                "--permission-mode", permissionMode(request.accessLevel()), "--allowedTools", AGENT_COMMANDS));
        request.model().ifPresent(model -> argv.addAll(List.of("--model", model)));
        argv.addAll(config.args());
        return new Session(List.copyOf(argv), Optional.of(id));
    }

    private static String permissionMode(AccessLevel level) {
        return switch (level) {
            case READ_ONLY -> "dontAsk";
            case EDIT_FILES -> "acceptEdits";
            case FULL_AUTO -> "bypassPermissions";
        };
    }

    @Override
    public RunResult parse(ProcessResult process) {
        return results.parse(process);
    }

    @Override
    public Set<Capability> capabilities() {
        return EnumSet.allOf(Capability.class);
    }
}
