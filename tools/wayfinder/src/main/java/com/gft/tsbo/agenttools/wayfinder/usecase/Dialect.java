package com.gft.tsbo.agenttools.wayfinder.usecase;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import java.util.List;
import java.util.Map;

/**
 * A dialect of wayfinder Markdown (Detailing the scratch import item 14): where a chart's tickets are and how its
 * files read. It reads each ticket into the neutral shape {@link ImportChart} maps; Decisions so far, the links, the
 * refs and the writes are the same for every dialect.
 */
public interface Dialect {

    /** The directory beside the map that holds the tickets. */
    String tickets();

    /** What the dialect calls a ticket's number, for the violations. */
    String number();

    /** What the dialect calls a ticket's blockers, for the violations. */
    String blockedBy();

    /** Whether tickets are ruled out, each with its line in the map's Out of scope as its reason. */
    boolean rulesOut();

    /** The violations of the map's frontmatter. */
    List<String> map(Map<String, Object> frontmatter);

    /** One ticket file, read. */
    Read ticket(String fileName, String text);

    /**
     * A ticket as read; a part the file does not give or breaks is {@code null}.
     *
     * @param number    the wished Handle's number
     * @param status    {@code open}, {@code resolved} or {@code out-of-scope}
     * @param kind      {@code research}, {@code prototype}, {@code grilling} or {@code errand}
     * @param remark    what the History entry adds to the source, such as the assignee, or {@code null}
     * @param blockedBy the numbers of the tickets blocking it
     * @param body      the body, its Resolution under {@code ## Resolution}
     */
    record Read(Long number, String title, String status, String kind, String remark, List<Long> blockedBy,
            String body, List<String> violations) {

        public Read {
            blockedBy = List.copyOf(blockedBy);
            violations = List.copyOf(violations);
        }
    }

    /** The dialect {@code --dialect} names. */
    static Dialect of(String name, DocumentCodec codec) {
        return switch (name) {
            case "frontmatter" -> new FrontmatterDialect(codec);
            case "scratch" -> new ScratchDialect();
            default -> throw ToolException.usage("The dialect " + name + " is unknown; it is frontmatter or scratch.");
        };
    }
}
