package com.gft.tsbo.agenttools.common.port.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OperationRequestTest {

    private static OperationRequest request(Map<String, Object> parameters) {
        return new OperationRequest(null, parameters, null);
    }

    @Test
    void revisionIsTheRevisionParameter() {
        assertEquals(4L, request(Map.of("revision", 4L)).revision());
    }

    @Test
    void stringsGivesAListOfTexts() {
        var request = request(Map.of("filter", List.of("a = 1", "b = 2"), "type", "adr", "limit", 3L));

        assertEquals(List.of("a = 1", "b = 2"), request.strings("filter"));
        assertEquals(List.of("adr"), request.strings("type"));
        assertEquals(List.of("3"), request.strings("limit"));
        assertEquals(List.of(), request.strings("missing"));
    }
}
