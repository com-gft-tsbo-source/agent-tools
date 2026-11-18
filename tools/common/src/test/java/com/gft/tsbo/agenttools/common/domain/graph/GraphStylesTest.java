package com.gft.tsbo.agenttools.common.domain.graph;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphStylesTest {

    private static Config styles(String name, String style) {
        return Config.layered(List.of(Map.of("common", Map.of("graph", Map.of("styles", Map.of(name, style))))));
    }

    @Test
    void holdsTheClassesOfBothGraphs() {
        for (var name : List.of("ready", "in-review", "stub", "document", "against-order", "depends-on",
                "draft", "review", "approved", "superseded", "missing", "derives-from", "implements", "supersedes",
                "reviews", "rel")) {
            assertTrue(GraphStyles.DEFAULTS.containsKey(name), name);
        }
    }

    @Test
    void aClassOnlyTheOtherGraphDrawsCanBeOverridden() {
        assertEquals("fill:#0f0", GraphStyles.of(styles("approved", "fill:#0f0")).get("approved"));
        assertEquals("fill:#0f0", GraphStyles.of(styles("ready", "fill:#0f0")).get("ready"));
    }

    @Test
    void aNameOutsideTheCatalogueIsAUsageError() {
        var e = assertThrows(ToolException.class, () -> GraphStyles.of(styles("shiny", "fill:#0f0")));

        assertEquals(ExitCode.USAGE, e.problem().exit());
        assertTrue(e.problem().detail().contains("common.graph.styles.shiny"), e.problem().detail());
    }

    @Test
    void withoutConfigTheDefaultsStay() {
        assertEquals(GraphStyles.DEFAULTS, GraphStyles.of(Config.empty()));
    }
}
