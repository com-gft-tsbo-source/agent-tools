package com.gft.tsbo.agenttools.common.adapter.json;

import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.port.YamlCodec;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

/**
 * Parses the contracts of the Tools from their JSON copies in {@code <installation>/contracts/}, which a JVM that has
 * just started reads much faster than YAML. The {@code openapi.yaml} stays the only source: a copy is named by the
 * hash of the text it was made from, so one of another text is never found. Without a readable copy the text itself
 * is parsed.
 */
public final class ContractCopies implements YamlCodec {

    /** The directory of the copies in an installation. */
    public static final String DIRECTORY = "contracts";

    private final YamlCodec yaml;
    private final JsonCodec json;
    private final TextFiles files;
    private final Path directory;

    public ContractCopies(YamlCodec yaml, JsonCodec json, TextFiles files, Path directory) {
        this.yaml = yaml;
        this.json = json;
        this.files = files;
        this.directory = directory;
    }

    @Override
    public Object parse(String text) {
        return copy(text).orElseGet(() -> yaml.parse(text));
    }

    @Override
    public String write(Object tree) {
        return yaml.write(tree);
    }

    /**
     * Writes the copy of {@code text}.
     *
     * @throws IllegalArgumentException when the text is not valid YAML
     * @throws IllegalStateException when JSON cannot hold what the text says
     */
    public void save(String text) {
        var tree = yaml.parse(text);
        files.write(file(text), json.write(tree));
        if (!copy(text).filter(tree::equals).isPresent()) {
            throw new IllegalStateException("The JSON copy " + file(text) + " differs from the contract it was made from.");
        }
    }

    private Optional<Object> copy(String text) {
        try {
            return files.read(file(text)).map(json::parse).filter(Map.class::isInstance);
        } catch (IllegalArgumentException | UncheckedIOException unreadable) {
            return Optional.empty();
        }
    }

    private Path file(String text) {
        try {
            var hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return directory.resolve(HexFormat.of().formatHex(hash) + ".json");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
