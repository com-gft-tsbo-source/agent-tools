package com.gft.tsbo.agenttools.workspace.domain;

/**
 * A ticket to create on a Map.
 *
 * @param agentDriven an errand an Agent drives, else a grilling with the human
 * @param template    the Prompt Template of its Prompt
 * @param brief       the Handle of the Brief it derives from
 * @param blockedBy   the Handle of the ticket that comes first, or {@code null}
 */
public record NewTicket(String map, String title, String question, boolean agentDriven, String template, String brief,
                        String blockedBy) {
}
