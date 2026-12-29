package com.gft.tsbo.agenttools.facts.usecase;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.facts.port.ScanStore;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/** {@code prune}: deletes old Scans, never the current one (Source inventory facts item 5). */
public final class PruneScans {

    private final ScanStore store;

    public PruneScans(ScanStore store) {
        this.store = store;
    }

    /**
     * @param keep how many Scans stay, the current one and the newest others
     * @throws ToolException usage (exit 2) for less than one
     */
    public Map<String, Object> prune(long keep) {
        if (keep < 1) {
            throw ToolException.usage("--keep must be at least 1, not " + keep + ".");
        }
        return store.exclusively(() -> {
            var newestFirst = new LinkedHashSet<String>();
            var ids = store.ids();
            store.currentId().filter(ids::contains).ifPresent(newestFirst::add);
            newestFirst.addAll(ids.reversed());
            var removed = newestFirst.stream().skip(keep).toList();
            removed.forEach(store::delete);
            var out = new LinkedHashMap<String, Object>();
            out.put("kept", ids.size() - removed.size());
            out.put("removed", removed);
            return out;
        });
    }
}
