package com.gft.tsbo.agenttools.facts.domain;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A text of a rule with placeholders: {@code ${group}}, {@code ${file.path}} and {@code ${file.name}}. */
public record FactTemplate(String text) {

    public static final String FILE_PATH = "file.path";
    public static final String FILE_NAME = "file.name";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^}]*)}");

    /** @throws IllegalArgumentException for a placeholder that is neither a group nor of the file */
    static FactTemplate of(String text, Set<String> groups) {
        PLACEHOLDER.matcher(text).results().map(m -> m.group(1)).filter(name -> !groups.contains(name)
                && !name.equals(FILE_PATH) && !name.equals(FILE_NAME)).findFirst().ifPresent(name -> {
                    throw new IllegalArgumentException("'${" + name + "}' names no group of its regex " + groups
                            + ", nor " + FILE_PATH + " or " + FILE_NAME + ".");
                });
        return new FactTemplate(text);
    }

    /**
     * @param values of the placeholders, {@code null} for a group that did not match
     * @return the text with every run of whitespace as one space; empty when a group did not match
     */
    public Optional<String> fill(Function<String, String> values) {
        var out = new StringBuilder();
        var matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            var value = values.apply(matcher.group(1));
            if (value == null) {
                return Optional.empty();
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return Optional.of(out.toString().replaceAll("\\s+", " ").strip());
    }
}
