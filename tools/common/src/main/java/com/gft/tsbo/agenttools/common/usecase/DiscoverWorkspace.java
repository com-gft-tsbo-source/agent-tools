package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.port.Environment;
import com.gft.tsbo.agenttools.common.port.TextFiles;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Finds the Workspace: {@code --workspace} → env {@code AGENT_TOOLS_WORKSPACE} → upward search from
 * the working directory for {@code .agent-tools/}. An explicitly named directory must be a Workspace.
 * The upward search skips the user's home directory, whose {@code ~/.agent-tools/} holds the user
 * configuration, not a Workspace.
 */
public final class DiscoverWorkspace {

    public static final String ENV = "AGENT_TOOLS_WORKSPACE";

    private final Environment environment;
    private final TextFiles files;

    public DiscoverWorkspace(Environment environment, TextFiles files) {
        this.environment = environment;
        this.files = files;
    }

    /**
     * @param flag the {@code --workspace} value, if given
     * @return the Workspace, or empty when the upward search finds none
     * @throws ToolException (usage) when the flag or env var names a directory without {@code .agent-tools/}
     */
    public Optional<Workspace> discover(Optional<String> flag) {
        if (flag.isPresent()) {
            return Optional.of(explicit(flag.get(), "--workspace"));
        }
        var env = environment.variable(ENV).filter(v -> !v.isBlank());
        if (env.isPresent()) {
            return Optional.of(explicit(env.get(), ENV));
        }
        var home = environment.userHome().toAbsolutePath().normalize();
        for (Path dir = environment.workingDirectory(); dir != null; dir = dir.getParent()) {
            if (!dir.equals(home) && files.isDirectory(dir.resolve(Workspace.MARKER))) {
                return Optional.of(new Workspace(dir));
            }
        }
        return Optional.empty();
    }

    /** The usage error for an operation that needs a Workspace when {@link #discover} found none. */
    public static ToolException notFound(Path workingDirectory) {
        return ToolException.usage("No Workspace found: no '" + Workspace.MARKER + "/' directory in "
                + workingDirectory + " or above it. Pass --workspace <dir> or set " + ENV + ".");
    }

    private Workspace explicit(String value, String source) {
        var root = environment.workingDirectory().resolve(value).normalize();
        if (!files.isDirectory(root.resolve(Workspace.MARKER))) {
            throw ToolException.usage(source + " names '" + root + "', which is not a Workspace (it has no '"
                    + Workspace.MARKER + "/' directory).");
        }
        return new Workspace(root);
    }
}
