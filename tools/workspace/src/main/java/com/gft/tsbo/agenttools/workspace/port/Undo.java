package com.gft.tsbo.agenttools.workspace.port;

import java.nio.file.Path;
import java.util.List;

/** Taking back what was created in some directories. */
public interface Undo {

    /** Remembers what the directories hold now; one that does not exist holds nothing. */
    Mark mark(List<Path> directories);

    interface Mark {

        /** Deletes every file and directory created since, and nothing else; returns what could not be deleted. */
        List<Path> undo();
    }
}
