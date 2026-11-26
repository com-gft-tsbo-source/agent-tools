package com.gft.tsbo.agenttools.wayfinder.adapter.roadmap;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.wayfinder.port.Roadmap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** {@link Roadmap} through {@code at-roadmap import-batch}, called in-process. */
public final class AtRoadmapImports implements Roadmap {

    private final InvocationContext context;

    public AtRoadmapImports(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Batch importBatch(boolean dryRun, List<Imported> documents) {
        var body = new LinkedHashMap<String, Object>();
        body.put("dry-run", dryRun);
        body.put("documents", documents.stream().map(AtRoadmapImports::tree).toList());
        try {
            var answer = (Map<?, ?>) context.call("at-roadmap", "import-batch", Map.of(), body);
            var written = new ArrayList<Written>();
            for (var d : (List<?>) answer.get("documents")) {
                var m = (Map<?, ?>) d;
                written.add(new Written(text(m, "key"), text(m, "handle"), text(m, "renumbered"), text(m, "path")));
            }
            return new Batch(written, Map.of());
        } catch (ToolException e) {
            if (e.problem().exit() != ExitCode.REJECTED
                    || !(e.problem().extensions().get("problem") instanceof Map<?, ?> problem)
                    || !(problem.get("documents") instanceof List<?> refused)) {
                throw e;
            }
            var violations = new LinkedHashMap<String, List<String>>();
            for (var d : refused) {
                var m = (Map<?, ?>) d;
                violations.put(text(m, "key"), ((List<?>) m.get("violations")).stream().map(String::valueOf).toList());
            }
            return new Batch(List.of(), violations);
        }
    }

    private static Map<String, Object> tree(Imported d) {
        var tree = new LinkedHashMap<String, Object>();
        tree.put("key", d.key());
        tree.put("source", d.source());
        tree.put("type", d.type());
        if (d.handle() != null) {
            tree.put("handle", d.handle());
        }
        tree.put("title", d.title());
        tree.put("status", d.status());
        tree.put("fields", d.fields());
        tree.put("refs", d.refs().stream().map(r -> Map.of("rel", r.rel(), "key", r.key())).toList());
        tree.put("body", d.body());
        tree.put("history", d.history().stream().map(h -> Map.of("at", h.at(), "text", h.text())).toList());
        return tree;
    }

    private static String text(Map<?, ?> map, String key) {
        return Objects.toString(map.get(key), "");
    }
}
