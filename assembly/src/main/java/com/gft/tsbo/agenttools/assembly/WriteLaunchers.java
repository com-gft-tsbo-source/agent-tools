package com.gft.tsbo.agenttools.assembly;

import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.usecase.LoadContract;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.ServiceLoader;

/**
 * Writes a POSIX {@code sh} and a {@code .cmd} launcher for every executable that a Tool on the class
 * path declares in its contract. The templates are {@code bin/launcher.sh} and {@code bin/launcher.cmd};
 * {@code @EXECUTABLE@} is replaced by the executable name.
 *
 * <p>Usage: {@code WriteLaunchers <template-dir> <output-dir>}
 */
public final class WriteLaunchers {

    private static final String PLACEHOLDER = "@EXECUTABLE@";

    private WriteLaunchers() {
    }

    public static void main(String[] args) throws IOException {
        var templates = Path.of(args[0]);
        var out = Files.createDirectories(Path.of(args[1]));
        var sh = lf(Files.readString(templates.resolve("launcher.sh"), StandardCharsets.UTF_8));
        var cmd = lf(Files.readString(templates.resolve("launcher.cmd"), StandardCharsets.UTF_8)).replace("\n", "\r\n");
        var loader = new LoadContract(new SnakeYamlCodec());

        var owners = new HashMap<String, String>();
        for (var module : ServiceLoader.load(ToolModule.class)) {
            var contract = loader.load(module.contract(), module.contractLocation().toString());
            for (var executable : contract.executables()) {
                var owner = owners.putIfAbsent(executable, contract.tool());
                if (owner != null) {
                    throw new IllegalStateException("Executable '" + executable + "' is declared by both Tool '"
                            + owner + "' and Tool '" + contract.tool() + "'.");
                }
                var script = out.resolve(executable);
                Files.writeString(script, sh.replace(PLACEHOLDER, executable), StandardCharsets.UTF_8);
                script.toFile().setExecutable(true, false);
                Files.writeString(out.resolve(executable + ".cmd"), cmd.replace(PLACEHOLDER, executable), StandardCharsets.UTF_8);
                System.out.println("[assembly] launcher " + executable + " (Tool " + contract.tool() + ")");
            }
        }
    }

    private static String lf(String text) {
        return text.replace("\r\n", "\n");
    }
}
