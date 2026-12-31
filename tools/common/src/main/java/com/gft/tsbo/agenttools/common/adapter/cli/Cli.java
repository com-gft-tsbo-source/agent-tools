package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.local.LocalCalls;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.Timestamps;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.contract.Contract;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;
import com.gft.tsbo.agenttools.common.domain.filter.FieldObjects;
import com.gft.tsbo.agenttools.common.domain.filter.FieldSelection;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException;
import com.gft.tsbo.agenttools.common.domain.template.Templates;
import com.gft.tsbo.agenttools.common.port.Environment;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.port.YamlCodec;
import com.gft.tsbo.agenttools.common.usecase.Contracts;
import com.gft.tsbo.agenttools.common.usecase.DiscoverWorkspace;
import com.gft.tsbo.agenttools.common.usecase.LoadConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The generic CLI dispatcher: derives one executable's commands, arguments, flags and help from the
 * Tool's contract and calls the Tool's handlers. No Tool has CLI code of its own (ADR 0002).
 */
public final class Cli {

    /**
     * Everything the dispatcher touches outside the process; replaced in tests.
     *
     * @param contracts the contracts loaded in this JVM, through which every contract is loaded
     */
    public record Services(Environment environment, TextFiles files, YamlCodec yaml, JsonCodec json,
                           InputStream stdin, PrintStream stdout, PrintStream stderr, Clock clock,
                           Contracts contracts) {
    }

    private final ToolModule module;
    private final Contract contract;
    private final Services services;
    private final Renderer renderer;

    public Cli(ToolModule module, Contract contract, Services services) {
        this.module = module;
        this.contract = contract;
        this.services = services;
        this.renderer = new Renderer(services.json());
    }

    /** Runs one invocation of {@code executable} and returns the exit code. */
    public int run(String executable, List<String> args) {
        Logging logging = null;
        Logger logger = null;
        try {
            var handlers = checkedHandlers(executable);
            var operations = contract.operationsOf(executable);
            var line = CommandLine.parse(args, operations);

            var workspace = new DiscoverWorkspace(services.environment(), services.files()).discover(line.workspace());
            var flagLayer = line.format()
                    .<Map<String, Object>>map(f -> Map.of(Config.COMMON, Map.of("format", f.name().toLowerCase(Locale.ROOT))))
                    .orElse(Map.of());
            var config = new LoadConfig(services.yaml(), services.files(), services.environment())
                    .load(module.name(), module.configDefaults(), workspace, line.config(), flagLayer);
            var format = OutputFormat.parse(config.getString(Config.COMMON, "format").orElse("json"));
            logging = new Logging(module.name(), workspace, line.verbosity(), services.stderr());
            logger = logging.logger(module.name());

            if (line.version()) {
                var version = new LinkedHashMap<String, Object>();
                version.put("executable", executable);
                version.put("tool", module.name());
                version.put("version", module.version());
                version.put("contract", contract.version());
                services.stdout().print(renderer.render(version, format));
                return 0;
            }
            if (line.operation().isEmpty()) {
                return noOperation(executable, operations, line);
            }
            var op = line.operation().get();
            var configFile = line.config().map(c -> services.environment().workingDirectory().resolve(c).normalize());
            var calls = new LocalCalls(LocalCalls::serviceLoader, new LocalCalls.Scope(services.environment(),
                    services.files(), services.yaml(), services.json(), services.clock(), workspace, configFile,
                    logging::logger, services.contracts()), List.of(executable));
            if (op.leaf()) {
                calls = calls.forLeaf(executable + " " + String.join(" ", op.words()));
            }
            var named = line.workspace().isPresent() || services.environment().variable(DiscoverWorkspace.ENV)
                    .filter(v -> !v.isBlank()).isPresent();
            var context = new Context(config, workspace, named, logger, op, format, calls);
            if (line.help()) {
                services.stdout().print(HelpWriter.operation(executable, op, values(op, context, logger)));
                return 0;
            }
            var command = executable + " " + String.join(" ", op.words());
            if (line.objects().isPresent() && !op.objects()) {
                throw ToolException.usage("'" + command + "' takes no --format fields: or print:; only the commands "
                        + "that list or show Tasks, Groups or Documents do.");
            }
            var print = line.objects().filter(o -> o instanceof ObjectFormat.Print)
                    .map(o -> printTemplate((ObjectFormat.Print) o));
            var request = new OperationArguments(services.json(), services.files(), services.environment(),
                    services::stdin).parse(command, op, line.rest());
            logger.fine(() -> "Running " + op.id() + " with " + request.parameters());
            var handler = handlers.get(op.id());
            if (op.isStreaming()) {
                return stream(handler, request, context);
            }
            var result = handler.handle(request, context);
            if (result instanceof Result.Stopped stopped) {
                if (line.objects().isEmpty()) {
                    context.stop(stopped.reason().slug(), stopped.data());
                }
                return stopped.reason().exit().code();
            }
            if (line.objects().isPresent()) {
                if (!(result instanceof Result.Ok ok) || ok.objects() == null) {
                    throw new IllegalStateException("Handler of '" + op.id() + "' (x-cli-objects) returned no objects.");
                }
                if (line.objects().get() instanceof ObjectFormat.Fields(var names)) {
                    var selection = FieldSelection.of(names, ok.objects().types());
                    services.stdout().print(renderer.fields(selection, ok.objects()));
                } else {
                    print(print.orElseThrow(), ok.objects());
                }
                return 0;
            }
            var body = result instanceof Result.Report report ? report.body() : ((Result.Ok) result).body();
            if (op.text() != null && (format == OutputFormat.TEXT || format == OutputFormat.MD)) {
                var raw = renderer.raw(body, op.text());
                services.stdout().print(op.fence() != null && format == OutputFormat.MD
                        ? "```" + op.fence() + "\n" + raw + "```\n" : raw);
            } else if (format == OutputFormat.MD && result instanceof Result.Ok ok && ok.listing() != null) {
                services.stdout().print(renderer.listing(ok.listing().get()));
            } else {
                services.stdout().print(renderer.render(body, format, op.lines()));
            }
            return result instanceof Result.Report report ? report.exit().code() : 0;
        } catch (ToolException e) {
            if (logger != null) {
                logger.log(Level.FINE, "Failed: " + e.problem().detail(), e);
            }
            return fail(e.problem());
        } catch (RuntimeException e) {
            if (logger != null) {
                logger.log(Level.SEVERE, "Internal error", e);
            }
            return fail(Problem.internal(e.getClass().getSimpleName() + ": " + e.getMessage()));
        } finally {
            services.stdout().flush();
            if (logging != null) {
                logging.close();
            }
        }
    }

    private static final String PRINT = "print";

    /** How long a streaming operation that ends by itself when interrupted may take for it. */
    private static final Duration INTERRUPTED_LIMIT = Duration.ofSeconds(60);

    /**
     * The Print Template of {@code --format print:}, parsed: inline, {@code @<file>} relative to the working
     * directory, or {@code -} for stdin.
     *
     * @throws ToolException usage (exit 2) when the file does not exist or the template does not parse
     */
    private Templates printTemplate(ObjectFormat.Print print) {
        var source = print.source();
        String text;
        if (source.equals("-")) {
            text = readStdin();
        } else if (source.startsWith("@")) {
            var path = services.environment().workingDirectory().resolve(source.substring(1)).normalize();
            text = services.files().read(path).orElseThrow(() -> ToolException.usage("--format print: names '"
                    + path + "', which does not exist."));
        } else {
            text = source;
        }
        try {
            return Templates.builder().build().parse(PRINT, text);
        } catch (TemplateException e) {
            throw ToolException.usage("--format print: the template does not parse: " + e.getMessage());
        }
    }

    private String readStdin() {
        try {
            return new String(services.stdin().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read stdin", e);
        }
    }

    /** Renders the Print Template once per object, printing each rendering before the next one runs. */
    private void print(Templates templates, FieldObjects objects) {
        for (var item : objects.items()) {
            var data = objects.typeOf(item).map(item::data).orElseGet(item::data);
            try {
                services.stdout().print(Renderer.printed(templates.execute(PRINT, data)));
            } catch (TemplateException e) {
                throw ToolException.usage("--format print: " + item.frontmatter().get("handle") + ": "
                        + e.getMessage());
            }
        }
    }

    /** The {@code x-cli-values} of the operation's parameters, by name; a Tool failing to give them gives none. */
    private Map<String, List<String>> values(Operation op, Context context, Logger logger) {
        var values = new LinkedHashMap<String, List<String>>();
        for (var p : op.parameters()) {
            if (p.values() != null && !values.containsKey(p.values())) {
                try {
                    values.put(p.values(), module.values(p.values(), context));
                } catch (RuntimeException e) {
                    logger.log(Level.FINE, "No values for " + p.values(), e);
                    values.put(p.values(), List.of("(unavailable: " + e.getMessage() + ")"));
                }
            }
        }
        return values;
    }

    private Map<String, OperationHandler> checkedHandlers(String executable) {
        if (!contract.executables().contains(executable)) {
            throw new IllegalStateException("Tool '" + module.name() + "' declares no executable '" + executable + "'.");
        }
        var handlers = module.handlers();
        var ids = new HashSet<String>();
        contract.operations().forEach(op -> ids.add(op.id()));
        if (!ids.equals(handlers.keySet())) {
            var missing = new HashSet<>(ids);
            missing.removeAll(handlers.keySet());
            var extra = new HashSet<>(handlers.keySet());
            extra.removeAll(ids);
            throw new IllegalStateException("Tool '" + module.name() + "' handlers do not match its contract; "
                    + "operations without a handler: " + missing + ", handlers without an operation: " + extra + ".");
        }
        return handlers;
    }

    private int noOperation(String executable, List<Operation> operations, CommandLine line) {
        var words = line.words();
        var group = operations.stream()
                .filter(op -> op.words().size() > words.size() && op.words().subList(0, words.size()).equals(words))
                .map(op -> String.join(" ", op.words()))
                .toList();
        if (line.help() && (words.isEmpty() || !group.isEmpty())) {
            services.stdout().print(HelpWriter.group(contract, executable, operations, words));
            return 0;
        }
        if (words.isEmpty()) {
            throw ToolException.usage("Missing command. Run '" + executable + " --help' for the commands.");
        }
        if (!group.isEmpty()) {
            throw ToolException.usage("'" + executable + " " + String.join(" ", words) + "' is a command group: "
                    + String.join(", ", group) + ".");
        }
        throw ToolException.usage("Unknown command '" + String.join(" ", words) + "'. Run '" + executable
                + " --help' for the commands.");
    }

    private int stream(OperationHandler handler, OperationRequest request, Context context) {
        var done = new CountDownLatch(1);
        var interrupted = new Thread(() -> {
            context.awaitOwnEnd(done);
            context.stop(ExitCode.INTERRUPTED.slug(), null);
        });
        try {
            Runtime.getRuntime().addShutdownHook(interrupted);
        } catch (IllegalStateException shuttingDown) {
            // The signal came before the operation began, which nobody would wait for now.
            context.stop(ExitCode.INTERRUPTED.slug(), null);
            return ExitCode.INTERRUPTED.code();
        }
        try {
            var result = handler.handle(request, context);
            if (!(result instanceof Result.Stopped stopped)) {
                throw new IllegalStateException("Handler of streaming operation '" + request.operation().id()
                        + "' must return a stop reason.");
            }
            context.stop(stopped.reason().slug(), stopped.data());
            return stopped.reason().exit().code();
        } catch (ToolException e) {
            context.stop(e.problem().exit().slug(), e.problem().toTree());
            throw e;
        } catch (RuntimeException e) {
            context.stop(ExitCode.INTERNAL.slug(), null);
            throw e;
        } finally {
            done.countDown();
            try {
                Runtime.getRuntime().removeShutdownHook(interrupted);
            } catch (IllegalStateException shuttingDown) {
                // the hook is running or has run
            }
        }
    }

    private int fail(Problem problem) {
        services.stderr().println(services.json().write(problem.toTree()));
        services.stderr().flush();
        return problem.exit().code();
    }

    private final class Context implements InvocationContext {
        private final Config config;
        private final Optional<Workspace> workspace;
        private final boolean workspaceNamed;
        private final Logger logger;
        private final Operation operation;
        private final OutputFormat format;
        private final LocalCalls calls;
        private boolean stopped;
        private volatile boolean endsWhenInterrupted;
        private String stdin;

        Context(Config config, Optional<Workspace> workspace, boolean workspaceNamed, Logger logger,
                Operation operation, OutputFormat format, LocalCalls calls) {
            this.config = config;
            this.workspace = workspace;
            this.workspaceNamed = workspaceNamed;
            this.logger = logger;
            this.operation = operation;
            this.format = format;
            this.calls = calls;
        }

        @Override
        public Config config() {
            return config;
        }

        @Override
        public Optional<Workspace> workspace() {
            return workspace;
        }

        @Override
        public Workspace requireWorkspace() {
            return workspace.orElseThrow(() -> DiscoverWorkspace.notFound(services.environment().workingDirectory()));
        }

        @Override
        public boolean workspaceNamed() {
            return workspaceNamed;
        }

        @Override
        public InvocationContext in(Workspace other) {
            return calls.in(other, module);
        }

        @Override
        public Object call(String executable, String operationId, Map<String, Object> parameters, Object body) {
            return calls.call(executable, operationId, parameters, body);
        }

        @Override
        public Result callOrStop(String executable, String operationId, Map<String, Object> parameters, Object body) {
            return calls.callOrStop(executable, operationId, parameters, body);
        }

        /** The Tool's own classes first, then those of every Tool on the class path. */
        @Override
        public Map<String, String> graphClasses() {
            var classes = new LinkedHashMap<>(module.graphClasses());
            calls.graphClasses().forEach(classes::putIfAbsent);
            return classes;
        }

        @Override
        public Set<String> executables() {
            return calls.executables();
        }

        @Override
        public List<Contract> contracts() {
            return calls.contracts();
        }

        @Override
        public Environment environment() {
            return services.environment();
        }

        @Override
        public Logger logger() {
            return logger;
        }

        @Override
        public Clock clock() {
            return services.clock();
        }

        @Override
        public TextFiles files() {
            return services.files();
        }

        @Override
        public String stdin() {
            if (stdin == null) {
                stdin = readStdin();
            }
            return stdin;
        }

        @Override
        public synchronized void emit(String event, Object data) {
            if (!operation.isStreaming()) {
                throw new IllegalStateException("Operation '" + operation.id() + "' does not stream.");
            }
            if (!stopped) {
                write(event, null, data);
            }
        }

        @Override
        public void endsWhenInterrupted() {
            endsWhenInterrupted = true;
        }

        /** Waits for the end of an operation that ends by itself when interrupted, not at all for another. */
        void awaitOwnEnd(CountDownLatch done) {
            if (endsWhenInterrupted) {
                try {
                    done.await(INTERRUPTED_LIMIT.toSeconds(), TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        /** Writes the final {@code stopped} event once; later events, and later stops, are dropped. */
        synchronized void stop(String reason, Object data) {
            if (!stopped) {
                stopped = true;
                write("stopped", reason, data);
            }
        }

        private void write(String event, String reason, Object data) {
            var line = new LinkedHashMap<String, Object>();
            line.put("ts", Timestamps.format(services.clock().instant()));
            line.put("event", event);
            if (reason != null) {
                line.put("reason", reason);
            }
            line.put("data", data);
            services.stdout().print(renderer.event(line, format));
            services.stdout().flush();
        }
    }
}
