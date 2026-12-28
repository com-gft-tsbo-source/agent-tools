package com.gft.tsbo.agenttools.workspace.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NioUndoTest {

    @TempDir
    Path dir;

    @Test
    void deletesOnlyWhatWasCreatedSince() throws IOException {
        var old = Files.createDirectories(dir.resolve("old/sub"));
        Files.writeString(old.resolve("kept.md"), "kept");
        var mark = new NioUndo().mark(List.of(dir.resolve("old"), dir.resolve("new")));
        Files.writeString(old.resolve("added.md"), "added");
        Files.writeString(Files.createDirectories(dir.resolve("new/a/b")).resolve("c.md"), "c");
        Files.writeString(dir.resolve("elsewhere.md"), "not watched");

        assertEquals(List.of(), mark.undo());

        assertTrue(Files.exists(old.resolve("kept.md")));
        assertFalse(Files.exists(old.resolve("added.md")));
        assertFalse(Files.exists(dir.resolve("new")));
        assertTrue(Files.exists(dir.resolve("elsewhere.md")));
    }

    @Test
    void leavesTheTargetOfALinkAlone() throws IOException {
        var target = Files.createDirectories(dir.resolve("target"));
        Files.writeString(target.resolve("a.md"), "a");
        var watched = Files.createDirectories(dir.resolve("watched"));
        var mark = new NioUndo().mark(List.of(watched));
        try {
            Files.createSymbolicLink(watched.resolve("link"), target);
        } catch (IOException | UnsupportedOperationException e) {
            Assumptions.abort("No symbolic links here: " + e);
        }

        assertEquals(List.of(), mark.undo());

        assertFalse(Files.exists(watched.resolve("link")));
        assertTrue(Files.exists(target.resolve("a.md")));
    }
}
