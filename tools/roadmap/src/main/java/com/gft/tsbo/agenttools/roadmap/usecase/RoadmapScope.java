package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.document.Scope;
import java.nio.file.Path;
import java.util.Set;

/** What {@code at-roadmap} reads through {@code common}'s document queries: its Maps and tickets. */
public final class RoadmapScope {

    public static final Scope SCOPE = new Scope(RoadmapPolicy.EXECUTABLE,
            Set.of(RoadmapPolicy.MAP, RoadmapPolicy.TICKET));

    /** The statuses {@code list} leaves out without {@code --all}. */
    public static final Set<String> HIDDEN = Set.of("withdrawn");

    private RoadmapScope() {
    }

    /** The link from one Document file to another, both relative to the Workspace root, with {@code /}. */
    static String link(String from, String to) {
        var parent = Path.of(from).getParent();
        var target = Path.of(to);
        return (parent == null ? target : parent.relativize(target)).toString().replace('\\', '/');
    }
}
