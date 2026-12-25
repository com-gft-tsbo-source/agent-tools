package com.gft.tsbo.agenttools.promptrunner.adapter.template;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.promptrunner.port.Prompts;

import java.util.Map;

/** {@link Prompts} on {@code at-template render}, called in this JVM. */
public final class AtTemplatePrompts implements Prompts {

    private final InvocationContext context;

    public AtTemplatePrompts(InvocationContext context) {
        this.context = context;
    }

    @Override
    public Prompt ofTask(String task) {
        var rendered = (Map<?, ?>) context.call("at-template", "render", Map.of("task", task), null);
        return new Prompt(String.valueOf(rendered.get("prompt")),
                rendered.get("template") instanceof String template ? template : null);
    }
}
