package com.gft.tsbo.agenttools.roadmap.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex.Entry;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.usecase.Lease;
import com.gft.tsbo.agenttools.roadmap.domain.Operations;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Scoping a Roadmap (The roadmap contract items 6, 8 and 14; Detailing the roadmap scope commands): ruling a ticket
 * out, withdrawing an obsolete one, and reaching a Map's Destination, which only a human does. Each leaves the
 * ticket or Map frozen.
 */
public final class Scoping {

    private final Writes writes;

    public Scoping(Writes writes) {
        this.writes = writes;
    }

    /**
     * Moves an open ticket, or a claimed one of the Run, to {@code out-of-scope} with its reason; a claimed ticket's
     * Lease ends.
     *
     * @throws ToolException usage (exit 2) for a blank reason or a Map; rejected (exit 5) for a ticket neither open
     *                       nor claimed; conflict (exit 4) for another Run or a stale revision
     */
    public Map<String, Object> ruleOut(String ticket, long revision, String reason, String run) {
        requireReason(reason);
        var stored = writes.read(ticket, RoadmapPolicy.TICKET, "rule-out", "reach");
        var handle = stored.entry().handle().toString();
        writes.refuseToolFieldEdits(stored);
        var fm = stored.document().frontmatter();
        var claimed = Claims.LEASE.claimed(fm);
        if (claimed) {
            Claims.LEASE.checkRelease(handle, fm, run);
        } else if (!"open".equals(fm.get("status"))) {
            throw new ToolException(Problem.rejected(handle + " is " + fm.get("status") + "; only an open or "
                    + "claimed ticket is ruled out. Nothing was written."));
        }
        var from = claimed ? "claimed" : "open";
        var recorded = fm.get(Lease.RUN) instanceof String r ? r : run;
        return writes.written(writes.store().update(handle, revision, document -> {
            var next = new LinkedHashMap<>(document.frontmatter());
            Claims.LEASE.end(next);
            next.put("status", "out-of-scope");
            next.put("reason", reason.strip());
            return new Document(next, History.append(document.body(), writes.now(), revision + 1, writes.author(),
                    recorded, from, "out-of-scope", Operations.RULE_OUT, List.of(), "ruled out: " + reason.strip()));
        }));
    }

    /**
     * Withdraws an open ticket a decision has made obsolete, with its reason.
     *
     * @throws ToolException usage (exit 2) for a blank reason or a Map; rejected (exit 5) for a ticket that is not
     *                       open; conflict (exit 4) for a stale revision
     */
    public Map<String, Object> withdraw(String ticket, long revision, String reason) {
        requireReason(reason);
        var stored = writes.read(ticket, RoadmapPolicy.TICKET, "ticket withdraw", "reach");
        var handle = stored.entry().handle().toString();
        writes.refuseToolFieldEdits(stored);
        var status = stored.document().frontmatter().get("status");
        if (!"open".equals(status)) {
            throw new ToolException(Problem.rejected(handle + " is " + status + "; only an open ticket is "
                    + "withdrawn. Nothing was written."));
        }
        return writes.written(writes.store().update(handle, revision, document -> {
            var next = new LinkedHashMap<>(document.frontmatter());
            next.put("status", "withdrawn");
            next.put("reason", reason.strip());
            return new Document(next, History.append(document.body(), writes.now(), revision + 1, writes.author(),
                    null, "open", "withdrawn", Operations.TICKET_WITHDRAW, List.of(), "withdrawn: " + reason.strip()));
        }));
    }

    /**
     * Reaches an active Map's Destination: {@code reached} and frozen; its open tickets stay, frozen as well, and
     * are named in {@code left-open}.
     *
     * @param byAgent whether an Agent acts; reaching a Destination is a human decision
     * @throws ToolException rejected (exit 5) for an Agent, a reached Map or one with a claimed ticket; usage
     *                       (exit 2) for a ticket; conflict (exit 4) for a stale revision
     */
    public Map<String, Object> reach(String map, long revision, boolean byAgent) {
        if (byAgent) {
            throw new ToolException(Problem.rejected("Reaching a Destination is a human decision; an Agent does not "
                    + "reach " + map + ". Nothing was written."));
        }
        var stored = writes.read(map, RoadmapPolicy.MAP, "reach", "rule-out");
        var handle = stored.entry().handle().toString();
        writes.refuseToolFieldEdits(stored);
        if (RoadmapPolicy.frozen(stored.document().frontmatter())) {
            throw new ToolException(Problem.rejected(handle + " is reached already. Nothing was written."));
        }
        var tickets = new Claims.Graph(List.copyOf(writes.store().index().entries())).ticketsOf(stored.entry());
        var claimed = handles(tickets, "claimed");
        if (!claimed.isEmpty()) {
            throw new ToolException(Problem.rejected(handle + " has claimed tickets: " + String.join(", ", claimed)
                    + "; resolve, rule out or release them first (recover releases expired Leases). Nothing was "
                    + "written.").with("claimed", claimed));
        }
        var written = writes.written(writes.store().update(handle, revision, document -> {
            var next = new LinkedHashMap<>(document.frontmatter());
            next.put("status", "reached");
            return new Document(next, History.append(document.body(), writes.now(), revision + 1, writes.author(),
                    null, "active", "reached", Operations.REACH, List.of(), "reached"));
        }));
        written.put("left-open", handles(tickets, "open"));
        return written;
    }

    private static List<String> handles(List<Entry> tickets, String status) {
        return tickets.stream().filter(t -> status.equals(t.frontmatter().get("status")))
                .map(t -> t.handle().toString()).toList();
    }

    private static void requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw ToolException.usage("--reason must not be empty: it says why the ticket leaves the Roadmap.");
        }
    }
}
