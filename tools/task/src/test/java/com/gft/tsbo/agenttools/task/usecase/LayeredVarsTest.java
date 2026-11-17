package com.gft.tsbo.agenttools.task.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class LayeredVarsTest {

    private final AtomicInteger briefReads = new AtomicInteger();

    private LayeredVars<Object> vars(Map<String, Object> config, Map<String, Object> brief, Map<String, Object> top) {
        return new LayeredVars<>(config, () -> {
            briefReads.incrementAndGet();
            return brief;
        }, top);
    }

    @Test
    void aKeyOfTheUpperLayersNeedsNoBrief() {
        var vars = vars(Map.of("a", "config"), Map.of("a", "brief"), Map.of("t", "task"));

        assertTrue(vars.containsKey("t"));
        assertEquals("task", vars.get("t"));
        assertEquals(0, briefReads.get());
    }

    @Test
    void theBriefOverridesTheConfigAndIsReadOnce() {
        var vars = vars(Map.of("a", "config", "c", "only config"), Map.of("a", "brief"), Map.of());

        assertEquals("brief", vars.get("a"));
        assertEquals("only config", vars.get("c"));
        assertFalse(vars.containsKey("nope"));
        assertEquals(1, briefReads.get());
    }

    @Test
    void theUpperLayersOverrideTheBrief() {
        var vars = vars(Map.of(), Map.of("a", "brief"), Map.of("a", "task"));

        assertEquals("task", vars.get("a"));
        assertEquals(0, briefReads.get());
    }

    @Test
    void listingTheKeysMergesInLayerOrder() {
        var top = new LinkedHashMap<String, Object>();
        top.put("t", "task");
        top.put("a", "task");
        var vars = vars(Map.of("a", "config"), Map.of("b", "brief"), top);

        assertEquals(List.of("a", "b", "t"), List.copyOf(vars.keySet()));
        assertEquals(Map.of("a", "task", "b", "brief", "t", "task"), Map.copyOf(vars));
        assertEquals(1, briefReads.get());
    }
}
