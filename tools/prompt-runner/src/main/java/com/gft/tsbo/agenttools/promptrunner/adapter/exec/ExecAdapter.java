package com.gft.tsbo.agenttools.promptrunner.adapter.exec;

import com.gft.tsbo.agenttools.promptrunner.domain.Capability;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunEnding;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.port.AiCliAdapter;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Runs the command of one Command Task in a shell, without an AI CLI (prompt-runner and source-inventory in P6 item
 * 6). It is not among the adapters the configuration chooses from.
 */
public final class ExecAdapter implements AiCliAdapter {

    public static final String NAME = "exec";

    private final String shell;
    private final String command;

    /** @param shell {@code bash}, {@code sh}, {@code cmd}, {@code powershell}, …, as {@code task.shell} */
    public ExecAdapter(String shell, String command) {
        this.shell = shell;
        this.command = command;
    }

    @Override
    public String name() {
        return NAME;
    }

    /** The same argument vectors as {@code at-task}'s own shell gives the commands of Sets and Loops. */
    @Override
    public List<String> command(RunRequest request) {
        String name = Path.of(shell).getFileName().toString().toLowerCase(Locale.ROOT).replace(".exe", "");
        return switch (name) {
            case "cmd" -> List.of(shell, "/d", "/s", "/c", command);
            case "powershell", "pwsh" -> List.of(shell, "-NoProfile", "-NonInteractive", "-Command", command);
            default -> List.of(shell, "-c", command);
        };
    }

    @Override
    public RunResult parse(ProcessResult process) {
        return new RunResult("", Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                RunEnding.problemOfCommand(process).map(RunOutcome::reason), Optional.empty(), process);
    }

    @Override
    public Set<Capability> capabilities() {
        return Set.of();
    }
}
