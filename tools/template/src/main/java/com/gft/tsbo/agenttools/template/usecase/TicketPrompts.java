package com.gft.tsbo.agenttools.template.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.template.port.Tickets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A ticket's Prompt (Re-scoping P3 and P5 to the Roadmap item 7): the template it is rendered from, its own
 * {@code template} or the default of its kind {@code ticket/<kind>}, and its data under {@code ticket}.
 */
public final class TicketPrompts {

    /** The data key of a ticket's fields. */
    public static final String TICKET = "ticket";
    static final String DETAIL = "detail";
    static final String QUESTION = "## Question";

    /** The template to render and the value of {@code ticket}. */
    public record TicketPrompt(String template, Map<String, Object> data) {
    }

    private final Tickets tickets;

    public TicketPrompts(Tickets tickets) {
        this.tickets = tickets;
    }

    /**
     * @param ref the ticket's Handle or Document ID
     * @throws ToolException rejected (exit 5) for a Detail ticket, which has no Prompt; the owner's failure for
     *                       no such ticket (exit 3) or a Map (exit 2)
     */
    public TicketPrompt prompt(String ref) {
        var ticket = tickets.ticket(ref);
        var fm = ticket.frontmatter();
        var handle = String.valueOf(fm.getOrDefault("handle", ref));
        var kind = String.valueOf(fm.get("kind"));
        if (DETAIL.equals(kind)) {
            throw new ToolException(Problem.rejected(handle + " is a Detail ticket: it records a Detailing and has "
                    + "no Prompt."));
        }
        var data = new LinkedHashMap<String, Object>(fm);
        data.put("driver", ticket.driver());
        data.put("question", question(ticket.body()));
        var partOf = fm.get("refs") instanceof List<?> refs ? refs.stream()
                .filter(r -> r instanceof Map<?, ?> m && "part-of".equals(m.get("rel")))
                .map(r -> (Map<?, ?>) r).findFirst().orElse(null) : null;
        if (partOf != null) {
            var map = tickets.map(String.valueOf(partOf.get("id") != null ? partOf.get("id") : partOf.get("handle")));
            data.put("map", Map.of("handle", map.handle(), "title", map.title()));
        }
        var template = fm.get("template") instanceof String t && !t.isEmpty() ? t : "ticket/" + kind;
        return new TicketPrompt(template, data);
    }

    /** The text of the body's {@code ## Question} section, outside code fences up to the next heading of level 2. */
    static String question(String body) {
        var out = new StringBuilder();
        boolean in = false;
        boolean fenced = false;
        for (var line : body.split("\n", -1)) {
            var trimmed = line.strip();
            if (!fenced && line.startsWith("## ")) {
                if (in) {
                    break;
                }
                in = line.strip().equals(QUESTION);
                continue;
            }
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                fenced = !fenced;
            }
            if (in) {
                out.append(line).append('\n');
            }
        }
        return out.toString().strip();
    }
}
