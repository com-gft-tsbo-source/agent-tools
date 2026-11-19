package com.gft.tsbo.agenttools.common.port.operation;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.util.Map;

/**
 * What {@code at-template render --task} needs from the Tool owning the Task List. That Tool registers an
 * implementation in {@code META-INF/services}; {@code at-template} finds it with {@link java.util.ServiceLoader},
 * so neither Tool depends on the other at compile time.
 */
public interface TaskPrompts {

    /**
     * The rendered Task as {@code task.*}, {@code group.*}, {@code vars.*}, {@code inputs.*}, with the source of
     * each variable.
     *
     * @param template the rendered {@code template} field, or {@code null}
     * @param group    the Task's Group key
     * @param role     the Task's role, or {@code null}
     */
    record PromptData(Map<String, Object> data, Map<String, String> sources, String template, String group,
                      String role) {
    }

    /** The {@code vars} and the source of each, by key. */
    record Vars(Map<String, Object> values, Map<String, String> sources) {
    }

    /**
     * @param task the Task's ID or Handle
     * @throws ToolException when there is no Workspace or no such Task, or the Task does not render
     */
    PromptData promptData(InvocationContext context, String task);

    /**
     * The {@code vars} of a render without a Task: the Workspace config and the approved Brief above it.
     *
     * @throws ToolException when there is no Workspace
     */
    Vars workspaceVars(InvocationContext context);
}
