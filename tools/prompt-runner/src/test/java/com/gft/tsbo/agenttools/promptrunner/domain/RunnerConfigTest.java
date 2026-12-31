package com.gft.tsbo.agenttools.promptrunner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RunnerConfigTest {

    @SuppressWarnings("unchecked")
    private static RunnerConfig config(String section) {
        var tree = (Map<String, Object>) new SnakeYamlCodec().parse("prompt-runner: " + section);
        return RunnerConfig.of(Config.layered(List.of(tree)), List.of("claude", "stub"));
    }

    @Test
    void anEmptyOneRunsClaudeForThirtyMinutesAndLetsEveryRoleEditFiles() {
        var config = RunnerConfig.of(Config.empty(), List.of("claude", "stub"));

        assertEquals("claude", config.adapter());
        assertEquals(Duration.ofMinutes(30), config.timeout());
        assertEquals(Optional.empty(), config.chosen().command());
        assertEquals(Optional.empty(), config.chosen().model());
        assertEquals(List.of(), config.chosen().args());
        assertEquals(AccessLevel.EDIT_FILES, config.chosen().access("coder"));
    }

    @Test
    void takesTheSettingsOfTheChosenAdapter() {
        var config = config("""

                  adapter: stub
                  timeout: 90s
                  adapters:
                    claude: {model: opus}
                    stub:
                      command: /opt/java
                      args: [script.json, 7]
                      model: stub-1
                      access: {default: read-only, coder: full-auto}
                """);

        assertEquals(Duration.ofSeconds(90), config.timeout());
        assertEquals(Optional.of("/opt/java"), config.chosen().command());
        assertEquals(List.of("script.json", "7"), config.chosen().args());
        assertEquals(Optional.of("stub-1"), config.chosen().model());
        assertEquals(AccessLevel.FULL_AUTO, config.chosen().access("coder"));
        assertEquals(AccessLevel.READ_ONLY, config.chosen().access("reviewer"));
        assertEquals(Optional.of("opus"), config.adapters().get("claude").model());
    }

    @Test
    void aRoleNotNamedKeepsEditFilesWithoutADefault() {
        var config = config("{adapters: {claude: {access: {reviewer: read-only}}}}");

        assertEquals(AccessLevel.READ_ONLY, config.chosen().access("reviewer"));
        assertEquals(AccessLevel.EDIT_FILES, config.chosen().access("coder"));
    }

    @Test
    void theLoopHasNoLimitsUnlessTheyAreSet() {
        assertEquals(LoopLimits.NONE, RunnerConfig.of(Config.empty(), List.of("claude", "stub")).limits());
        assertEquals(new LoopLimits(Optional.of(3L), Optional.of(Duration.ofMinutes(90)),
                Optional.of(new BigDecimal("2.5"))),
                config("{loop: {max-runs: 3, max-duration: 90m, max-cost-usd: 2.5}}").limits());
        assertEquals(new LoopLimits(Optional.of(3L), Optional.empty(), Optional.empty()),
                config("{loop: {max-runs: '3', max-duration: null}}").limits(), "as a variable gives it");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {adapter: codex}                                       | prompt-runner.adapter
            {adapters: {codex: {}}}                                | prompt-runner.adapters
            {adapters: {stub: {access: {coder: all}}}}             | prompt-runner.adapters.stub.access.coder
            {adapters: {claude: {acess: {}}}}                      | acess
            {adapters: {claude: {args: --bare}}}                   | prompt-runner.adapters.claude.args
            {adapters: {claude: {model: 5}}}                       | prompt-runner.adapters.claude.model
            {adapters: [claude]}                                   | prompt-runner.adapters
            {timeout: soon}                                        | prompt-runner.timeout
            {timeout: 0}                                           | prompt-runner.timeout
            {loop: 3}                                              | prompt-runner.loop
            {loop: {max-run: 3}}                                   | max-run
            {loop: {max-runs: 0}}                                  | prompt-runner.loop.max-runs
            {loop: {max-runs: 1.5}}                                | prompt-runner.loop.max-runs
            {loop: {max-duration: soon}}                           | prompt-runner.loop.max-duration
            {loop: {max-duration: 0m}}                             | prompt-runner.loop.max-duration
            {loop: {max-cost-usd: -1}}                             | prompt-runner.loop.max-cost-usd
            {loop: {max-cost-usd: .nan}}                           | prompt-runner.loop.max-cost-usd
            """)
    void aWrongValueIsAUsageErrorNamingItsKey(String section, String key) {
        var e = assertThrows(ToolException.class, () -> config(section));

        assertEquals(ToolException.usage("").problem().exit(), e.problem().exit());
        assertTrue(e.problem().detail().contains(key), e.problem().detail());
    }
}
