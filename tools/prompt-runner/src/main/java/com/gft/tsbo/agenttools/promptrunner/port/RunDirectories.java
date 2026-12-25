package com.gft.tsbo.agenttools.promptrunner.port;

import java.nio.file.Path;
import java.util.List;

/** The directories of the Runs, {@code runs/RUN-NNNN/}. */
public interface RunDirectories {

    /** The names of the directories in {@code runs}; empty when it does not exist. */
    List<String> names(Path runs);

    /** Creates the directory atomically, its parents before it; {@code false} when it exists already. */
    boolean create(Path directory);

    /** Removes the directory if it is empty; one that holds something stays. */
    void removeEmpty(Path directory);
}
