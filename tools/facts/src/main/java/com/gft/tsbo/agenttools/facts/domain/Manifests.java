package com.gft.tsbo.agenttools.facts.domain;

import com.gft.tsbo.agenttools.common.domain.filter.Glob;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The catalogue of manifest files: which file name makes a build unit of which build system. */
public final class Manifests {

    /**
     * @param buildSystem what builds the unit
     * @param builtIn     whether the built-in catalogue says so; only then the manifest is read
     */
    public record Match(String buildSystem, boolean builtIn) {
    }

    private record Entry(Glob glob, Match match) {
    }

    private final List<Entry> entries = new ArrayList<>();

    /**
     * @param builtIn file-name globs with their build system
     * @param added   the same, matched first; the same glob replaces a built-in entry
     */
    public Manifests(Map<String, String> builtIn, Map<String, String> added) {
        added.forEach((glob, system) -> entries.add(new Entry(Glob.of(glob), new Match(system, false))));
        var rest = new LinkedHashMap<>(builtIn);
        rest.keySet().removeAll(added.keySet());
        rest.forEach((glob, system) -> entries.add(new Entry(Glob.of(glob), new Match(system, true))));
    }

    /** What the file is the manifest of; empty for any other file. */
    public Optional<Match> of(String fileName) {
        return entries.stream().filter(e -> e.glob().matches(fileName)).map(Entry::match).findFirst();
    }
}
