package com.gft.tsbo.agenttools.wayfinder.usecase;

import com.gft.tsbo.agenttools.wayfinder.domain.ScratchTicket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * {@code --dialect scratch} (Detailing the scratch import items 1 to 13): upstream wayfinder's local tracker,
 * {@code .scratch/<effort>/map.md} without frontmatter and each ticket in {@code issues/NN-slug.md}, titled by its H1,
 * with {@code Type:}, {@code Status:} and {@code Blocked by:} lines above its first section and its answer under
 * {@code ## Answer}.
 */
final class ScratchDialect implements Dialect {

    private static final Pattern FILE = Pattern.compile("^(\\d+)-.*\\.md$");
    private static final Set<String> TYPES = Set.of("research", "prototype", "grilling", "task");
    private static final Set<String> OPEN = Set.of("claimed", "needs-triage", "needs-info", "ready-for-agent",
            "ready-for-human");

    @Override
    public String tickets() {
        return "issues";
    }

    @Override
    public String number() {
        return "number";
    }

    @Override
    public String blockedBy() {
        return "Blocked by";
    }

    @Override
    public boolean rulesOut() {
        return true;
    }

    @Override
    public List<String> map(Map<String, Object> frontmatter) {
        return List.of();
    }

    @Override
    public Read ticket(String fileName, String text) {
        var violations = new ArrayList<String>();
        var ticket = ScratchTicket.parse(text);
        ticket.twice().forEach(key -> violations.add("has more than one " + key + ": line"));
        Long number = null;
        var name = FILE.matcher(fileName);
        if (name.matches()) {
            number = Long.parseLong(name.group(1));
        } else {
            violations.add("the file name is not NN-slug.md");
        }
        if (ticket.title() == null) {
            violations.add("has no H1");
        }
        String kind = null;
        var type = ticket.headers().get(ScratchTicket.TYPE);
        if (type == null) {
            violations.add("has no Type: line");
        } else if (TYPES.contains(type)) {
            kind = "task".equals(type) ? "errand" : type;
        } else {
            violations.add("Type: " + type + " is unknown; it is research, prototype, grilling or task");
        }
        String status = null;
        String remark = null;
        var given = ticket.headers().get(ScratchTicket.STATUS);
        if ("resolved".equals(given)) {
            status = "resolved";
            if (!ticket.answer()) {
                violations.add("is resolved without a ## Answer");
            }
        } else if ("wontfix".equals(given)) {
            status = "out-of-scope";
        } else if (given == null || given.isEmpty() || OPEN.contains(given)) {
            status = "open";
            if (given != null && !given.isEmpty()) {
                remark = "status: " + given;
            }
            if (ticket.answer()) {
                violations.add("is open but has a ## Answer");
            }
        } else {
            violations.add("Status: " + given + " is unknown; it is resolved, wontfix, claimed, needs-triage, "
                    + "needs-info, ready-for-agent or ready-for-human, or absent");
        }
        var blockedBy = new ArrayList<Long>();
        var blockers = ticket.headers().getOrDefault(ScratchTicket.BLOCKED_BY, "");
        if (!blockers.isBlank()) {
            for (var part : blockers.split(",", -1)) {
                if (part.strip().matches("\\d+")) {
                    blockedBy.add(Long.parseLong(part.strip()));
                } else {
                    violations.add("Blocked by " + part.strip() + " is no number");
                }
            }
        }
        return new Read(number, ticket.title(), status, kind, remark, blockedBy, ticket.body(), violations);
    }
}
