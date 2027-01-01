package com.gft.tsbo.agenttools.facts.domain;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A text of a rule with placeholders: {@code ${group}}, {@code ${file.path}}, {@code ${file.name}} and, for an Extractor
 * with containers, {@code ${container}} and {@code ${container.}}, the same with a dot behind it or nothing at all.
 * {@code ${name:path}} has slashes for the dots of the value, {@code ${name:dots}} dots for its {@code ::}.
 */
public record FactTemplate(String text) {

    public static final String FILE_PATH = "file.path";
    public static final String FILE_NAME = "file.name";
    public static final String CONTAINER = "container";
    public static final String CONTAINER_DOT = "container.";
    private static final String AS_PATH = ":path";
    private static final String WITH_DOTS = ":dots";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^}]*)}");

    /**
     * @param names the placeholders it may have
     * @throws IllegalArgumentException for any other
     */
    static FactTemplate of(String text, Set<String> names) {
        PLACEHOLDER.matcher(text).results().map(m -> m.group(1)).filter(name -> !names.contains(plain(name)))
                .findFirst().ifPresent(name -> {
                    throw new IllegalArgumentException("'${" + name + "}' names no group of its regex, but may be one of "
                            + names.stream().sorted().toList() + ".");
                });
        return new FactTemplate(text);
    }

    private static String plain(String name) {
        return name.endsWith(AS_PATH) || name.endsWith(WITH_DOTS) ? name.substring(0, name.lastIndexOf(':')) : name;
    }

    /**
     * @param values of the placeholders, {@code null} for a group that did not match
     * @return the text with every run of whitespace as one space; empty when a group did not match
     */
    public Optional<String> fill(Function<String, String> values) {
        var out = new StringBuilder();
        var matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            var name = matcher.group(1);
            var value = values.apply(plain(name));
            if (value == null) {
                return Optional.empty();
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(name.endsWith(AS_PATH) ? value.replace('.', '/')
                    : name.endsWith(WITH_DOTS) ? value.replaceAll("\\s*::\\s*", ".") : value));
        }
        matcher.appendTail(out);
        return Optional.of(out.toString().replaceAll("\\s+", " ").strip());
    }
}
