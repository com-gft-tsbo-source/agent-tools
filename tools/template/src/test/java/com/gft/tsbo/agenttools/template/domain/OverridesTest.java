package com.gft.tsbo.agenttools.template.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OverridesTest {

    private static Map<String, Object> data() {
        var data = new LinkedHashMap<String, Object>();
        data.put("task", Map.of("title", "Old", "labels", List.of("a")));
        data.put("group", Map.of("key", "g"));
        return data;
    }

    @Test
    void setsAPathCopyingTheMapsOnItAndCreatingMissingOnes() {
        var data = data();
        var group = data.get("group");

        assertEquals("task.title", Overrides.set(data, "task.title=New=Title"));
        Overrides.set(data, "task.labels=x");
        Overrides.set(data, "inputs.spec.body=The spec.");
        Overrides.set(data, "group.key=h");

        assertEquals(Map.of("title", "New=Title", "labels", "x"), data.get("task"));
        assertEquals(Map.of("spec", Map.of("body", "The spec.")), data.get("inputs"));
        assertEquals(Map.of("key", "h"), data.get("group"));
        assertEquals(Map.of("key", "g"), group);
    }

    @Test
    void anEmptyValueIsAValue() {
        var data = data();
        Overrides.set(data, "task.title=");
        assertEquals("", ((Map<?, ?>) data.get("task")).get("title"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"task.labels.a=x", "task.title.x=y", "x", "=v", "a..b=v", ".a=v", "a.=v"})
    void aPathThroughAListOrAScalarOrMalformedIsAUsageError(String assignment) {
        var e = assertThrows(ToolException.class, () -> Overrides.set(data(), assignment));

        assertEquals(2, e.problem().exit().code());
        assertTrue(e.problem().detail().startsWith("--set"), e.problem().detail());
    }
}
