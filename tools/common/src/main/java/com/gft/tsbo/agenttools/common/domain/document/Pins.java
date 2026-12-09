package com.gft.tsbo.agenttools.common.domain.document;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pins (Pinning what a ref was read at; Detailing pins in common): a ref may carry the revision of its target that
 * its writer read, {@code {id, rel, handle, revision}}. A target with a content revision (a Document with a
 * lifecycle) has moved once its content revision is above the pin; any other target (a Task) once its revision is.
 * The statuses are those of the Document lifecycle ({@code lifecycle-status} in {@code defs.schema.json}).
 */
public final class Pins {

    /** The ref field holding the pin. */
    public static final String FIELD = "revision";

    /**
     * The ref field holding the Pins of other Pin Contexts, {@code pins.<context>.revision} (Reference-native
     * Preflight Pins); the store checks their range only.
     */
    public static final String CONTEXTS = "pins";

    /** The Document field holding the revision of the last content write. */
    public static final String CONTENT_REVISION = "content-revision";

    /** The rel whose refs to a target without a content revision carry a pin. */
    public static final String REVIEWS = "reviews";

    /** The statuses of the Document lifecycle: a Document in one has a content revision. */
    public static final Set<String> LIFECYCLE = Set.of("draft", "review", "approved", "superseded");

    /** The status a Document target has when a new ref to it is stamped. */
    public static final String DRAFT = "draft";

    /** The statuses of a writer whose stale pins {@code lint} warns about, unless the store's policy names others. */
    public static final Set<String> OPEN = Set.of("draft", "review");

    private static final Pattern WITH_PIN = Pattern.compile("(.+)@(\\d+)");

    private Pins() {
    }

    /** A stale pin as a write reports it: {@code ref} is {@code <rel>=<Handle>}. */
    public record Stale(String ref, long pinned, long current) {

        public Map<String, Object> toTree() {
            var tree = new LinkedHashMap<String, Object>();
            tree.put("ref", ref);
            tree.put("pinned", pinned);
            tree.put("current", current);
            return tree;
        }
    }

    /** Whether a Document with this frontmatter has a content revision: its status is one of the lifecycle's. */
    public static boolean hasContentRevision(Map<String, Object> frontmatter) {
        return LIFECYCLE.contains(String.valueOf(frontmatter.get("status")));
    }

    /**
     * The ref with a pin given as {@code id: <Handle>@<n>} moved into {@code revision}; any other ref as it is.
     */
    public static Map<String, Object> split(Map<?, ?> ref) {
        var copy = new LinkedHashMap<String, Object>();
        ref.forEach((k, v) -> copy.put(String.valueOf(k), v));
        if (ref.get("id") instanceof String id) {
            var matcher = WITH_PIN.matcher(id);
            if (matcher.matches()) {
                copy.put("id", matcher.group(1));
                copy.put(FIELD, Long.parseLong(matcher.group(2)));
            }
        }
        return copy;
    }

    /** The ref's pin, empty when it carries none or one that is no integer (the schema names that). */
    public static Optional<Long> pinOf(Map<?, ?> ref) {
        return ref.get(FIELD) instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())
                ? Optional.of(n.longValue()) : Optional.empty();
    }

    /**
     * Whether the store stamps a new ref to the target: a {@code reviews} ref to a target without a content
     * revision, or any ref to a Document that is a draft.
     *
     * @param contentRevision the target's, {@code null} when it has none
     */
    public static boolean stamps(String rel, String status, Long contentRevision) {
        return contentRevision == null ? REVIEWS.equals(rel) : DRAFT.equals(status);
    }

    /**
     * Why a pin on a found target is invalid, or empty when it is valid: a target without a content revision takes
     * a pin only on a {@code reviews} ref, and a pin lies between 1 and the target's revision.
     *
     * @param label           the ref as messages name it, {@code <rel>=<id>@<pin>}
     * @param contentRevision the target's, {@code null} when it has none
     */
    public static Optional<String> invalid(String label, String rel, long pinned, long revision,
            Long contentRevision) {
        if (contentRevision == null && !REVIEWS.equals(rel)) {
            return Optional.of("refs pins " + label + ", but only a reviews ref pins a target without a content "
                    + "revision; drop the pin.");
        }
        return outOfRange(label, pinned, revision);
    }

    /** Why a pin outside 1 to the target's revision is invalid, or empty when it lies within. */
    public static Optional<String> outOfRange(String label, long pinned, long revision) {
        if (pinned < 1) {
            return Optional.of("refs pins " + label + ", but revisions start at 1.");
        }
        if (pinned > revision) {
            return Optional.of("refs pins " + label + ", above the target's revision " + revision + ".");
        }
        return Optional.empty();
    }

    /** The revision a pin is compared with: the content revision, or the revision for a target without one. */
    public static long current(long revision, Long contentRevision) {
        return contentRevision == null ? revision : contentRevision;
    }

    /** {@code <rel>=<id>@<pin>}, how messages name a pinned ref. */
    public static String label(String rel, String id, long pinned) {
        return rel + "=" + id + "@" + pinned;
    }
}
