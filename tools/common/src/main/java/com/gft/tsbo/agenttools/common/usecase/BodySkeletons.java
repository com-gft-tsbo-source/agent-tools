package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.port.TextFiles;
import java.nio.file.Path;
import java.util.List;

/**
 * The body skeletons a new Document starts from, {@code <name>.body.md}, looked up in a Tool's directories (Shared
 * pieces for the roadmap store; Body skeletons read through the file port). A name is a skeleton name, not a type,
 * so a type may have several ({@code review-report.approved}).
 */
public final class BodySkeletons {

    private static final String TITLE = "{{.title}}";

    private final TextFiles files;
    private final List<Path> dirs;

    /** @param dirs where skeletons are looked up, first match wins: the Workspace's types, then the built-in ones */
    public BodySkeletons(TextFiles files, List<Path> dirs) {
        this.files = files;
        this.dirs = List.copyOf(dirs);
    }

    /** The named skeleton with the title filled in, or {@code ""} when no directory has one. */
    public String render(String name, String title) {
        for (var dir : dirs) {
            var text = files.read(dir.resolve(name + ".body.md"));
            if (text.isPresent()) {
                return text.get().replace(TITLE, title);
            }
        }
        return "";
    }
}
