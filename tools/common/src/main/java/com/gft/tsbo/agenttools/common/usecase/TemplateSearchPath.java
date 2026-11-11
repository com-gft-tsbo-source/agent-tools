package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds Prompt Templates (Template tool syntax and features): an ordered list of directories from the Workspace
 * config ({@code template.search-path}), whose entries may hold Task-field placeholders such as {@code {group}}
 * and {@code {role}}; first match wins. {@code builtin:} is {@code <installation>/prompts/}; other entries are
 * relative to the Workspace root. {@code path:<file>} names a file directly. A template {@code name} is the file
 * {@code <dir>/<name>.md}; partials ({@code _partials/…}) are found the same way.
 */
public final class TemplateSearchPath {

    public static final List<String> DEFAULT = List.of("prompts/{role}/", "prompts/", "builtin:");
    public static final String BUILTIN = "builtin:";
    public static final String DIRECT = "path:";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z-]+)}");

    /** One location tried: the entry as configured, the file it led to, or why it was skipped. */
    public record Attempt(String entry, String file, boolean found, String skipped) {
    }

    public record Lookup(String name, List<Attempt> tried, Optional<Path> found) {
    }

    private final TextFiles files;
    private final Path base;
    private final Optional<Path> installation;
    private final List<String> entries;

    /**
     * @param base   the Workspace root, or the working directory without a Workspace
     * @param extra  searched first, e.g. {@code --template-path}
     */
    public TemplateSearchPath(TextFiles files, Path base, Optional<Path> installation, List<String> entries,
            List<String> extra) {
        this.files = files;
        this.base = base;
        this.installation = installation;
        var all = new ArrayList<>(extra);
        all.addAll(entries);
        this.entries = List.copyOf(all);
    }

    /** The configured entries, or {@link #DEFAULT}. */
    public static List<String> configured(Config config) {
        return config.get("template", "search-path").filter(List.class::isInstance)
                .map(v -> ((List<?>) v).stream().map(String::valueOf).toList()).orElse(DEFAULT);
    }

    public List<String> entries() {
        return entries;
    }

    /** @param fields values for the placeholders, e.g. {@code group → default, role → analyst} */
    public Lookup find(String name, Map<String, String> fields) {
        var tried = new ArrayList<Attempt>();
        if (name.startsWith(DIRECT)) {
            var file = base.resolve(name.substring(DIRECT.length())).normalize();
            boolean found = files.read(file).isPresent();
            tried.add(new Attempt(name, file.toString(), found, null));
            return new Lookup(name, tried, found ? Optional.of(file) : Optional.empty());
        }
        if (name.startsWith("/") || name.startsWith("\\") || name.contains(":")
                || List.of(name.split("[/\\\\]")).contains("..")) {
            tried.add(new Attempt(name, null, false, "a template name stays inside the search path; use path:"));
            return new Lookup(name, tried, Optional.empty());
        }
        String fileName = name.endsWith(".md") ? name : name + ".md";
        for (var entry : entries) {
            var expanded = expand(entry, fields);
            if (expanded.isEmpty()) {
                tried.add(new Attempt(entry, null, false, "a placeholder has no value"));
                continue;
            }
            Path dir;
            if (expanded.get().startsWith(BUILTIN)) {
                if (installation.isEmpty()) {
                    tried.add(new Attempt(entry, null, false, "the installation is unknown"));
                    continue;
                }
                dir = installation.get().resolve("prompts").resolve(expanded.get().substring(BUILTIN.length()));
            } else {
                dir = base.resolve(expanded.get());
            }
            var file = dir.resolve(fileName).normalize();
            boolean found = files.read(file).isPresent();
            tried.add(new Attempt(entry, file.toString(), found, null));
            if (found) {
                return new Lookup(name, tried, Optional.of(file));
            }
        }
        return new Lookup(name, tried, Optional.empty());
    }

    private static Optional<String> expand(String entry, Map<String, String> fields) {
        Matcher m = PLACEHOLDER.matcher(entry);
        var sb = new StringBuilder();
        while (m.find()) {
            String value = fields.get(m.group(1));
            if (value == null || value.isEmpty()) {
                return Optional.empty();
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        m.appendTail(sb);
        return Optional.of(sb.toString());
    }
}
