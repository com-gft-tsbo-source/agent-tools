package com.gft.tsbo.agenttools.facts.adapter.manifest;

import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.facts.domain.Paths;
import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/**
 * {@code package.json}: name, version, an edge for each member of its workspaces and for each dependency of any sort,
 * named by package or by path ({@code file:}, {@code link:}, {@code workspace:}).
 */
public final class Npm implements BuildSystem {

    private static final String MANIFEST = "package.json";
    private static final List<String> DEPENDENCIES =
            List.of("dependencies", "devDependencies", "peerDependencies", "optionalDependencies");
    private static final Pattern PATH = Pattern.compile("(?:file:|link:|portal:|workspace:(?=\\.))(.+)");

    private record Package(Map<?, ?> json, Map<String, Integer> lines) {
    }

    private final JsonCodec json;

    public Npm(JsonCodec json) {
        this.json = json;
    }

    @Override
    public Map<String, Unit> read(Map<String, byte[]> manifests, BiConsumer<String, String> warnings) {
        var packages = Units.parse(manifests, warnings, (path, content) -> {
            var text = new String(content, StandardCharsets.UTF_8);
            text = text.startsWith("\uFEFF") ? text.substring(1) : text;
            if (!(json.parse(text) instanceof Map<?, ?> map)) {
                throw new IllegalArgumentException("it is no JSON object.");
            }
            return new Package(map, JsonLines.of(text));
        });
        var byName = new Units.ByName(warnings);
        packages.forEach((path, p) -> byName.put(text(p.json().get("name")), path));
        var units = new LinkedHashMap<String, Unit>();
        packages.forEach((path, p) -> units.put(path, new Unit(text(p.json().get("name")),
                text(p.json().get("version")), edges(path, p, packages, byName))));
        return units;
    }

    private static List<Edge> edges(String path, Package p, Map<String, Package> packages, Units.ByName byName) {
        var edges = new Units.Edges(path);
        var members = new Members(path, MANIFEST, packages.keySet());
        boolean nested = p.json().get("workspaces") instanceof Map<?, ?>;
        Object workspaces = nested ? ((Map<?, ?>) p.json().get("workspaces")).get("packages")
                : p.json().get("workspaces");
        if (workspaces instanceof List<?> globs) {
            for (int i = 0; i < globs.size(); i++) {
                if (globs.get(i) instanceof String glob) {
                    members.add(glob, p.lines().get((nested ? "/workspaces/packages/" : "/workspaces/") + i));
                }
            }
        }
        members.lines().forEach((manifest, line) -> edges.add(manifest, Via.WORKSPACE, line));
        for (var list : DEPENDENCIES) {
            if (p.json().get(list) instanceof Map<?, ?> dependencies) {
                dependencies.forEach((name, version) -> {
                    var named = PATH.matcher(String.valueOf(version));
                    var target = named.matches()
                            ? Paths.resolve(Paths.parent(path).orElseThrow(), named.group(1) + "/" + MANIFEST)
                                    .filter(packages::containsKey).orElse(null)
                            : byName.find(String.valueOf(name), path);
                    edges.add(target, Via.DEPENDENCY, p.lines().getOrDefault("/" + list + "/" + name, 1));
                });
            }
        }
        return edges.list();
    }

    private static String text(Object value) {
        return value instanceof String s && !s.isBlank() ? s : null;
    }
}
