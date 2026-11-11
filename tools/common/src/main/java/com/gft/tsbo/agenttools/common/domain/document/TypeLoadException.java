package com.gft.tsbo.agenttools.common.domain.document;

import java.util.List;

/** The type schemas conflict; every Document command fails until they are fixed. */
public class TypeLoadException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient List<String> violations;

    public TypeLoadException(List<String> violations) {
        super("The Document Type schemas are inconsistent: " + String.join(" ", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> violations() {
        return violations;
    }
}
