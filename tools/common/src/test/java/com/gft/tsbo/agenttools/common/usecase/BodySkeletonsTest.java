package com.gft.tsbo.agenttools.common.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BodySkeletonsTest {

    @TempDir
    Path dir;

    private Path workspace;
    private Path builtIn;
    private BodySkeletons skeletons;

    @BeforeEach
    void setUp() throws IOException {
        workspace = Files.createDirectories(dir.resolve("ws/types"));
        builtIn = Files.createDirectories(dir.resolve("dist/types"));
        skeletons = new BodySkeletons(new NioTextFiles(), List.of(workspace, builtIn));
    }

    @Test
    void theWorkspacesSkeletonComesBeforeTheBuiltInOne() throws IOException {
        Files.writeString(builtIn.resolve("note.body.md"), "# Built in\n");
        assertEquals("# Built in\n", skeletons.render("note", "A note"));

        Files.writeString(workspace.resolve("note.body.md"), "# Workspace\n");
        assertEquals("# Workspace\n", skeletons.render("note", "A note"));
    }

    @Test
    void fillsInTheTitle() throws IOException {
        Files.writeString(builtIn.resolve("note.body.md"), "# {{.title}}\n\n{{.title}} again.\n");
        assertEquals("# A note\n\nA note again.\n", skeletons.render("note", "A note"));
    }

    @Test
    void aNameIsASkeletonNameNotAType() throws IOException {
        Files.writeString(builtIn.resolve("review-report.body.md"), "# Findings\n");
        Files.writeString(builtIn.resolve("review-report.approved.body.md"), "# Approved: {{.title}}\n");
        assertEquals("# Approved: R\n", skeletons.render("review-report.approved", "R"));
        assertEquals("# Findings\n", skeletons.render("review-report", "R"));
    }

    @Test
    void isEmptyWhenNoDirectoryHasOne() {
        assertEquals("", skeletons.render("note", "A note"));
        assertEquals("", new BodySkeletons(new NioTextFiles(), List.of(dir.resolve("missing"))).render("x", "T"));
    }
}
