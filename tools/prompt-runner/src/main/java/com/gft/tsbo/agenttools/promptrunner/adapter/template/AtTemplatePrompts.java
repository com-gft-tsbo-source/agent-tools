package com.gft.tsbo.agenttools.promptrunner.adapter.template;

import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.promptrunner.domain.RunSubject;
import com.gft.tsbo.agenttools.promptrunner.port.Prompts;

import java.util.Map;

/** {@link Prompts} on {@code at-template render}, called in this JVM. */
public final class AtTemplatePrompts implements Prompts {

    private final InvocationContext context;
    private final RunSubject.Kind kind;

    public AtTemplatePrompts(InvocationContext context, RunSubject.Kind kind) {
        this.kind = kind;
        this.context = context;
    }

    @Override
    public Prompt of(String subject) {
        var rendered = (Map<?, ?>) context.call("at-template", "render", Map.of(kind.field(), subject), null);
        return new Prompt(String.valueOf(rendered.get("prompt")),
                rendered.get("template") instanceof String template ? template : null);
    }
}
