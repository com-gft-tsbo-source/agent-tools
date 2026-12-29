package com.gft.tsbo.agenttools.facts.adapter.system;

import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.AnchoredContent;
import com.gft.tsbo.agenttools.facts.domain.Paths;
import com.gft.tsbo.agenttools.facts.port.SourceTree;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.function.Predicate;

/** The sources on the local file system. */
public final class NioSourceTree implements SourceTree {

    private final Workspace workspace;

    public NioSourceTree(Workspace workspace) {
        this.workspace = workspace;
    }

    @Override
    public String refusal(String root) {
        var path = path(root);
        for (var at = path; !at.equals(workspace.root()); at = at.getParent()) {
            if (Files.isSymbolicLink(at)) {
                return "is or lies behind a symbolic link, which a Scan does not follow";
            }
        }
        return !Files.exists(path) ? "does not exist" : Files.isDirectory(path) ? null : "is no directory";
    }

    @Override
    public Listing list(String root, Predicate<String> excluded) {
        var directories = new ArrayList<String>();
        var files = new ArrayList<String>();
        var unreadable = new ArrayList<String>();
        var links = new int[1];
        try {
            Files.walkFileTree(path(root), new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
                    var path = relative(dir);
                    if (excluded.test(path)) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    directories.add(path);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    var path = relative(file);
                    if (excluded.test(path)) {
                        return FileVisitResult.CONTINUE;
                    }
                    if (attributes.isSymbolicLink()) {
                        links[0]++;
                    } else if (attributes.isRegularFile()) {
                        files.add(path);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException e) {
                    var path = relative(file);
                    if (!excluded.test(path)) {
                        unreadable.add(path);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException e) {
                    if (e != null) {
                        unreadable.add(relative(dir));
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot scan " + root, e);
        }
        return new Listing(directories, files, links[0], unreadable);
    }

    @Override
    public AnchoredContent content(String file) throws IOException {
        try (var in = Files.newInputStream(path(file), LinkOption.NOFOLLOW_LINKS)) {
            return AnchoredContent.of(in);
        }
    }

    @Override
    public byte[] bytes(String file) throws IOException {
        try (var in = Files.newInputStream(path(file), LinkOption.NOFOLLOW_LINKS)) {
            return in.readAllBytes();
        }
    }

    @Override
    public String name(String directory) {
        var name = path(directory).getFileName();
        return name == null ? Paths.ROOT : name.toString();
    }

    private Path path(String relative) {
        return workspace.root().resolve(relative).normalize();
    }

    private String relative(Path path) {
        var relative = workspace.relativize(path);
        return relative.isEmpty() ? Paths.ROOT : relative;
    }
}
