package com.gft.tsbo.agenttools.facts.adapter.manifest;

import com.gft.tsbo.agenttools.facts.port.BuildSystem.Edge;
import com.gft.tsbo.agenttools.facts.port.BuildSystem.Via;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** What the readers of the build systems share. */
final class Units {

    /** Parses one manifest; whatever it throws means the manifest cannot be read. */
    @FunctionalInterface
    interface Parser<T> {
        T parse(String path, byte[] content) throws Exception;
    }

    private Units() {
    }

    /** Every manifest that can be parsed, by path; the others get a warning. */
    static <T> Map<String, T> parse(Map<String, byte[]> manifests, BiConsumer<String, String> warnings,
                                    Parser<T> parser) {
        var parsed = new LinkedHashMap<String, T>();
        manifests.forEach((path, content) -> {
            try {
                parsed.put(path, parser.parse(path, content));
            } catch (Exception e) {
                var reason = String.valueOf(e.getMessage()).lines().map(String::strip)
                        .filter(l -> !l.isEmpty()).reduce((a, b) -> a + " " + b).orElse("");
                warnings.accept(path, "cannot be read, so its build unit has no declared name, version or depends-on: "
                        + reason);
            }
        });
        return parsed;
    }

    /** The edges of one unit: none to itself, one for each reason and target. */
    static final class Edges {

        private final String from;
        private final List<Edge> edges = new ArrayList<>();

        Edges(String from) {
            this.from = from;
        }

        /** @param manifest the other unit's, or {@code null} for none */
        void add(String manifest, Via via, int line) {
            if (manifest != null && !manifest.equals(from)
                    && edges.stream().noneMatch(e -> e.manifest().equals(manifest) && e.via() == via)) {
                edges.add(new Edge(manifest, via, line));
            }
        }

        List<Edge> list() {
            return edges;
        }
    }

    /** The manifests by the name their units are called by, for looking up who is named. */
    static final class ByName {

        private final Map<String, List<String>> manifests = new LinkedHashMap<>();
        private final BiConsumer<String, String> warnings;

        ByName(BiConsumer<String, String> warnings) {
            this.warnings = warnings;
        }

        void put(String name, String manifest) {
            if (name != null) {
                manifests.computeIfAbsent(name, n -> new ArrayList<>()).add(manifest);
            }
        }

        /** The one manifest of that name, or {@code null}; several get a warning on {@code from}, which names it. */
        String find(String name, String from) {
            var found = manifests.getOrDefault(name, List.of());
            if (found.size() > 1) {
                warnings.accept(from, "names '" + name + "', which several build units are called, so it gets no "
                        + "depends-on for it: " + String.join(", ", found));
            }
            return found.size() == 1 ? found.getFirst() : null;
        }
    }
}
