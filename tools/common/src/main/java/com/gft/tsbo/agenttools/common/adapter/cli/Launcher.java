package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.port.YamlCodec;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;

import com.gft.tsbo.agenttools.common.adapter.json.ContractCopies;
import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.system.SystemEnvironment;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.usecase.Contracts;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ServiceLoader;

/**
 * The entry point of every executable. The launcher script calls
 * {@code java -cp lib/* ...Launcher <executable> [args]}; the Tool whose contract declares the
 * executable is found among the {@link ToolModule}s on the class path.
 */
public final class Launcher {

    /** Names the file in which the launcher script hands the arguments over; {@code argv} then holds the executable only. */
    public static final String ARGS_FILE = "AGENT_TOOLS_ARGS_FILE";

    /**
     * The system property that says what the file holds: {@value #LINE} for the unsplit argument text of
     * {@code launcher.cmd}, otherwise the arguments, each ended by a NUL. A property, since the processes a Tool
     * starts do not inherit it.
     */
    static final String ARGS_FORM = "agent-tools.args";

    private static final String LINE = "line";

    private Launcher() {
    }

    public static void main(String[] args) {
        var stdout = new PrintStream(new FileOutputStream(FileDescriptor.out), false, StandardCharsets.UTF_8);
        var stderr = new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8);
        var yaml = new SnakeYamlCodec();
        var json = new GsonJsonCodec();
        var files = new NioTextFiles();
        var environment = new SystemEnvironment();
        var contracts = environment.installation().<YamlCodec>map(home ->
                new ContractCopies(yaml, json, files, home.resolve(ContractCopies.DIRECTORY))).orElse(yaml);
        var services = new Cli.Services(environment, files, yaml, json, System.in, stdout, stderr,
                Clock.systemUTC(), new Contracts(contracts));
        if (args.length == 0) {
            stderr.println(services.json().write(Problem.internal(
                    "The launcher must pass the executable name as the first argument.").toTree()));
            System.exit(1);
        }
        var arguments = Arrays.asList(args).subList(1, args.length);
        var file = services.environment().variable(ARGS_FILE).filter(name -> !name.isEmpty());
        if (file.isPresent()) {
            try {
                var path = Path.of(file.get());
                arguments = LINE.equals(System.getProperty(ARGS_FORM)) ? handedOverAsLine(path) : handedOver(path);
            } catch (IOException | InvalidPathException e) {
                stderr.println(services.json().write(Problem.internal("The arguments cannot be read from "
                        + ARGS_FILE + " (" + file.get() + "): " + e).toTree()));
                System.exit(1);
            }
        }
        var modules = ServiceLoader.load(ToolModule.class).stream().map(ServiceLoader.Provider::get).toList();
        System.exit(launch(args[0], arguments, modules, services));
    }

    /**
     * The arguments the launcher script wrote into {@code file} as UTF-8, each ended by a NUL, so that no
     * platform charset decodes them (TICKET-0154). Bytes that are not UTF-8 become U+FFFD, which
     * {@link #launch} refuses.
     */
    static List<String> handedOver(Path file) throws IOException {
        var text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        var arguments = new ArrayList<String>();
        int start = 0;
        for (int end = text.indexOf('\0'); end >= 0; end = text.indexOf('\0', start)) {
            arguments.add(text.substring(start, end));
            start = end + 1;
        }
        if (start < text.length()) {
            arguments.add(text.substring(start));
        }
        return arguments;
    }

    /** The arguments in the text {@code launcher.cmd} was called with, which the sh launcher wrote as UTF-8 (TICKET-0157). */
    static List<String> handedOverAsLine(Path file) throws IOException {
        return WindowsArguments.split(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    /** Runs {@code executable} with the Tool that declares it; a broken contract is an internal error. */
    public static int launch(String executable, List<String> args, List<ToolModule> modules, Cli.Services services) {
        var damaged = damagedArguments(args);
        if (!damaged.isEmpty()) {
            var problem = Problem.usage("The arguments " + damaged + " contain the replacement character U+FFFD:"
                    + " the JVM decoded them with a charset that lost characters (sun.jnu.encoding is "
                    + System.getProperty("sun.jnu.encoding") + "). Run under a UTF-8 locale"
                    + " (LC_ALL=C.UTF-8) or pass the text in a file.");
            services.stderr().println(services.json().write(problem.toTree()));
            return problem.exit().code();
        }
        var broken = new ArrayList<String>();
        var violations = new ArrayList<String>();
        for (var module : modules) {
            try {
                var contract = services.contracts().load(module.contract(), module.contractLocation().toString());
                if (contract.executables().contains(executable)) {
                    return new Cli(module, contract, services).run(executable, args);
                }
            } catch (InvalidContractException e) {
                broken.add(e.getMessage());
                violations.addAll(e.violations());
            } catch (RuntimeException e) {
                broken.add("Contract of Tool '" + module.name() + "' cannot be loaded: " + e);
            }
        }
        var detail = broken.isEmpty()
                ? "No Tool on the class path declares the executable '" + executable + "'."
                : String.join("\n", broken);
        var problem = Problem.internal(detail);
        if (!violations.isEmpty()) {
            problem = problem.with("violations", violations);
        }
        services.stderr().println(services.json().write(problem.toTree()));
        return problem.exit().code();
    }

    /**
     * The positions (from 1) of the arguments holding U+FFFD. Under a locale whose charset cannot
     * decode them, the JVM turns every byte of a character such as {@code ·} or {@code —} into
     * U+FFFD before {@code main} sees it, so no text with one is stored (TICKET-0148).
     */
    static List<Integer> damagedArguments(List<String> args) {
        var damaged = new ArrayList<Integer>();
        for (int i = 0; i < args.size(); i++) {
            if (args.get(i).indexOf('\uFFFD') >= 0) {
                damaged.add(i + 1);
            }
        }
        return damaged;
    }
}
