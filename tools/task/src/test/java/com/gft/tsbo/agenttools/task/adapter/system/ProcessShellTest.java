package com.gft.tsbo.agenttools.task.adapter.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;
import com.gft.tsbo.agenttools.common.testing.Bash;
import com.gft.tsbo.agenttools.task.port.Shell;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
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
    void bashReadsTheScriptAsItIsWritten() {
        Bash.required();

        var outcome = run("bash", "x=1; printf '%s\\n' \"a  b\" 'c \"d\"' \"$x \\\\ {1,2} *\" 'e\\f'; exit 3");

        assertEquals(List.of("a  b", "c \"d\"", "1 \\ {1,2} *", "e\\f"), outcome.stdout().lines().toList(),
                outcome.stderr());
        assertEquals(3, outcome.exit());
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void cmdAndPowershellReadTheScriptAsItIsWritten() {
        assertEquals("\"a  b\" \"c d\"", run("cmd", "echo \"a  b\" \"c d\"").stdout().strip());
        assertEquals("a  b\\", run("powershell", "Write-Output \"a  b\\\"").stdout().strip());
    }

    private Shell.Outcome run(String shell, String script) {
        return new ProcessShell(ShellFinder.system()).run(shell, script, dir, null);
    }
}
