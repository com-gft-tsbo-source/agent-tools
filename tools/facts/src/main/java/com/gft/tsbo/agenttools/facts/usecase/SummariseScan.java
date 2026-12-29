package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.facts.domain.Entity;
import com.gft.tsbo.agenttools.facts.domain.ExtractorId;
import com.gft.tsbo.agenttools.facts.domain.Fact;
import com.gft.tsbo.agenttools.facts.domain.Kind;
import com.gft.tsbo.agenttools.facts.domain.Scan;
import com.gft.tsbo.agenttools.facts.port.ScanStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;

/** {@code summary}: the technical overview of the current Scan, its languages, sizes and build units. */
public final class SummariseScan {

    /** Files counted together. */
    private static final class Sum {

        private long files;
        private long lines;
        private long size;
        private long binary;

        void add(Entity file) {
            files++;
            size += number(file, "size");
            lines += number(file, "line-count");
            binary += Boolean.TRUE.equals(file.attrs().get("binary")) ? 1 : 0;
        }

        private static long number(Entity file, String attribute) {
            return file.attrs().get(attribute) instanceof Number n ? n.longValue() : 0;
        }
    }

    private final ScanStore store;

    public SummariseScan(ScanStore store) {
        this.store = store;
    }

    /** @throws ToolException not found (exit 3) before the first Scan */
    public Map<String, Object> summary() {
        var scan = CurrentScan.of(store);
        var all = new Sum();
        // The unknown language is the key null.
        var byLanguage = new HashMap<String, Sum>();
        for (var file : of(scan, Kind.FILE)) {
            all.add(file);
            byLanguage.computeIfAbsent((String) file.attrs().get("language"), l -> new Sum()).add(file);
        }
        var out = new LinkedHashMap<String, Object>();
        out.put("scan", scan.manifest().id());
        out.put("created", scan.manifest().created());
        out.put("roots", scan.manifest().roots());
        out.put("files", all.files);
        out.put("directories", of(scan, Kind.DIRECTORY).size());
        out.put("size", all.size);
        out.put("lines", all.lines);
        out.put("binary-files", all.binary);
        out.put("languages", languages(byLanguage));
        out.put("build-units", units(scan));
        out.put("extractors", scan.manifest().extractors().stream().skip(1).map(e -> extractor(scan, e)).toList());
        return out;
    }

    private static List<Entity> of(Scan scan, String kind) {
        return scan.entities().stream().filter(e -> e.kind().equals(kind)).toList();
    }

    private static List<Map<String, Object>> languages(Map<String, Sum> byLanguage) {
        var rows = new ArrayList<Map<String, Object>>();
        byLanguage.entrySet().stream().sorted(Comparator
                .comparing((Map.Entry<String, Sum> e) -> e.getValue().size).reversed()
                .thenComparing(Map.Entry::getKey, Comparator.nullsLast(Comparator.naturalOrder()))).forEach(e -> {
                    var row = new LinkedHashMap<String, Object>();
                    row.put("language", e.getKey());
                    row.put("files", e.getValue().files);
                    row.put("lines", e.getValue().lines);
                    row.put("size", e.getValue().size);
                    rows.add(row);
                });
        return rows;
    }

    private static List<Map<String, Object>> units(Scan scan) {
        var files = new HashMap<String, Long>();
        var needs = new HashMap<String, TreeSet<String>>();
        for (var relation : scan.relations()) {
            if (relation.kind().equals(Kind.CONTAINS)) {
                files.merge(relation.from(), 1L, Long::sum);
            } else if (relation.kind().equals(Kind.DEPENDS_ON)) {
                needs.computeIfAbsent(relation.from(), id -> new TreeSet<>())
                        .add(relation.to().substring(Kind.BUILD_UNIT.length() + 1));
            }
        }
        return of(scan, Kind.BUILD_UNIT).stream().map(unit -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", unit.name());
            row.put("build-system", unit.attrs().get("build-system"));
            row.put("path", unit.location().path());
            row.put("version", unit.attrs().get("version"));
            row.put("files", files.getOrDefault(unit.id(), 0L));
            row.put("depends-on", List.copyOf(needs.getOrDefault(unit.id(), new TreeSet<>())));
            return row;
        }).toList();
    }

    private static Map<String, Object> extractor(Scan scan, ExtractorId extractor) {
        var row = new LinkedHashMap<String, Object>();
        row.put("extractor", extractor.text());
        row.put("entities", count(scan.entities().stream(), extractor));
        row.put("relations", count(scan.relations().stream(), extractor));
        return row;
    }

    private static long count(Stream<? extends Fact> facts, ExtractorId extractor) {
        return facts.filter(fact -> extractor.madeFact(fact.extractor())).count();
    }
}
