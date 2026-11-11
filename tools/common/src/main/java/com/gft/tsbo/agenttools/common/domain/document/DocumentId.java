package com.gft.tsbo.agenttools.common.domain.document;

import java.util.Optional;

/**
 * The permanent, internal identity of a Document: {@code <PREFIX>-<ULID>}, e.g.
 * {@code SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0NA} (ADR 0001). The prefix is the Document Type's Handle prefix.
 */
public record DocumentId(String prefix, String ulid) {

    public DocumentId {
        if (!Handle.isPrefix(prefix) || !Ulid.isValid(ulid)) {
            throw new IllegalArgumentException("not a Document ID: " + prefix + "-" + ulid);
        }
    }

    public static Optional<DocumentId> parse(String text) {
        int dash = text.lastIndexOf('-');
        if (dash <= 0) {
            return Optional.empty();
        }
        String prefix = text.substring(0, dash);
        String ulid = text.substring(dash + 1);
        if (!Handle.isPrefix(prefix) || !Ulid.isValid(ulid)) {
            return Optional.empty();
        }
        return Optional.of(new DocumentId(prefix, ulid));
    }

    @Override
    public String toString() {
        return prefix + "-" + ulid;
    }
}
