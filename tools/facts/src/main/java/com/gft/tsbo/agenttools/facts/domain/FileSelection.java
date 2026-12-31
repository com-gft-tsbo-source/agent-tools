package com.gft.tsbo.agenttools.facts.domain;

import com.gft.tsbo.agenttools.common.domain.filter.Glob;
import java.util.List;
import java.util.Map;

/**
 * The files a rule of an Extractor is for.
 *
 * @param languages one of them is the file's; empty for any
 * @param globs     one of them matches its path relative to the Workspace root; empty for any
 */
public record FileSelection(List<String> languages, List<Glob> globs) {

    public FileSelection {
        languages = List.copyOf(languages);
        globs = List.copyOf(globs);
    }

    /** @throws IllegalArgumentException when it selects by nothing */
    static FileSelection of(Map<?, ?> tree) {
        var languages = texts(tree.get("language"));
        var globs = texts(tree.get("glob"));
        if (languages.isEmpty() && globs.isEmpty()) {
            throw new IllegalArgumentException("files needs a language or a glob.");
        }
        return new FileSelection(languages, globs.stream().map(Glob::of).toList());
    }

    /** @param language of the file, {@code null} when unknown */
    public boolean selects(String path, String language) {
        return (languages.isEmpty() || language != null && languages.contains(language))
                && (globs.isEmpty() || globs.stream().anyMatch(g -> g.matches(path)));
    }

    private static List<String> texts(Object raw) {
        return raw instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
    }
}
