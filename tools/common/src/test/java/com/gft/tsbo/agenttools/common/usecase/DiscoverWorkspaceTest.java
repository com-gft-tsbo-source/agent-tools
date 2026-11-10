package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscoverWorkspaceTest {

    @TempDir
    Path dir;

    Path outer;
    Path inner;
    Path nested;
    FakeEnvironment environment;

    @BeforeEach
    void setUp() throws IOException {
        dir = dir.toAbsolutePath().normalize();
        outer = workspace(dir.resolve("outer"));
        inner = workspace(outer.resolve("inner"));
        nested = Files.createDirectories(inner.resolve("src/main"));
        environment = new FakeEnvironment(nested, dir.resolve("home"));
    }

    private static Path workspace(Path root) throws IOException {
        Files.createDirectories(root.resolve(Workspace.MARKER));
        return root;
    }

    private Optional<Workspace> discover(String flag) {
        return new DiscoverWorkspace(environment, new NioTextFiles()).discover(Optional.ofNullable(flag));
    }

    @Test
    void upwardSearchFindsTheNearestMarker() {
        assertEquals(Optional.of(new Workspace(inner)), discover(null));
    }

    @Test
    void envVarBeatsTheUpwardSearch() {
        environment.set(DiscoverWorkspace.ENV, outer.toString());

        assertEquals(Optional.of(new Workspace(outer)), discover(null));
    }

    @Test
    void flagBeatsTheEnvVarAndResolvesAgainstTheWorkingDirectory() {
        environment.set(DiscoverWorkspace.ENV, outer.toString());

        assertEquals(Optional.of(new Workspace(inner)), discover("../.."));
    }

    @Test
    void noneFound() {
        environment.cd(dir);

        assertEquals(Optional.empty(), discover(null));
    }

    @Test
    void theUserHomeWithItsConfigDirectoryIsNoWorkspace() throws IOException {
        var home = workspace(dir.resolve("home"));
        environment = new FakeEnvironment(Files.createDirectories(home.resolve("projects/x")), home);

        assertEquals(Optional.empty(), discover(null));
    }

    @Test
    void anExplicitDirectoryWithoutMarkerIsAUsageError() {
        var e = assertThrows(ToolException.class, () -> discover(dir.toString()));
        environment.set(DiscoverWorkspace.ENV, dir.resolve("missing").toString());
        var fromEnv = assertThrows(ToolException.class, () -> discover(null));

        assertEquals(2, e.problem().exit().code());
        assertTrue(e.getMessage().startsWith("--workspace names"), e.getMessage());
        assertTrue(fromEnv.getMessage().startsWith(DiscoverWorkspace.ENV + " names"), fromEnv.getMessage());
    }
}
