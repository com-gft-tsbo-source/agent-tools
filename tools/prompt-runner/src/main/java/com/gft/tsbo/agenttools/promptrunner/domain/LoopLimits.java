package com.gft.tsbo.agenttools.promptrunner.domain;

import com.gft.tsbo.agenttools.common.domain.Durations;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * What one call of the loop may take (The loop of at-prompt-runner item 5), {@code prompt-runner.loop} of the
 * configuration under the flags of the call; an empty one is off. They are checked only between Runs.
 */
public record LoopLimits(Optional<Long> maxRuns, Optional<Duration> maxDuration, Optional<BigDecimal> maxCostUsd) {

    public static final String MAX_RUNS = "max-runs";
    public static final String MAX_DURATION = "max-duration";
    public static final String MAX_COST_USD = "max-cost-usd";
    public static final List<String> KEYS = List.of(MAX_RUNS, MAX_DURATION, MAX_COST_USD);

    public static final LoopLimits NONE = new LoopLimits(Optional.empty(), Optional.empty(), Optional.empty());

    /** @param value the limit as a sentence shows it */
    public record Reached(String key, String value, StopReason reason) {
    }

    /**
     * @param given the values by key; a missing one or {@code null} is off
     * @param named how an error names a key
     * @throws ToolException usage (exit 2) for a value that is not above 0 or of another form
     */
    public static LoopLimits of(Map<String, ?> given, Function<String, String> named) {
        return new LoopLimits(
                value(given, MAX_RUNS, named, LoopLimits::whole, "must be a whole number above 0"),
                value(given, MAX_DURATION, named, v -> Durations.parse(v).filter(d -> !d.isZero()),
                        "must be a number of seconds, or like 30s, 10m, 1h, above 0"),
                value(given, MAX_COST_USD, named, LoopLimits::decimal, "must be a number above 0"));
    }

    /** These with each one the other gives in place of its own. */
    public LoopLimits with(LoopLimits other) {
        return new LoopLimits(other.maxRuns.or(() -> maxRuns), other.maxDuration.or(() -> maxDuration),
                other.maxCostUsd.or(() -> maxCostUsd));
    }

    /** The limits that are set, by key, each as its flag and the configuration take it. */
    public Map<String, String> values() {
        var values = new LinkedHashMap<String, String>();
        maxRuns.ifPresent(max -> values.put(MAX_RUNS, max.toString()));
        maxDuration.ifPresent(max -> values.put(MAX_DURATION, text(max)));
        maxCostUsd.ifPresent(max -> values.put(MAX_COST_USD, max.stripTrailingZeros().toPlainString()));
        return values;
    }

    /** The first limit reached by what the loop took so far. */
    public Optional<Reached> reached(long runs, Duration took, BigDecimal costUsd) {
        return maxRuns.filter(max -> runs >= max)
                .map(max -> new Reached(MAX_RUNS, max.toString(), StopReason.ITERATION_LIMIT))
                .or(() -> maxDuration.filter(max -> took.compareTo(max) >= 0)
                        .map(max -> new Reached(MAX_DURATION, text(max), StopReason.BUDGET_LIMIT)))
                .or(() -> maxCostUsd.filter(max -> costUsd.compareTo(max) >= 0)
                        .map(max -> new Reached(MAX_COST_USD, max.toString(), StopReason.BUDGET_LIMIT)));
    }

    private static <T> Optional<T> value(Map<String, ?> given, String key, Function<String, String> named,
            Function<Object, Optional<T>> parse, String rule) {
        Object value = given.get(key);
        return value == null ? Optional.empty() : Optional.of(parse.apply(value).orElseThrow(
                () -> ToolException.usage(named.apply(key) + " '" + value + "' " + rule + ".")));
    }

    private static Optional<Long> whole(Object value) {
        try {
            return Optional.of(Long.parseLong(String.valueOf(value).strip())).filter(n -> n > 0);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static Optional<BigDecimal> decimal(Object value) {
        try {
            return Optional.of(new BigDecimal(String.valueOf(value).strip())).filter(n -> n.signum() > 0);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** As the configuration takes it, in the largest unit without a rest. */
    private static String text(Duration duration) {
        long seconds = duration.toSeconds();
        return seconds % 3600 == 0 ? seconds / 3600 + "h" : seconds % 60 == 0 ? seconds / 60 + "m" : seconds + "s";
    }
}
