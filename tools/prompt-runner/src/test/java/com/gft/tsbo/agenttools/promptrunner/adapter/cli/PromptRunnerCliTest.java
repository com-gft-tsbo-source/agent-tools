package com.gft.tsbo.agenttools.promptrunner.adapter.cli;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromptRunnerCliTest {

    @TempDir
    Path dir;

    CliHarness cli;

    @BeforeEach
    void setUp() {
        cli = new CliHarness(new PromptRunnerModule(), dir, dir.resolve("home"));
    }

    @Test
    void echoesRefsToRunsAsAStubOwnerAndMissesTheRest() {
        var run = cli.run("at-prompt-runner", "resolve", "RUN-0003", "RUN-01M7MR02CTYGYD04HCNCK2QAZX", "T-0001",
                "nonsense");

        assertEquals(0, run.exit(), run.stderr());
        assertEquals(Map.of("results", List.of(
                Map.of("ref", "RUN-0003", "id", "RUN-0003", "type", "run", "stub", true),
                Map.of("ref", "RUN-01M7MR02CTYGYD04HCNCK2QAZX", "id", "RUN-01M7MR02CTYGYD04HCNCK2QAZX",
                        "type", "run", "stub", true),
                Map.of("ref", "T-0001", "missing", true),
                Map.of("ref", "nonsense", "missing", true))), run.json());
    }

    @Test
    void readsAsATableInMarkdown() {
        var run = cli.run("at-prompt-runner", "resolve", "RUN-0003", "T-0001", "--format", "md");

        assertEquals(0, run.exit(), run.stderr());
        assertTrue(run.stdout().contains("| ref      | id       | type | stub | missing |"), run.stdout());
        assertTrue(run.stdout().contains("| RUN-0003 | RUN-0003 | run  | true |         |"), run.stdout());
    }

    @Test
    void needsAtLeastOneRef() {
        assertEquals(2, cli.run("at-prompt-runner", "resolve").exit());
    }
}
