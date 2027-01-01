package com.gft.tsbo.agenttools.task.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What {@code start} observed of a Task's inputs (An input that changes during its Task's Preflight item 1): the field
 * {@code inputs-at-start}, present only while the Run lasts. {@code refine} adds what it newly selects (Inputs a
 * Preflight adds, creates or loses item 1).
 *
 * @param revisions the revision of each Document and ticket the Preflight Pin covers, by Handle
 * @param matches   the Handles the input globs match
 * @param details   the Handles of the Detail tickets naming the Task
 * @param amending  the status of each open, claimed or resolved ticket that amends what the Task builds on, by Handle
 *                  (Open tickets that amend a Task's inputs items 9 and 10); {@code null} in a record from before
 */
public record ObservedInputs(Map<String, Long> revisions, List<String> matches, List<String> details,
                             Map<String, String> amending) {

    public static final String FIELD = "inputs-at-start";
    private static final String REVISIONS = "revisions";
    private static final String MATCHES = "matches";
    private static final String DETAILS = "details";
    private static final String AMENDING = "amending";

    public ObservedInputs {
        revisions = new LinkedHashMap<>(revisions);
        matches = List.copyOf(matches);
        details = List.copyOf(details);
        amending = amending == null ? null : new LinkedHashMap<>(amending);
    }

    /** The record in a Task's frontmatter; empty when no Run lasts or its {@code start} wrote none. */
    public static Optional<ObservedInputs> of(Map<String, Object> fm) {
        if (!(fm.get(FIELD) instanceof Map<?, ?>)) {
            return Optional.empty();
        }
        var tree = Entry.map(fm.get(FIELD));
        var revisions = new LinkedHashMap<String, Long>();
        Entry.map(tree.get(REVISIONS)).forEach((handle, revision) -> {
            if (revision instanceof Number n) {
                revisions.put(handle, n.longValue());
            }
        });
        Map<String, String> amending = null;
        if (tree.containsKey(AMENDING)) {
            amending = new LinkedHashMap<>();
            for (var e : Entry.map(tree.get(AMENDING)).entrySet()) {
                amending.put(e.getKey(), String.valueOf(e.getValue()));
            }
        }
        return Optional.of(new ObservedInputs(revisions, strings(tree.get(MATCHES)), strings(tree.get(DETAILS)),
                amending));
    }

    public Map<String, Object> toTree() {
        var tree = Entry.ordered(REVISIONS, new LinkedHashMap<String, Object>(revisions), MATCHES, matches, DETAILS,
                details);
        if (amending != null) {
            tree.put(AMENDING, new LinkedHashMap<String, Object>(amending));
        }
        return tree;
    }

    private static List<String> strings(Object raw) {
        var out = new ArrayList<String>();
        if (raw instanceof List<?> list) {
            list.forEach(item -> out.add(String.valueOf(item)));
        }
        return out;
    }
}
