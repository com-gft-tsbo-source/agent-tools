package com.gft.tsbo.agenttools.common.adapter.local;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.contract.Contract;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;
import com.gft.tsbo.agenttools.common.domain.contract.RequestCheck;
import com.gft.tsbo.agenttools.common.port.Environment;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.port.YamlCodec;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.Contracts;
import com.gft.tsbo.agenttools.common.usecase.DiscoverWorkspace;
import com.gft.tsbo.agenttools.common.usecase.LoadConfig;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * One Tool calling another in the same JVM through its contract (ADR 0006): finds the Tool that exposes the
 * executable, checks the request against the operation, runs its handler with a context of its own and returns
 * the response body as a plain JSON tree. Contracts are loaded through the {@link Contracts} of the JVM.
 */
public final class LocalCalls {

    /**
     * What a callee shares with its caller.
     *
     * @param configFile the caller's {@code --config}, absolute
     * @param loggers    the logger of a Tool by its name; it writes through the caller's log handlers
     * @param contracts  the contracts loaded in this JVM
     */
    public record Scope(Environment environment, TextFiles files, YamlCodec yaml, JsonCodec json, Clock clock,
                        Optional<Workspace> workspace, Optional<Path> configFile, Function<String, Logger> loggers,
                        Contracts contracts) {
    }

    private record Callee(ToolModule module, Contract contract) {
    }

    private final Supplier<List<ToolModule>> modules;
    private final Scope scope;
    private final List<String> chain;
    private final Map<String, Callee> callees;
    private final String leaf;

    /** @param chain the executables of the calls this one is part of, outermost first */
    public LocalCalls(Supplier<List<ToolModule>> modules, Scope scope, List<String> chain) {
        this(modules, scope, chain, new HashMap<>(), null);
    }

    private LocalCalls(Supplier<List<ToolModule>> modules, Scope scope, List<String> chain,
            Map<String, Callee> callees, String leaf) {
        this.modules = modules;
        this.scope = scope;
        this.chain = List.copyOf(chain);
        this.callees = callees;
        this.leaf = leaf;
    }

    /**
     * These calls as a leaf operation ({@code x-leaf}) makes them: every {@link #call} is refused (exit 1).
     *
     * @param call the leaf, e.g. {@code at-doc resolve}
     */
    public LocalCalls forLeaf(String call) {
        return new LocalCalls(modules, scope, chain, callees, call);
    }

    /** The context of the Tool making these calls, moved to another Workspace ({@link InvocationContext#in}). */
    public InvocationContext in(Workspace workspace, ToolModule caller) {
        var moved = new Scope(scope.environment(), scope.files(), scope.yaml(), scope.json(), scope.clock(),
                Optional.of(workspace), scope.configFile(), scope.loggers(), scope.contracts());
        var calls = new LocalCalls(modules, moved, chain, callees, leaf);
        return calls.new Context(caller, calls);
    }

    /** The Tool modules on the class path. */
    public static List<ToolModule> serviceLoader() {
        return ServiceLoader.load(ToolModule.class).stream().map(ServiceLoader.Provider::get).toList();
    }

    /**
     * The graph style classes of every Tool on the class path ({@link ToolModule#graphClasses}), the first
     * declaration of a class winning.
     */
    public Map<String, String> graphClasses() {
        var classes = new LinkedHashMap<String, String>();
        modules.get().forEach(m -> m.graphClasses().forEach(classes::putIfAbsent));
        return classes;
    }

    /**
     * @param parameters typed values by the contract's parameter names
     * @param body       the request body, or {@code null}
     * @return the response body as {@code Map}, {@code List}, {@code String}, {@code Long}, {@code Double},
     *         {@code Boolean} or {@code null}; for a requested report its body, whose exit does not reach the
     *         caller (the caller judges the findings itself)
     * @throws ToolException the callee's failure with its exit code, the detail prefixed with the call and its
     *                       problem under {@code problem}; exit 1 for anything else
     */
    public Object call(String executable, String operationId, Map<String, Object> parameters, Object body) {
        return ((Result.Ok) called(executable, operationId, parameters, body, false)).body();
    }

    /**
     * {@link #call} that returns a stop of the callee instead of refusing it.
     *
     * @return {@link Result.Ok} or {@link Result.Stopped}, the body or the data as a plain JSON tree
     * @throws ToolException as {@link #call}
     */
    public Result callOrStop(String executable, String operationId, Map<String, Object> parameters, Object body) {
        return called(executable, operationId, parameters, body, true);
    }

    private Result called(String executable, String operationId, Map<String, Object> parameters, Object body,
            boolean mayStop) {
        if (leaf != null) {
            throw new ToolException(Problem.internal(leaf + " is a leaf operation and calls no Tool, not "
                    + executable + " " + operationId + "."));
        }
        var callee = callee(executable);
        var operation = callee.contract().operationsOf(executable).stream()
                .filter(op -> op.id().equals(operationId)).findFirst()
                .orElseThrow(() -> new ToolException(Problem.internal(executable + " has no operation '"
                        + operationId + "'.")));
        if (chain.contains(executable) && !operation.leaf()) {
            var cycle = new ArrayList<>(chain);
            cycle.add(executable);
            throw new ToolException(Problem.internal("A call cycle is refused: " + String.join(" → ", cycle) + "."));
        }
        String call = executable + " " + String.join(" ", operation.words());
        if (operation.isStreaming()) {
            throw new ToolException(Problem.internal(call + " streams; only operations with one response can be "
                    + "called."));
        }
        try {
            var result = handle(callee, executable, operation, parameters, body);
            return switch (result) {
                case Result.Ok ok -> Result.ok(tree(ok.body()));
                case Result.Report report -> Result.ok(tree(report.body()));
                case Result.Stopped stopped when mayStop ->
                        Result.stopped(stopped.reason(), stopped.data() == null ? null : tree(stopped.data()));
                case Result.Stopped stopped ->
                        throw new ToolException(Problem.internal("stopped instead of returning a response."));
            };
        } catch (ToolException e) {
            var problem = e.problem();
            throw new ToolException(new Problem(problem.type(), problem.title(), problem.status(),
                    call + ": " + problem.detail(), problem.exit(), Map.of("problem", problem.toTree())), e);
        } catch (RuntimeException e) {
            throw new ToolException(Problem.internal(call + ": " + e.getClass().getSimpleName() + ": "
                    + e.getMessage()), e);
        }
    }

    private Object tree(Object value) {
        return scope.json().parse(scope.json().write(value));
    }

    private Result handle(Callee callee, String executable, Operation operation, Map<String, Object> parameters,
            Object body) {
        var all = RequestCheck.withDefaults(operation, parameters);
        var violations = RequestCheck.violations(operation, all, body);
        if (!violations.isEmpty()) {
            throw ToolException.usage(String.join(" ", violations));
        }
        var handler = callee.module().handlers().get(operation.id());
        if (handler == null) {
            throw new IllegalStateException("Tool '" + callee.module().name() + "' has no handler for "
                    + operation.id() + ".");
        }
        var inner = new ArrayList<>(chain);
        inner.add(executable);
        var calls = new LocalCalls(modules, scope, inner, callees, null);
        return handler.handle(new OperationRequest(operation, all, body), new Context(callee.module(),
                operation.leaf() ? calls.forLeaf(executable + " " + String.join(" ", operation.words())) : calls));
    }

    /** The executables of every Tool on the class path, as their contracts declare them. */
    public Set<String> executables() {
        var executables = new TreeSet<String>();
        for (var module : modules.get()) {
            try {
                executables.addAll(load(module).executables());
            } catch (InvalidContractException e) {
                throw new ToolException(Problem.internal(e.getMessage()).with("violations", e.violations()));
            }
        }
        return executables;
    }

    /**
     * The contracts of every Tool on the class path.
     *
     * @throws InvalidContractException for the first one that is invalid
     */
    public List<Contract> contracts() {
        return modules.get().stream().map(this::load).toList();
    }

    private Contract load(ToolModule module) {
        return scope.contracts().load(module.contract(), module.contractLocation().toString());
    }

    private Callee callee(String executable) {
        var known = callees.get(executable);
        if (known != null) {
            return known;
        }
        for (var module : modules.get()) {
            Contract contract;
            try {
                contract = load(module);
            } catch (InvalidContractException e) {
                throw new ToolException(Problem.internal(e.getMessage()).with("violations", e.violations()));
            }
            if (contract.executables().contains(executable)) {
                var callee = new Callee(module, contract);
                callees.put(executable, callee);
                return callee;
            }
        }
        throw new ToolException(Problem.internal("No Tool on the class path declares the executable '" + executable
                + "'."));
    }

    /** The callee's context: the caller's Workspace and environment, its own configuration and logger. */
    private final class Context implements InvocationContext {
        private final ToolModule module;
        private final LocalCalls calls;
        private Config config;

        Context(ToolModule module, LocalCalls calls) {
            this.module = module;
            this.calls = calls;
        }

        @Override
        public Config config() {
            if (config == null) {
                config = new LoadConfig(scope.yaml(), scope.files(), scope.environment()).load(module.name(),
                        module.configDefaults(), scope.workspace(), scope.configFile().map(String::valueOf),
                        new LinkedHashMap<>());
            }
            return config;
        }

        @Override
        public Optional<Workspace> workspace() {
            return scope.workspace();
        }

        @Override
        public Workspace requireWorkspace() {
            return scope.workspace().orElseThrow(() -> DiscoverWorkspace.notFound(
                    scope.environment().workingDirectory()));
        }

        @Override
        public InvocationContext in(Workspace workspace) {
            return calls.in(workspace, module);
        }

        @Override
        public Environment environment() {
            return scope.environment();
        }

        @Override
        public Logger logger() {
            return scope.loggers().apply(module.name());
        }

        @Override
        public Clock clock() {
            return scope.clock();
        }

        @Override
        public TextFiles files() {
            return scope.files();
        }

        @Override
        public String stdin() {
            throw ToolException.usage("An operation called by another Tool, or moved to another Workspace, has no stdin.");
        }

        @Override
        public void emit(String event, Object data) {
            throw new IllegalStateException("An operation called by another Tool, or moved to another Workspace, "
                    + "does not stream.");
        }

        @Override
        public Object call(String executable, String operationId, Map<String, Object> parameters, Object body) {
            return calls.call(executable, operationId, parameters, body);
        }

        @Override
        public Result callOrStop(String executable, String operationId, Map<String, Object> parameters, Object body) {
            return calls.callOrStop(executable, operationId, parameters, body);
        }

        @Override
        public Map<String, String> graphClasses() {
            return calls.graphClasses();
        }

        @Override
        public Set<String> executables() {
            return calls.executables();
        }

        @Override
        public List<Contract> contracts() {
            return calls.contracts();
        }
    }
}
