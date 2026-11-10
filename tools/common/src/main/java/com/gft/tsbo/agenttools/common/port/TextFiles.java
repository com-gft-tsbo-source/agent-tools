package com.gft.tsbo.agenttools.common.port;

import java.nio.file.Path;
import java.util.Optional;

/** UTF-8 text files and directories. */
public interface TextFiles {

    boolean isDirectory(Path path);

    /** The file's text, or empty when it does not exist. */
    Optional<String> read(Path path);
}
