package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.task.domain.Entry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The tickets that concern a Task (Enforcing Preflight and ticket waits in at-task item 8): one it {@code awaits},
 * one an input glob matches, one an open Blocker names by Handle. While such a ticket is unresolved the Task is not
 * ready. Their status is read through the shared ref resolution ({@code at-roadmap resolve}), never written; no edge
 * between the stores is drawn.
 */
final class TicketWaits {

    /** The statuses of a decided ticket; any other is unresolved. */
    static final Set<String> DECIDED = Set.of("resolved", "out-of-scope", "withdrawn");
    private static final String TICKET = "ticket";
    private static final Pattern HANDLE = Pattern.compile("\\bTICKET-\\d+\\b");

    /** Where a ticket concerns the Task: {@code awaits}, an input glob or an open Blocker. */
    enum Via { AWAITS, INPUT, BLOCKER }

    /**
     * One unresolved ticket that concerns a Task.
     *
     * @param source the glob or the Blocker id that names it; empty for {@code awaits}
     */
    record Wait(String ticket, String status, Via via, String source) {

        /** Why the Task is not ready, as {@code start} and {@code show} give it. */
        String reason() {
            return cause() + ".";
        }

        /** {@code {ticket, status, via, source}}, {@code source} only where there is one. */
        Map<String, Object> toTree() {
            var tree = Entry.ordered("ticket", ticket, "status", status, "via", via.name().toLowerCase(Locale.ROOT));
            if (!source.isEmpty()) {
                tree.put("source", source);
            }
            return tree;
        }

        /** The reason without its closing period, as {@code next}'s {@code waiting-for-human} gives it. */
        String cause() {
            return switch (via) {
                case AWAITS -> "awaits " + ticket + " (" + status + ")";
                case INPUT -> "input " + source + " matches " + ticket + " (" + status + ")";
                case BLOCKER -> "its Blocker " + source + " names " + ticket + " (" + status + ")";
            };
        }
    }

    private final TaskListContext context;
    private final Map<String, List<String>> globs = new HashMap<>();

    TicketWaits(TaskListContext context) {
        this.context = context;
    }

    /** The first ticket Handle a text names, such as a Blocker's question. */
    static Optional<String> named(String text) {
        var m = HANDLE.matcher(text);
        return m.find() ? Optional.of(m.group()) : Optional.empty();
    }

    /**
     * The unresolved tickets that concern a Task, one per ticket, {@code awaits} first, then the input globs, then
     * the open Blockers.
     *
     * @param inputs the Task's rendered inputs
     */
    List<Wait> of(Entry t, List<Map<String, Object>> inputs) {
        var candidates = new ArrayList<Wait>();
        t.awaits().forEach(ticket -> candidates.add(new Wait(ticket, null, Via.AWAITS, "")));
        for (var input : inputs) {
            if (input.get("glob") instanceof String glob) {
                globs.computeIfAbsent(glob, context::handlesMatching)
                        .forEach(h -> candidates.add(new Wait(h, null, Via.INPUT, glob)));
            }
        }
        for (var b : t.openBlockers()) {
            var m = HANDLE.matcher(String.valueOf(b.get("question")));
            while (m.find()) {
                candidates.add(new Wait(m.group(), null, Via.BLOCKER, String.valueOf(b.get("id"))));
            }
        }
        if (candidates.isEmpty()) {
            return List.of();
        }
        var resolved = resolve(candidates.stream().map(Wait::ticket).toList());
        var seen = new LinkedHashSet<String>();
        var waits = new ArrayList<Wait>();
        for (var c : candidates) {
            var r = resolved.get(c.ticket());
            if (r == null || !r.isFound() || !TICKET.equals(r.type()) || DECIDED.contains(r.status())
                    || !seen.add(r.handle())) {
                continue;
            }
            waits.add(new Wait(r.handle(), r.status(), c.via(), c.source()));
        }
        return waits;
    }

    /** The tickets a Task {@code awaits} as {@code show} prints them: {@code {ticket, status, decided}}. */
    List<Map<String, Object>> awaits(Entry t) {
        var resolved = resolve(t.awaits());
        var shown = new ArrayList<Map<String, Object>>();
        for (var ticket : t.awaits()) {
            var r = resolved.get(ticket);
            boolean found = r != null && r.isFound();
            String status = found ? r.status() : "missing";
            shown.add(Entry.ordered("ticket", found ? r.handle() : ticket, "status", status,
                    "decided", DECIDED.contains(status)));
        }
        return shown;
    }

    /**
     * The refs {@code {id, rel, handle}} for a Task's {@code awaits}, one per ticket.
     *
     * @throws ToolException when one names no existing ticket (exit 5)
     */
    List<Map<String, Object>> refs(Object raw) {
        var tickets = raw instanceof List<?> l ? l.stream().map(String::valueOf).toList() : List.<String>of();
        var resolved = resolve(tickets);
        var refs = new ArrayList<Map<String, Object>>();
        for (var ticket : tickets) {
            var r = resolved.get(ticket);
            if (r == null || !r.isFound() || !TICKET.equals(r.type())) {
                throw new ToolException(Problem.rejected("awaits names " + ticket + ", which is not a ticket."));
            }
            if (refs.stream().noneMatch(x -> r.id().equals(x.get("id")))) {
                refs.add(Entry.ordered("id", r.id(), "rel", Entry.AWAITS, "handle", r.handle()));
            }
        }
        return refs;
    }

    private Map<String, Resolution> resolve(List<String> refs) {
        return refs.isEmpty() ? Map.of() : context.tasks().references().resolve(refs);
    }
}
