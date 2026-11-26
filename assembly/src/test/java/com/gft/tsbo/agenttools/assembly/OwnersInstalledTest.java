package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.local.LocalCalls;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import com.gft.tsbo.agenttools.common.usecase.LoadContract;
import com.gft.tsbo.agenttools.common.usecase.LoadTypes;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The Tools this module puts into {@code dist/lib} (its dependencies, its test class path) declare the owner of every
 * built-in type ({@code x-owner}), so no installed launcher refuses the types on load.
 */
class OwnersInstalledTest {

    @Test
    void everyBuiltInTypeHasItsOwnerInstalled() {
        var executables = new HashSet<String>();
        var contracts = new LoadContract(new SnakeYamlCodec());
        for (var module : LocalCalls.serviceLoader()) {
            executables.addAll(contracts.load(module.contract(), module.contractLocation().toString()).executables());
        }

        var types = new LoadTypes(new NioTextFiles(), new GsonJsonCodec())
                .load(Optional.of(FakeEnvironment.repositoryRoot()), Optional.empty(), executables);

        var owners = types.types().stream().map(DocumentType::owner).collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of("at-doc", "at-task", "at-prompt-runner", "at-roadmap"), owners);
        assertTrue(executables.containsAll(owners), executables.toString());
    }
}
