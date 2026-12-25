package com.gft.tsbo.agenttools.assembly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Text with characters outside the ANSI code page reaches a Tool intact through the generated {@code sh} launcher,
 * which hands the arguments over in a file (TICKET-0154). The launcher runs in a {@link ScratchDist}; on
 * Windows through Git Bash.
 */
class LauncherArgumentsTest {

    private static final String TEXT = "arrow → check ✓ CJK 漢字テキスト";

    @TempDir
    Path dir;

    private Path dist;
    private Path workspace;
    private Path tmp;

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        assumeTrue(ScratchDist.bash(), "bash is needed for the sh launcher");
        dist = dir.resolve("dist");
        ScratchDist.create(dist, "at-task");
        workspace = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(workspace.resolve(".agent-tools"));
        tmp = Files.createDirectories(dir.resolve("tmp"));
    }

    @Test
    void anArrowACheckMarkAndCjkTextComeBackIntactThroughAtTaskLog() throws Exception {
        assertEquals(0, atTask("create", "--title", "Probe", "--no-preflight").exit());

        var log = atTask("log", "T-0001", "--message", TEXT);
        var show = atTask("show", "T-0001");

        assertEquals(0, log.exit(), log.stderr());
        assertEquals(0, show.exit(), show.stderr());
        assertTrue(show.stdout().contains("log lifecycle — " + TEXT), show.stdout());
        try (var left = Files.list(tmp)) {
            assertEquals(List.of(), left.toList(), "the launcher removes the arguments file");
        }
    }

    @Test
    void theExitCodeOfTheToolComesBackThroughTheLauncher() throws Exception {
        var run = atTask("show", "T-0404");

        assertEquals(3, run.exit(), run.stderr());
        assertTrue(run.stderr().contains("T-0404"), run.stderr());
    }

    private record Run(int exit, String stdout, String stderr) {
    }

    private Run atTask(String... args) throws IOException, InterruptedException {
        var command = new ArrayList<>(List.of("bash", ScratchDist.slashes(dist.resolve("bin/at-task"))));
        command.addAll(List.of(args));
        var builder = new ProcessBuilder(command).directory(workspace.toFile());
        builder.environment().put("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        builder.environment().put("TMPDIR", ScratchDist.slashes(tmp));
        builder.environment().remove("AGENT_TOOLS_ARGS_FILE");
        var stderrFile = dir.resolve("stderr");
        builder.redirectError(stderrFile.toFile());
        var process = builder.start();
        var stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(120, TimeUnit.SECONDS), "the launcher did not end");
        return new Run(process.exitValue(), stdout, Files.readString(stderrFile, StandardCharsets.UTF_8));
    }
}
