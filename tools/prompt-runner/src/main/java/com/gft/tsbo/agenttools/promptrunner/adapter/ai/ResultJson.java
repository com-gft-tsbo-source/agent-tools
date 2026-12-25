package com.gft.tsbo.agenttools.promptrunner.adapter.ai;

import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.domain.TokenUsage;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

/**
 * Reads the one JSON object {@code claude -p --output-format json} prints. A call failed when its exit code is not 0
 * or {@code is_error} is not false; {@code subtype} says {@code success} even then (Headless AI CLI invocation).
 */
final class ResultJson {

    private final JsonCodec json;

    ResultJson(JsonCodec json) {
        this.json = json;
    }

    RunResult parse(ProcessResult process) {
        Map<?, ?> tree;
        try {
            tree = json.parse(process.stdout()) instanceof Map<?, ?> map ? map : null;
        } catch (IllegalArgumentException e) {
            tree = null;
        }
        if (tree == null) {
            return new RunResult("", Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.of(process.exitCode() == 0 ? "The AI CLI printed no JSON object."
                            : "Exit code " + process.exitCode() + detail(process.stderr())), Optional.empty(), process);
        }
        String text = tree.get("result") instanceof String s ? s : "";
        return new RunResult(text, text(tree.get("session_id")), model(tree.get("modelUsage")),
                tokens(tree.get("usage")), tree.get("total_cost_usd") instanceof Number n
                        ? Optional.of(new BigDecimal(n.toString())) : Optional.empty(),
                error(tree, text, process), tree.get("api_error_status") instanceof Number n
                        ? Optional.of(n.intValue()) : Optional.empty(), process);
    }

    private static Optional<String> error(Map<?, ?> tree, String text, ProcessResult process) {
        if (process.exitCode() == 0 && Boolean.FALSE.equals(tree.get("is_error"))) {
            return Optional.empty();
        }
        String what = process.exitCode() != 0 ? "Exit code " + process.exitCode() : "The AI CLI reports an error";
        return Optional.of(what + (text.isBlank() ? detail(process.stderr())
                : detail(text) + lastLine(process.stderr())));
    }

    /** The last line of stderr, which may name the cause more precisely than the answer; all of it is kept in a file. */
    private static String lastLine(String stderr) {
        var lines = stderr.strip().lines().toList();
        return lines.isEmpty() ? "" : " (stderr: " + lines.get(lines.size() - 1).strip() + ")";
    }

    private static String detail(String text) {
        return text.isBlank() ? "." : ": " + text.strip();
    }

    /** The model that wrote the most, when helpers ran on others. */
    private static Optional<String> model(Object usage) {
        if (!(usage instanceof Map<?, ?> models)) {
            return Optional.empty();
        }
        return models.entrySet().stream()
                .max(Comparator.comparingLong(e -> e.getValue() instanceof Map<?, ?> m ? number(m.get("outputTokens"))
                        : 0))
                .map(e -> String.valueOf(e.getKey()));
    }

    private static Optional<TokenUsage> tokens(Object usage) {
        return usage instanceof Map<?, ?> u ? Optional.of(new TokenUsage(number(u.get("input_tokens")),
                number(u.get("output_tokens")), number(u.get("cache_read_input_tokens")),
                number(u.get("cache_creation_input_tokens")))) : Optional.empty();
    }

    private static Optional<String> text(Object value) {
        return value instanceof String s && !s.isBlank() ? Optional.of(s) : Optional.empty();
    }

    private static long number(Object value) {
        return value instanceof Number n ? n.longValue() : 0;
    }
}
