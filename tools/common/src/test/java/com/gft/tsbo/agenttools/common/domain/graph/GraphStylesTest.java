package com.gft.tsbo.agenttools.common.domain.graph;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphStylesTest {

    /** The classes two installed Tools bring, as the adapter collects them. */
    private static final Map<String, String> TOOLS = Map.of("open", "fill:#fff", "closed", "fill:#000");

    private static Config styles(String name, String style) {
        return Config.layered(List.of(Map.of("common", Map.of("graph", Map.of("styles", Map.of(name, style))))));
    }

    @Test
    void holdsTheSharedClassesFirstThenTheToolsClasses() {
        var styles = GraphStyles.of(Config.empty(), TOOLS);

        assertEquals(List.of("stub", "missing", "depends-on"), List.copyOf(styles.keySet()).subList(0, 3));
        assertTrue(styles.keySet().containsAll(TOOLS.keySet()), styles.toString());
    }

    @Test
    void aToolClassCannotChangeASharedOne() {
        var tools = new LinkedHashMap<>(TOOLS);
        tools.put("stub", "fill:#f00");

        assertEquals(GraphStyles.SHARED.get("stub"), GraphStyles.of(Config.empty(), tools).get("stub"));
    }

    @Test
    void aClassOfAnyInstalledToolCanBeOverridden() {
        assertEquals("fill:#0f0", GraphStyles.of(styles("closed", "fill:#0f0"), TOOLS).get("closed"));
        assertEquals("fill:#0f0", GraphStyles.of(styles("missing", "fill:#0f0"), TOOLS).get("missing"));
    }

    @Test
    void aNameOutsideTheCatalogueIsAUsageError() {
        var e = assertThrows(ToolException.class, () -> GraphStyles.of(styles("shiny", "fill:#0f0"), TOOLS));

        assertEquals(ExitCode.USAGE, e.problem().exit());
        assertTrue(e.problem().detail().contains("common.graph.styles.shiny"), e.problem().detail());
    }

    @Test
    void withoutConfigTheDefaultsStay() {
        var expected = new LinkedHashMap<>(GraphStyles.SHARED);
        expected.putAll(TOOLS);

        assertEquals(expected, GraphStyles.of(Config.empty(), TOOLS));
    }
}
