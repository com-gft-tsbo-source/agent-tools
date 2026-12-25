package com.gft.tsbo.agenttools.promptrunner.adapter.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.promptrunner.domain.AccessLevel;
import com.gft.tsbo.agenttools.promptrunner.domain.ProcessResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunRequest;
import com.gft.tsbo.agenttools.promptrunner.domain.RunResult;
import com.gft.tsbo.agenttools.promptrunner.domain.RunnerConfig.AdapterConfig;
import com.gft.tsbo.agenttools.promptrunner.domain.TokenUsage;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClaudeAdapterTest {

    private static final String SESSION = "00000000-0000-4000-8000-000000000001";

    private final ClaudeAdapter adapter = new ClaudeAdapter(AdapterConfig.defaults(), new GsonJsonCodec());

    private static RunRequest request(AccessLevel level) {
        return RunRequest.of("Do it", Path.of("ws"), level, Duration.ofMinutes(30));
    }

    @Nested
    class CommandLine {

        @Test
        void isTheDocumentedOneWithoutThePrompt() {
            assertEquals(List.of("claude", "-p", "--output-format", "json", "--permission-prompts", "none",
                    "--permission-mode", "acceptEdits", "--allowedTools", "Bash(at-*),Bash(dist/bin/at-*)"),
                    adapter.command(request(AccessLevel.EDIT_FILES)));
        }

        @ParameterizedTest
        @CsvSource({"READ_ONLY, dontAsk", "EDIT_FILES, acceptEdits", "FULL_AUTO, bypassPermissions"})
        void allowsTheAgentCommandsAtEveryAccessLevel(AccessLevel level, String mode) {
            var argv = adapter.command(request(level));

            assertEquals(mode, argv.get(argv.indexOf("--permission-mode") + 1));
            assertEquals(ClaudeAdapter.AGENT_COMMANDS, argv.get(argv.indexOf("--allowedTools") + 1));
        }

        @Test
        void endsWithTheOptionsOfTheRequestAndThenTheConfiguredArguments() {
            var configured = new ClaudeAdapter(new AdapterConfig(Optional.of("/opt/claude"), List.of("--bare"),
                    Optional.empty(), Map.of()), new GsonJsonCodec());
            var request = new RunRequest("Do it", Path.of("ws"), List.of(Path.of("lib")), Optional.of("opus"),
                    AccessLevel.EDIT_FILES, Optional.of("s-1"), Optional.of(5), Optional.of(new BigDecimal("1.50")),
                    Duration.ofMinutes(1), Map.of());

            var argv = configured.command(request);

            assertEquals("/opt/claude", argv.get(0));
            assertEquals(List.of("--model", "opus", "--resume", "s-1", "--add-dir", "lib", "--max-turns", "5",
                    "--max-budget-usd", "1.50", "--bare"), argv.subList(10, argv.size()));
        }
    }

    @Nested
    class Session {

        @Test
        void startsWithTheMessageAndKnowsItsId() {
            var configured = new ClaudeAdapter(new AdapterConfig(Optional.empty(), List.of("--verbose"),
                    Optional.empty(), Map.of()), new GsonJsonCodec());

            var session = configured.session(request(AccessLevel.EDIT_FILES).withModel(Optional.of("opus")), "Read it.");

            var id = session.sessionId().orElseThrow();
            assertEquals(id, UUID.fromString(id).toString());
            assertEquals(List.of("claude", "Read it.", "--session-id", id, "--permission-mode", "acceptEdits",
                    "--allowedTools", ClaudeAdapter.AGENT_COMMANDS, "--model", "opus", "--verbose"),
                    session.command());
        }
    }

    @Nested
    class Output {

        private RunResult parse(int exit, String stdout, String stderr) {
            return adapter.parse(new ProcessResult(exit, stdout, stderr, Duration.ofSeconds(2)));
        }

        private static String recorded(String name) throws IOException {
            try (var in = ClaudeAdapterTest.class.getResourceAsStream("/claude/" + name)) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }

        @Test
        void ofASuccessfulCall() throws IOException {
            var result = parse(0, recorded("success.json"), "");

            assertTrue(result.succeeded(), result.error().toString());
            assertFalse(result.text().isBlank());
            assertEquals(Optional.of(SESSION), result.sessionId());
            assertTrue(result.model().orElseThrow().contains("haiku"), result.model().toString());
            assertTrue(result.tokens().orElseThrow().output() > 0);
            assertTrue(result.costUsd().orElseThrow().signum() > 0);
        }

        @Test
        void ofAnUnknownModelIsAFailureAlthoughTheSubtypeSaysSuccess() throws IOException {
            String output = recorded("invalid-model.json");

            assertTrue(parse(1, output, "").error().orElseThrow().startsWith("Exit code 1: "));
            assertFalse(parse(0, output, "").succeeded(), "is_error alone is a failure");
            assertEquals(Optional.of(404), parse(1, output, "").apiErrorStatus());
        }

        @Test
        void ofAFailureAlsoNamesTheLastLineOfStderrWhichIsMorePrecise() throws IOException {
            String output = recorded("invalid-model.json");

            var error = parse(1, output, "a warning\n" + recorded("invalid-model.stderr.txt")).error().orElseThrow();

            assertTrue(error.contains("There's an issue with the selected model"), error);
            assertTrue(error.endsWith(" (stderr: [claude-code:unrecognized_model] {\"model\":\"no-such-model\","
                    + "\"query_source\":\"sdk\"})"), error);
            assertFalse(error.contains("a warning"), error);
        }

        @Test
        void ofASuccessIgnoresStderr() throws IOException {
            assertTrue(parse(0, recorded("success.json"), "a warning\n").succeeded());
        }

        @Test
        void isReadFieldByField() {
            var result = parse(0, """
                    {"is_error": false, "result": "done", "session_id": "s-1", "total_cost_usd": 0.25,
                     "usage": {"input_tokens": 1, "output_tokens": 2, "cache_read_input_tokens": 3,
                               "cache_creation_input_tokens": 4},
                     "modelUsage": {"helper": {"outputTokens": 1}, "main": {"outputTokens": 9}}}
                    """, "");

            assertEquals(new RunResult("done", Optional.of("s-1"), Optional.of("main"),
                    Optional.of(new TokenUsage(1, 2, 3, 4)), Optional.of(new BigDecimal("0.25")), Optional.empty(),
                    Optional.empty(), result.process()), result);
        }

        @Test
        void thatIsNoJsonIsAFailureWithWhatStderrSays() {
            assertEquals(Optional.of("Exit code 1: error: unknown option"),
                    parse(1, "", "error: unknown option\n").error());
            assertEquals(Optional.of("The AI CLI printed no JSON object."), parse(0, "hello", "").error());
        }
    }
}
