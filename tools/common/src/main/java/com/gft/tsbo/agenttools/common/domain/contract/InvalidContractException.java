package com.gft.tsbo.agenttools.common.domain.contract;

import java.util.List;

/** The contract failed to load or failed the contract checks. Lists every violation found. */
public class InvalidContractException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient List<String> violations;

    public InvalidContractException(String source, List<String> violations) {
        super("Contract " + source + " is invalid:\n  - " + String.join("\n  - ", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> violations() {
        return violations;
    }
}
