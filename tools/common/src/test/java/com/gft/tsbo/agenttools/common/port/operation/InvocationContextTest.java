package com.gft.tsbo.agenttools.common.port.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.port.Environment;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.testing.FakeEnvironment;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InvocationContextTest {

    @TempDir
    Path dir;

    /** A context with only a configuration and an environment. */
    private static InvocationContext context(Config config, Environment environment) {
        return new InvocationContext() {
            @Override
            public InvocationContext in(Workspace workspace) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Config config() {
                return config;
            }

            @Override
            public Optional<Workspace> workspace() {
                return Optional.empty();
            }

            @Override
            public Workspace requireWorkspace() {
                throw new UnsupportedOperationException();
            }

            @Override
            public Environment environment() {
                return environment;
            }

            @Override
            public Logger logger() {
                return Logger.getAnonymousLogger();
            }

            @Override
            public Clock clock() {
                return Clock.systemUTC();
            }

            @Override
            public TextFiles files() {
                throw new UnsupportedOperationException();
            }

            @Override
            public String stdin() {
                throw new UnsupportedOperationException();
            }

            @Override
            public void emit(String event, Object data) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Result callOrStop(String executable, String operationId, Map<String, Object> parameters,
                    Object body) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Object call(String executable, String operationId, Map<String, Object> parameters, Object body) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Map<String, String> graphClasses() {
                return Map.of();
            }

            @Override
            public java.util.Set<String> executables() {
                return java.util.Set.of();
            }

            @Override
            public java.util.List<com.gft.tsbo.agenttools.common.domain.contract.Contract> contracts() {
                return java.util.List.of();
            }
        };
    }

    private FakeEnvironment environment() {
        return new FakeEnvironment(dir, dir);
    }

    @Test
    void theAuthorIsCommonAuthorWhenConfigured() {
        var config = Config.layered(List.of(Map.of("common", Map.of("author", "agent:coder"))));

        assertEquals("agent:coder", context(config, environment().set("USERNAME", "tsbo")).author());
    }

    @Test
    void elseTheUserNameAsAHuman() {
        assertEquals("human:tsbo", context(Config.empty(), environment().set("USERNAME", "tsbo")).author());
        assertEquals("human:pat", context(Config.empty(), environment().set("USER", "pat")).author());
        assertEquals("human:unknown", context(Config.empty(), environment()).author());
    }

    @Test
    void anAgentIsAnAuthorStartingWithAgent() {
        var agent = Config.layered(List.of(Map.of("common", Map.of("author", "agent:meta"))));
        var human = Config.layered(List.of(Map.of("common", Map.of("author", "human:tsbo"))));

        assertEquals(true, context(agent, environment()).actsAsAgent());
        assertEquals(false, context(human, environment()).actsAsAgent());
        assertEquals(false, context(Config.empty(), environment().set("USERNAME", "agent")).actsAsAgent());
    }
}
