package com.gft.tsbo.agenttools.common.testing;

import com.gft.tsbo.agenttools.common.adapter.cli.Cli;
import com.gft.tsbo.agenttools.common.adapter.cli.Launcher;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.adapter.json.GsonJsonCodec;
import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.usecase.Contracts;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

/**
 * Runs an executable in-process, as {@code dist/bin/<executable>} would, and captures stdout, stderr
 * and the exit code. Shared by the tests of every Tool.
 */
public final class CliHarness {

    public static final Instant NOW = Instant.parse("2026-11-10T09:00:00Z");

    /** The contracts loaded in this test JVM, shared by all its tests (TICKET-0195). */
    public static final Contracts CONTRACTS = new Contracts(new SnakeYamlCodec());

    private final ToolModule module;
    private final FakeEnvironment environment;
    private String stdin = "";
    private Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    public CliHarness(ToolModule module, Path workingDirectory, Path userHome) {
        this.module = module;
        this.environment = new FakeEnvironment(workingDirectory, userHome);
    }

    public FakeEnvironment environment() {
        return environment;
    }

    public CliHarness stdin(String text) {
        this.stdin = text;
        return this;
    }

    /** The fixed instant of the following runs; {@link #NOW} until set. */
    public CliHarness at(Instant instant) {
        return clock(Clock.fixed(instant, ZoneOffset.UTC));
    }

    /** The clock of the following runs, for one that takes time. */
    public CliHarness clock(Clock clock) {
        this.clock = clock;
        return this;
    }

    public Run run(String executable, String... args) {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        var services = new Cli.Services(environment, new NioTextFiles(), new SnakeYamlCodec(), new GsonJsonCodec(),
                new ByteArrayInputStream(stdin.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8),
                clock, CONTRACTS);
        int exit = Launcher.launch(executable, List.of(args), List.of(module), services);
        return new Run(exit, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    public record Run(int exit, String stdout, String stderr) {

        public Object json() {
            return new GsonJsonCodec().parse(stdout);
        }

        @SuppressWarnings("unchecked")
        public Map<String, Object> jsonObject() {
            return (Map<String, Object>) json();
        }

        /** The problem object on stderr (its last line, after any log lines). */
        @SuppressWarnings("unchecked")
        public Map<String, Object> problem() {
            var lines = stderr.strip().split("\\R");
            return (Map<String, Object>) new GsonJsonCodec().parse(lines[lines.length - 1]);
        }

        @SuppressWarnings("unchecked")
        public List<Map<String, Object>> events() {
            return stdout.lines().map(l -> (Map<String, Object>) new GsonJsonCodec().parse(l)).toList();
        }
    }
}
