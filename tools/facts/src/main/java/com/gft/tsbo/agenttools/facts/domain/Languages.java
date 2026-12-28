package com.gft.tsbo.agenttools.facts.domain;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** The language of a file by its name alone; nothing is guessed from the content. */
public final class Languages {

    private final Map<String, String> languages = new HashMap<>();

    /**
     * @param builtIn by extension ({@code .java}) or file name ({@code Makefile})
     * @param added   the same, over the built-in ones
     */
    public Languages(Map<String, String> builtIn, Map<String, String> added) {
        languages.putAll(builtIn);
        languages.putAll(added);
    }

    /** By the whole name, else by its longest known extension, each as written before in lower case. */
    public Optional<String> of(String fileName) {
        for (int at = 0; at >= 0; at = fileName.indexOf('.', at + 1)) {
            var end = fileName.substring(at);
            var found = languages.get(end);
            if (found == null && end.startsWith(".")) {
                found = languages.get(end.toLowerCase(Locale.ROOT));
            }
            if (found != null) {
                return Optional.of(found);
            }
        }
        return Optional.empty();
    }
}
