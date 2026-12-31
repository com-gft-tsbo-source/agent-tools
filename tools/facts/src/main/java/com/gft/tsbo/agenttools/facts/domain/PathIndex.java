package com.gft.tsbo.agenttools.facts.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds the file or directory of a Scan a rule names by candidate paths, a directory by a slash at the end (Targets of
 * relations by path).
 */
public final class PathIndex {

    /** Every file, and every directory with a slash at its end. */
    private final Set<String> paths;
    private final Map<String, List<String>> byName = new HashMap<>();

    public PathIndex(Collection<String> files, Collection<String> directories) {
        paths = new HashSet<>(files);
        directories.forEach(d -> paths.add(d + "/"));
        paths.stream().sorted().forEach(p -> byName.computeIfAbsent(name(p), n -> new ArrayList<>()).add(p));
    }

    private static String name(String path) {
        return Paths.name(path.endsWith("/") ? path.substring(0, path.length() - 1) : path);
    }

    /**
     * The ids of what the candidates name, seen from {@code file}: none, the one, or several when they are ambiguous.
     *
     * @param candidates tried in order, near the file and anywhere
     * @param near       tried after them, near the file only
     * @param anywhere   whether a candidate without a directory part is looked for anywhere too
     */
    public List<String> find(String file, List<String> candidates, List<String> near, boolean anywhere) {
        var all = new ArrayList<>(candidates);
        all.addAll(near);
        var start = Paths.parent(file).orElse(Paths.ROOT);
        for (var candidate : all) {
            if (relative(candidate) && at(start, candidate, file) instanceof String found) {
                return List.of(id(found));
            }
        }
        for (var directory = Paths.parent(file); directory.isPresent(); directory = Paths.parent(directory.get())) {
            for (var candidate : all) {
                if (!relative(candidate) && at(directory.get(), candidate, file) instanceof String found) {
                    return List.of(id(found));
                }
            }
        }
        for (var candidate : candidates) {
            if (relative(candidate) || !anywhere && candidate.indexOf('/') < 0
                    || !anywhere && candidate.indexOf('/') == candidate.length() - 1) {
                continue;
            }
            var found = byName.getOrDefault(name(candidate), List.of()).stream()
                    .filter(p -> !p.equals(file) && (p.equals(candidate) || p.endsWith("/" + candidate))).toList();
            if (!found.isEmpty()) {
                return found.stream().map(PathIndex::id).toList();
            }
        }
        return List.of();
    }

    private static boolean relative(String candidate) {
        return candidate.startsWith("./") || candidate.startsWith("../");
    }

    /** The path of the candidate below {@code directory}, or {@code null}; a file never names itself. */
    private String at(String directory, String candidate, String file) {
        boolean wantsDirectory = candidate.endsWith("/");
        return Paths.resolve(directory, wantsDirectory ? candidate.substring(0, candidate.length() - 1) : candidate)
                .map(p -> wantsDirectory ? p + "/" : p).filter(p -> !p.equals(file) && paths.contains(p)).orElse(null);
    }

    private static String id(String path) {
        return path.endsWith("/") ? Entity.id(Kind.DIRECTORY, path.substring(0, path.length() - 1))
                : Entity.id(Kind.FILE, path);
    }
}
