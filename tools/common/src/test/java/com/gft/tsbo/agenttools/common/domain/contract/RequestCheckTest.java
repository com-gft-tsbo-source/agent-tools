package com.gft.tsbo.agenttools.common.domain.contract;

import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.usecase.LoadContract;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestCheckTest {

    private final Contract contract = sample();

    private Operation op(String id) {
        return contract.operation(id).orElseThrow();
    }

    private static Contract sample() {
        try (var in = RequestCheckTest.class.getClassLoader().getResourceAsStream("contracts/sample.yaml")) {
            return new LoadContract(new SnakeYamlCodec()).load(new String(in.readAllBytes(), StandardCharsets.UTF_8),
                    "sample.yaml");
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Test
    void defaultsAreFilledIn() {
        assertEquals(Map.of("limit", 10L, "status", List.of("open")),
                RequestCheck.withDefaults(op("item.list"), Map.of("status", List.of("open"))));
    }

    @Test
    void aConformingRequestHasNoViolations() {
        assertEquals(List.of(), RequestCheck.violations(op("item.list"), Map.of("limit", 5L,
                "status", List.of("done")), null));
        assertEquals(List.of(), RequestCheck.violations(op("item.add"), Map.of("group", "g"),
                Map.of("title", "T")));
    }

    @Test
    void unknownParametersWrongTypesAndValuesAreNamed() {
        var violations = RequestCheck.violations(op("item.list"), Map.of("limit", "ten",
                "status", List.of("lost"), "colour", "red"), null);

        assertEquals(3, violations.size(), violations.toString());
        assertTrue(violations.contains("Unknown parameter 'colour'."), violations.toString());
        assertTrue(violations.stream().anyMatch(v -> v.startsWith("limit must be an integer")), violations.toString());
        assertTrue(violations.stream().anyMatch(v -> v.startsWith("status[0] must be one of")),
                violations.toString());
    }

    @Test
    void requiredParametersAndTheBodyAreChecked() {
        var violations = RequestCheck.violations(op("item.add"), Map.of(), Map.of("weight", 1L));

        assertEquals(List.of("Parameter 'group' is required.", "body.title is required."), violations);
        assertEquals(List.of("The request body is required."),
                RequestCheck.violations(op("item.add"), Map.of("group", "g"), null));
        assertEquals(List.of("purge takes no request body."),
                RequestCheck.violations(op("purge"), Map.of(), Map.of()));
    }
}
