package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadConfigTest {

    @TempDir
    Path dir;

    FakeEnvironment environment;
    Workspace workspace;

    /** Each layer sets the key named after itself and overrides {@code level}, so both precedence and merging show. */
    private static final Map<String, Object> DEFAULTS =
            Map.of("prompt-runner", Map.of("level", "defaults", "defaults", true, "nested", Map.of("a", 1L, "b", 1L)));

    @BeforeEach
    void setUp() throws IOException {
        var home = Files.createDirectories(dir.resolve("home/.agent-tools")).getParent();
        workspace = new Workspace(Files.createDirectories(dir.resolve("ws/.agent-tools")).getParent());
        environment = new FakeEnvironment(workspace.root(), home);
        Files.writeString(home.resolve(".agent-tools/config.yaml"),
                "prompt-runner:\n  level: user\n  user: true\n  nested: {b: 2}\ncommon:\n  format: text\n");
        Files.writeString(workspace.config(), "prompt-runner:\n  level: workspace\n  workspace: true\n");
        Files.writeString(workspace.root().resolve("extra.yaml"), "prompt-runner:\n  level: config-flag\n  configFlag: true\n");
    }

    private Config load(Optional<String> configFlag, Map<String, Object> flags) {
        return new LoadConfig(new SnakeYamlCodec(), new NioTextFiles(), environment)
                .load("prompt-runner", DEFAULTS, Optional.of(workspace), configFlag, flags);
    }

    @Test
    void layersMergeLowToHigh() {
        assertEquals("workspace", load(Optional.empty(), Map.of()).getString("prompt-runner", "level").orElseThrow());

        environment.set("AGENT_TOOLS_PROMPT_RUNNER_LEVEL", "env");
        assertEquals("env", load(Optional.empty(), Map.of()).getString("prompt-runner", "level").orElseThrow());

        var withFile = load(Optional.of("extra.yaml"), Map.of());
        assertEquals("config-flag", withFile.getString("prompt-runner", "level").orElseThrow());

        var withFlags = load(Optional.of("extra.yaml"), Map.of("prompt-runner", Map.of("level", "flag")));
        assertEquals("flag", withFlags.getString("prompt-runner", "level").orElseThrow());
        for (var layer : new String[]{"defaults", "user", "workspace", "configFlag"}) {
            assertTrue(withFlags.get("prompt-runner", layer).isPresent(), layer + " must survive the merge");
        }
    }

    @Test
    void mappingsMergeKeyByKey() {
        var config = load(Optional.empty(), Map.of());

        assertEquals(Map.of("a", 1L, "b", 2L), config.get("prompt-runner", "nested").orElseThrow());
        assertEquals("text", config.getString("common", "format").orElseThrow());
    }

    @Test
    void envVarsMapToSectionsAndKeys() {
        environment.set("AGENT_TOOLS_COMMON_FORMAT", "md")
                .set("AGENT_TOOLS_PROMPT_RUNNER_MAX_ITERATIONS", "5")
                .set("AGENT_TOOLS_PROMPT_RUNNER_NESTED__A", "9")
                .set("AGENT_TOOLS_WORKSPACE", "/elsewhere");

        var config = load(Optional.empty(), Map.of());

        assertEquals("md", config.getString("common", "format").orElseThrow());
        assertEquals("5", config.getString("prompt-runner", "max-iterations").orElseThrow());
        assertEquals("9", config.getString("prompt-runner", "nested.a").orElseThrow());
        assertEquals(Optional.empty(), config.get("workspace", ""), "no section 'workspace'");
    }

    @Test
    void aMissingConfigFileOrBrokenYamlIsAUsageError() throws IOException {
        var missing = assertThrows(ToolException.class, () -> load(Optional.of("nope.yaml"), Map.of()));
        Files.writeString(workspace.config(), "prompt-runner: [unclosed\n");
        var broken = assertThrows(ToolException.class, () -> load(Optional.empty(), Map.of()));

        assertEquals(2, missing.problem().exit().code());
        assertTrue(missing.getMessage().contains("does not exist"), missing.getMessage());
        assertTrue(broken.getMessage().contains("is not valid YAML"), broken.getMessage());
    }
}
