package com.gft.tsbo.agenttools.common.domain.contract;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SchemaValidationTest {

    private static Schema schema(boolean closed) {
        return SchemaTrees.toSchema(Map.of("type", "object", "additionalProperties", !closed,
                "properties", Map.of("title", Map.of("type", "string"))));
    }

    @Test
    void aClosedObjectRefusesKeysItDoesNotDeclare() {
        assertEquals(List.of("body has no [bogus, items]; it takes [title]."),
                SchemaValidation.validate(schema(true),
                        new TreeMap<>(Map.of("title", "T", "bogus", 1L, "items", List.of())), "body"));
    }

    @Test
    void anOpenObjectTakesAnyKey() {
        assertEquals(List.of(), SchemaValidation.validate(schema(false), Map.of("title", "T", "bogus", 1L), "body"));
    }
}
