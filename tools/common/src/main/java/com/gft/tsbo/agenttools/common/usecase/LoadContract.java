package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.contract.Contract;
import com.gft.tsbo.agenttools.common.domain.contract.ContractChecks;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;
import com.gft.tsbo.agenttools.common.domain.contract.Parameter;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;
import com.gft.tsbo.agenttools.common.port.YamlCodec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Loads an OpenAPI 3 contract (YAML or JSON), resolves its local {@code $ref}s and runs the
 * contract checks. Contracts are self-contained: only {@code #/...} references are allowed.
 */
public final class LoadContract {

    private static final List<String> METHODS = List.of("get", "put", "post", "delete", "patch", "head", "options", "trace");

    private final YamlCodec yaml;

    public LoadContract(YamlCodec yaml) {
        this.yaml = yaml;
    }

    /**
     * @param source names the contract in error messages, e.g. its resource URL
     * @throws InvalidContractException listing every problem found
     */
    public Contract load(String text, String source) {
        Object tree;
        try {
            tree = yaml.parse(text);
        } catch (IllegalArgumentException e) {
            throw new InvalidContractException(source, List.of("not valid YAML or JSON: " + e.getMessage()));
        }
        if (!(tree instanceof Map<?, ?> root)) {
            throw new InvalidContractException(source, List.of("the document is not a mapping."));
        }
        var violations = new ArrayList<String>();
        var resolved = new RefResolver(root, violations).resolve(root, "#");
        if (!violations.isEmpty()) {
            throw new InvalidContractException(source, violations);
        }
        var contract = new Reader(violations).contract(map(resolved));
        violations.addAll(ContractChecks.check(contract));
        if (!violations.isEmpty()) {
            throw new InvalidContractException(source, violations);
        }
        return contract;
    }

    /** Replaces every {@code {$ref: '#/...'}} by its target; sibling keys override the target's. */
    private record RefResolver(Map<?, ?> root, List<String> violations) {

        Object resolve(Object node, String at) {
            return resolve(node, at, new ArrayList<>());
        }

        private Object resolve(Object node, String at, List<String> stack) {
            if (node instanceof Map<?, ?> map) {
                if (map.get("$ref") instanceof String ref) {
                    return resolveRef(map, ref, at, stack);
                }
                var out = new LinkedHashMap<String, Object>();
                map.forEach((k, v) -> out.put(String.valueOf(k), resolve(v, at + "/" + k, stack)));
                return out;
            }
            if (node instanceof List<?> list) {
                var out = new ArrayList<>();
                for (int i = 0; i < list.size(); i++) {
                    out.add(resolve(list.get(i), at + "/" + i, stack));
                }
                return out;
            }
            return node;
        }

        private Object resolveRef(Map<?, ?> map, String ref, String at, List<String> stack) {
            if (!ref.startsWith("#/")) {
                violations.add(at + ": $ref '" + ref + "' is not local; contracts must be self-contained.");
                return Map.of();
            }
            if (stack.contains(ref)) {
                violations.add(at + ": $ref '" + ref + "' is recursive, which the dispatcher does not support.");
                return Map.of();
            }
            Object target = root;
            for (var token : ref.substring(2).split("/")) {
                var key = token.replace("~1", "/").replace("~0", "~");
                target = target instanceof Map<?, ?> m ? m.get(key) : null;
            }
            if (target == null) {
                violations.add(at + ": $ref '" + ref + "' points to nothing.");
                return Map.of();
            }
            stack.add(ref);
            var resolved = resolve(target, ref, stack);
            stack.remove(stack.size() - 1);
            if (map.size() == 1 || !(resolved instanceof Map<?, ?> resolvedMap)) {
                return resolved;
            }
            var merged = new LinkedHashMap<String, Object>();
            resolvedMap.forEach((k, v) -> merged.put(String.valueOf(k), v));
            map.forEach((k, v) -> {
                if (!"$ref".equals(k)) {
                    merged.put(String.valueOf(k), resolve(v, at + "/" + k, stack));
                }
            });
            return merged;
        }
    }

    /** Reads the resolved tree into the contract model, collecting structural violations. */
    private record Reader(List<String> violations) {

        Contract contract(Map<String, Object> root) {
            if (!(root.get("openapi") instanceof String version) || !version.startsWith("3.")) {
                violations.add("'openapi' must be a 3.x version string.");
            }
            var info = map(root.get("info"));
            var executables = new ArrayList<String>();
            for (var tag : list(root.get("tags"))) {
                var name = string(map(tag).get("name"));
                if (name == null) {
                    violations.add("Every top-level tag must be a mapping with a 'name', found '" + tag + "'.");
                } else {
                    executables.add(name);
                }
            }
            if (!(root.get("paths") instanceof Map)) {
                violations.add("'paths' must be a mapping of paths to operations.");
            }
            var operations = new ArrayList<Operation>();
            map(root.get("paths")).forEach((path, item) -> operations.addAll(pathItem(path, map(item))));
            return new Contract(string(info.get("x-tool")), string(info.get("title")), string(info.get("version")),
                    string(info.get("description")), executables, operations);
        }

        private List<Operation> pathItem(String path, Map<String, Object> item) {
            var shared = list(item.get("parameters"));
            var operations = new ArrayList<Operation>();
            for (var method : METHODS) {
                if (item.get(method) instanceof Map<?, ?> op) {
                    operations.add(operation(path, method.toUpperCase(Locale.ROOT), map(op), shared));
                }
            }
            return operations;
        }

        private Operation operation(String path, String method, Map<String, Object> op, List<Object> shared) {
            var id = string(op.get("operationId"));
            if (id == null) {
                violations.add(method + " " + path + ": has no operationId.");
                id = "";
            }
            var where = "Operation '" + id + "' (" + method + " " + path + ")";

            var parameters = new LinkedHashMap<String, Parameter>();
            for (var raw : concat(shared, list(op.get("parameters")))) {
                var p = parameter(map(raw), where);
                if (p != null) {
                    parameters.put(p.in() + ":" + p.name(), p);
                }
            }

            Schema body = null;
            boolean bodyRequired = false;
            if (op.get("requestBody") instanceof Map<?, ?> requestBody) {
                var content = map(requestBody.get("content"));
                for (var mediaType : content.keySet()) {
                    if (!"application/json".equals(mediaType)) {
                        violations.add(where + ": request body content '" + mediaType + "' is not application/json.");
                    }
                }
                body = schema(map(content.get("application/json")).get("schema"));
                bodyRequired = Boolean.TRUE.equals(requestBody.get("required"));
            }

            var responses = new LinkedHashMap<String, List<String>>();
            map(op.get("responses")).forEach((status, response) ->
                    responses.put(status, List.copyOf(map(map(response).get("content")).keySet())));

            var tags = list(op.get("tags")).stream().map(String::valueOf).toList();
            return new Operation(id, method, path, string(op.get("summary")), string(op.get("description")), tags,
                    List.copyOf(parameters.values()), body, bodyRequired, responses, string(op.get("x-cli-stream")));
        }

        private Parameter parameter(Map<String, Object> p, String where) {
            var name = string(p.get("name"));
            var in = string(p.get("in"));
            if (name == null || in == null) {
                violations.add(where + ": a parameter lacks 'name' or 'in'.");
                return null;
            }
            Parameter.Location location;
            try {
                location = Parameter.Location.valueOf(in.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                violations.add(where + ": parameter '" + name + "' is in '" + in + "'; only path, query and header map to the CLI.");
                return null;
            }
            var required = location == Parameter.Location.PATH || Boolean.TRUE.equals(p.get("required"));
            return new Parameter(name, location, required, string(p.get("description")), schema(p.get("schema")),
                    string(p.get("x-cli-name")));
        }

        private Schema schema(Object raw) {
            var s = map(raw);
            var properties = new LinkedHashMap<String, Schema>();
            map(s.get("properties")).forEach((name, property) -> properties.put(name, schema(property)));
            var required = list(s.get("required")).stream().map(String::valueOf).toList();
            var items = s.get("items") instanceof Map<?, ?> ? schema(s.get("items")) : null;
            var enumValues = list(s.get("enum"));
            return new Schema(type(s.get("type")), string(s.get("description")), properties, required, items,
                    enumValues, s.get("default"));
        }

        /** OpenAPI 3.1 allows {@code type: [string, 'null']}; the first non-null type counts. */
        private static String type(Object type) {
            if (type instanceof List<?> types) {
                return types.stream().map(String::valueOf).filter(t -> !"null".equals(t)).findFirst().orElse(null);
            }
            return string(type);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object node) {
        return node instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object node) {
        return node instanceof List<?> l ? (List<Object>) l : List.of();
    }

    private static String string(Object node) {
        return node == null ? null : String.valueOf(node);
    }

    private static List<Object> concat(List<Object> a, List<Object> b) {
        var out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }
}
