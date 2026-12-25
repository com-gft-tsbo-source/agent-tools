package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.port.AiCliAdapter;
import com.gft.tsbo.agenttools.promptrunner.port.ProcessLauncher;

import java.time.Clock;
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

    /** @param judge the outcome of the Run, asked once the AI CLI has ended */
    public Executed run(Handle run, RunSubject subject, AiCliAdapter adapter, RunRequest request,
            Function<RunResult, RunOutcome> judge) {
        var started = clock.instant();
        var process = launcher.run(adapter.command(request), request.workingDirectory(), request.environment(),
                request.prompt());
        var ended = clock.instant();
        var result = adapter.parse(process);
        var record = records.write(run, new RunRecords.Entry(subject, request.prompt(), adapter.name(),
                request.model(), request.resumeSessionId(), started, ended, result, judge.apply(result), author));
        return new Executed(result, record);
    }
}
