package com.gft.tsbo.agenttools.common.domain.document;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A reference given as text, {@code <rel>=<Handle or Document ID>[@<revision>][:<name>]} (e.g.
 * {@code reviews=T-0013}, {@code derives-from=SPEC-0003@2:spec}), as {@code create --ref} takes it. The revision
 * pins what the writer read (Pinning what a ref was read at).
 *
 * @param revision {@code null} when not given
 * @param name     {@code null} when not given
 */
public record RefArgument(String rel, String id, Long revision, String name) {

    private static final String FORM = "<rel>=<Handle>[@<revision>][:<name>]";

    /**
     * @throws IllegalArgumentException when the rel or the target is missing, a name is announced but empty, or the
     *                                  revision is no number
     */
    public static RefArgument parse(String text) {
        int eq = text.indexOf('=');
        if (eq < 0) {
            throw new IllegalArgumentException("'" + text + "' is no " + FORM + ".");
        }
        String rel = text.substring(0, eq).strip();
        String target = text.substring(eq + 1).strip();
        String name = null;
        int colon = target.indexOf(':');
        if (colon >= 0) {
            name = target.substring(colon + 1).strip();
            target = target.substring(0, colon).strip();
        }
        Long revision = null;
        int at = target.indexOf('@');
        if (at >= 0) {
            String pin = target.substring(at + 1).strip();
            target = target.substring(0, at).strip();
            if (!pin.matches("\\d+")) {
                throw new IllegalArgumentException("'" + text + "' is no " + FORM + "; the revision is a number.");
            }
            revision = Long.parseLong(pin);
        }
        if (rel.isEmpty() || target.isEmpty() || (name != null && name.isEmpty())) {
            throw new IllegalArgumentException("'" + text + "' is no " + FORM + ".");
        }
        return new RefArgument(rel, target, revision, name);
    }

    /** The {@code refs} entry: {@code {id, rel, name?, revision?}}. */
    public Map<String, Object> toRef() {
        var ref = new LinkedHashMap<String, Object>();
        ref.put("id", id);
        ref.put("rel", rel);
        if (name != null) {
            ref.put("name", name);
        }
        if (revision != null) {
            ref.put("revision", revision);
        }
        return ref;
    }
}
