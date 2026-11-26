package com.gft.tsbo.agenttools.common.domain.document;

import java.nio.file.Path;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Relative link destinations in a Markdown body, when the body moves to another directory (an imported Document):
 * inline links, images and reference definitions keep pointing at the same file, and a link to a file that moves
 * too follows it. URLs, anchors, absolute paths and code stay as they are.
 */
public final class RelativeLinks {

    private static final Pattern INLINE = Pattern.compile("(\\]\\()([^)\\s]+)((?:\\s+\"[^\"]*\")?\\))");
    private static final Pattern DEFINITION = Pattern.compile("^( {0,3}\\[[^\\]]+\\]:\\s*)(\\S+)(.*)$");
    private static final Pattern FENCE = Pattern.compile("^ {0,3}(```|~~~)");
    private static final Pattern SCHEME = Pattern.compile("^[A-Za-z][A-Za-z0-9+.-]*:");

    private RelativeLinks() {
    }

    /**
     * @param from  the directory the body's links are relative to now
     * @param to    the directory they are relative to afterwards
     * @param moved files that move as well, by their old and new absolute path
     */
    public static String relocate(String body, Path from, Path to, Map<Path, Path> moved) {
        return rewrite(body, destination -> destination(destination, from, to, moved));
    }

    /**
     * Every link destination of inline links, images and reference definitions outside code, as {@code rewriter}
     * returns it; it receives the destination as written, anchor included.
     */
    public static String rewrite(String body, UnaryOperator<String> rewriter) {
        var out = new StringBuilder();
        boolean fenced = false;
        for (var line : body.split("(?<=\n)", -1)) {
            if (FENCE.matcher(line).find()) {
                fenced = !fenced;
                out.append(line);
            } else if (fenced) {
                out.append(line);
            } else {
                var definition = DEFINITION.matcher(line.stripTrailing());
                if (definition.matches()) {
                    out.append(definition.group(1)).append(rewriter.apply(definition.group(2)))
                            .append(definition.group(3)).append(line.substring(line.stripTrailing().length()));
                } else {
                    out.append(inline(line, rewriter));
                }
            }
        }
        return out.toString();
    }

    /** Rewrites inline links outside code spans: every second backtick-delimited segment is code. */
    private static String inline(String line, UnaryOperator<String> rewriter) {
        var segments = line.split("`", -1);
        for (int i = 0; i < segments.length; i += 2) {
            Matcher m = INLINE.matcher(segments[i]);
            var rewritten = new StringBuilder();
            while (m.find()) {
                m.appendReplacement(rewritten, Matcher.quoteReplacement(m.group(1) + rewriter.apply(m.group(2))
                        + m.group(3)));
            }
            m.appendTail(rewritten);
            segments[i] = rewritten.toString();
        }
        return String.join("`", segments);
    }

    private static String destination(String destination, Path from, Path to, Map<Path, Path> moved) {
        if (destination.startsWith("#") || destination.startsWith("/") || destination.startsWith("<")
                || SCHEME.matcher(destination).find()) {
            return destination;
        }
        int cut = indexOfAny(destination, "#?");
        String file = destination.substring(0, cut);
        String rest = destination.substring(cut);
        if (file.isEmpty()) {
            return destination;
        }
        var target = from.resolve(file).normalize();
        target = moved.getOrDefault(target, target);
        return to.relativize(target).toString().replace('\\', '/') + rest;
    }

    private static int indexOfAny(String text, String characters) {
        for (int i = 0; i < text.length(); i++) {
            if (characters.indexOf(text.charAt(i)) >= 0) {
                return i;
            }
        }
        return text.length();
    }
}
