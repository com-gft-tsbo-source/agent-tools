package com.gft.tsbo.agenttools.workspace.usecase;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.workspace.port.Briefs;
import com.gft.tsbo.agenttools.workspace.port.FactBase;
import com.gft.tsbo.agenttools.workspace.port.NextItem;
import com.gft.tsbo.agenttools.workspace.port.Roadmap;
import com.gft.tsbo.agenttools.workspace.port.Tasks;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Where a Transformation stands (Detailing P6 item 5). */
public final class WorkspaceStatus {

    private final Briefs briefs;
    private final Roadmap roadmap;
    private final Tasks tasks;
    private final NextItem nextItem;
    private final FactBase facts;

    public WorkspaceStatus(Briefs briefs, Roadmap roadmap, Tasks tasks, NextItem nextItem, FactBase facts) {
        this.briefs = briefs;
        this.roadmap = roadmap;
        this.tasks = tasks;
        this.nextItem = nextItem;
        this.facts = facts;
    }

    /** @param kind {@code vars.kind} of the configuration, or {@code null} */
    public Map<String, Object> status(Workspace workspace, String kind) {
        // First, since its housekeeping changes what is counted below.
        var next = next();
        var result = new LinkedHashMap<String, Object>();
        result.put("workspace", workspace.root().toString());
        result.put("kind", kind);
        result.put("tasks", counts());
        result.put("next", next);
        result.put("maps", roadmap.activeMaps());
        result.put("briefs", briefs.unapproved());
        result.put("facts", drift());
        return result;
    }

    private Map<String, Object> next() {
        try {
            return nextItem.next();
        } catch (ToolException e) {
            return Map.of("problem", e.problem().toTree());
        }
    }

    /** {@code null} before the first Scan. */
    private Object drift() {
        try {
            return facts.drift().orElse(null);
        } catch (ToolException e) {
            return Map.of("problem", e.problem().toTree());
        }
    }

    private Map<String, Integer> counts() {
        var statuses = tasks.statuses();
        var byStatus = new TreeMap<String, Integer>();
        statuses.forEach(s -> byStatus.merge(s, 1, Integer::sum));
        var counts = new LinkedHashMap<String, Integer>();
        counts.put("total", statuses.size());
        counts.putAll(byStatus);
        return counts;
    }
}
