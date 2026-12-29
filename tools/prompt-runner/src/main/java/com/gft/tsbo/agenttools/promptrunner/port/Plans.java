package com.gft.tsbo.agenttools.promptrunner.port;

import com.gft.tsbo.agenttools.common.domain.MarkdownOutline;
import java.util.List;

/** The Transformation Plans as {@code next} reads them. */
public interface Plans {

    /** The approved Plans in Handle order; at most one is meant to be there. */
    List<Plan> approved();

    /** @param body the structure of the Plan's body */
    record Plan(String handle, String title, MarkdownOutline body) {
    }
}
