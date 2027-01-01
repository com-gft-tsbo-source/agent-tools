package com.gft.tsbo.agenttools.common.adapter.system;

import com.gft.tsbo.agenttools.common.port.TextFiles;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.FileVisitor;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Predicate;
import java.util.regex.Pattern;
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

    /**
     * What keeps a glob's segment from being the literal name of a directory: the glob syntax, and the colon, which
     * is no part of a name on Windows.
     */
    private static final Pattern NOT_LITERAL = Pattern.compile("[*?\\[\\]{}\\\\:]");

    /** What a search asks the system; a test plays the answers of Windows. */
    interface Disk {

        /** Walks as {@link Files#walkFileTree(Path, Set, int, FileVisitor)} does, following no links. */
        void walk(Path start, int depth, FileVisitor<Path> visitor) throws IOException;

        /** The attributes of the file, or of the one a link leads to. */
        BasicFileAttributes attributes(Path path) throws IOException;

        /** Waits before the next look at a refused path. */
        void pause(long millis) throws InterruptedException;
    }

    /** The system itself. */
    private static final Disk SYSTEM = new Disk() {

        @Override
        public void walk(Path start, int depth, FileVisitor<Path> visitor) throws IOException {
            Files.walkFileTree(start, EnumSet.noneOf(FileVisitOption.class), depth, visitor);
        }

        @Override
        public BasicFileAttributes attributes(Path path) throws IOException {
            return Files.readAttributes(path, BasicFileAttributes.class);
        }

        @Override
        public void pause(long millis) throws InterruptedException {
            Thread.sleep(millis);
        }
    };

    /** How often a search looks at a refused path, about 4.5 s in all. */
    private static final int LOOKS = 50;

    private final Mover mover;
    private final Disk disk;

    public NioTextFiles() {
        this(ATOMIC);
    }

    public NioTextFiles(Mover mover) {
        this(mover, SYSTEM);
    }

    NioTextFiles(Mover mover, Disk disk) {
        this.mover = mover;
        this.disk = disk;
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

    /**
     * On Windows a file or directory whose delete is still pending refuses access until it is gone. A search
     * therefore looks at a refused path again, up to {@link #LOOKS} times: a build that deletes and recreates the
     * same directories may refuse several looks in a row. What stays refused exists and cannot be read; it fails
     * the search and is never left out silently.
     */
    @Override
    public List<Path> glob(Path root, String glob) {
        var matcher = FileSystems.getDefault().getPathMatcher("glob:" + glob);
        // A leading **/ also matches no directory at all, as in most glob dialects.
        var topLevel = glob.startsWith("**/")
                ? FileSystems.getDefault().getPathMatcher("glob:" + glob.substring(3)) : matcher;
        try {
            if (!is(root, BasicFileAttributes::isDirectory)) {
                return List.of();
            }
            // Only what can match is searched: below the directory the glob names literally, as deep as it reaches.
            var segments = glob.split("/", -1);
            var start = root;
            int literal = 0;
            while (literal < segments.length && !NOT_LITERAL.matcher(segments[literal]).find()) {
                var segment = segments[literal++];
                if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                    return List.of();
                }
                start = start.resolve(segment);
                if (literal < segments.length
                        && (Files.isSymbolicLink(start) || !is(start, BasicFileAttributes::isDirectory))) {
                    return List.of();
                }
            }
            int depth = glob.contains("**") ? Integer.MAX_VALUE : segments.length - literal;
            var files = new ArrayList<Path>();
            for (var path : walk(start, depth)) {
                var relative = Path.of(root.relativize(path).toString().replace('\\', '/'));
                if (!relative.startsWith(".agent-tools")
                        && (matcher.matches(relative) || topLevel.matches(relative))
                        && is(path, BasicFileAttributes::isRegularFile)) {
                    files.add(path);
                }
            }
            return files.stream().sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot search " + root, e);
        }
    }

    /** Whether the path is there and of the kind, as {@link Files#isRegularFile} tells it, but for a refusal. */
    private boolean is(Path path, Predicate<BasicFileAttributes> kind) throws IOException {
        for (int look = 1; ; look++) {
            try {
                return kind.test(disk.attributes(path));
            } catch (AccessDeniedException e) {
                pause(look, e);
            } catch (IOException e) {
                return false;
            }
        }
    }

    /**
     * All at most {@code depth} levels below {@code root} that is no directory, each once; {@code root} itself when
     * it is a file. The walk goes on past a refused path, and the search
     * waits only when it is through: a directory it still had open would itself keep a delete pending.
     */
    private Set<Path> walk(Path root, int depth) throws IOException {
        var found = new HashSet<Path>();
        var starts = Set.of(root);
        for (int look = 1; ; look++) {
            var walk = new Walk(found);
            for (var start : starts) {
                int below = start.getNameCount() - root.getNameCount();
                disk.walk(start, depth == Integer.MAX_VALUE ? depth : depth - below, walk);
            }
            if (walk.refused.isEmpty()) {
                return found;
            }
            pause(look, walk.refused.values().iterator().next());
            starts = walk.refused.keySet();
        }
    }

    /** Waits before the next look, or fails with the refusal when there is none left. */
    private void pause(int look, AccessDeniedException refusal) throws AccessDeniedException {
        if (look == LOOKS) {
            throw refusal;
        }
        try {
            disk.pause(Math.min(10L * look, 100L));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw refusal;
        }
    }

    /**
     * Collects all that is no directory, and what is refused. A file or directory that vanishes meanwhile, such as
     * the ones a build of another Agent deletes, is left out, where {@link Files#walk} would fail.
     */
    private static final class Walk extends SimpleFileVisitor<Path> {

        private final Set<Path> found;
        private final Map<Path, AccessDeniedException> refused = new LinkedHashMap<>();

        Walk(Set<Path> found) {
            this.found = found;
        }

        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
            // A directory at the greatest depth arrives here too, unopened.
            if (!attributes.isDirectory()) {
                found.add(file);
            }
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFileFailed(Path file, IOException e) throws IOException {
            return goOnWhenGoneOrRefused(file, e);
        }

        /** An error while the directory is listed arrives here, after the entries listed before it. */
        @Override
        public FileVisitResult postVisitDirectory(Path dir, IOException e) throws IOException {
            return e == null ? FileVisitResult.CONTINUE : goOnWhenGoneOrRefused(dir, e);
        }

        private FileVisitResult goOnWhenGoneOrRefused(Path path, IOException e) throws IOException {
            if (e instanceof AccessDeniedException refusal) {
                refused.put(path, refusal);
            } else if (!(e instanceof NoSuchFileException)) {
                throw e;
            }
            return FileVisitResult.CONTINUE;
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
