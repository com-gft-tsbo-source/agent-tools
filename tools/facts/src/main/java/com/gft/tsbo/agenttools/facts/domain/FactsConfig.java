package com.gft.tsbo.agenttools.facts.domain;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The section {@code facts} of the configuration (Scans and build units items 1 and 2).
 *
 * @param roots     the scan roots, as configured
 * @param exclude   globs of what a Scan leaves out
 * @param languages extensions ({@code .pc}) and file names beyond the built-in ones, with their language
 * @param manifests file-name globs beyond the built-in ones, with their build system
 */
public record FactsConfig(List<String> roots, List<String> exclude, Map<String, String> languages,
                          Map<String, String> manifests) {

    public static final String SECTION = "facts";
    public static final String DISABLED = "disabled-extractors";
    private static final List<String> ROOTS = List.of("legacy");
    private static final List<String> EXCLUDE = List.of("**/node_modules/**", "**/target/**");

    /**
     * {@code disabled-extractors}, the names of shipped Extractors that do not run (Detailing the Extractors for source
     * languages item 4). Apart from the others: every command needs the Extractors, only {@code scan} the rest.
     *
     * @throws ToolException usage (exit 2) for a wrong value
     */
    public static List<String> disabledExtractors(Config config) {
        return texts(config, DISABLED, List.of());
    }

    /** @throws ToolException usage (exit 2) naming the key of a wrong value */
    public static FactsConfig of(Config config) {
        var roots = texts(config, "roots", ROOTS);
        if (roots.isEmpty()) {
            throw ToolException.usage("Configuration " + SECTION + ".roots names no directory.");
        }
        var manifests = mapping(config, "manifests");
        manifests.keySet().stream().filter(glob -> glob.contains("/")).findFirst().ifPresent(glob -> {
            throw ToolException.usage("Configuration " + SECTION + ".manifests '" + glob
                    + "' must be a file name or a glob over file names, without '/'.");
        });
        return new FactsConfig(roots, texts(config, "exclude", EXCLUDE), mapping(config, "languages"), manifests);
    }

    private static List<String> texts(Config config, String key, List<String> otherwise) {
        Object value = config.get(SECTION, key).orElse(otherwise);
        if (!(value instanceof List<?> list) || list.stream().anyMatch(v -> !(v instanceof String s) || s.isBlank())) {
            throw wrong(key, value, "must be a list of texts");
        }
        return list.stream().map(String::valueOf).toList();
    }

    private static Map<String, String> mapping(Config config, String key) {
        Object value = config.get(SECTION, key).orElse(Map.of());
        if (!(value instanceof Map<?, ?> map)) {
            throw wrong(key, value, "must be a mapping");
        }
        var out = new LinkedHashMap<String, String>();
        map.forEach((name, text) -> {
            if (!(text instanceof String s) || s.isBlank()) {
                throw wrong(key + "." + name, text, "must be a text");
            }
            out.put(String.valueOf(name), s);
        });
        return out;
    }

    private static ToolException wrong(String key, Object value, String rule) {
        return ToolException.usage("Configuration " + SECTION + "." + key + " '" + value + "' " + rule + ".");
    }
}
