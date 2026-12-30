package com.gft.tsbo.agenttools.common.port.operation;

import com.gft.tsbo.agenttools.common.domain.ToolException;
import java.util.Map;

/**
 * What {@code at-template render --task} needs from the Tool owning the Task List. That Tool registers an
 * implementation in {@code META-INF/services}; {@code at-template} finds it with {@link java.util.ServiceLoader},
 * so neither Tool depends on the other at compile time.
 */
public interface TaskPrompts {

    /** The Stage {@code preflight}, whose Prompt includes the Execute Prompt. */
    String PREFLIGHT = "preflight";
    /** The Stage {@code execute}: the Task's own Prompt. */
    String EXECUTE = "execute";
    /** The Stage {@code quality-check}, whose Prompt is its block's template. */
    String QUALITY_CHECK = "quality-check";

    /**
     * The rendered Task as {@code task.*}, {@code group.*}, {@code vars.*}, {@code inputs.*}, with the source of
     * each variable, for the Stage rendered.
     *
     * @param template the Stage's template: the Preflight or Quality-check block's, or the rendered
     *                 {@code template} field; or {@code null}
     * @param group    the Task's Group key
     * @param role     the Stage's role, or {@code null}
     * @param stage    {@link #PREFLIGHT}, {@link #EXECUTE} or {@link #QUALITY_CHECK}
     * @param execute   for the Preflight Stage, the Execute Stage its Prompt includes; else {@code null}
     * @param consulted for a Task awaiting the human, the Prompt of the Stage that consulted, which the Dialogue's
     *                  {@code template} receives rendered as {@code consulted.prompt}; else {@code null}
     * @param reviewed  for a Task whose review an Agent does, the Task's own Prompt, which the review's
     *                  {@code template} receives rendered as {@code review.prompt}, or not at all when it has no
     *                  template; else {@code null}
     */
    record PromptData(Map<String, Object> data, Map<String, String> sources, String template, String group,
                      String role, String stage, Execute execute, PromptData consulted,
                      PromptData reviewed) {

        public PromptData(Map<String, Object> data, Map<String, String> sources, String template, String group,
                String role, String stage, Execute execute) {
            this(data, sources, template, group, role, stage, execute, null, null);
        }
    }

    /** The template and role of the Execute Stage, rendered into a Preflight Prompt as {@code execute}. */
    record Execute(String template, String role) {
    }

    /** The {@code vars} and the source of each, by key. */
    record Vars(Map<String, Object> values, Map<String, String> sources) {
    }

    /**
     * @param task  the Task's ID or Handle
     * @param stage {@link #PREFLIGHT}, {@link #EXECUTE} or {@link #QUALITY_CHECK}, or {@code null} for the Stage the
     *              Task's state calls for
     * @throws ToolException when there is no Workspace or no such Task, the Task does not render, or it has no
     *                       Preflight or Quality check to render (exit 5)
     */
    PromptData promptData(InvocationContext context, String task, String stage);

    /**
     * The {@code vars} of a render without a Task: the Workspace config and the approved Brief above it.
     *
     * @throws ToolException when there is no Workspace
     */
    Vars workspaceVars(InvocationContext context);
}
