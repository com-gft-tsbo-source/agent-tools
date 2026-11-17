package com.gft.tsbo.agenttools.common.domain.contract;

/**
 * An operation parameter.
 *
 * @param cliName the {@code x-cli-name} override, or {@code null}
 * @param rest    {@code x-cli-rest}: an array query parameter taking the positionals after the path parameters
 *                instead of a flag
 * @param values  {@code x-cli-values}: the name under which the Tool supplies the parameter's values for
 *                {@code --help} at runtime ({@code ToolModule.values}), or {@code null}
 */
public record Parameter(String name, Location in, boolean required, String description, Schema schema,
                        String cliName, boolean rest, String values) {

    public Parameter(String name, Location in, boolean required, String description, Schema schema,
                     String cliName, boolean rest) {
        this(name, in, required, description, schema, cliName, rest, null);
    }

    public enum Location {
        PATH, QUERY, HEADER
    }
}
