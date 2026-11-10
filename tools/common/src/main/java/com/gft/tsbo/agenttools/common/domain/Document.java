package com.gft.tsbo.agenttools.common.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A Markdown file with YAML frontmatter. The frontmatter keeps its key order.
 *
 * @param frontmatter the parsed frontmatter; empty when the file has none
 * @param body        the Markdown after the closing {@code ---}
 */
public record Document(Map<String, Object> frontmatter, String body) {

    public Document {
        frontmatter = Collections.unmodifiableMap(new LinkedHashMap<>(frontmatter));
        Objects.requireNonNull(body);
    }
}
