package com.gft.tsbo.agenttools.common.testing;

import com.gft.tsbo.agenttools.common.port.Environment;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** An environment with chosen variables, working directory and home. */
public final class FakeEnvironment implements Environment {

    private final Map<String, String> variables = new LinkedHashMap<>();
    private Path workingDirectory;
    private Path userHome;
    private Path installation = repositoryRoot();

    public FakeEnvironment(Path workingDirectory, Path userHome) {
        this.workingDirectory = workingDirectory.toAbsolutePath().normalize();
        this.userHome = userHome;
    }

    public FakeEnvironment set(String name, String value) {
        variables.put(name, value);
        return this;
    }

    public FakeEnvironment cd(Path dir) {
        workingDirectory = dir.toAbsolutePath().normalize();
        return this;
    }

    @Override
    public Optional<String> variable(String name) {
        return Optional.ofNullable(variables.get(name));
    }

    @Override
    public Map<String, String> variables() {
        return Map.copyOf(variables);
    }

    @Override
    public Path workingDirectory() {
        return workingDirectory;
    }

    @Override
    public Path userHome() {
        return userHome;
    }

    /** Defaults to the repository root, whose {@code types/} and {@code prompts/} mirror {@code dist/}. */
    @Override
    public Optional<Path> installation() {
        return Optional.ofNullable(installation);
    }

    public FakeEnvironment installation(Path dir) {
        installation = dir;
        return this;
    }

    /** The nearest ancestor of the working directory holding {@code WHITELIST.md}; Maven runs tests in a module. */
    public static Path repositoryRoot() {
        for (var dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            if (dir.resolve("WHITELIST.md").toFile().isFile()) {
                return dir;
            }
        }
        return null;
    }
}
