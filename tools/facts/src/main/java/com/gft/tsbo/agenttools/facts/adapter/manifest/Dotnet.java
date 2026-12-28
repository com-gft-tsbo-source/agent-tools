package com.gft.tsbo.agenttools.facts.adapter.manifest;

import com.gft.tsbo.agenttools.facts.domain.Paths;
import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

/** {@code *.csproj}: AssemblyName, Version and an edge for each ProjectReference. A {@code *.sln} declares nothing. */
public final class Dotnet implements BuildSystem {

    @Override
    public Map<String, Unit> read(Map<String, byte[]> manifests, BiConsumer<String, String> warnings) {
        var solutions = new LinkedHashMap<String, Unit>();
        var projects = new LinkedHashMap<String, byte[]>();
        manifests.forEach((path, content) -> {
            if (path.endsWith(".sln")) {
                solutions.put(path, new Unit(null, null, List.of()));
            } else {
                projects.put(path, content);
            }
        });
        var units = Units.parse(projects, warnings, (path, xml) -> unit(path, XmlTree.parse(xml), projects));
        units.putAll(solutions);
        return units;
    }

    private static Unit unit(String path, XmlTree project, Map<String, byte[]> projects) {
        var edges = new Units.Edges(path);
        project.all("ItemGroup", "ProjectReference").filter(r -> r.attribute("Include") != null).forEach(reference -> {
            for (var include : reference.attribute("Include").split(";")) {
                Paths.resolve(Paths.parent(path).orElseThrow(), include.strip()).ifPresent(target ->
                        edges.add(written(target, projects), Via.PROJECT_REFERENCE, reference.line()));
            }
        });
        return new Unit(declared(project, "AssemblyName"), declared(project, "Version"), edges.list());
    }

    /** A property the project declares as a plain text. */
    private static String declared(XmlTree project, String property) {
        return project.all("PropertyGroup", property).map(XmlTree::text)
                .filter(t -> !t.isEmpty() && !t.contains("$(")).findFirst().orElse(null);
    }

    /** The path as the file system writes it; projects made on Windows need not keep to the case. */
    private static String written(String target, Map<String, byte[]> projects) {
        if (projects.containsKey(target)) {
            return target;
        }
        var same = projects.keySet().stream()
                .filter(p -> p.toLowerCase(Locale.ROOT).equals(target.toLowerCase(Locale.ROOT))).toList();
        return same.size() == 1 ? same.getFirst() : null;
    }
}
