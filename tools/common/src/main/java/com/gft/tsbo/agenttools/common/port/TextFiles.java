package com.gft.tsbo.agenttools.common.port;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** UTF-8 text files and directories. */
public interface TextFiles {

    boolean isDirectory(Path path);

    /** The file's text, or empty when it does not exist. */
    Optional<String> read(Path path);

    /** The regular files directly in {@code dir}, sorted by name; empty when it does not exist. */
    List<Path> list(Path dir);

    /** Writes the file atomically (temporary file, then move), creating parent directories. */
    void write(Path path, String text);
}
