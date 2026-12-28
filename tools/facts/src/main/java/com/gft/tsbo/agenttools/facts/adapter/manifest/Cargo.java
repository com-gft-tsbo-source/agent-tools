package com.gft.tsbo.agenttools.facts.adapter.manifest;

import com.gft.tsbo.agenttools.facts.adapter.manifest.TomlLines.Entry;
import com.gft.tsbo.agenttools.facts.domain.Paths;
import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/**
 * {@code Cargo.toml}: name and version of the package, an edge for each member of its workspace and for each dependency
 * with a path or taken from the workspace.
 */
public final class Cargo implements BuildSystem {

    private static final String MANIFEST = "Cargo.toml";
    /** The tables of dependencies, also per target; group 2 is the dependency when it has a table of its own. */
    private static final Pattern DEPENDENCIES =
            Pattern.compile("(?:target\\..+\\.)?(dependencies|dev-dependencies|build-dependencies)(?:\\.(.+))?");

    @Override
    public Map<String, Unit> read(Map<String, byte[]> manifests, BiConsumer<String, String> warnings) {
        var crates = Units.parse(manifests, warnings, (path, toml) -> TomlLines.of(toml));
        var byName = new Units.ByName(warnings);
        crates.forEach((path, entries) -> byName.put(text(entries, "package", "name"), path));
        var units = new LinkedHashMap<String, Unit>();
        crates.forEach((path, entries) -> units.put(path, new Unit(text(entries, "package", "name"),
                text(entries, "package", "version"), edges(path, entries, crates, byName))));
        return units;
    }

    private static List<Edge> edges(String path, List<Entry> entries, Map<String, List<Entry>> crates,
                                    Units.ByName byName) {
        var edges = new Units.Edges(path);
        var members = new Members(path, MANIFEST, crates.keySet());
        for (var key : List.of("members", "exclude")) {
            entries.stream().filter(e -> e.table().equals("workspace") && e.key().equals(key))
                    .flatMap(e -> e.texts().stream())
                    .forEach(t -> members.add((key.equals("exclude") ? "!" : "") + t.value(), t.line()));
        }
        members.lines().forEach((manifest, line) -> edges.add(manifest, Via.WORKSPACE, line));
        for (var entry : entries) {
            var table = DEPENDENCIES.matcher(entry.table());
            if (!table.matches()) {
                continue;
            }
            // [dependencies.name] path = "…", or in [dependencies]: name = {path = "…"} or name.path = "…"
            boolean own = table.group(2) != null;
            int dot = entry.key().lastIndexOf('.');
            var name = own ? table.group(2) : dot < 0 ? entry.key() : entry.key().substring(0, dot);
            var field = own ? entry.key() : dot < 0 ? null : entry.key().substring(dot + 1);
            var target = field == null ? entry.inline("path") : field.equals("path") ? entry.text() : null;
            if (target != null) {
                edges.add(Paths.resolve(Paths.parent(path).orElseThrow(), target + "/" + MANIFEST)
                        .filter(crates::containsKey).orElse(null), Via.DEPENDENCY, entry.line());
            } else if (field == null ? entry.inlineTrue("workspace")
                    : field.equals("workspace") && entry.raw().equals("true")) {
                edges.add(byName.find(name, path), Via.DEPENDENCY, entry.line());
            }
        }
        return edges.list();
    }

    static String text(List<Entry> entries, String table, String key) {
        return entries.stream().filter(e -> e.table().equals(table) && e.key().equals(key)).map(Entry::text)
                .filter(t -> t != null && !t.isBlank()).findFirst().orElse(null);
    }
}
