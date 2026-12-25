package com.gft.tsbo.agenttools.promptrunner.adapter.exec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.promptrunner.domain.AccessLevel;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExecAdapterTest {

    @ParameterizedTest
    @CsvSource({
        "bash,              bash|-c|a && b",
        "/bin/sh,           /bin/sh|-c|a && b",
        "cmd.exe,           cmd.exe|/d|/s|/c|a && b",
        "pwsh,              pwsh|-NoProfile|-NonInteractive|-Command|a && b"})
    void theShellGetsTheCommandAsOneArgument(String shell, String argv) {
        var request = RunRequest.of("", Path.of("."), AccessLevel.FULL_AUTO, Duration.ofMinutes(1));

        assertEquals(List.of(argv.split("\\|")), new ExecAdapter(shell, "a && b").command(request));
    }
}
