package com.gft.tsbo.agenttools.common.adapter.system;

import com.gft.tsbo.agenttools.common.port.Environment;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

/** The real process environment. */
public final class SystemEnvironment implements Environment {

    @Override
    public Optional<String> variable(String name) {
        return Optional.ofNullable(System.getenv(name));
    }

    @Override
    public Map<String, String> variables() {
        return System.getenv();
    }

    @Override
    public Path workingDirectory() {
        return Path.of("").toAbsolutePath().normalize();
    }

    @Override
    public Path userHome() {
        return Path.of(System.getProperty("user.home"));
    }
}
