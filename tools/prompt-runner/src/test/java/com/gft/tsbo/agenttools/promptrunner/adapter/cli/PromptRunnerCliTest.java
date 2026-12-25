package com.gft.tsbo.agenttools.promptrunner.adapter.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PromptRunnerCliTest {

    private static final String ID = "RUN-01M7MR02CTYGYD04HCNCK2QAZX";

    @TempDir
    Path dir;

    CliHarness cli;

    @BeforeEach
    void setUp() {
        cli = new CliHarness(new PromptRunnerModule(), dir, dir.resolve("home"));
    }

    private void record() throws IOException {
        Files.createDirectories(dir.resolve(".agent-tools"));
        Files.createDirectories(dir.resolve("runs"));
        Files.writeString(dir.resolve("runs/RUN-0001-t-0001-execute.md"), """
                ---
                id: %s
                handle: RUN-0001
                type: run
                title: T-0001 execute
                status: finished
                revision: 1
                task: T-01M9TAMDF97WVEVWWW9ZBHNQX5
                refs: []
                ---
                Do it
                """.formatted(ID));
    }

    @Test
    void answersARecordedRunByHandleAndIdFromItsRecord() throws IOException {
        record();

        var run = cli.run("at-prompt-runner", "resolve", "RUN-0001", ID);

        assertEquals(0, run.exit(), run.stderr());
        assertEquals(Map.of("results", List.of(
                Map.of("ref", "RUN-0001", "id", ID, "handle", "RUN-0001", "type", "run", "title", "T-0001 execute",
                        "status", "finished", "revision", 1L),
                Map.of("ref", ID, "id", ID, "handle", "RUN-0001", "type", "run", "title", "T-0001 execute",
                        "status", "finished", "revision", 1L))), run.json());
    }

    @Test
    void echoesAWellFormedRefWithoutARecordAndMissesTheRest() throws IOException {
        var expected = Map.of("results", List.of(
                Map.of("ref", "RUN-0003", "id", "RUN-0003", "type", "run", "stub", true),
                Map.of("ref", "T-0001", "missing", true),
                Map.of("ref", "nonsense", "missing", true)));

        assertEquals(expected, cli.run("at-prompt-runner", "resolve", "RUN-0003", "T-0001", "nonsense").json(),
                "outside a Workspace");
        record();
        assertEquals(expected, cli.run("at-prompt-runner", "resolve", "RUN-0003", "T-0001", "nonsense").json());
    }

    @Test
    void readsAsATableInMarkdown() throws IOException {
        record();

        var run = cli.run("at-prompt-runner", "resolve", "RUN-0001", "RUN-0003", "--format", "md");

        assertEquals(0, run.exit(), run.stderr());
        assertTrue(run.stdout().contains("| T-0001 execute | finished |"), run.stdout());
        assertTrue(run.stdout().contains("| RUN-0003 | RUN-0003"), run.stdout());
    }

    @Test
    void needsAtLeastOneRef() {
        assertEquals(2, cli.run("at-prompt-runner", "resolve").exit());
    }
}
