package com.gft.tsbo.agenttools.common.adapter.system;

import com.gft.tsbo.agenttools.common.port.TextFiles;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.time.Instant;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Stream;

/** Text files on the local file system, UTF-8. */
public final class NioTextFiles implements TextFiles {

    /** Replaces a file by another, as {@link Files#move} does; a test makes it fail. */
    @FunctionalInterface
    public interface Mover {
        void move(Path source, Path target) throws IOException;
    }

    /** The system's own atomic move. */
    public static final Mover ATOMIC = (source, target) -> Files.move(source, target,
            StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);

    private final Mover mover;

    public NioTextFiles() {
        this(ATOMIC);
    }

    public NioTextFiles(Mover mover) {
        this.mover = mover;
    }

    @Override
    public boolean isDirectory(Path path) {
        return Files.isDirectory(path);
    }

    @Override
    public Optional<String> read(Path path) {
        try {
            return Optional.of(Files.readString(path, StandardCharsets.UTF_8));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + path, e);
        }
    }

    @Override
    public Optional<byte[]> bytes(Path path) {
        try {
            return Optional.of(Files.readAllBytes(path));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + path, e);
        }
    }

    @Override
    public List<Path> list(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> entries = Files.list(dir)) {
            return entries.filter(Files::isRegularFile).sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot list " + dir, e);
        }
    }

    /**
     * Replaces {@code target} atomically. On Windows a virus scanner or indexer may hold the target for a moment,
     * which refuses the replace as denied access or as a sharing violation; a few short retries ride that out.
     */
    public static void move(Mover mover, Path source, Path target) throws IOException {
        for (int attempt = 1; ; attempt++) {
            try {
                mover.move(source, target);
                return;
            } catch (NoSuchFileException | AtomicMoveNotSupportedException e) {
                throw e;
            } catch (FileSystemException e) {
                if (attempt == 10) {
                    throw e;
                }
                try {
                    Thread.sleep(20L * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    @Override
    public void delete(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot delete " + path, e);
        }
    }

    @Override
    public List<Path> glob(Path root, String glob) {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        var matcher = FileSystems.getDefault().getPathMatcher("glob:" + glob);
        // A leading **/ also matches no directory at all, as in most glob dialects.
        var topLevel = glob.startsWith("**/")
                ? FileSystems.getDefault().getPathMatcher("glob:" + glob.substring(3)) : matcher;
        var found = new ArrayList<Path>();
        try {
            Files.walkFileTree(root, new Walk(found));
            return found.stream().filter(Files::isRegularFile)
                    .filter(p -> !root.relativize(p).startsWith(".agent-tools"))
                    .filter(p -> {
                        var relative = Path.of(root.relativize(p).toString().replace('\\', '/'));
                        return matcher.matches(relative) || topLevel.matches(relative);
                    })
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot search " + root, e);
        }
    }

    /**
     * Collects all that is no directory. A file or directory that vanishes meanwhile, such as the ones a build of
     * another Agent deletes, is left out, where {@link Files#walk} would fail.
     */
    private static final class Walk extends SimpleFileVisitor<Path> {

        private final List<Path> found;

        Walk(List<Path> found) {
            this.found = found;
        }

        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
            found.add(file);
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFileFailed(Path file, IOException e) throws IOException {
            return goOnWhenGone(e);
        }

        @Override
        public FileVisitResult postVisitDirectory(Path dir, IOException e) throws IOException {
            return e == null ? FileVisitResult.CONTINUE : goOnWhenGone(e);
        }

        private static FileVisitResult goOnWhenGone(IOException e) throws IOException {
            if (e instanceof NoSuchFileException) {
                return FileVisitResult.CONTINUE;
            }
            throw e;
        }
    }

    @Override
    public Optional<Instant> modified(Path path) {
        try {
            return Optional.of(Files.getLastModifiedTime(path).toInstant());
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the time of " + path, e);
        }
    }

    @Override
    public Optional<Stamp> stamp(Path path) {
        try {
            var attributes = Files.readAttributes(path, BasicFileAttributes.class);
            return Optional.of(new Stamp(attributes.size(), attributes.lastModifiedTime().toInstant()));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the attributes of " + path, e);
        }
    }

    /** The locks of this JVM by file: each is taken from the system once, its holding thread counted by {@code thread}. */
    private static final Map<Path, Held> HELD = new ConcurrentHashMap<>();

    private static final class Held {
        private final ReentrantLock thread = new ReentrantLock();
        private FileChannel channel;
    }

    @Override
    public Lock lock(Path path) {
        var file = path.toAbsolutePath().normalize();
        var held = HELD.computeIfAbsent(file, f -> new Held());
        held.thread.lock();
        if (held.thread.getHoldCount() == 1) {
            try {
                Files.createDirectories(file.getParent());
                held.channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                held.channel.lock();
            } catch (IOException e) {
                release(held);
                throw new UncheckedIOException("Cannot lock " + path, e);
            }
        }
        return () -> release(held);
    }

    /** Gives one taking back; the last one closes the channel, which frees the system's lock. */
    private static void release(Held held) {
        try {
            if (held.thread.getHoldCount() == 1 && held.channel != null) {
                held.channel.close();
                held.channel = null;
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot unlock a file", e);
        } finally {
            held.thread.unlock();
        }
    }

    @Override
    public void write(Path path, String text) {
        try {
            Path parent = path.toAbsolutePath().getParent();
            Files.createDirectories(parent);
            Path temporary = Files.createTempFile(parent, "." + path.getFileName(), ".tmp");
            try {
                Files.writeString(temporary, text, StandardCharsets.UTF_8);
                move(mover, temporary, path);
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + path, e);
        }
    }
}
