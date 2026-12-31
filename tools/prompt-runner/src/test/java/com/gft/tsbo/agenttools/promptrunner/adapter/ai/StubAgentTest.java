package com.gft.tsbo.agenttools.promptrunner.adapter.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** What the stub starts for a command, on Windows and elsewhere, whichever of them the test runs on. */
class StubAgentTest {

    private static final String HOME = Path.of("opt", "agent-tools").toString();

    @ParameterizedTest
    @CsvSource({"true,at-task.cmd", "false,at-task"})
    void aNameIsItsLauncherOfTheInstallation(boolean windows, String file) {
        assertEquals(Path.of(HOME, "bin", file).toString(), StubAgent.launcher("at-task", windows, HOME, f -> true));
    }

    @Test
    void aNameWithoutALauncherOrAnInstallationIsLeftToThePath() {
        assertEquals("git", StubAgent.launcher("git", true, HOME, f -> false));
        assertEquals("at-task", StubAgent.launcher("at-task", false, null, f -> true));
    }

    /** Even when the installation seems to have such a file: a path is never looked up there. */
    @ParameterizedTest
    @ValueSource(strings = {"C:\\Program Files\\Git\\bin\\bash.exe", "C:/Git/bin/bash.exe", "C:bash.exe",
            "\\\\server\\git\\bash.exe", "tools\\run.cmd", "/usr/bin/bash", "./run.sh", "tools/run.sh"})
    void aPathIsStartedAsItIs(String path) {
        assertEquals(path, StubAgent.launcher(path, true, HOME, f -> true));
        assertEquals(path, StubAgent.launcher(path, false, HOME, f -> true));
    }
}
