package com.gft.tsbo.agenttools.common.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The schemas shipped in {@code types/} load without conflicts. */
class BuiltInTypesTest {

    @Test
    void theTwelveBuiltInTypesLoad() {
        var registry = new LoadTypes(new NioTextFiles(), new GsonJsonCodec())
                .load(Optional.of(FakeEnvironment.repositoryRoot()), Optional.empty());
        assertEquals(Set.of("brief", "analysis", "spec", "adr", "transformation-plan", "group", "task", "set",
                        "loop", "finding", "review-report", "run"),
                registry.types().stream().map(DocumentType::name).collect(Collectors.toSet()));
        assertEquals("T", registry.type("task").orElseThrow().prefix());
    }
}
