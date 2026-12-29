package com.gft.tsbo.agenttools.promptrunner.adapter.doc;

import com.gft.tsbo.agenttools.common.port.MarkdownParser;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.promptrunner.port.Plans;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** {@link Plans} on {@code at-doc}, called in this JVM. */
public final class AtDocPlans implements Plans {

    private static final String AT_DOC = "at-doc";

    private final InvocationContext context;
    private final MarkdownParser markdown;

    public AtDocPlans(InvocationContext context, MarkdownParser markdown) {
        this.context = context;
        this.markdown = markdown;
    }

    @Override
    public List<Plan> approved() {
        var found = (Map<?, ?>) context.call(AT_DOC, "find", Map.of("type", List.of("transformation-plan"),
                "filter", List.of("status = approved")), null);
        var plans = new ArrayList<Plan>();
        for (var item : (List<?>) found.get("documents")) {
            var match = (Map<?, ?>) item;
            String handle = String.valueOf(match.get("handle"));
            var shown = (Map<?, ?>) context.call(AT_DOC, "show", Map.of("document", handle), null);
            plans.add(new Plan(handle, String.valueOf(match.get("title")),
                    markdown.outline(String.valueOf(shown.get("body")))));
        }
        return plans;
    }
}
