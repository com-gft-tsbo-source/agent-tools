package com.gft.tsbo.agenttools.doc.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A reference given as text, {@code <rel>=<Handle or Document ID>[:<name>]} (e.g. {@code reviews=T-0013}), as
 * {@code create --ref} takes it.
 *
 * @param name {@code null} when not given
 */
public record RefArgument(String rel, String id, String name) {

    /** @throws IllegalArgumentException when the rel or the target is missing, or a name is announced but empty */
    public static RefArgument parse(String text) {
        int eq = text.indexOf('=');
        if (eq < 0) {
            throw new IllegalArgumentException("'" + text + "' is no <rel>=<Handle>[:<name>].");
        }
        String rel = text.substring(0, eq).strip();
        String target = text.substring(eq + 1).strip();
        String name = null;
        int colon = target.indexOf(':');
        if (colon >= 0) {
            name = target.substring(colon + 1).strip();
            target = target.substring(0, colon).strip();
        }
        if (rel.isEmpty() || target.isEmpty() || (name != null && name.isEmpty())) {
            throw new IllegalArgumentException("'" + text + "' is no <rel>=<Handle>[:<name>].");
        }
        return new RefArgument(rel, target, name);
    }

    /** The {@code refs} entry: {@code {id, rel, name?}}. */
    public Map<String, Object> toRef() {
        var ref = new LinkedHashMap<String, Object>();
        ref.put("id", id);
        ref.put("rel", rel);
        if (name != null) {
            ref.put("name", name);
        }
        return ref;
    }
}
