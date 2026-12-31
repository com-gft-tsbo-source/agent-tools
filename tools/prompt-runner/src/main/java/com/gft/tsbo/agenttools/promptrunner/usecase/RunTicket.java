package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.promptrunner.domain.RunEnding;
import com.gft.tsbo.agenttools.promptrunner.domain.RunOutcome;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig;
import com.gft.tsbo.agenttools.promptrunner.domain.TicketTarget;
import com.gft.tsbo.agenttools.promptrunner.port.AiCliAdapter;
import com.gft.tsbo.agenttools.promptrunner.port.Interruption;
import com.gft.tsbo.agenttools.promptrunner.port.Prompts;
import com.gft.tsbo.agenttools.promptrunner.port.Terminal;
import com.gft.tsbo.agenttools.promptrunner.port.Tickets;
import com.gft.tsbo.agenttools.promptrunner.usecase.ExecuteRun.Verdict;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Function;

/**
 * {@code run --ticket}: one Run of a roadmap ticket (Re-scoping P3 and P5 to the Roadmap item 4; prompt-runner and
 * source-inventory in P6 item 7). An agent-driven ticket runs headless, a human-driven one only as an interactive
 * session in the terminal. The ticket's kind is the role of its Run. The ticket's History decides the outcome; a
 * ticket the Run leaves claimed is released, so that no ended Run holds one.
 */
public final class RunTicket {

    private final Tickets tickets;
    private final Prompts prompts;
    private final RunRecords records;
    private final ExecuteRun executor;
    private final Terminal terminal;
    private final AiCliAdapter adapter;
    private final RunnerConfig config;
    private final Interruption interruption;
    private final Path root;
    private final Map<String, String> environment;

    /**
     * @param prompts     renders the Prompt of a ticket
     * @param terminal    where an interactive session runs
     * @param root        the Workspace root, the Agent's working directory
     * @param environment variables every Agent gets, beside its Run and its author
     */
    public RunTicket(Tickets tickets, Prompts prompts, RunRecords records, ExecuteRun executor, Terminal terminal,
            AiCliAdapter adapter, RunnerConfig config, Interruption interruption, Path root,
            Map<String, String> environment) {
        this.tickets = tickets;
        this.prompts = prompts;
        this.records = records;
        this.executor = executor;
        this.terminal = terminal;
        this.adapter = adapter;
        this.config = config;
        this.interruption = interruption;
        this.root = root;
        this.environment = Map.copyOf(environment);
    }

    /**
     * @param interactive a session with the human in the terminal, not a headless Run
     * @throws ToolException when the ticket cannot be claimed or needs {@code interactive}; no Run was held then and
     *                       none is recorded
     */
    public Held run(String ref, boolean interactive) {
        return run(ref, interactive, RunStarted.NOBODY);
    }

    /** @param listener is told once the Run is held, before its Agent starts */
    public Held run(String ref, boolean interactive, RunStarted listener) {
        var ticket = tickets.read(ref);
        // A Detail ticket has no Prompt either way, which rendering says.
        if (ticket.humanDriven() && !interactive && !ticket.detail()) {
            throw new ToolException(Problem.rejected(ticket.handle() + " is a " + ticket.kind() + " ticket driven by "
                    + "a human; --interactive runs it as a session in the terminal."));
        }
        var prompt = prompts.of(ticket.handle());
        return interruption.guard(() -> {
            RunTask.refuseOnceInterrupted(interruption);
            var handle = records.reserve();
            try {
                tickets.claim(ticket.handle(), ticket.revision(), handle.toString(), interactive
                        ? OptionalLong.empty() : OptionalLong.of(RunTask.leaseMinutes(config.timeout())));
            } catch (RuntimeException e) {
                records.giveBack(handle);
                throw e;
            }
            return hold(handle, ticket, prompt, interactive, listener);
        });
    }

    private Held hold(Handle run, TicketTarget ticket, Prompts.Prompt prompt, boolean interactive,
            RunStarted listener) {
        var variables = new LinkedHashMap<>(environment);
        variables.put(RunTask.RUN_VARIABLE, run.toString());
        variables.put(RunTask.AUTHOR_VARIABLE, "agent:" + ticket.kind());
        var request = RunRequest.of(prompt.text(), root, config.chosen().access(ticket.kind()), config.timeout())
                .withModel(config.chosen().model()).withEnvironment(variables);
        var subject = RunSubject.ticket(ticket.id(), ticket.handle());
        var template = Optional.ofNullable(prompt.template());
        var verdict = new Verdict[1];
        var limit = new boolean[1];
        Function<RunResult, Verdict> judge = result -> {
            verdict[0] = judge(ticket.handle(), run.toString(), result, interactive);
            limit[0] = verdict[0].outcome().status() == RunOutcome.Status.ABORTED && RunEnding.atLimit(result);
            return verdict[0];
        };
        ExecuteRun.Executed executed;
        try {
            listener.started(run.toString(), subject);
            executed = interactive ? executor.attached(run, subject, adapter, request, template, terminal, judge)
                    : executor.run(run, subject, adapter, request, template, Optional.empty(), judge);
        } catch (RuntimeException | Error e) {
            if (verdict[0] == null) {
                releaseAfter(e, ticket.handle(), run.toString());
            }
            throw e;
        }
        return Held.of(run.toString(), subject, verdict[0].outcome(), null, executed, limit[0]);
    }

    /** The runner itself failed before it could judge the Run: the ticket does not stay claimed. */
    private void releaseAfter(Throwable cause, String ticket, String run) {
        try {
            tickets.release(ticket, run, RunOutcome.Status.ABORTED.key(),
                    "the prompt-runner failed: " + RunTask.why(cause));
        } catch (ToolException e) {
            cause.addSuppressed(e);
        }
    }

    /** What the History says of the Run, whatever became of the AI CLI after it; else the ticket is released. */
    private Verdict judge(String ticket, String run, RunResult result, boolean interactive) {
        var recorded = RunEnding.recordedOfTicket(tickets.read(ticket).history(), run);
        if (recorded.isPresent()) {
            return new Verdict(recorded.get(), RunTask.afterwards("AI CLI", RunEnding.problem(result)));
        }
        var outcome = interactive ? RunEnding.unresolvedSession(result) : RunEnding.unresolved(result);
        List<String> warnings = new ArrayList<>();
        try {
            tickets.release(ticket, run, outcome.status().key(), outcome.reason());
        } catch (ToolException e) {
            // The record is written all the same; the Lease ends the claim.
            warnings.add("The ticket was not released: " + e.problem().detail());
        }
        return new Verdict(outcome, warnings);
    }
}
