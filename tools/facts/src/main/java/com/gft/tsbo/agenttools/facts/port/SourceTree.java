package com.gft.tsbo.agenttools.facts.port;

import com.gft.tsbo.agenttools.common.domain.document.AnchoredContent;
import java.io.IOException;
import java.util.List;
import java.util.function.Predicate;

/** The directories and files of a Workspace, by path relative to its root ({@code .} for the root itself). */
public interface SourceTree {

    /**
     * What is below a directory, itself included.
     *
     * @param links      the number of symbolic links, none of them followed
     * @param unreadable directories that could not be listed
     */
    record Listing(List<String> directories, List<String> files, int links, List<String> unreadable) {
    }

    /** Why a path cannot be a scan root; {@code null} when it can. */
    String refusal(String root);

    /** Lists {@code root} without what {@code excluded} answers true for, a directory with all below it. */
    Listing list(String root, Predicate<String> excluded);

    /** Reads a file for its hash and size, without keeping it. */
    AnchoredContent content(String file) throws IOException;

    /** The name of a directory, the Workspace root's too. */
    String name(String directory);

    byte[] bytes(String file) throws IOException;
}
