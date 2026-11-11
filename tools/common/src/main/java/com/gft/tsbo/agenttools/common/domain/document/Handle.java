package com.gft.tsbo.agenttools.common.domain.document;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The short name humans and Agents use for a Document: {@code <PREFIX>-<NNNN>}, e.g. {@code SPEC-0007} or
 * {@code T-0012} (ADR 0001). Unique per Workspace, never changed or reused. At least four digits.
 */
public record Handle(String prefix, int number) implements Comparable<Handle> {

    private static final Pattern PREFIX = Pattern.compile("[A-Z][A-Z0-9]*(-[A-Z][A-Z0-9]*)*");
    private static final Pattern NUMBER = Pattern.compile("[0-9]{4,}");

    public Handle {
        if (!isPrefix(prefix) || number < 0) {
            throw new IllegalArgumentException("not a Handle: " + prefix + "-" + number);
        }
    }

    public static boolean isPrefix(String prefix) {
        return PREFIX.matcher(prefix).matches();
    }

    public static Optional<Handle> parse(String text) {
        int dash = text.lastIndexOf('-');
        if (dash <= 0) {
            return Optional.empty();
        }
        String prefix = text.substring(0, dash);
        String digits = text.substring(dash + 1);
        if (!isPrefix(prefix) || !NUMBER.matcher(digits).matches() || digits.length() > 9) {
            return Optional.empty();
        }
        return Optional.of(new Handle(prefix, Integer.parseInt(digits)));
    }

    @Override
    public String toString() {
        return String.format("%s-%04d", prefix, number);
    }

    @Override
    public int compareTo(Handle other) {
        int byPrefix = prefix.compareTo(other.prefix);
        return byPrefix != 0 ? byPrefix : Integer.compare(number, other.number);
    }
}
