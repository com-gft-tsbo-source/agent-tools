package com.gft.tsbo.agenttools.common.domain.template;

import java.util.Optional;

/**
 * Supplies the text of a template that {@code {{template "name"}}} calls but the set does not define yet, e.g. a
 * partial found along the Template Search Path. The text is parsed into the set on first use.
 */
@FunctionalInterface
public interface TemplateLoader {

    Optional<String> load(String name);
}
