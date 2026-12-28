package com.gft.tsbo.agenttools.facts.adapter.manifest;

import com.gft.tsbo.agenttools.facts.domain.Paths;
import com.gft.tsbo.agenttools.facts.port.BuildSystem;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * {@code pom.xml}: the unit is called by its artifactId; edges for modules, the parent and dependencies, those of
 * profiles too. <code>${...}</code> is resolved from the project itself and the properties of the POM and its parents
 * within the Scan.
 */
public final class Maven implements BuildSystem {

    private static final Pattern PROPERTY = Pattern.compile("\\$\\{([^}]+)}");
    private static final int DEPTH = 10;

    /** @param parent the parent's POM within the Scan, or {@code null} */
    private record Pom(String path, XmlTree project, Pom parent) {
    }

    @Override
    public Map<String, Unit> read(Map<String, byte[]> manifests, BiConsumer<String, String> warnings) {
        var projects = Units.parse(manifests, warnings, (path, xml) -> {
            var root = XmlTree.parse(xml);
            if (!root.name().equals("project")) {
                throw new IllegalArgumentException("its root element is <" + root.name() + ">, not <project>.");
            }
            return root;
        });
        var poms = new LinkedHashMap<String, Pom>();
        var parents = parents(projects, warnings);
        projects.keySet().forEach(path -> pom(path, projects, parents, poms, new HashSet<>()));

        var byName = new Units.ByName(warnings);
        poms.values().forEach(pom -> byName.put(coordinates(groupId(pom), artifactId(pom)), pom.path()));
        var units = new LinkedHashMap<String, Unit>();
        projects.keySet().forEach(path -> {
            var pom = poms.get(path);
            units.put(path, new Unit(artifactId(pom), version(pom), edges(pom, poms, byName)));
        });
        return units;
    }

    /** The parent of each POM that has one in the Scan: at its relativePath, else the one of its coordinates. */
    private static Map<String, String> parents(Map<String, XmlTree> projects, BiConsumer<String, String> warnings) {
        var byName = new Units.ByName(warnings);
        projects.forEach((path, project) -> {
            var group = project.text("groupId");
            if (group == null && project.child("parent") != null) {
                group = project.child("parent").text("groupId");
            }
            byName.put(coordinates(group, project.text("artifactId")), path);
        });
        var parents = new HashMap<String, String>();
        projects.forEach((path, project) -> {
            var parent = project.child("parent");
            if (parent == null || parent.text("artifactId") == null) {
                return;
            }
            var relative = parent.child("relativePath") == null ? "../pom.xml" : parent.text("relativePath");
            var near = relative == null ? null : manifest(path, relative, projects);
            if (near == null || !parent.text("artifactId").equals(projects.get(near).text("artifactId"))) {
                near = byName.find(coordinates(parent.text("groupId"), parent.text("artifactId")), path);
            }
            if (near != null) {
                parents.put(path, near);
            }
        });
        return parents;
    }

    private static Pom pom(String path, Map<String, XmlTree> projects, Map<String, String> parents,
                           Map<String, Pom> poms, HashSet<String> below) {
        var known = poms.get(path);
        if (known != null) {
            return known;
        }
        below.add(path);
        var parent = parents.get(path);
        // A POM that is its own ancestor is broken; the circle ends where it closes.
        var pom = new Pom(path, projects.get(path), parent == null || below.contains(parent) ? null
                : pom(parent, projects, parents, poms, below));
        poms.put(path, pom);
        return pom;
    }

    private static List<Edge> edges(Pom pom, Map<String, Pom> poms, Units.ByName byName) {
        var edges = new Units.Edges(pom.path());
        if (pom.parent() != null) {
            edges.add(pom.parent().path(), Via.PARENT, pom.project().child("parent").child("artifactId").line());
        }
        both(pom, "modules", "module").forEach(module ->
                edges.add(manifest(pom.path(), resolve(module.text(), pom), poms), Via.MODULE, module.line()));
        both(pom, "dependencies", "dependency").filter(d -> d.child("artifactId") != null).forEach(dependency ->
                edges.add(byName.find(coordinates(resolve(dependency.text("groupId"), pom),
                        resolve(dependency.text("artifactId"), pom)), pom.path()), Via.DEPENDENCY,
                        dependency.child("artifactId").line()));
        return edges.list();
    }

    /** The elements in the project and in its profiles. */
    private static Stream<XmlTree> both(Pom pom, String list, String element) {
        return Stream.concat(pom.project().all(list, element),
                pom.project().all("profiles", "profile", list, element));
    }

    /** The POM at {@code relative}, a POM or its directory, seen from the POM {@code path}; {@code null} for none. */
    private static String manifest(String path, String relative, Map<String, ?> poms) {
        var target = Paths.resolve(Paths.parent(path).orElseThrow(), relative).orElse(null);
        if (target == null || poms.containsKey(target)) {
            return target;
        }
        var inside = Paths.resolve(target, "pom.xml").orElseThrow();
        return poms.containsKey(inside) ? inside : null;
    }

    private static String coordinates(String groupId, String artifactId) {
        return groupId == null || artifactId == null ? null : groupId + ":" + artifactId;
    }

    private static String artifactId(Pom pom) {
        return resolve(pom.project().text("artifactId"), pom);
    }

    private static String groupId(Pom pom) {
        return resolve(ownOrParents(pom, "groupId"), pom);
    }

    private static String version(Pom pom) {
        return resolve(ownOrParents(pom, "version"), pom);
    }

    private static String ownOrParents(Pom pom, String element) {
        var own = pom.project().text(element);
        var parent = pom.project().child("parent");
        return own != null || parent == null ? own : parent.text(element);
    }

    /** {@code text} with its properties filled in; one that is unknown stays as it is written. */
    private static String resolve(String text, Pom pom) {
        var resolved = text;
        for (int i = 0; i < DEPTH && resolved != null && resolved.contains("${"); i++) {
            resolved = PROPERTY.matcher(resolved).replaceAll(m -> {
                var value = property(m.group(1).strip(), pom);
                return Matcher.quoteReplacement(value == null ? m.group() : value);
            });
        }
        return resolved;
    }

    private static String property(String key, Pom pom) {
        var parent = pom.project().child("parent");
        return switch (key.startsWith("pom.") ? "project." + key.substring(4) : key) {
            case "project.groupId", "groupId" -> ownOrParents(pom, "groupId");
            case "project.version", "version" -> ownOrParents(pom, "version");
            case "project.artifactId", "artifactId" -> pom.project().text("artifactId");
            case "project.parent.groupId" -> parent == null ? null : parent.text("groupId");
            case "project.parent.version" -> parent == null ? null : parent.text("version");
            case "project.parent.artifactId" -> parent == null ? null : parent.text("artifactId");
            default -> {
                for (var at = pom; at != null; at = at.parent()) {
                    var properties = at.project().child("properties");
                    if (properties != null && properties.text(key) != null) {
                        yield properties.text(key);
                    }
                }
                yield null;
            }
        };
    }
}
