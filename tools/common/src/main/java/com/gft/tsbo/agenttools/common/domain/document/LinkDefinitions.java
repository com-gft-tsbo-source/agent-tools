package com.gft.tsbo.agenttools.common.domain.document;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The Markdown link definitions Tools keep at the end of a Document body, one per named {@code refs} or
 * {@code evidence} entry, so the body can cite them as {@code [text][name]}. The block starts with
 * {@link #MARKER} and is never hand-edited: every Tool write regenerates it.
 */
public final class LinkDefinitions {

    public static final String MARKER = "<!-- Link definitions generated from refs and evidence; do not edit. -->";

    /** {@code [name]: <target> "title"}. */
    public record Link(String name, String target, String title) {
    }

    private static final Pattern FULL_REFERENCE = Pattern.compile("\\[(?:[^\\]\\\\]|\\\\.)*\\]\\[([^\\]]+)\\]");
    private static final Pattern COLLAPSED_REFERENCE = Pattern.compile("\\[([^\\]\\[]+)\\]\\[\\]");
    private static final Pattern INLINE_CODE = Pattern.compile("`+[^`]*`+");

    private LinkDefinitions() {
    }

    /** The body without a generated block. */
    public static String strip(String body) {
        int at = body.indexOf(MARKER);
        if (at < 0) {
            return body;
        }
        return body.substring(0, at).stripTrailing() + "\n";
    }

    /** Replaces the generated block with one for {@code links}; no block when there are none. */
    public static String apply(String body, List<Link> links) {
        String text = strip(body);
        if (links.isEmpty()) {
            return text;
        }
        var sb = new StringBuilder(text.stripTrailing()).append("\n\n").append(MARKER).append('\n');
        for (var link : links) {
            sb.append('[').append(link.name()).append("]: <").append(link.target()).append('>');
            if (link.title() != null) {
                sb.append(" \"").append(link.title().replace("\"", "\\\"")).append('"');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Names the body cites as {@code [text][name]} or {@code [name][]}, outside code. */
    public static Set<String> usedNames(String body) {
        var names = new LinkedHashSet<String>();
        boolean fenced = false;
        for (var line : strip(body).split("\n", -1)) {
            String trimmed = line.stripLeading();
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                fenced = !fenced;
                continue;
            }
            if (fenced) {
                continue;
            }
            String text = INLINE_CODE.matcher(line).replaceAll("");
            var full = FULL_REFERENCE.matcher(text);
            while (full.find()) {
                names.add(full.group(1).strip());
            }
            var collapsed = COLLAPSED_REFERENCE.matcher(text);
            while (collapsed.find()) {
                names.add(collapsed.group(1).strip());
            }
        }
        return names;
    }
}
