package com.gft.tsbo.agenttools.facts.port;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.facts.domain.Scan;
import com.gft.tsbo.agenttools.facts.domain.ScanManifest;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** The Fact Base of a Workspace, {@code <ws>/facts/}. */
public interface ScanStore {

    /**
     * Writes the Scan and makes it the current one, all or nothing: after a failure the previous Scan is current and
     * nothing of the new one is left.
     */
    void write(Scan scan);

    /** The id of the current Scan; empty before the first one. */
    Optional<String> currentId();

    /**
     * What the current Scan was made from, without reading its Facts; empty before the first one.
     *
     * @throws ToolException not found (exit 3) when the current Scan is gone
     */
    Optional<ScanManifest> manifest();

    /** The current Scan with its Facts, as {@link #manifest()}. */
    Optional<Scan> current();

    /** The ids of all Scans, the oldest first. */
    List<String> ids();

    /** Deletes a Scan; one interrupted leaves no half Scan. */
    void delete(String id);

    /** Runs {@code action} while no other process writes the Fact Base; the action may write it. */
    <T> T exclusively(Supplier<T> action);
}
