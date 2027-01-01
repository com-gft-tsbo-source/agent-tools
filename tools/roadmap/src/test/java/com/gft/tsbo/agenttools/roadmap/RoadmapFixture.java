package com.gft.tsbo.agenttools.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** A scratch Workspace with {@code at-roadmap}; the other owners are {@link OtherOwnersModule}. */
abstract class RoadmapFixture {

    static final String SPEC = "SPEC-0001";
    static final String SPEC_ID = "SPEC-01M7MWR2BA5AAF4ZFV9R4MQZ5K";

    @TempDir
    Path dir;

    Path ws;
    CliHarness cli;

    @BeforeEach
    void setUpWorkspace() throws IOException {
        ws = Files.createDirectories(dir.resolve("ws"));
        Files.createDirectories(ws.resolve(".agent-tools"));
        cli = new CliHarness(new RoadmapModule(), ws, dir.resolve("home"));
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", "agent:meta");
        OtherOwnersModule.reset();
    }

    CliHarness.Run run(String... args) {
        return cli.run("at-roadmap", args);
    }

    Map<String, Object> ok(String... args) {
        var run = run(args);
        assertEquals(0, run.exit(), () -> String.join(" ", args) + "\n" + run.stderr() + run.stdout());
        return run.jsonObject();
    }

    /** The exit code, checked to come with a problem naming {@code detail}. */
    int fails(String detail, String... args) {
        var run = run(args);
        if (run.exit() != 0 && detail != null) {
            var problem = String.valueOf(run.problem().get("detail"));
            assertEquals(true, problem.contains(detail), () -> problem + "\n should contain: " + detail);
        }
        return run.exit();
    }

    String map(String title) {
        return (String) ok("create", "--title", title, "--destination", "Where " + title + " ends.").get("handle");
    }

    /**
     * A ticket of {@code kind} in {@code map}, with further arguments such as {@code --blocked-by}; it amends none
     * unless they name one.
     */
    String ticket(String map, String kind, String title, String... more) {
        var args = new ArrayList<>(List.of("ticket", "create", "--map", map, "--kind", kind, "--title", title,
                "--question", "What about " + title + "?"));
        if ("errand".equals(kind) && !List.of(more).contains("--driver")) {
            args.addAll(List.of("--driver", "agent"));
        }
        args.addAll(List.of(more));
        if (List.of("grilling", "prototype").contains(kind) && !args.contains("--amends-none")
                && args.stream().noneMatch(a -> a.startsWith("amends="))) {
            args.add("--amends-none");
        }
        return (String) ok(args.toArray(String[]::new)).get("handle");
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> frontmatter(String handle) {
        var shown = handle.startsWith("MAP") ? ok("show", handle) : ok("ticket", "show", handle);
        return (Map<String, Object>) shown.get("frontmatter");
    }

    long revision(String handle) {
        return ((Number) frontmatter(handle).get("revision")).longValue();
    }

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> refs(String handle) {
        return (List<Map<String, Object>>) frontmatter(handle).get("refs");
    }

    Path file(String handle) {
        var shown = handle.startsWith("MAP") ? ok("show", handle) : ok("ticket", "show", handle);
        return ws.resolve((String) shown.get("path"));
    }

    /**
     * Sets frontmatter fields in the file by hand, as a later Tool step will: e.g. a ticket's status and gist, then
     * reindexes so that the store takes the file as written.
     */
    void handSet(String handle, String... fieldValues) throws IOException {
        var path = file(handle);
        var lines = new ArrayList<>(Files.readString(path).lines().toList());
        for (int i = 0; i < fieldValues.length; i += 2) {
            var field = fieldValues[i] + ":";
            var line = field + " " + fieldValues[i + 1];
            int at = lineOf(lines, field);
            if (at >= 0) {
                lines.set(at, line);
            } else {
                lines.add(lineOf(lines, "title:"), line);
            }
        }
        Files.writeString(path, String.join("\n", lines) + "\n");
        ok("reindex");
    }

    private static int lineOf(List<String> lines, String start) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith(start)) {
                return i;
            }
        }
        return -1;
    }
}
