package com.gft.tsbo.agenttools.common.domain;

import java.time.Duration;
import java.util.Optional;
import java.util.regex.Pattern;

/** Durations as Documents and the configuration give them: a number of seconds, or like {@code 30s}, {@code 10m}, {@code 1h}. */
public final class Durations {

    private static final Pattern FORMAT = Pattern.compile("(\\d{1,9})\\s*(s|m|h)?");

    private Durations() {
    }

    /** Empty when the value is no duration. */
    public static Optional<Duration> parse(Object value) {
        var m = FORMAT.matcher(String.valueOf(value).strip());
        if (!m.matches()) {
            return Optional.empty();
        }
        long n = Long.parseLong(m.group(1));
        return Optional.of(switch (m.group(2) == null ? "s" : m.group(2)) {
            case "m" -> Duration.ofMinutes(n);
            case "h" -> Duration.ofHours(n);
            default -> Duration.ofSeconds(n);
        });
    }
}
