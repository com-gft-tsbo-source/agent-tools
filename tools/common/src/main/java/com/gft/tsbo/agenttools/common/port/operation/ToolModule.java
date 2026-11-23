package com.gft.tsbo.agenttools.common.port.operation;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * What a Tool contributes to the generic dispatcher: one handler per contract operation. Each Tool
 * registers its implementation in {@code META-INF/services/com.gft.tsbo.agenttools.common.port.operation.ToolModule};
 * the class is the Tool's composition root, wiring its use cases to their adapters.
 */
public interface ToolModule {

    /** The Tool name; equals {@code info.x-tool} and the Maven artifactId. */
    String name();

    /** One handler per operationId of the contract, no more and no fewer. */
    Map<String, OperationHandler> handlers();

    /**
     * The values of the parameters marked {@code x-cli-values: <name>}, one line each, shown by {@code --help}.
     * The context is the help invocation's, so a Tool can add the values of the Workspace when one is found.
     * Empty when the Tool knows none.
     */
    default List<String> values(String name, InvocationContext context) {
        return List.of();
    }

    /** Built-in configuration defaults, keyed by section (the Tool name and/or {@code common}). */
    default Map<String, Object> configDefaults() {
        return Map.of();
    }

    /** The Tool's {@code openapi.yaml}, read from the jar (or classes directory) holding this class. */
    default String contract() {
        try (InputStream in = contractLocation().openStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the contract of Tool '" + name() + "'", e);
        }
    }

    /** Where {@link #contract()} reads from; shown in contract error messages. */
    default URL contractLocation() {
        try {
            var location = getClass().getProtectionDomain().getCodeSource().getLocation();
            var path = Path.of(location.toURI());
            if (Files.isDirectory(path)) {
                return path.resolve("openapi.yaml").toUri().toURL();
            }
            return URI.create("jar:" + location.toURI() + "!/openapi.yaml").toURL();
        } catch (URISyntaxException | IOException e) {
            throw new IllegalStateException("Cannot locate the contract of Tool '" + name() + "'", e);
        }
    }

    /**
     * The style classes the Tool's graphs draw beyond {@code GraphStyles.SHARED}, with their built-in styles; every
     * graph of every Tool styles from the union over all installed Tools. Empty when the Tool draws no graph.
     */
    default Map<String, String> graphClasses() {
        return Map.of();
    }

    /** The jar version from the manifest, or {@code dev} when running from classes. */
    default String version() {
        var version = getClass().getPackage().getImplementationVersion();
        return version != null ? version : "dev";
    }
}
