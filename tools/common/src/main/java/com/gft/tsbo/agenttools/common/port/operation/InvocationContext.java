package com.gft.tsbo.agenttools.common.port.operation;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.contract.Contract;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.port.Environment;
import com.gft.tsbo.agenttools.common.port.TextFiles;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

/** What a handler may use besides its request. */
public interface InvocationContext {

    Config config();

    /** The Workspace, if one was found. Tools that need none never ask. */
    Optional<Workspace> workspace();

    /** @throws ToolException (usage, exit 2) when no Workspace was found */
    Workspace requireWorkspace();

    /**
     * Whether the caller named the Workspace, with {@code --workspace} or {@code AGENT_TOOLS_WORKSPACE}, instead of
     * leaving it to the upward search. Always {@code false} in an operation called by another Tool.
     */
    default boolean workspaceNamed() {
        return false;
    }

    /**
     * This context in another Workspace, such as one the operation has just created (What at-workspace init seeds
     * item 5): its {@link #call}s run there with that Workspace's configuration, and so does {@link #config()}. The
     * environment, files, clock, {@code --config} and chain of calls stay; it has no stdin and emits no events.
     */
    InvocationContext in(Workspace workspace);

    Environment environment();

    Logger logger();

    /** The time source; fixed in tests. */
    Clock clock();

    TextFiles files();

    /** The graph style classes of all installed Tools ({@link ToolModule#graphClasses}), for {@code GraphStyles.of}. */
    Map<String, String> graphClasses();

    /** The executables of all installed Tools, as their contracts declare them: the possible owners of a type. */
    Set<String> executables();

    /**
     * The contracts of all installed Tools, unmodifiable and shared by everyone in this JVM (TICKET-0195).
     *
     * @throws InvalidContractException for the first one that is invalid
     */
    List<Contract> contracts();

    /** Who acts: {@code common.author}, else {@code human:} and the user name ({@code USERNAME}, {@code USER}). */
    default String author() {
        return config().getString(Config.COMMON, "author").orElseGet(() -> "human:"
                + environment().variable("USERNAME").or(() -> environment().variable("USER")).orElse("unknown"));
    }

    /** Whether an Agent acts: the {@link #author()} starts with {@code agent:}. For what only a human may do. */
    default boolean actsAsAgent() {
        return author().startsWith("agent:");
    }

    /** The key naming the Run a command belongs to; the prompt-runner sets it in the Agent's environment. */
    String RUN = "run";

    /**
     * The Run a write is made in: the operation's {@code --run}, else {@code common.run} (The Run in the Agent's
     * environment). Empty for an operation that declares no {@code --run}. Not for a command that starts or releases
     * a Run, which takes only what it is given.
     */
    default Optional<String> run(OperationRequest request) {
        if (request.operation().parameters().stream().noneMatch(p -> p.name().equals(RUN))) {
            return Optional.empty();
        }
        return request.string(RUN).or(() -> config().getString(Config.COMMON, RUN).filter(r -> !r.isBlank()));
    }

    /**
     * The whole of stdin as text, read on the first call. Only for a parameter whose value is {@code -}; never read
     * implicitly.
     *
     * @throws ToolException (usage, exit 2) in an operation called by another Tool, which has no stdin
     */
    String stdin();

    /**
     * Writes one event of a streaming operation ({@code x-cli-stream: ndjson}) to stdout.
     *
     * @throws IllegalStateException for an operation that does not stream
     */
    void emit(String event, Object data);

    /**
     * Tells that this streaming operation ends by itself when the process is asked to end (Ctrl-C) and then returns
     * its stop reason, so that its last events and the data of its stop are written. Without it {@code stopped} is
     * written at once, without data. The process waits for it only for a limited time.
     */
    default void endsWhenInterrupted() {
        // only the context of a streaming operation waits
    }

    /**
     * Calls an operation of another Tool in this JVM, through its contract (ADR 0006).
     *
     * @param executable  the executable exposing the operation, e.g. {@code at-doc}
     * @param operationId the contract's operationId, e.g. {@code find}
     * @param parameters  typed values by the contract's parameter names ({@code Long}, {@code List}, …)
     * @param body        the request body, or {@code null}
     * @return the response body as a plain JSON tree
     * @throws ToolException the callee's failure, keeping its exit code; exit 1 for anything else
     */
    Object call(String executable, String operationId, Map<String, Object> parameters, Object body);

    /**
     * {@link #call} for an operation that may stop instead of returning a response, such as {@code at-task next},
     * which {@code call} turns into exit 1 (The order and the stops of at-prompt-runner next item 1).
     *
     * @return a {@link Result.Ok} with the response body or a {@link Result.Stopped} with its data, each as a plain
     *         JSON tree and nothing else set
     * @throws ToolException as {@link #call}
     */
    Result callOrStop(String executable, String operationId, Map<String, Object> parameters, Object body);
}
