package com.gft.tsbo.agenttools.common.domain.contract;

/**
 * An operation parameter.
 *
 * @param cliName the {@code x-cli-name} override, or {@code null}
 * @param rest    {@code x-cli-rest}: an array query parameter taking the positionals after the path parameters
 *                instead of a flag
 */
public record Parameter(String name, Location in, boolean required, String description, Schema schema,
                        String cliName, boolean rest) {

    public enum Location {
        PATH, QUERY, HEADER
    }
}
