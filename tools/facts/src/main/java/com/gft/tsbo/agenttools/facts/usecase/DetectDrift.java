package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.facts.domain.Exclusion;
import com.gft.tsbo.agenttools.facts.port.ScanStore;
import com.gft.tsbo.agenttools.facts.port.SourceTree;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * {@code status}: how the sources drifted from the current Scan (Source inventory facts item 5). Roots and exclusions
 * are those the Scan was made with, so a changed configuration is no drift.
 */
public final class DetectDrift {

    private final SourceTree sources;
    private final ScanStore store;

    public DetectDrift(SourceTree sources, ScanStore store) {
        this.sources = sources;
        this.store = store;
    }

    public Map<String, Object> status() {
        var manifest = store.manifest();
        if (manifest.isEmpty()) {
            return Collections.singletonMap("scan", null);
        }
        var scan = manifest.get();
        var warnings = new LinkedHashSet<String>();
        var unreadable = new ArrayList<String>();
        var found = files(scan.roots(), new Exclusion(scan.exclude()), warnings, unreadable);
        var changed = new ArrayList<String>();
        var added = new ArrayList<String>();
        int unchanged = 0;
        for (var file : found) {
            var before = scan.files().get(file);
            if (before == null) {
                added.add(file);
                continue;
            }
            try {
                if (sources.content(file).hash().equals(before)) {
                    unchanged++;
                } else {
                    changed.add(file);
                }
            } catch (IOException e) {
                warnings.add(file + " cannot be read, so whether it changed is unknown.");
            }
        }
        var removed = scan.files().keySet().stream().filter(file -> !found.contains(file)
                && unreadable.stream().noneMatch(path -> file.equals(path) || file.startsWith(path + "/"))).toList();
        var out = new LinkedHashMap<String, Object>();
        out.put("scan", scan.id());
        out.put("created", scan.created());
        out.put("drift", !(changed.isEmpty() && added.isEmpty() && removed.isEmpty()));
        out.put("unchanged", unchanged);
        out.put("changed", changed);
        out.put("added", added);
        out.put("removed", removed);
        out.put("warnings", List.copyOf(warnings));
        return out;
    }

    private TreeSet<String> files(List<String> roots, Exclusion excluded, LinkedHashSet<String> warnings,
                                  List<String> unreadable) {
        var files = new TreeSet<String>();
        for (var root : roots) {
            if (excluded.test(root)) {
                continue;
            }
            var refusal = sources.refusal(root);
            if (refusal != null) {
                warnings.add("The root '" + root + "' " + refusal + ".");
                continue;
            }
            var listing = sources.list(root, excluded);
            files.addAll(listing.files());
            for (var path : listing.unreadable()) {
                unreadable.add(path);
                warnings.add(path + " cannot be read, so whether it changed is unknown.");
            }
        }
        return files;
    }
}
