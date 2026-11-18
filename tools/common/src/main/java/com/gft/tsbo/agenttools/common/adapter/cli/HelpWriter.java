package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.domain.contract.Contract;
import com.gft.tsbo.agenttools.common.domain.contract.Flag;
import com.gft.tsbo.agenttools.common.domain.contract.Operation;
import com.gft.tsbo.agenttools.common.domain.contract.Parameter;
import com.gft.tsbo.agenttools.common.domain.contract.Schema;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Generates {@code --help} text from the contract. */
public final class HelpWriter {

    private static final List<String[]> GLOBAL_FLAGS = List.<String[]>of(
            new String[]{"--help", "Show help for the executable, a command group or a command."},
            new String[]{"--version", "Show the Tool and contract versions."},
            new String[]{"--workspace <dir>", "The Workspace; default: env AGENT_TOOLS_WORKSPACE, then the nearest directory with .agent-tools/."},
            new String[]{"--config <file>", "An extra configuration file, above all others but flags."},
            new String[]{"--format json|jsonl|text|md", "stdout format; default json; jsonl one item per line."},
            new String[]{"-v, --verbose", "Also echo the log to stderr."},
            new String[]{"-q, --quiet", "Write nothing to stderr but the error object."});

    private static final String ERROR_EXIT_CODES =
            "1 internal · 2 usage · 3 not found · 4 conflict · 5 rejected · 14 busy · 130 interrupted";
    private static final String EXIT_CODES = "0 OK · " + ERROR_EXIT_CODES;
    private static final String STREAM_EXIT_CODES =
            "10 waiting for the human · 11 done · 12 iteration limit · 13 budget/time limit · " + ERROR_EXIT_CODES;

    private HelpWriter() {
    }

    /** Help for the executable, or for the command group named by {@code words}. */
    public static String group(Contract contract, String executable, List<Operation> operations, List<String> words) {
        var out = new StringBuilder();
        var prefix = words.isEmpty() ? "" : String.join(" ", words) + " ";
        if (words.isEmpty()) {
            out.append(executable);
            if (contract.title() != null) {
                out.append(" - ").append(contract.title());
            }
            out.append("\n");
            if (contract.description() != null) {
                out.append("\n").append(contract.description().strip()).append("\n");
            }
        }
        out.append("\nUsage: ").append(executable).append(' ').append(prefix).append("<command> [arguments] [flags]\n");
        out.append("\nCommands:\n");
        var rows = new ArrayList<String[]>();
        for (var op : operations) {
            if (String.join(" ", op.words()).startsWith(prefix) || prefix.isEmpty()) {
                rows.add(new String[]{String.join(" ", op.words()), nullToEmpty(op.summary())});
            }
        }
        table(out, rows);
        out.append("\nGlobal flags:\n");
        table(out, GLOBAL_FLAGS);
        out.append("\nRun '").append(executable).append(" <command> --help' for a command's arguments and flags.\n");
        return out.toString();
    }

    public static String operation(String executable, Operation op) {
        return operation(executable, op, Map.of());
    }

    /**
     * Help for one command. {@code values} holds the lines the Tool gave per {@code x-cli-values} name; each flag
     * with values gets a section after the flags.
     */
    public static String operation(String executable, Operation op, Map<String, List<String>> values) {
        var out = new StringBuilder();
        var command = executable + " " + String.join(" ", op.words());
        out.append("Usage: ").append(command);
        for (var p : op.pathParameters()) {
            out.append(" <").append(p.name()).append('>');
        }
        op.restParameter().ifPresent(p -> out.append(' ').append(restUsage(p)));
        out.append(" [flags]\n");
        if (op.summary() != null) {
            out.append("\n").append(op.summary().strip()).append("\n");
        }
        if (op.description() != null) {
            out.append("\n").append(op.description().strip()).append("\n");
        }

        if (!op.pathParameters().isEmpty() || op.restParameter().isPresent()) {
            out.append("\nArguments:\n");
            var rows = new ArrayList<String[]>();
            for (Parameter p : op.pathParameters()) {
                rows.add(new String[]{"<" + p.name() + ">", describe(p.schema(), p.description(), true, null)});
            }
            op.restParameter().ifPresent(p -> rows.add(new String[]{restUsage(p),
                    describe(null, p.description(), p.required(), null)}));
            table(out, rows);
        }

        var flags = Flag.of(op);
        if (!flags.isEmpty() || op.body() != null) {
            out.append("\nFlags:\n");
            var rows = new ArrayList<String[]>();
            for (var flag : flags) {
                var defaultValue = flag.parameter() != null ? flag.schema().defaultValue() : null;
                rows.add(new String[]{usage(flag), describe(flag.schema(), flag.description(), flag.required(), defaultValue)});
            }
            if (op.body() != null) {
                rows.add(new String[]{"--body <json>|@<file>|-",
                        "The whole request body as JSON (inline, from a file, or from stdin); flags override its fields."});
            }
            table(out, rows);
        }
        for (var flag : flags) {
            var p = flag.parameter();
            var lines = p != null && p.values() != null ? values.getOrDefault(p.values(), List.of()) : List.<String>of();
            if (!lines.isEmpty()) {
                out.append("\nValues of --").append(flag.name()).append(":\n");
                lines.forEach(line -> out.append("  ").append(line).append('\n'));
            }
        }

        out.append("\nOutput: ");
        if (op.isStreaming()) {
            out.append("NDJSON events on stdout, one per line {\"ts\",\"event\",\"data\"}; the last is {\"event\":\"stopped\",\"reason\":...}.\n");
            out.append("Exit codes: ").append(STREAM_EXIT_CODES).append("\n");
        } else {
            out.append("JSON on stdout; errors as problem details (RFC 9457) on stderr.\n");
            if (op.objects()) {
                out.append("  --format fields:<f1>,<f2>,...         A Markdown table of these fields, one row per object.\n");
                out.append("  --format print:<template>|@<file>|-   A Print Template (Go text/template) rendered per object.\n");
                out.append("  Fields are named as in Filter Expressions: stored fields, dot paths, Virtual Fields.\n");
            }
            out.append("Exit codes: ").append(EXIT_CODES).append("\n");
        }
        return out.toString();
    }

    /** {@code <files>...} when at least one is required, else {@code [<files>...]}. */
    private static String restUsage(Parameter p) {
        var usage = "<" + p.name() + ">...";
        return p.required() ? usage : "[" + usage + "]";
    }

    private static String usage(Flag flag) {
        if (flag.isBoolean()) {
            return "--" + flag.name() + ", --no-" + flag.name();
        }
        if (flag.isMap()) {
            return "--" + flag.name() + " <key=value> ...";
        }
        var schema = flag.isRepeatable() ? flag.schema().items() : flag.schema();
        var placeholder = flag.parameter() != null && flag.parameter().values() != null ? flag.parameter().name()
                : schema != null && !schema.enumValues().isEmpty()
                ? schema.enumValues().stream().map(String::valueOf).collect(Collectors.joining("|"))
                : schema == null || schema.type() == null ? "string" : schema.type();
        return "--" + flag.name() + " <" + placeholder + ">" + (flag.isRepeatable() ? " ..." : "");
    }

    private static String describe(Schema schema, String description, boolean required, Object defaultValue) {
        var parts = new ArrayList<String>();
        if (description != null) {
            parts.add(description.strip());
        }
        if (required) {
            parts.add("Required.");
        }
        if (schema != null && (schema.isArray() || schema.cliMap())) {
            parts.add("Repeatable.");
        }
        if (defaultValue != null) {
            parts.add("Default: " + defaultValue + ".");
        }
        return String.join(" ", parts);
    }

    private static void table(StringBuilder out, List<String[]> rows) {
        int width = rows.stream().mapToInt(r -> r[0].length()).max().orElse(0);
        for (var row : rows) {
            out.append("  ").append(row[0]);
            if (!row[1].isEmpty()) {
                out.append(" ".repeat(width - row[0].length() + 3)).append(row[1]);
            }
            out.append('\n');
        }
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s.strip();
    }
}
