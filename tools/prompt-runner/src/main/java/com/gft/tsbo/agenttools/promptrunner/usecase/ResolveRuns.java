package com.gft.tsbo.agenttools.promptrunner.usecase;

import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.port.References.Resolution;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@code resolve} for refs to Runs. A Run with a record is answered from it. A well-formed ref to one without is
 * echoed unchecked, as a Stub Owner does: the records stay on the machine that ran them, and a Run has none before
 * it ends. Anything else is missing.
 */
public final class ResolveRuns {

    private final TypeRegistry types;
    private final Optional<RunRecords> records;

    /** @param records empty outside a Workspace */
    public ResolveRuns(TypeRegistry types, Optional<RunRecords> records) {
        this.types = types;
        this.records = records;
    }

    public List<Resolution> resolve(List<String> refs) {
        var own = refs.stream().filter(this::isRun).distinct().toList();
        Map<String, Resolution> found = new HashMap<>();
        if (!own.isEmpty()) {
            records.ifPresent(r -> r.resolve(own).stream().filter(Resolution::isFound)
                    .forEach(a -> found.put(a.ref(), a)));
        }
        return refs.stream().map(ref -> found.containsKey(ref) ? found.get(ref)
                : isRun(ref) ? Resolution.stub(ref, RunRecords.TYPE) : Resolution.missing(ref)).toList();
    }

    private boolean isRun(String ref) {
        return types.typeOf(ref).filter(t -> t.name().equals(RunRecords.TYPE)).isPresent();
    }
}
