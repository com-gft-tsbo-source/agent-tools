package com.gft.tsbo.agenttools.task.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;
import com.gft.tsbo.agenttools.common.testing.Bash;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProcessShellTest {

    @TempDir
    Path dir;

    @Test
    void withoutABashOnWindowsNothingIsStarted() {
        var outcome = new ProcessShell(new ShellFinder(true, Map.of(), f -> true)).run("bash", "exit 0", dir, null);

        assertFalse(outcome.succeeded());
        assertEquals("Cannot start the shell 'bash': " + ShellFinder.NO_BASH, outcome.stderr());
    }

    @Test
    void theBashFoundRunsTheScript() {
        Bash.required();

        var outcome = new ProcessShell(ShellFinder.system()).run("bash", "echo $((1 + 1))", dir, null);

        assertEquals("2", outcome.stdout().strip(), outcome.stderr());
    }
}
