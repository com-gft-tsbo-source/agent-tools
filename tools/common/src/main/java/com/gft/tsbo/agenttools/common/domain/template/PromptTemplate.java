package com.gft.tsbo.agenttools.common.domain.template;

import com.gft.tsbo.agenttools.common.domain.Document;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A Prompt Template file: optional frontmatter, then the Go template text (Template tool syntax and features).
 * Prompt Templates are not Documents: no ID, no lifecycle, versioned in git.
 *
 * @param role          the role it is written for, or {@code null}
 * @param kinds         the Transformation kinds it supports; empty means all
 * @param requires      data paths that must exist before rendering, e.g. {@code inputs.plan}
 * @param outputs       Document Types it produces, as {@code {type, kind?}}
 * @param agentCommands the Agent Commands it tells the Agent to use, e.g. {@code at-task log}
 */
public record PromptTemplate(String role, List<String> kinds, List<String> requires,
                             List<Map<String, Object>> outputs, List<String> agentCommands, String text) {

    public static final List<String> ROLES = List.of("analyst", "author", "coder", "reviewer", "meta");
    public static final List<String> KINDS = List.of("migration", "creation", "documentation");
    public static final List<String> NAMESPACES = List.of("task", "group", "vars", "inputs");

    public static PromptTemplate of(Document document) {
        var fm = document.frontmatter();
        var outputs = new ArrayList<Map<String, Object>>();
        if (fm.get("outputs") instanceof List<?> list) {
            for (var item : list) {
                if (item instanceof Map<?, ?> map) {
                    var copy = new LinkedHashMap<String, Object>();
                    map.forEach((k, v) -> copy.put(String.valueOf(k), v));
                    outputs.add(copy);
                } else {
                    outputs.add(Map.of("type", String.valueOf(item)));
                }
            }
        }
        return new PromptTemplate(fm.get("role") instanceof String r ? r : null, strings(fm.get("kinds")),
                strings(fm.get("requires")), outputs, strings(fm.get("agent-commands")), document.body());
    }

    /** Problems with the frontmatter's own values. */
    public List<String> check() {
        var problems = new ArrayList<String>();
        if (role != null && !ROLES.contains(role)) {
            problems.add("role '" + role + "' is not one of " + ROLES + ".");
        }
        kinds.stream().filter(k -> !KINDS.contains(k))
                .forEach(k -> problems.add("kind '" + k + "' is not one of " + KINDS + "."));
        requires.stream().filter(r -> !NAMESPACES.contains(r.split("\\.")[0]))
                .forEach(r -> problems.add("requires '" + r + "' is not under " + NAMESPACES + "."));
        return problems;
    }

    /** The output types the template declares. */
    public List<String> outputTypes() {
        return outputs.stream().map(o -> String.valueOf(o.get("type"))).toList();
    }

    private static List<String> strings(Object raw) {
        return raw instanceof List<?> l ? l.stream().map(String::valueOf).toList() : List.of();
    }
}
