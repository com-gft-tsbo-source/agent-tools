package com.gft.tsbo.agenttools.promptrunner.adapter.exec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.adapter.system.ShellFinder;
import com.gft.tsbo.agenttools.promptrunner.domain.AccessLevel;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExecAdapterTest {

    private static final ShellFinder LINUX = new ShellFinder(false, Map.of(), f -> false);

    @ParameterizedTest
    @CsvSource({
        "bash,              bash|-c|a && b",
        "/bin/sh,           /bin/sh|-c|a && b",
        "cmd.exe,           cmd.exe|/d|/s|/c|a && b",
        "pwsh,              pwsh|-NoProfile|-NonInteractive|-Command|a && b"})
    void theShellGetsTheCommandAsOneArgument(String shell, String argv) {
        var request = RunRequest.of("", Path.of("."), AccessLevel.FULL_AUTO, Duration.ofMinutes(1));

        assertEquals(List.of(argv.split("\\|")), new ExecAdapter(shell, LINUX, "a && b").command(request));
    }

    @Test
    void onWindowsTheBashThatIsNotWslsIsStarted() {
        var finder = new ShellFinder(true, Map.of("Path", "C:\\Windows\\System32;D:\\Git\\bin"),
                f -> f.endsWith("\\bash.exe"));
        var request = RunRequest.of("", Path.of("."), AccessLevel.FULL_AUTO, Duration.ofMinutes(1));

        var adapter = new ExecAdapter("bash", finder, "a");

        assertEquals(Optional.empty(), adapter.cannotStart());
        assertEquals(List.of("D:\\Git\\bin\\bash.exe", "-c", "\"a\""), adapter.command(request));
    }

    @Test
    void withoutABashOnWindowsItCannotStart() {
        var adapter = new ExecAdapter("bash", new ShellFinder(true, Map.of(), f -> true), "a");

        assertEquals(Optional.of("Cannot start 'bash': " + ShellFinder.NO_BASH), adapter.cannotStart());
    }
}
