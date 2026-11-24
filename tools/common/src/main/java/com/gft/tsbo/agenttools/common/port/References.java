package com.gft.tsbo.agenttools.common.port;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Resolves refs across stores, each through the executable owning its type ({@code x-owner}): one Handle namespace
 * per Workspace, every store answering for its own types with the leaf operation {@code resolve} (Detailing
 * references across stores).
 */
@FunctionalInterface
public interface References {

    /** The operationId every owner offers. */
    String RESOLVE = "resolve";

    /**
     * One ref as its owner answers it: found (with {@code id}, {@code handle}, {@code type}, {@code title},
     * {@code status}, {@code revision}, and for a Document with a lifecycle {@code contentRevision}), missing (only
     * {@code ref}), or echoed by a Stub Owner ({@code id} is the ref as given, no revision).
     *
     * @param ref             the Handle or Document ID asked for
     * @param contentRevision the revision of the target's last content write (Detailing pins in common);
     *                        {@code null} for a target without one, e.g. a Task
     */
    record Resolution(String ref, String id, String handle, String type, String title, String status,
                      Long revision, Long contentRevision, boolean stub) {

        /** A found target without a content revision, e.g. a Task. */
        public Resolution(String ref, String id, String handle, String type, String title, String status,
                Long revision) {
            this(ref, id, handle, type, title, status, revision, null, false);
        }

        public static Resolution missing(String ref) {
            return new Resolution(ref, null, null, null, null, null, null, null, false);
        }

        /** A Stub Owner's answer: the ref echoed with its form checked. */
        public static Resolution stub(String ref, String type) {
            return new Resolution(ref, ref, null, type, null, null, null, null, true);
        }

        public boolean isMissing() {
            return id == null;
        }

        /** Resolved by the owner's index: neither missing nor a Stub Owner's echo. */
        public boolean isFound() {
            return id != null && !stub;
        }

        /** The answer as {@code resolve} returns it, without empty keys. */
        public Map<String, Object> toTree() {
            var tree = new LinkedHashMap<String, Object>();
            tree.put("ref", ref);
            if (isMissing()) {
                tree.put("missing", true);
                return tree;
            }
            tree.put("id", id);
            putPresent(tree, "handle", handle);
            putPresent(tree, "type", type);
            putPresent(tree, "title", title);
            putPresent(tree, "status", status);
            putPresent(tree, "revision", revision);
            putPresent(tree, "content-revision", contentRevision);
            if (stub) {
                tree.put("stub", true);
            }
            return tree;
        }

        /** Reads one answer of {@code resolve}; anything without an {@code id} is missing. */
        public static Resolution fromTree(Map<?, ?> tree) {
            String ref = string(tree.get("ref"));
            if (Boolean.TRUE.equals(tree.get("missing")) || string(tree.get("id")) == null) {
                return missing(ref);
            }
            return new Resolution(ref, string(tree.get("id")), string(tree.get("handle")), string(tree.get("type")),
                    string(tree.get("title")), string(tree.get("status")), number(tree.get("revision")),
                    number(tree.get("content-revision")), Boolean.TRUE.equals(tree.get("stub")));
        }

        private static void putPresent(Map<String, Object> tree, String key, Object value) {
            if (value != null) {
                tree.put(key, value);
            }
        }

        private static String string(Object value) {
            return value instanceof String s ? s : null;
        }

        private static Long number(Object value) {
            return value instanceof Number n ? n.longValue() : null;
        }
    }

    /**
     * The answer for each distinct ref, in the order given. A ref whose prefix is no type's, or that is neither a
     * Handle nor a Document ID, is missing.
     */
    Map<String, Resolution> resolve(Collection<String> refs);
}
