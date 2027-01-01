package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.gft.tsbo.agenttools.common.adapter.json.ContractCopies;
import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.local.LocalCalls;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.port.YamlCodec;
import com.gft.tsbo.agenttools.common.usecase.LoadContract;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Every installed Tool has a JSON copy of its contract that says exactly what its {@code openapi.yaml} does. */
class ContractCopiesTest {

    /** Fails the test when a contract has no usable copy. */
    private static final YamlCodec NO_YAML = new YamlCodec() {
        @Override
        public Object parse(String text) {
            throw new AssertionError("no copy of " + text.substring(0, 80));
        }

        @Override
        public String write(Object tree) {
            throw new UnsupportedOperationException();
        }
    };

    @Test
    void everyToolsCopyGivesTheContractOfItsYaml(@TempDir Path dist) throws Exception {
        WriteContractCopies.main(new String[] {dist.toString()});

        var directory = dist.resolve("contracts");
        var fromYaml = new LoadContract(new SnakeYamlCodec());
        var fromCopy = new LoadContract(new ContractCopies(NO_YAML, new GsonJsonCodec(), new NioTextFiles(), directory));
        var modules = LocalCalls.serviceLoader();
        assertFalse(modules.isEmpty());
        for (var module : modules) {
            assertEquals(fromYaml.load(module.contract(), "x"), fromCopy.load(module.contract(), "x"), module.name());
        }
        try (var files = Files.list(directory)) {
            assertEquals(modules.size(), files.count());
        }
    }
}
