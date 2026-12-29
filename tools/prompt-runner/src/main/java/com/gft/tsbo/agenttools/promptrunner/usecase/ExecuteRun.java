package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.port.AiCliAdapter;
import com.gft.tsbo.agenttools.promptrunner.port.ProcessLauncher;
import com.gft.tsbo.agenttools.promptrunner.port.Terminal;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Runs one {@link RunRequest} through an adapter and writes its Run record (prompt-runner and source-inventory in
 * P6 items 1 and 2). The caller reserves the Handle first ({@link RunRecords#reserve}), since claiming the Task
 * needs it, and judges the outcome, which depends on what the Agent did.
 */
public final class ExecuteRun {

    private final RunRecords records;
    private final ProcessLauncher launcher;
    private final Clock clock;
    private final String author;

    public ExecuteRun(RunRecords records, ProcessLauncher launcher, Clock clock, String author) {
        this.records = records;
        this.launcher = launcher;
        this.clock = clock;
        this.author = author;
    }

    /** The result as the adapter read it and the record written from it. */
    public record Executed(RunResult result, Stored record) {
    }

    /** The outcome of a Run and what there is to say about it. */
    public record Verdict(RunOutcome outcome, List<String> warnings) {
    }

    /**
     * @param template the Prompt Template file the Prompt comes from
     * @param command  the command of a Command Task, recorded in place of a Prompt
     * @param judge    the verdict on the Run, asked once the AI CLI has ended
     */
    public Executed run(Handle run, RunSubject subject, AiCliAdapter adapter, RunRequest request,
            Optional<String> template, Optional<String> command, Function<RunResult, Verdict> judge) {
        var started = clock.instant();
        var process = adapter.cannotStart()
                .map(reason -> new ProcessResult(ProcessResult.NOT_STARTED, "", reason, Duration.ZERO,
                        ProcessResult.End.NOT_STARTED))
                .orElseGet(() -> launcher.run(adapter.command(request), request.workingDirectory(),
                        request.environment(), request.prompt(), request.timeout()));
        return record(run, subject, adapter, request, template, command, judge, started, adapter.parse(process));
    }

    /**
     * A session with the human in {@code terminal}, which gets no time limit. The Prompt goes into a file the session's
     * first message names; what the session prints is not kept.
     */
    public Executed attached(Handle run, RunSubject subject, AiCliAdapter adapter, RunRequest request,
            Optional<String> template, Terminal terminal, Function<RunResult, Verdict> judge) {
        var session = adapter.session(request, "Read the file " + records.writePrompt(run, request.prompt())
                + " and follow it.");
        var started = clock.instant();
        var process = terminal.attach(session.command(), request.workingDirectory(), request.environment());
        var error = process.notStarted() ? Optional.of(process.stderr())
                : process.exitCode() == 0 ? Optional.<String>empty()
                : Optional.of("Exit code " + process.exitCode() + ".");
        var result = new RunResult("", session.sessionId(), Optional.empty(), Optional.empty(), Optional.empty(),
                error, Optional.empty(), process);
        return record(run, subject, adapter, request, template, Optional.empty(), judge, started, result);
    }

    private Executed record(Handle run, RunSubject subject, AiCliAdapter adapter, RunRequest request,
            Optional<String> template, Optional<String> command, Function<RunResult, Verdict> judge, Instant started,
            RunResult result) {
        var ended = clock.instant();
        var verdict = judge.apply(result);
        var record = records.write(run, new RunRecords.Entry(subject, request.prompt(), adapter.name(),
                request.model(), request.resumeSessionId(), started, ended, result, verdict.outcome(), template,
                command, verdict.warnings(), author));
        return new Executed(result, record);
    }
}
