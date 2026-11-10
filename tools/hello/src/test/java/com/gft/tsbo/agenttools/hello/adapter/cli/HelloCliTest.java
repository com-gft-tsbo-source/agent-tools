package com.gft.tsbo.agenttools.hello.adapter.cli;

import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.testing.CliHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelloCliTest {

    @TempDir
    Path dir;

    CliHarness cli;

    @BeforeEach
    void setUp() {
        cli = new CliHarness(new HelloModule(), dir, dir.resolve("home"));
    }

    @Test
    void isRegisteredAsAToolModule() {
        var names = ServiceLoader.load(ToolModule.class).stream().map(p -> p.get().name()).toList();

        assertTrue(names.contains("hello"), names.toString());
    }

    @Test
    void greets() {
        var run = cli.run("at-hello", "greet", "World", "--language", "de", "--shout");

        assertEquals(0, run.exit(), run.stderr());
        assertEquals(Map.of("text", "HALLO, WORLD!", "language", "de"), run.json());
    }

    @Test
    void defaultLanguageComesFromConfiguration() throws IOException {
        Files.createDirectories(dir.resolve(".agent-tools"));
        Files.writeString(dir.resolve(".agent-tools/config.yaml"), "hello:\n  default-language: de\n");

        assertEquals("Hallo, Ada!", cli.run("at-hello", "greet", "Ada").jsonObject().get("text"));

        cli.environment().set("AGENT_TOOLS_HELLO_DEFAULT_LANGUAGE", "en");
        assertEquals("Hello, Ada!", cli.run("at-hello", "greet", "Ada").jsonObject().get("text"));
    }

    @Test
    void countsDownAsAStream() {
        var run = cli.run("at-hello", "countdown", "--from", "2", "--label.text", "Go");

        assertEquals(11, run.exit(), run.stderr());
        var events = run.events();
        assertEquals(4, events.size());
        assertEquals(Map.of("remaining", 2L), events.get(0).get("data"));
        assertEquals(Map.of("remaining", 0L), events.get(2).get("data"));
        assertEquals("done", events.get(3).get("reason"));
        assertEquals(Map.of("label", "Go"), events.get(3).get("data"));
    }

    @Test
    void outOfRangeCountdownIsRejected() {
        var run = cli.run("at-hello", "countdown", "--body", "{\"from\": 101}");

        assertEquals(5, run.exit());
        assertEquals("urn:agent-tools:problem:rejected", run.problem().get("type"));
    }

    @Test
    void aWronglyTypedBodyIsAUsageErrorNotACrash() {
        var run = cli.run("at-hello", "countdown", "--body", "{\"from\": \"x\"}");

        assertEquals(2, run.exit(), run.stderr());
        assertTrue(run.problem().get("detail").toString().contains("body.from must be an integer"), run.stderr());
    }

    @Test
    void usageErrorAndText() {
        var usage = cli.run("at-hello", "greet");
        var text = cli.run("at-hello", "greet", "World", "--format", "text");

        assertEquals(2, usage.exit());
        assertEquals(2L, usage.problem().get("exit"));
        assertEquals("text: Hello, World!\nlanguage: en\n", text.stdout());
    }
}
