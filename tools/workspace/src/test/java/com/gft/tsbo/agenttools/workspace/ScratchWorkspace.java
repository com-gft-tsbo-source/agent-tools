package com.gft.tsbo.agenttools.workspace;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import com.gft.tsbo.agenttools.doc.adapter.cli.DocModule;
import com.gft.tsbo.agenttools.facts.adapter.cli.FactsModule;
import com.gft.tsbo.agenttools.roadmap.adapter.cli.RoadmapModule;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import com.gft.tsbo.agenttools.workspace.adapter.cli.WorkspaceModule;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** A scratch directory with the real Tools running in it. */
final class ScratchWorkspace {

    final Path root;
    final Path home;
    private String author = "human:tester";

    ScratchWorkspace(Path dir) throws IOException {
        root = Files.createDirectories(dir.resolve("ws")).toRealPath();
        home = Files.createDirectories(dir.resolve("home")).toRealPath();
    }

    ScratchWorkspace author(String name) {
        author = name;
        return this;
    }

    CliHarness harness(ToolModule module) {
        var cli = new CliHarness(module, root, home);
        cli.environment().set("AGENT_TOOLS_COMMON_AUTHOR", author);
        return cli;
    }

    CliHarness.Run atWorkspace(String... args) {
        return harness(new WorkspaceModule()).run("at-workspace", args);
    }

    Map<String, Object> init(String... args) {
        var all = new ArrayList<>(List.of("init"));
        all.addAll(List.of(args));
        return ok(atWorkspace(all.toArray(String[]::new)));
    }

    Map<String, Object> status() {
        return ok(atWorkspace("status"));
    }

    Map<String, Object> atDoc(String... args) {
        return ok(harness(new DocModule()).run("at-doc", args));
    }

    Map<String, Object> atTask(String... args) {
        return ok(harness(new TaskModule()).run("at-task", args));
    }

    Map<String, Object> atRoadmap(String... args) {
        return ok(harness(new RoadmapModule()).run("at-roadmap", args));
    }

    Map<String, Object> atSourceInventory(String... args) {
        return ok(harness(new FactsModule()).run("at-source-inventory", args));
    }

    /** The human's part after init. */
    void approveBrief() {
        atDoc("submit", "BRIEF-0001", "--revision", "1");
        atDoc("approve", "BRIEF-0001", "--revision", "2");
    }

    /** Every file and directory in the Workspace but its logs, relative to it. */
    TreeSet<String> content() {
        try (var walk = Files.walk(root)) {
            var found = new TreeSet<String>();
            walk.filter(p -> !p.equals(root) && !p.startsWith(root.resolve(".agent-tools/logs")))
                    .forEach(p -> found.add(root.relativize(p).toString()));
            return found;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Map<String, Object> ok(CliHarness.Run run) {
        assertEquals(0, run.exit(), () -> run.stderr() + run.stdout());
        return run.jsonObject();
    }
}
