package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The startup contract checks. A contract that fails any of them is a broken Tool: the dispatcher
 * could not derive an unambiguous CLI from it.
 */
public final class ContractChecks {

    private static final String WORD = "[a-z][a-z0-9]*(?:-[a-z0-9]+)*";
    private static final Pattern OPERATION_ID = Pattern.compile(WORD + "(?:\\." + WORD + ")*");
    private static final Pattern TOOL_NAME = Pattern.compile(WORD);
    private static final Pattern EXECUTABLE = Pattern.compile("at-" + WORD);
    private static final Pattern PATH_TEMPLATE = Pattern.compile("\\{([^}]+)}");
    private static final Set<String> JSON_MEDIA_TYPES = Set.of("application/json", "application/problem+json");

    /** The violation of a wrong {@code x-cli-objects}. */
    public static final String OBJECTS = "x-cli-objects must be true, on an operation that does not stream.";

    /** The violation of a wrong {@code x-leaf}. */
    public static final String LEAF = "x-leaf must be true, on an operation that does not stream.";

    private ContractChecks() {
    }

    /** All violations, each a complete sentence naming the operation it concerns. */
    public static List<String> check(Contract contract) {
        var violations = new ArrayList<String>();
        checkTool(contract, violations);
        var seenIds = new HashSet<String>();
        for (var op : contract.operations()) {
            if (!seenIds.add(op.id())) {
                violations.add("operationId '%s' is used more than once.".formatted(op.id()));
            }
            checkOperation(contract, op, violations);
        }
        checkGroupPrefixes(contract, violations);
        return violations;
    }

    private static void checkTool(Contract contract, List<String> violations) {
        if (contract.tool() == null || !TOOL_NAME.matcher(contract.tool()).matches()) {
            violations.add("info.x-tool must be the kebab-case Tool name, found '%s'.".formatted(contract.tool()));
        }
        if (contract.executables().isEmpty()) {
            violations.add("The contract declares no executable: list each one as a top-level tag named 'at-<name>'.");
        }
        for (var executable : contract.executables()) {
            if (!EXECUTABLE.matcher(executable).matches()) {
                violations.add("Top-level tag '%s' is not an executable name of the form 'at-<kebab-name>'."
                        .formatted(executable));
            }
        }
    }

    private static void checkOperation(Contract contract, Operation op, List<String> violations) {
        var where = "Operation '" + op.id() + "' (" + op.method() + " " + op.path() + ")";
        if (!OPERATION_ID.matcher(op.id()).matches()) {
            violations.add(where + ": operationId must be dot-separated kebab-case words, e.g. 'blocker.add'.");
        }

        if (op.tags().isEmpty()) {
            violations.add(where + ": carries no executable tag.");
        }
        for (var tag : op.tags()) {
            if (!contract.executables().contains(tag)) {
                violations.add(where + ": tag '" + tag + "' is not an executable the contract declares.");
            }
        }

        checkPathParameters(op, where, violations);
        checkFlags(op, where, violations);
        checkResponses(op, where, violations);
    }

    private static void checkPathParameters(Operation op, String where, List<String> violations) {
        var inTemplate = new HashSet<String>();
        Matcher m = PATH_TEMPLATE.matcher(op.path());
        while (m.find()) {
            inTemplate.add(m.group(1));
        }
        var declared = new HashSet<String>();
        for (var p : op.pathParameters()) {
            declared.add(p.name());
            if (!inTemplate.contains(p.name())) {
                violations.add(where + ": path parameter '" + p.name() + "' does not appear in the path.");
            }
        }
        for (var name : inTemplate) {
            if (!declared.contains(name)) {
                violations.add(where + ": path segment '{" + name + "}' has no path parameter.");
            }
        }
    }

    private static void checkFlags(Operation op, String where, List<String> violations) {
        var rests = op.parameters().stream().filter(Parameter::rest).toList();
        for (var p : rests) {
            if (p.in() != Parameter.Location.QUERY || p.schema() == null || !p.schema().isArray()) {
                violations.add(where + ": " + p.in().name().toLowerCase() + " parameter '" + p.name()
                        + "' has x-cli-rest; only a query parameter with an array schema may take the "
                        + "remaining positionals.");
            }
        }
        if (rests.size() > 1) {
            violations.add(where + ": more than one parameter has x-cli-rest.");
        }
        for (var p : op.parameters()) {
            if (p.values() != null && !p.values().matches(WORD)) {
                violations.add(where + ": parameter '" + p.name() + "' has x-cli-values '" + p.values()
                        + "'; it must be a kebab-case name.");
            }
        }
        var owners = new HashMap<String, String>();
        if (op.body() != null) {
            owners.put(Flag.BODY, "the request body flag");
        }
        for (var flag : Flag.of(op)) {
            var owner = flag.parameter() != null
                    ? flag.parameter().in().name().toLowerCase() + " parameter '" + flag.parameter().name() + "'"
                    : "body field '" + String.join(".", flag.bodyPath()) + "'";
            if (Flag.RESERVED.contains(flag.name())) {
                violations.add(where + ": " + owner + " maps to the reserved global flag '--" + flag.name() + "'.");
            }
            claim(owners, flag.name(), owner, where, violations);
            if (flag.isBoolean()) {
                claim(owners, "no-" + flag.name(), owner + " (negated)", where, violations);
            }
        }
        if (op.body() != null && !op.body().isObject() && !"array".equals(op.body().type())) {
            violations.add(where + ": the request body must be a JSON object or array.");
        }
    }

    private static void claim(HashMap<String, String> owners, String flag, String owner, String where,
                              List<String> violations) {
        var previous = owners.putIfAbsent(flag, owner);
        if (previous != null) {
            violations.add(where + ": " + owner + " and " + previous + " both map to '--" + flag + "'.");
        }
    }

    private static void checkResponses(Operation op, String where, List<String> violations) {
        if (op.stream() != null && !Operation.STREAM_NDJSON.equals(op.stream())) {
            violations.add(where + ": x-cli-stream must be 'ndjson', found '" + op.stream() + "'.");
        }
        if (op.text() != null && (op.stream() != null || op.result() == null
                || !op.result().properties().containsKey(op.text()))) {
            violations.add(where + ": x-cli-text '" + op.text() + "' must name a property of the 200 JSON "
                    + "response of an operation that does not stream.");
        }
        if (op.fence() != null && op.text() == null) {
            violations.add(where + ": x-cli-fence '" + op.fence() + "' needs an x-cli-text.");
        }
        if (op.lines() != null && (op.stream() != null || op.result() == null)) {
            violations.add(where + ": x-cli-lines '" + op.lines() + "' needs the 200 JSON response of an operation "
                    + "that does not stream.");
        }
        if (op.objects() && op.stream() != null) {
            violations.add(where + ": " + OBJECTS);
        }
        if (op.leaf() && op.stream() != null) {
            violations.add(where + ": " + LEAF);
        }
        if (!op.responses().containsKey("default")) {
            violations.add(where + ": has no 'default' (problem details) error response.");
        }
        for (var response : op.responses().entrySet()) {
            for (var mediaType : response.getValue()) {
                if (!JSON_MEDIA_TYPES.contains(mediaType) && op.stream() == null) {
                    violations.add(where + ": response " + response.getKey() + " has non-JSON content '"
                            + mediaType + "' but the operation has no x-cli-stream.");
                }
            }
        }
    }

    /** A command must not also be the prefix of another command (`task blocker` vs `task blocker add`). */
    /** Within each executable, commands are unique and none is the group prefix of another. */
    private static void checkGroupPrefixes(Contract contract, List<String> violations) {
        for (var executable : contract.executables()) {
            var ops = contract.operationsOf(executable);
            for (int i = 0; i < ops.size(); i++) {
                var op = ops.get(i);
                var command = executable + " " + String.join(" ", op.words());
                for (int j = 0; j < ops.size(); j++) {
                    var other = ops.get(j);
                    var otherCommand = executable + " " + String.join(" ", other.words());
                    if (j > i && command.equals(otherCommand)) {
                        violations.add("Operations '" + op.id() + "' and '" + other.id() + "' are both '" + command
                                + "'; rename one of them.");
                    } else if (otherCommand.startsWith(command + " ")) {
                        violations.add("'" + command + "' (operation '" + op.id() + "') is a command and also the "
                                + "group prefix of '" + otherCommand + "' (operation '" + other.id()
                                + "'); rename one of them.");
                    }
                }
            }
        }
    }
}
