package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.contract.Flag;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;
import com.gft.tsbo.agenttools.common.domain.contract.Parameter;
import com.gft.tsbo.agenttools.common.domain.contract.RequestCheck;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.port.Environment;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The second parsing pass: maps an operation's positionals and flags to an {@link OperationRequest}
 * by the OpenAPI to CLI mapping. Path parameters are positionals in path order, any further positionals
 * fill the {@code x-cli-rest} parameter; query, header and
 * scalar body fields are flags; {@code --body '{json}'|@file|-} gives the whole body, and flags
 * override its fields. The typed request is then checked by {@link RequestCheck}, as every adapter does.
 */
public final class OperationArguments {

    private final JsonCodec json;
    private final TextFiles files;
    private final Environment environment;
    private final Supplier<InputStream> stdin;

    public OperationArguments(JsonCodec json, TextFiles files, Environment environment, Supplier<InputStream> stdin) {
        this.json = json;
        this.files = files;
        this.environment = environment;
        this.stdin = stdin;
    }

    public OperationRequest parse(String command, Operation operation, List<String> tokens) {
        var flags = new LinkedHashMap<String, Flag>();
        Flag.of(operation).forEach(f -> flags.put(f.name(), f));
        var values = new LinkedHashMap<Flag, Object>();
        var positionals = new ArrayList<String>();
        String bodyArgument = null;

        for (int i = 0; i < tokens.size(); i++) {
            var token = tokens.get(i);
            if (token.equals("--")) {
                positionals.addAll(tokens.subList(i + 1, tokens.size()));
                break;
            }
            if (!token.startsWith("--")) {
                if (token.length() > 1 && token.startsWith("-") && !isNumber(token)) {
                    throw usage(command, "unknown flag '" + token + "'.");
                }
                positionals.add(token);
                continue;
            }
            var eq = token.indexOf('=');
            var name = token.substring(2, eq < 0 ? token.length() : eq);
            var inline = eq < 0 ? null : token.substring(eq + 1);

            if (name.equals(Flag.BODY) && operation.body() != null) {
                bodyArgument = inline != null ? inline : next(tokens, ++i, command, name);
                continue;
            }
            var flag = flags.get(name);
            if (flag == null && name.startsWith("no-") && flags.get(name.substring(3)) instanceof Flag negated
                    && negated.isBoolean() && inline == null) {
                put(command, values, negated, false);
                continue;
            }
            if (flag == null) {
                throw usage(command, "unknown flag '--" + name + "'.");
            }
            String raw;
            if (flag.isBoolean()) {
                raw = inline != null ? inline : "true";
            } else {
                raw = inline != null ? inline : next(tokens, ++i, command, name);
            }
            if (flag.isMap()) {
                putEntry(command, values, flag, raw);
                continue;
            }
            var itemSchema = flag.isRepeatable() ? flag.schema().items() : flag.schema();
            put(command, values, flag, convert(command, "--" + name, itemSchema, raw));
        }

        var parameters = new LinkedHashMap<String, Object>();
        pathParameters(command, operation, positionals, parameters);
        for (var flag : flags.values()) {
            if (flag.parameter() == null) {
                continue;
            }
            if (values.containsKey(flag)) {
                parameters.put(flag.parameter().name(), values.get(flag));
            } else if (flag.schema().defaultValue() != null) {
                parameters.put(flag.parameter().name(), flag.schema().defaultValue());
            } else if (flag.required()) {
                throw usage(command, "missing required flag '--" + flag.name() + "'.");
            }
        }
        var body = body(command, operation, bodyArgument, values);
        var violations = RequestCheck.violations(operation, parameters, body);
        if (!violations.isEmpty()) {
            throw usage(command, String.join(" ", violations));
        }
        return new OperationRequest(operation, parameters, body);
    }

    private void pathParameters(String command, Operation operation, List<String> positionals,
                                Map<String, Object> parameters) {
        var pathParameters = operation.pathParameters();
        var rest = operation.restParameter();
        boolean restMissing = rest.filter(Parameter::required).isPresent()
                && positionals.size() <= pathParameters.size();
        if (positionals.size() < pathParameters.size() || restMissing) {
            var missing = new ArrayList<String>(pathParameters.subList(Math.min(positionals.size(),
                    pathParameters.size()), pathParameters.size()).stream().map(p -> "<" + p.name() + ">").toList());
            if (restMissing) {
                missing.add("<" + rest.get().name() + ">...");
            }
            throw usage(command, "missing argument " + String.join(" ", missing) + ".");
        }
        if (positionals.size() > pathParameters.size() && rest.isEmpty()) {
            throw usage(command, "unexpected argument '" + positionals.get(pathParameters.size()) + "'.");
        }
        for (int i = 0; i < pathParameters.size(); i++) {
            Parameter p = pathParameters.get(i);
            parameters.put(p.name(), convert(command, "<" + p.name() + ">", p.schema(), positionals.get(i)));
        }
        if (rest.isPresent()) {
            var p = rest.get();
            var values = new ArrayList<Object>();
            for (var raw : positionals.subList(pathParameters.size(), positionals.size())) {
                values.add(convert(command, "<" + p.name() + ">", p.schema().items(), raw));
            }
            if (!values.isEmpty()) {
                parameters.put(p.name(), values);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Object body(String command, Operation operation, String bodyArgument, Map<Flag, Object> values) {
        var schema = operation.body();
        if (schema == null) {
            return null;
        }
        Object body = bodyArgument != null ? readBody(command, bodyArgument) : null;
        var bodyFlags = values.entrySet().stream().filter(e -> e.getKey().parameter() == null).toList();
        if (body == null && (!bodyFlags.isEmpty() || (operation.bodyRequired() && schema.isObject()))) {
            body = new LinkedHashMap<String, Object>();
        }
        if (!bodyFlags.isEmpty() && !(body instanceof Map)) {
            throw usage(command, "body flags need --body to be a JSON object.");
        }
        for (var entry : bodyFlags) {
            setPath(command, (Map<String, Object>) body, entry.getKey().bodyPath(), entry.getValue(),
                    entry.getKey().isMap());
        }
        if (body instanceof Map<?, ?> map && schema.isObject()) {
            for (var required : schema.required()) {
                if (!map.containsKey(required)) {
                    var flag = Flag.of(operation).stream()
                            .filter(f -> f.parameter() == null && f.bodyPath().get(0).equals(required))
                            .findFirst();
                    throw usage(command, flag.map(f -> "missing required flag '--" + f.name() + "'.")
                            .orElse("the body needs field '" + required + "'; pass it with --body."));
                }
            }
        }
        if (body == null && operation.bodyRequired()) {
            throw usage(command, "missing the request body; pass it with --body.");
        }
        return body;
    }

    private Object readBody(String command, String argument) {
        String text;
        if (argument.equals("-")) {
            try {
                text = new String(stdin.get().readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot read stdin", e);
            }
        } else if (argument.startsWith("@")) {
            var path = environment.workingDirectory().resolve(argument.substring(1)).normalize();
            text = files.read(path).orElseThrow(() -> usage(command, "--body names '" + path + "', which does not exist."));
        } else {
            text = argument;
        }
        try {
            return json.parse(text);
        } catch (IllegalArgumentException e) {
            throw usage(command, "--body is not valid JSON: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static void setPath(String command, Map<String, Object> body, List<String> path, Object value,
                                boolean merge) {
        var node = body;
        for (var key : path.subList(0, path.size() - 1)) {
            var child = node.get(key);
            if (child == null) {
                child = new LinkedHashMap<String, Object>();
            } else if (child instanceof Map<?, ?> map) {
                child = new LinkedHashMap<>((Map<String, Object>) map);
            } else {
                throw usage(command, "--body sets '" + key + "' to a non-object, so it cannot take dotted flags.");
            }
            node.put(key, child);
            node = (Map<String, Object>) child;
        }
        var last = path.get(path.size() - 1);
        if (merge && node.get(last) instanceof Map<?, ?> given) {
            var merged = new LinkedHashMap<>((Map<String, Object>) given);
            merged.putAll((Map<String, Object>) value);
            value = merged;
        }
        node.put(last, value);
    }

    /** {@code key=value} into an {@code x-cli-map} flag; the value stays a string, a later key wins. */
    @SuppressWarnings("unchecked")
    private static void putEntry(String command, Map<Flag, Object> values, Flag flag, String raw) {
        var eq = raw.indexOf('=');
        if (eq < 1) {
            throw usage(command, "--" + flag.name() + " expects key=value, not '" + raw + "'.");
        }
        ((Map<String, Object>) values.computeIfAbsent(flag, f -> new LinkedHashMap<String, Object>()))
                .put(raw.substring(0, eq), raw.substring(eq + 1));
    }

    @SuppressWarnings("unchecked")
    private static void put(String command, Map<Flag, Object> values, Flag flag, Object value) {
        if (flag.isRepeatable()) {
            ((List<Object>) values.computeIfAbsent(flag, f -> new ArrayList<>())).add(value);
        } else if (values.putIfAbsent(flag, value) != null) {
            throw usage(command, "flag '--" + flag.name() + "' is given more than once.");
        }
    }

    private static Object convert(String command, String what, Schema schema, String raw) {
        Object value = switch (schema == null || schema.type() == null ? "string" : schema.type()) {
            case "integer" -> {
                try {
                    yield Long.parseLong(raw);
                } catch (NumberFormatException e) {
                    throw usage(command, what + " expects an integer, not '" + raw + "'.");
                }
            }
            case "number" -> {
                try {
                    yield Double.parseDouble(raw);
                } catch (NumberFormatException e) {
                    throw usage(command, what + " expects a number, not '" + raw + "'.");
                }
            }
            case "boolean" -> switch (raw) {
                case "true" -> true;
                case "false" -> false;
                default -> throw usage(command, what + " expects true or false, not '" + raw + "'.");
            };
            default -> raw;
        };
        if (schema != null && !schema.enumValues().isEmpty()
                && schema.enumValues().stream().noneMatch(allowed -> String.valueOf(allowed).equals(raw))) {
            throw usage(command, what + " must be one of " + schema.enumValues() + ", not '" + raw + "'.");
        }
        return value;
    }

    private static String next(List<String> tokens, int i, String command, String name) {
        if (i >= tokens.size()) {
            throw usage(command, "flag '--" + name + "' needs a value.");
        }
        return tokens.get(i);
    }

    private static boolean isNumber(String token) {
        try {
            Double.parseDouble(token);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static ToolException usage(String command, String detail) {
        return ToolException.usage("'" + command + "': " + detail + " Run '" + command + " --help' for usage.");
    }
}
