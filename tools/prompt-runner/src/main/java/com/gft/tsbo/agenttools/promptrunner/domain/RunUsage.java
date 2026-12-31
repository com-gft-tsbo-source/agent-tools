package com.gft.tsbo.agenttools.promptrunner.domain;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * What a Run took, or several together.
 *
 * @param tokens  empty when the AI CLI reported none
 * @param costUsd empty when it is not reported or cannot be told
 */
public record RunUsage(Duration duration, Optional<TokenUsage> tokens, Optional<BigDecimal> costUsd) {

    /** What no Run at all took. */
    public static final RunUsage NONE = new RunUsage(Duration.ZERO, Optional.of(new TokenUsage(0, 0, 0, 0)),
            Optional.of(BigDecimal.ZERO));

    /** Both together, what is not reported counting as 0. */
    public RunUsage plus(RunUsage other) {
        var a = tokens.orElse(NONE.tokens.get());
        var b = other.tokens.orElse(NONE.tokens.get());
        return new RunUsage(duration.plus(other.duration), Optional.of(new TokenUsage(a.input() + b.input(),
                a.output() + b.output(), a.cacheRead() + b.cacheRead(), a.cacheWrite() + b.cacheWrite())),
                Optional.of(costUsd.orElse(BigDecimal.ZERO).add(other.costUsd.orElse(BigDecimal.ZERO))));
    }

    /** {@code {duration-ms, tokens, cost-usd}}, the last two only when known. */
    public Map<String, Object> toTree() {
        var tree = new LinkedHashMap<String, Object>();
        tree.put("duration-ms", duration.toMillis());
        tokens.ifPresent(t -> {
            var each = new LinkedHashMap<String, Object>();
            each.put("input", t.input());
            each.put("output", t.output());
            each.put("cache-read", t.cacheRead());
            each.put("cache-write", t.cacheWrite());
            tree.put("tokens", each);
        });
        costUsd.ifPresent(usd -> tree.put("cost-usd", usd.doubleValue()));
        return tree;
    }
}
