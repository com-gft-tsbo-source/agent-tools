package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.port.operation.ToolModule;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.system.SystemEnvironment;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.usecase.LoadContract;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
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

    private Launcher() {
    }

    public static void main(String[] args) {
        var stdout = new PrintStream(new FileOutputStream(FileDescriptor.out), false, StandardCharsets.UTF_8);
        var stderr = new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8);
        var services = new Cli.Services(new SystemEnvironment(), new NioTextFiles(), new SnakeYamlCodec(),
                new GsonJsonCodec(), System.in, stdout, stderr, Clock.systemUTC());
        if (args.length == 0) {
            stderr.println(services.json().write(Problem.internal(
                    "The launcher must pass the executable name as the first argument.").toTree()));
            System.exit(1);
        }
        var modules = ServiceLoader.load(ToolModule.class).stream().map(ServiceLoader.Provider::get).toList();
        System.exit(launch(args[0], Arrays.asList(args).subList(1, args.length), modules, services));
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
        var loader = new LoadContract(services.yaml());
        var broken = new ArrayList<String>();
        var violations = new ArrayList<String>();
        for (var module : modules) {
            try {
                var contract = loader.load(module.contract(), module.contractLocation().toString());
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
