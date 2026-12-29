package com.gft.tsbo.agenttools.task;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Markdown of {@code at-task list} (Prettify the md lists): one table across Groups with the Group's key, the
 * derived state next to the status and the marked {@code depends-on} targets.
 */
class MarkdownListCliTest {

    @TempDir
    Path dir;

    private Path ws;
    private CliHarness cli;

    @BeforeEach
    void setUp() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new TaskModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "human:tester");
        ok("group", "create", "--key", "a", "--title", "A");
        ok("group", "create", "--key", "b", "--title", "B");
        ok("create", "--title", "Done", "--group", "a");
        ok("start", "T-0001", "--revision", String.valueOf(revision("T-0001")));
        ok("finish", "T-0001");
        ok("create", "--title", "Dropped", "--group", "a");
        ok("cancel", "T-0002", "--revision", String.valueOf(revision("T-0002")));
        ok("create", "--title", "Gone", "--group", "a");
        ok("create", "--title", "Open", "--group", "a", "--role", "coder", "--labels", "x", "--labels", "y",
                "--depends-on", "T-0001", "--depends-on", "T-0002", "--display", "Shown instead");
        ok("create", "--title", "Next", "--group", "b", "--depends-on", "T-0004", "--depends-on", "T-0003");
    }

    private CliHarness.Run ok(String... args) {
        var run = cli.run("at-task", WithoutPreflight.args(args));
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run;
    }

    private long revision(String handle) {
        return (Long) ok("show", handle).jsonObject().get("revision");
    }

    @Test
    void listIsOneTableAcrossGroupsWithTheTotalAtTheTop() throws IOException {
        Files.delete(ws.resolve("tasks/T-0003-gone.md"));

        assertEquals("""
                | field | value |
                | ----- | ----- |
                | total | 4     |

                | group | handle | revision | type | status/state        | stages | mode/source    | title   | role  | refs              | labels |
                | ----- | ------ | -------- | ---- | ------------------- | ------ | -------------- | ------- | ----- | ----------------- | ------ |
                | a     | T-0001 | 3        | task |      done/done      |        | co-work/config | Done    |       |                   |        |
                | a     | T-0002 | 2        | task | cancelled/cancelled |        | co-work/config | Dropped |       |                   |        |
                | a     | T-0004 | 1        | task |      open/waiting   |        | co-work/config | Open    | coder | (T-0001) [T-0002] | x, y   |
                | b     | T-0005 | 1        | task |      open/waiting   |        | co-work/config | Next    |       | T-0004 /T-0003/   |        |

                """, ok("list", "--all", "--format", "md").stdout());
    }

    @Test
    void withoutAllTheTotalCountsTheListedEntries() {
        assertEquals("""
                | field | value |
                | ----- | ----- |
                | total | 3     |

                | group | handle | revision | type | status/state | stages | mode/source    | title | role  | refs              | labels |
                | ----- | ------ | -------- | ---- | ------------ | ------ | -------------- | ----- | ----- | ----------------- | ------ |
                | a     | T-0003 | 1        | task | open/ready   |        | co-work/config | Gone  |       |                   |        |
                | a     | T-0004 | 1        | task | open/waiting |        | co-work/config | Open  | coder | (T-0001) [T-0002] | x, y   |
                | b     | T-0005 | 1        | task | open/waiting |        | co-work/config | Next  |       | T-0004 T-0003     |        |

                """, ok("list", "--format", "md").stdout());
    }

    @Test
    @SuppressWarnings("unchecked")
    void theJsonStaysAsItWas() {
        var groups = (List<Map<String, Object>>) ok("list").jsonObject().get("groups");

        assertEquals(List.of("handle", "key", "title", "status", "total", "tasks"),
                List.copyOf(groups.get(0).keySet()));
    }
}
