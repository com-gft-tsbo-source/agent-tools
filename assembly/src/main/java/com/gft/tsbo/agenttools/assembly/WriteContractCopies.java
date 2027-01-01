package com.gft.tsbo.agenttools.assembly;

import com.gft.tsbo.agenttools.common.adapter.json.ContractCopies;
import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;

import java.nio.file.Path;
import java.util.ServiceLoader;

/**
 * Writes the JSON copy of the contract of every Tool on the class path, which the Tools read faster than YAML
 * ({@link ContractCopies}).
 *
 * <p>Usage: {@code WriteContractCopies <dist-dir>}
 */
public final class WriteContractCopies {

    private WriteContractCopies() {
    }

    public static void main(String[] args) {
        var copies = new ContractCopies(new SnakeYamlCodec(), new GsonJsonCodec(), new NioTextFiles(),
                Path.of(args[0]).resolve(ContractCopies.DIRECTORY));
        for (var module : ServiceLoader.load(ToolModule.class)) {
            copies.save(module.contract());
            System.out.println("[assembly] contract copy (Tool " + module.name() + ")");
        }
    }
}
