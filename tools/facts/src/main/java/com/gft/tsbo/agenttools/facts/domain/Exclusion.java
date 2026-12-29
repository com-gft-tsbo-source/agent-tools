package com.gft.tsbo.agenttools.facts.domain;

import com.gft.tsbo.agenttools.common.domain.filter.Glob;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** What a Scan leaves out, by path relative to the Workspace root (Scans and build units item 2). */
public final class Exclusion implements Predicate<String> {

    /** Left out wherever they are. */
    private static final Set<String> VERSION_CONTROL = Set.of(".git", ".svn", ".hg");
    /** Left out at the Workspace root: what the Tools write there. */
    private static final Set<String> GENERATED = Set.of(".agent-tools", "facts", "runs");

    private final List<Glob> globs;

    /** @param exclude globs, besides what is always left out */
    public Exclusion(List<String> exclude) {
        globs = exclude.stream().map(Glob::of).toList();
    }

    @Override
    public boolean test(String path) {
        return GENERATED.contains(path) || VERSION_CONTROL.contains(Paths.name(path))
                || globs.stream().anyMatch(g -> g.matches(path) || g.matches(path + "/"));
    }
}
