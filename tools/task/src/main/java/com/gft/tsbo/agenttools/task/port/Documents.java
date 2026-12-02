package com.gft.tsbo.agenttools.task.port;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The Workspace's other Documents ({@code docs/}), which {@code at-doc} owns: the Task List reads them, lints the
 * Findings a Run wrote and approves them only through this port.
 */
public interface Documents {

    /**
     * One Document as {@code at-doc find} lists it; absent fields are {@code null}, an absent revision 0.
     *
     * @param reopenTo a Review Report's {@code reopen-to}: where changes requested send the Task
     */
    record Item(String id, String handle, String type, String title, String status, String path,
                List<Map<String, Object>> refs, long revision, String author, String created, String verdict,
                String kind, String reopenTo) {

        public Item {
            refs = refs == null ? List.of() : refs;
        }

        /** Has a reference with {@code rel} to the entry with this Document ID or Handle. */
        public boolean refersTo(String rel, String id, String handle) {
            return refs.stream().anyMatch(r -> rel.equals(r.get("rel"))
                    && (id.equals(r.get("id")) || handle.equals(r.get("id"))));
        }
    }

    /** A Document read in full. */
    record Full(Map<String, Object> frontmatter, String body) {
    }

    /** @param document the Handle (or path) the issue is about */
    record Issue(String severity, String document, String message) {

        public boolean isError() {
            return "error".equals(severity);
        }
    }

    /** The {@code vars} of the approved Transformation Brief with the newest {@code created}; empty without one. */
    Map<String, Object> briefVars();

    /** @param ref a Document ID or Handle */
    Optional<Item> find(String ref);

    /** The Documents with a {@code derives-from} reference to the entry with this Document ID or Handle. */
    List<Item> derivingFrom(String id, String handle);

    /** @throws com.gft.tsbo.agenttools.common.domain.ToolException when there is no such Document */
    Full read(String ref);

    /** The lint issues of these Documents, errors and warnings. */
    List<Issue> lint(List<String> handles);

    /** Approves a draft or a Document in review, at its current revision. */
    void approve(String handle, long revision);
}
