package com.gft.tsbo.agenttools.common.port;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** UTF-8 text files and directories, and the bytes of files in any encoding. */
public interface TextFiles {

    boolean isDirectory(Path path);

    /** The file's text, or empty when it does not exist. */
    Optional<String> read(Path path);

    /** The file's bytes, for a file that may not be UTF-8; empty when it does not exist. */
    Optional<byte[]> bytes(Path path);

    /** The regular files directly in {@code dir}, sorted by name; empty when it does not exist. */
    List<Path> list(Path dir);

    /** Writes the file atomically (temporary file, then move), creating parent directories. */
    void write(Path path, String text);

    /**
     * Regular files under {@code root} whose path relative to it (with {@code /}) matches the glob
     * ({@code **}, {@code *}, {@code ?}, {@code {a,b}}), sorted; {@code .agent-tools/} is never searched.
     * What somebody deletes during the search is left out; what lastingly refuses access fails it.
     */
    List<Path> glob(Path root, String glob);

    /** Whether a path relative to the root matches the glob as {@link #glob} reads it. */
    static Predicate<Path> matcher(String glob) {
        var matcher = FileSystems.getDefault().getPathMatcher("glob:" + glob);
        // A leading **/ also matches no directory at all, as in most glob dialects.
        var topLevel = glob.startsWith("**/")
                ? FileSystems.getDefault().getPathMatcher("glob:" + glob.substring(3)) : matcher;
        return path -> !path.startsWith(".agent-tools") && (matcher.matches(path) || topLevel.matches(path));
    }

    /** Deletes the file; nothing happens when it does not exist. */
    void delete(Path path);

    /** The last modification time, or empty when the file does not exist. */
    Optional<Instant> modified(Path path);

    /** Size and modification time, which tell a cache whether to read the file again; empty when it does not exist. */
    Optional<Stamp> stamp(Path path);

    /**
     * Takes an exclusive lock on {@code path}, creating the file and its parent directories, and waits while another
     * process or thread holds it. The thread holding it may take it again; it is free once every taking is closed.
     */
    Lock lock(Path path);

    record Stamp(long size, Instant modified) {
    }

    /** A lock {@link #lock} took; closing it gives it back. */
    interface Lock extends AutoCloseable {

        @Override
        void close();
    }
}
