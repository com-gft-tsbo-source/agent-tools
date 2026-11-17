package com.gft.tsbo.agenttools.doc.domain;

import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import com.gft.tsbo.agenttools.common.domain.filter.Glob;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * One {@code --covers <path|glob>[:<lines>]} filter: a Document matches when one of its stored Evidence Anchors is
 * on a matching path and its lines overlap; an anchor without lines covers the whole file. Nothing is hashed.
 *
 * @param lines {@code [from, to]}, or {@code null} for any line
 */
public record Coverage(Glob path, int[] lines) {

    private static final Pattern LINES = Pattern.compile("(.+):(\\d+(?:-\\d+)?)");

    /** Empty when the lines after {@code :} are not a range. */
    public static Optional<Coverage> parse(String text) {
        var m = LINES.matcher(text);
        if (!m.matches()) {
            return Optional.of(new Coverage(Glob.of(text), null));
        }
        return EvidenceAnchor.range(m.group(2)).map(range -> new Coverage(Glob.of(m.group(1)), range));
    }

    public boolean matches(Map<String, Object> frontmatter) {
        if (!(frontmatter.get("evidence") instanceof List<?> anchors)) {
            return false;
        }
        for (var raw : anchors) {
            if (raw instanceof Map<?, ?> anchor && anchor.get("path") instanceof String file && path.matches(file)
                    && overlaps(anchor.get("lines"))) {
                return true;
            }
        }
        return false;
    }

    private boolean overlaps(Object anchorLines) {
        if (lines == null || anchorLines == null) {
            return true;
        }
        return EvidenceAnchor.range(String.valueOf(anchorLines))
                .map(range -> range[0] <= lines[1] && lines[0] <= range[1]).orElse(false);
    }
}
