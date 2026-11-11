package com.gft.tsbo.agenttools.common.port;

/**
 * YAML 1.2 to and from plain trees: {@code Map} (key order kept), {@code List}, {@code String},
 * {@code Long}, {@code Double}, {@code Boolean}, {@code null}. JSON text parses too.
 */
public interface YamlCodec {

    /** @throws IllegalArgumentException when the text is not valid YAML */
    Object parse(String text);

    /** Block-style YAML ending in a newline. */
    String write(Object tree);
}
