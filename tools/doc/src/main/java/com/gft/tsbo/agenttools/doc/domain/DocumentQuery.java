package com.gft.tsbo.agenttools.doc.domain;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The frontmatter filters of {@code find} and {@code list} (Document queries), all combined with AND. The caller
 * resolves Handles; {@code --grep} scans bodies and is applied by the caller after these.
 *
 * @param types      the allowed types; empty for any
 * @param statuses   the allowed statuses; empty for all but {@code superseded}
 * @param refTo      Document ID and Handle of the Document matches must reference, or {@code null}
 * @param rel        the rel of those references, or {@code null} for any
 * @param refFrom    the Document IDs and Handles a Document must be among, or {@code null}
 * @param covers     the Evidence filter, or {@code null}
 */
public record DocumentQuery(Set<String> types, Set<String> statuses, List<Condition> where, Set<String> refTo,
                            String rel, Set<String> refFrom, Coverage covers) {

    public static final String SUPERSEDED = "superseded";

    public boolean matches(String id, String handle, String type, Map<String, Object> frontmatter) {
        if (!types.isEmpty() && !types.contains(type)) {
            return false;
        }
        var status = String.valueOf(frontmatter.get("status"));
        if (statuses.isEmpty() ? SUPERSEDED.equals(status) : !statuses.contains(status)) {
            return false;
        }
        if (refFrom != null && !refFrom.contains(id) && !refFrom.contains(handle)) {
            return false;
        }
        if (refTo != null && !references(frontmatter)) {
            return false;
        }
        if (covers != null && !covers.matches(frontmatter)) {
            return false;
        }
        return where.stream().allMatch(c -> c.matches(frontmatter));
    }

    private boolean references(Map<String, Object> frontmatter) {
        if (!(frontmatter.get("refs") instanceof List<?> refs)) {
            return false;
        }
        return refs.stream().anyMatch(raw -> raw instanceof Map<?, ?> ref && refTo.contains(String.valueOf(ref.get("id")))
                && (rel == null || rel.equals(ref.get("rel"))));
    }
}
