package com.gft.tsbo.agenttools.facts.adapter.manifest;

import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/** Build systems whose manifests give at most a name and a version, no edges. */
public final class DeclaredOnly implements BuildSystem {

    private static final Pattern CMAKE = Pattern.compile(
            "^\\s*project\\s*\\(\\s*\"?([^\\s\")$]+)\"?(?:[^)]*?\\bVERSION\\s+([0-9][0-9.]*))?",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

    @Override
    public Map<String, Unit> read(Map<String, byte[]> manifests, BiConsumer<String, String> warnings) {
        return Units.parse(manifests, warnings, (path, content) -> {
            if (path.endsWith("pyproject.toml")) {
                var entries = TomlLines.of(content);
                var name = Cargo.text(entries, "project", "name");
                var table = name == null ? "tool.poetry" : "project";
                return new Unit(Cargo.text(entries, table, "name"), Cargo.text(entries, table, "version"), List.of());
            }
            if (path.endsWith("CMakeLists.txt")) {
                var project = CMAKE.matcher(new String(content, StandardCharsets.UTF_8));
                return project.find() ? new Unit(project.group(1), project.group(2), List.of())
                        : new Unit(null, null, List.of());
            }
            return new Unit(null, null, List.of());
        });
    }
}
