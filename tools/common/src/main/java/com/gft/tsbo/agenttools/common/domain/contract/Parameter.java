package com.gft.tsbo.agenttools.common.domain.contract;

/**
 * An operation parameter.
 *
 * @param cliName the {@code x-cli-name} override, or {@code null}
 */
public record Parameter(String name, Location in, boolean required, String description, Schema schema,
                        String cliName) {

    public enum Location {
        PATH, QUERY, HEADER
    }
}
