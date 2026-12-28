package com.gft.tsbo.agenttools.workspace.adapter.system;

import com.gft.tsbo.agenttools.workspace.port.Undo;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/** {@link Undo} by listing the directories before and after; symbolic links in them are never followed. */
public final class NioUndo implements Undo {

    @Override
    public Mark mark(List<Path> directories) {
        var before = new HashSet<>(paths(directories));
        return () -> {
            var left = new ArrayList<Path>();
            // The deepest first, so a directory is empty when its turn comes.
            paths(directories).stream().filter(p -> !before.contains(p))
                    .sorted(Comparator.comparingInt(Path::getNameCount).reversed()).forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException e) {
                            left.add(p);
                        }
                    });
            return left;
        };
    }

    private static List<Path> paths(List<Path> directories) {
        var found = new ArrayList<Path>();
        for (var dir : directories) {
            if (!Files.exists(dir, LinkOption.NOFOLLOW_LINKS)) {
                continue;
            }
            try {
                // A directory that is itself a link is where the Tools write, so it is looked into.
                var root = Files.isDirectory(dir) ? dir.toRealPath() : dir;
                try (var walk = Files.walk(root)) {
                    walk.forEach(found::add);
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot list " + dir, e);
            }
        }
        return found;
    }
}
