package com.gft.tsbo.agenttools.common.domain.document;

import com.gft.tsbo.agenttools.common.domain.filter.FieldData;
import com.gft.tsbo.agenttools.common.domain.filter.FilterExpression;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The filters of {@code find} and {@code list} (Document queries, Filter Expressions), all combined with AND. The
 * caller resolves Handles; {@code --grep} scans bodies and is applied by the caller after these.
 *
 * @param types      the allowed types; empty for any
 * @param filter     the Filter Expression
 * @param all        whether Documents with a hidden status match too
 * @param hidden     the statuses left out unless {@code all}; the store's own ({@code superseded} for doc's)
 * @param refTo      Document ID and Handle of the Document matches must reference, or {@code null}
 * @param rel        the rel of those references, or {@code null} for any
 * @param refFrom    the Document IDs and Handles a Document must be among, or {@code null}
 * @param covers     the Evidence filter, or {@code null}
 */
public record DocumentQuery(Set<String> types, FilterExpression filter, boolean all, Set<String> hidden,
                            Set<String> refTo, String rel, Set<String> refFrom, Coverage covers) {

    public DocumentQuery {
        hidden = Set.copyOf(hidden);
    }

    public boolean matches(String id, String handle, FieldData fields) {
        var frontmatter = fields.frontmatter();
        if (!types.isEmpty() && !types.contains(fields.type())) {
            return false;
        }
        if (!all && frontmatter.get("status") instanceof String status && hidden.contains(status)) {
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
        return filter.matches(fields);
    }

    private boolean references(Map<String, Object> frontmatter) {
        if (!(frontmatter.get("refs") instanceof List<?> refs)) {
            return false;
        }
        return refs.stream().anyMatch(raw -> raw instanceof Map<?, ?> ref && refTo.contains(String.valueOf(ref.get("id")))
                && (rel == null || rel.equals(ref.get("rel"))));
    }
}
