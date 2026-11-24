package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.TypeLoadException;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry.SchemaFile;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Builds the Type Registry from {@code <installation>/types/} and {@code <ws>/.agent-tools/types/}. */
public final class LoadTypes {

    private final TextFiles files;
    private final JsonCodec json;

    public LoadTypes(TextFiles files, JsonCodec json) {
        this.files = files;
        this.json = json;
    }

    /**
     * @param installed the executables of the installed Tools, the possible owners of a type
     * @throws TypeLoadException when a schema is unreadable, the schemas conflict or an owner is not installed
     */
    public TypeRegistry load(Optional<Path> installation, Optional<Workspace> workspace, Set<String> installed) {
        if (installation.isEmpty()) {
            throw new TypeLoadException(List.of("The installation directory is unknown, so the built-in types "
                    + "cannot be found; run the Tool through its launcher."));
        }
        var violations = new ArrayList<String>();
        var schemaFiles = new ArrayList<SchemaFile>();
        read(installation.get().resolve("types"), true, schemaFiles, violations);
        workspace.ifPresent(ws -> read(ws.types(), false, schemaFiles, violations));
        if (!violations.isEmpty()) {
            throw new TypeLoadException(violations);
        }
        return TypeRegistry.build(schemaFiles, installed);
    }

    /**
     * {@link #load}, with conflicting or missing schemas as an internal error (exit 1) listing the violations:
     * every Document command fails until they are fixed.
     */
    public TypeRegistry require(Optional<Path> installation, Optional<Workspace> workspace, Set<String> installed) {
        try {
            return load(installation, workspace, installed);
        } catch (TypeLoadException e) {
            throw new ToolException(Problem.internal(e.getMessage()).with("violations", e.violations()));
        }
    }

    @SuppressWarnings("unchecked")
    private void read(Path dir, boolean builtIn, List<SchemaFile> out, List<String> violations) {
        for (var path : files.list(dir)) {
            String name = path.getFileName().toString();
            if (!name.endsWith(".json")) {
                continue;
            }
            try {
                var tree = json.parse(files.read(path).orElse(""));
                if (tree instanceof Map<?, ?> map) {
                    out.add(new SchemaFile(name, builtIn, (Map<String, Object>) map));
                } else {
                    violations.add(name + ": not a JSON object.");
                }
            } catch (IllegalArgumentException e) {
                violations.add(name + ": not valid JSON: " + e.getMessage());
            }
        }
    }
}
