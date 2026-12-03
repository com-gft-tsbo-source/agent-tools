package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Output fields and Print Templates: {@code --format fields:} and {@code print:} on the reading commands. */
class OutputFieldsCliTest {

    @TempDir
    Path dir;

    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        var ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private String fails(int exit, String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(exit, run.exit(), () -> run.stderr() + run.stdout());
        return run.stderr();
    }

    /** Group a with T-0001 (ready), Group b with T-0002 (waiting for T-0001). */
    private void twoGroups() {
        ok("group", "create", "--key", "a", "--title", "A", "--description", "First group.");
        ok("group", "create", "--key", "b", "--title", "B");
        ok("create", "--title", "One", "--group", "a", "--labels", "x", "--labels", "y", "--description", "Do one.");
        ok("create", "--title", "Two", "--group", "b", "--depends-on", "T-0001", "--description", "Do two.\nThen stop.");
    }

    @Test
    void listGivesOneRowPerEntryAcrossGroups() {
        twoGroups();

        assertEquals("""
                | handle | group | state   | labels | description           |
                | ------ | ----- | ------- | ------ | --------------------- |
                | T-0001 | a     | ready   | x, y   | Do one.               |
                | T-0002 | b     | waiting |        | Do two.<br>Then stop. |
                """, ok("list", "--format", "fields:handle,group,state,labels,description").stdout());
    }

    @Test
    void listRendersAPrintTemplatePerEntryAfterTheLimit() {
        twoGroups();

        assertEquals("T-0001 One: Do one.\nT-0002 Two: Do two.\nThen stop.\n",
                ok("list", "--format", "print:{{.handle}} {{.title}}: {{.description}}").stdout());
        assertEquals("T-0001\n", ok("list", "--limit", "1", "--format", "print:{{.handle}}").stdout());
        assertEquals("T-0002 <no value> depends-on\n", ok("list", "--filter", "state = waiting", "--format",
                "print:{{.handle}} {{index . \"lease-until\"}}{{range .refs}} {{.rel}}{{end}}").stdout());
    }

    @Test
    void showNextAndReadyShowTheirTasks() {
        twoGroups();

        assertEquals("""
                | handle | status | state   | mtime                          |
                | ------ | ------ | ------- | ------------------------------ |
                | T-0002 | open   | waiting | 2026-11-10T09:00:00.000000000Z |
                """, ok("show", "T-0002", "--format", "fields:handle,status,state,mtime").stdout());
        assertEquals("T-0001 ready\n", ok("next", "--format", "print:{{.handle}} {{.state}}").stdout());
        assertEquals("T-0001 in-progress\n", ok("next", "--claim", "--format", "print:{{.handle}} {{.status}}")
                .stdout());
        var busy = cli.run("at-task", "ready", "--format", "fields:handle");
        assertEquals(14, busy.exit(), busy.stderr());
        assertEquals("", busy.stdout());
    }

    @Test
    void readyListsTheReadyTasks() {
        twoGroups();

        assertEquals("T-0001 One\n", ok("ready", "--format", "print:{{.handle}} {{.title}}").stdout());
    }

    @Test
    void nextWithoutATaskStopsAndPrintsNothing() {
        var plain = cli.run("at-task", "next");
        var fields = cli.run("at-task", "next", "--format", "fields:handle");

        assertNotEquals(0, plain.exit());
        assertFalse(plain.stdout().isEmpty());
        assertEquals(plain.exit(), fields.exit(), fields.stderr());
        assertEquals("", fields.stdout());
    }

    @Test
    void groupListAndShowShowGroups() {
        twoGroups();

        assertEquals("default=Default\na=A\nb=B\n", ok("group", "list", "--format", "print:{{.key}}={{.title}}")
                .stdout());
        assertEquals("""
                | handle | key | description  |
                | ------ | --- | ------------ |
                | G-0001 | a   | First group. |
                """, ok("group", "show", "a", "--format", "fields:handle,key,description").stdout());
        assertTrue(fails(2, "group", "show", "a", "--format", "fields:state").contains("'state'"));
    }

    @Test
    void anUnknownFieldIsAUsageErrorAndOnlyReadingCommandsTakeThem() {
        twoGroups();

        assertTrue(fails(2, "list", "--format", "fields:handle,titel").contains("'titel'"));
        assertTrue(fails(2, "list", "--format", "print:{{.titel}}").contains("T-0001"));
        assertTrue(ok("list", "--help").stdout().contains("--format fields:"));
        assertFalse(ok("log", "--help").stdout().contains("fields:"));
        assertTrue(fails(2, "progress", "--format", "fields:handle").contains("takes no --format fields:"));
    }
}
