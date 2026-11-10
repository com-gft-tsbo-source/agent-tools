package com.gft.tsbo.agenttools.common.port;

/**
 * JSON to and from plain trees: {@code Map} (key order kept), {@code List}, {@code String},
 * {@code Long} for integral numbers, {@code Double} otherwise, {@code Boolean}, {@code null}.
 * Writing also accepts records (one member per component), enums (kebab-case name),
 * {@code Optional} and any other object by its {@code toString()}.
 */
public interface JsonCodec {

    /** @throws IllegalArgumentException when the text is not strict JSON */
    Object parse(String text);

    /** One line, no trailing newline. */
    String write(Object tree);

    /** Indented by two spaces, no trailing newline. */
    String writePretty(Object tree);
}
