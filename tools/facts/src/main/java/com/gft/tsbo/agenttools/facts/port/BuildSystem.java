package com.gft.tsbo.agenttools.facts.port;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Reads the manifests of one build system, all those of a Scan at once, since they name each other. */
public interface BuildSystem {

    /** What a manifest names another build unit for: the attribute {@code via} of {@code depends-on}. */
    enum Via {
        MODULE, PARENT, DEPENDENCY, WORKSPACE, REPLACE, PROJECT_REFERENCE;

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
        }
    }

    /**
     * Another unit a manifest names.
     *
     * @param manifest the path of the other unit's manifest, one of those given
     * @param line     where it is named
     */
    record Edge(String manifest, Via via, int line) {
    }

    /**
     * What a manifest declares.
     *
     * @param name    {@code null} when it declares none
     * @param version {@code null} when it declares none
     */
    record Unit(String name, String version, List<Edge> edges) {

        public Unit {
            edges = List.copyOf(edges);
        }
    }

    /**
     * @param manifests the content of each manifest by path
     * @param warnings  takes the path of a manifest and what is wrong with it
     * @return the unit of every manifest by path; one that cannot be read has a warning and no unit
     */
    Map<String, Unit> read(Map<String, byte[]> manifests, BiConsumer<String, String> warnings);
}
