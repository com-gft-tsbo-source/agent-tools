package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks a request against its operation, whatever adapter built it (CLI, an in-process call, later HTTP and MCP):
 * the parameters by name, type and enum, the required ones, and the body by its schema.
 */
public final class RequestCheck {

    private RequestCheck() {
    }

    /** {@code parameters} plus the default of every parameter not given. */
    public static Map<String, Object> withDefaults(Operation operation, Map<String, Object> parameters) {
        var all = new LinkedHashMap<>(parameters);
        for (var p : operation.parameters()) {
            if (!all.containsKey(p.name()) && p.schema() != null && p.schema().defaultValue() != null) {
                all.put(p.name(), p.schema().defaultValue());
            }
        }
        return all;
    }

    /**
     * @param parameters typed values by parameter name ({@code Long} for integers, {@code List} for arrays)
     * @param body       the request body, or {@code null}
     * @return one message per violation, empty when the request conforms
     */
    public static List<String> violations(Operation operation, Map<String, Object> parameters, Object body) {
        var violations = new ArrayList<String>();
        var known = new LinkedHashMap<String, Parameter>();
        operation.parameters().forEach(p -> known.put(p.name(), p));
        for (var entry : parameters.entrySet()) {
            var p = known.get(entry.getKey());
            if (p == null) {
                violations.add("Unknown parameter '" + entry.getKey() + "'.");
            } else {
                violations.addAll(SchemaValidation.validate(p.schema(), entry.getValue(), p.name()));
            }
        }
        for (var p : operation.parameters()) {
            if (p.required() && !parameters.containsKey(p.name())) {
                violations.add("Parameter '" + p.name() + "' is required.");
            }
        }
        if (operation.body() == null) {
            if (body != null) {
                violations.add(operation.id() + " takes no request body.");
            }
        } else if (body == null) {
            if (operation.bodyRequired()) {
                violations.add("The request body is required.");
            }
        } else {
            violations.addAll(SchemaValidation.validate(operation.body(), body, "body"));
        }
        return violations;
    }
}
