package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.NotWaiting;
import com.gft.tsbo.agenttools.task.domain.Operations;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.TaskBody;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.port.Tickets.Amending;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The tickets that amend what a Task builds on (Open tickets that amend a Task's inputs items 1 to 5 and 11): one that
 * directly amends a ticket the Task has as an input or names in its own description. While such a ticket is undecided
 * the Task is not ready until the human has triaged the pair: the Task waits for it, or it does not.
 */
final class Amendments {

    static final String RESOLVED = "resolved";
    private static final Pattern HANDLE = Pattern.compile("\\bTICKET-\\d+\\b");
    private static final String TICKET = "ticket";

    /** What the Task List knows of a Task's wait for an undecided ticket. */
    enum Answer {
        OPEN("open"), WAITS("waits"), NOT_WAITING("does not wait");

        private final String text;

        Answer(String text) {
            this.text = text;
        }
    }

    /**
     * A ticket that concerns a Task.
     *
     * @param inputs the tickets it amends that the Task has as an input or names, by Handle
     */
    record Amendment(Amending ticket, List<String> inputs) {

        boolean undecided() {
            return !TicketWaits.DECIDED.contains(ticket.status());
        }

        /** Why the Task is not ready while nobody has triaged it, as {@code start} and {@code show} give it. */
        String reason() {
            return ticket.handle() + " (" + ticket.status() + ") amends " + String.join(", ", inputs)
                    + ", which it builds on, and is not triaged.";
        }
    }

    private final TaskListContext context;

    Amendments(TaskListContext context) {
        this.context = context;
    }

    /** The tickets in every status that concern a Task as stored. */
    List<Amendment> of(Entry t, PlannedOrder order) {
        return of(t, order, a -> true);
    }

    private List<Amendment> of(Entry t, PlannedOrder order, Predicate<Amending> which) {
        var candidates = context.tickets().amending().stream().filter(which).toList();
        if (candidates.isEmpty()) {
            return List.of(); // no Task file is read for nothing
        }
        return of(t.fm(), TaskBody.description(context.tasks().read(t.id()).document().body()), order, candidates);
    }

    /** The tickets that concern a Task with the frontmatter {@code fm} and this description. */
    List<Amendment> of(Map<String, Object> fm, String description, PlannedOrder order) {
        return of(fm, description, order, context.tickets().amending());
    }

    private List<Amendment> of(Map<String, Object> fm, String description, PlannedOrder order,
            List<Amending> candidates) {
        var named = new LinkedHashSet<String>();
        HANDLE.matcher(description).results().forEach(m -> named.add(m.group()));
        var globs = globs(fm, order);
        var found = new ArrayList<Amendment>();
        for (var ticket : candidates) {
            var inputs = ticket.amends().stream().filter(h -> named.contains(h) || matched(h, globs)).toList();
            if (!inputs.isEmpty()) {
                found.add(new Amendment(ticket, inputs));
            }
        }
        return found;
    }

    /** The Task's input globs, rendered; as stored when it does not render. */
    private List<Predicate<Path>> globs(Map<String, Object> fm, PlannedOrder order) {
        List<Map<String, Object>> inputs;
        try {
            inputs = context.render(fm, "", order).maps("inputs");
        } catch (RenderException e) {
            inputs = Entry.maps(fm.get("inputs"));
        }
        return inputs.stream().map(i -> i.get("glob")).filter(String.class::isInstance)
                .map(glob -> TextFiles.matcher((String) glob)).toList();
    }

    private boolean matched(String ticket, List<Predicate<Path>> globs) {
        return !globs.isEmpty() && context.tickets().path(ticket).map(Path::of)
                .filter(path -> globs.stream().anyMatch(g -> g.test(path))).isPresent();
    }

    /**
     * The undecided tickets that hold a Task back until the human has triaged them; none for a finished Task, for
     * a callable one, which is never handed out itself, and for a Quality check, which builds nothing.
     */
    List<Amendment> untriaged(Entry t, PlannedOrder order) {
        if (!t.isTask() || t.callable() || t.state().isFinal() || t.taskStatus().isQualityCheck()) {
            return List.of();
        }
        return of(t, order, a -> !TicketWaits.DECIDED.contains(a.status())).stream()
                .filter(a -> answer(t, a, order) == Answer.OPEN).toList();
    }

    /**
     * A Task that waits for the ticket anyway, since it {@code awaits} it, an input glob matches it or an open Blocker
     * names it, needs no triage.
     */
    private Answer answer(Entry t, Amendment a, PlannedOrder order) {
        String handle = a.ticket().handle();
        if (t.awaits().contains(handle) || matched(handle, globs(t.fm(), order)) || t.openBlockers().stream()
                .anyMatch(b -> HANDLE.matcher(String.valueOf(b.get("question"))).results()
                        .anyMatch(m -> m.group().equals(handle)))) {
            return Answer.WAITS;
        }
        return NotWaiting.of(t.fm(), handle).filter(answer -> holds(answer, a)).isPresent() ? Answer.NOT_WAITING
                : Answer.OPEN;
    }

    /** Whether nothing the answer was given for has changed (item 4); the ticket is read only once it moved. */
    private boolean holds(NotWaiting answer, Amendment a) {
        return answer.covers(a.ticket().amends(), a.inputs()) && (a.ticket().revision() <= answer.revision()
                || History.since(context.tickets().body(a.ticket().handle()), answer.revision()).stream()
                        .map(History::parse).noneMatch(Amendments::changesQuestion));
    }

    /** A line that names {@code question}, or one that does not say what it changed. */
    private static boolean changesQuestion(History.Entry line) {
        return line.isContent() && (!line.isStructured() || line.fields().contains("question"));
    }

    /**
     * One entry of {@code waiting-for-human} per ticket, each with all Tasks not done that are untriaged for it, in
     * whatever Group (item 2).
     *
     * @param due what holds back the Task whose turn it is
     */
    List<Map<String, Object>> waiting(List<Amendment> due, PlannedOrder order) {
        var tasks = new LinkedHashMap<String, List<String>>();
        var inputs = new LinkedHashMap<String, LinkedHashSet<String>>();
        for (var t : order.tasks()) {
            for (var a : untriaged(t, order)) {
                tasks.computeIfAbsent(a.ticket().handle(), k -> new ArrayList<>()).add(t.handle().toString());
                inputs.computeIfAbsent(a.ticket().handle(), k -> new LinkedHashSet<>()).addAll(a.inputs());
            }
        }
        return due.stream().map(Amendment::ticket).map(ticket -> {
            var amended = List.copyOf(inputs.get(ticket.handle()));
            var concerned = List.copyOf(tasks.get(ticket.handle()));
            return Entry.ordered("kind", "triage", TICKET, ticket.handle(), "title", ticket.title(), "ticket-status",
                    ticket.status(), "amends", amended, "tasks", concerned, "reason", "amends "
                            + String.join(", ", amended) + ", on which " + String.join(", ", concerned)
                            + (concerned.size() == 1 ? " builds" : " build")
                            + ": triage whether to wait for it, or decide it");
        }).toList();
    }

    /**
     * What {@code show} tells of a Task not finished: each undecided ticket that concerns it with its answer, and each
     * answer given for a ticket decided since.
     */
    List<Map<String, Object>> shown(Entry t, PlannedOrder order) {
        var shown = new ArrayList<Map<String, Object>>();
        var seen = new LinkedHashSet<String>();
        for (var a : of(t, order, a -> !TicketWaits.DECIDED.contains(a.status())
                || NotWaiting.of(t.fm(), a.handle()).isPresent())) {
            seen.add(a.ticket().handle());
            shown.add(tree(t, a, order, Entry.ordered(TICKET, a.ticket().handle(), "status", a.ticket().status())));
        }
        return shown;
    }

    /** {@code of} with the amended inputs, and the answer with its reason where there is one. */
    private Map<String, Object> tree(Entry t, Amendment a, PlannedOrder order, Map<String, Object> of) {
        of.put("amends", a.inputs());
        var given = NotWaiting.of(t.fm(), a.ticket().handle());
        var answer = a.undecided() && !t.state().isFinal() ? Optional.of(answer(t, a, order))
                : t.awaits().contains(a.ticket().handle()) ? Optional.of(Answer.WAITS)
                : given.map(g -> Answer.NOT_WAITING);
        answer.ifPresent(x -> of.put("answer", x.text));
        if (answer.filter(Answer.NOT_WAITING::equals).isPresent()) {
            given.ifPresent(g -> of.put("reason", g.reason()));
        }
        return of;
    }

    /**
     * The amending tickets a Prompt lists beside the inputs: the resolved ones, and the undecided ones the Task does
     * not wait for, with the reason.
     */
    List<Map<String, Object>> prompted(Entry t, PlannedOrder order) {
        var listed = new ArrayList<Map<String, Object>>();
        for (var a : of(t, order)) {
            var item = Entry.ordered("handle", a.ticket().handle(), "title", a.ticket().title(), "path",
                    a.ticket().path(), "status", a.ticket().status(), "amends", a.inputs());
            if (RESOLVED.equals(a.ticket().status())) {
                listed.add(item);
            } else if (a.undecided() && answer(t, a, order) == Answer.NOT_WAITING) {
                item.put("reason", NotWaiting.of(t.fm(), a.ticket().handle()).orElseThrow().reason());
                listed.add(item);
            }
        }
        return listed;
    }

    /** {@code affected}: every Task the ticket concerns, done ones included, in Planned Order (item 11). */
    Map<String, Object> affected(String ref) {
        var ticket = ticket(ref);
        var order = context.order();
        var tasks = new ArrayList<Map<String, Object>>();
        for (var t : order.tasks()) {
            if (t.isTask() && t.state() != TaskState.CANCELLED) {
                concerned(t, ticket, order).ifPresent(a -> tasks.add(tree(t, a, order, Entry.ordered("task",
                        t.handle().toString(), "title", t.label(), "group", t.group(), "status", t.status()))));
            }
        }
        return Entry.ordered(TICKET, ticket.handle(), "title", ticket.title(), "status", ticket.status(), "amends",
                ticket.amends(), "tasks", tasks);
    }

    private Optional<Amendment> concerned(Entry t, Amending ticket, PlannedOrder order) {
        return of(t, order, a -> a.handle().equals(ticket.handle())).stream().findFirst();
    }

    /** @throws ToolException not found (exit 3); a ticket that amends nothing has no Tasks, so it is one here */
    private Amending ticket(String ref) {
        var found = context.tickets().amending().stream().filter(t -> t.handle().equals(ref) || t.id().equals(ref))
                .findFirst();
        if (found.isPresent()) {
            return found.get();
        }
        var r = context.tasks().references().resolve(List.of(ref)).get(ref);
        if (r == null || !r.isFound() || !TICKET.equals(r.type())) {
            throw new ToolException(Problem.notFound("No ticket " + ref + "."));
        }
        return new Amending(r.id(), r.handle(), String.valueOf(r.title()), "", r.status(),
                r.revision() == null ? 0 : r.revision(), null, List.of());
    }

    /**
     * {@code triage}: for each Task whether it waits for the ticket ({@code awaits}) or not ({@link NotWaiting}), all
     * written or none. An answer replaces an earlier one; one that changes nothing writes nothing.
     *
     * @param asAgent whether an Agent answers, which never says that a Task does not wait (item 5)
     */
    Map<String, Object> triage(String ref, List<String> waits, List<String> notWaiting, String reason,
            boolean asAgent) {
        if (waits.isEmpty() && notWaiting.isEmpty()) {
            throw ToolException.usage("Give the Tasks with --waits, --not-waiting or both.");
        }
        if (!notWaiting.isEmpty() && (reason == null || reason.isBlank())) {
            throw ToolException.usage("--reason is missing; it says why a Task does not wait.");
        }
        if (asAgent && !notWaiting.isEmpty()) {
            throw new ToolException(Problem.rejected("Only the human decides that a Task does not wait; an Agent may "
                    + "only let it wait, with --waits."));
        }
        var ticket = ticket(ref);
        if (TicketWaits.DECIDED.contains(ticket.status())) {
            throw new ToolException(Problem.rejected(ticket.handle() + " is " + ticket.status()
                    + "; there is nothing left to triage."));
        }
        var order = context.order();
        var waiting = tasks(waits);
        var others = tasks(notWaiting);
        waiting.keySet().stream().filter(others::containsKey).findFirst().ifPresent(id -> {
            throw ToolException.usage(waiting.get(id).handle() + " is given with both --waits and --not-waiting.");
        });
        var problems = new ArrayList<String>();
        var changes = new ArrayList<DocumentStore.Change>();
        waiting.values().forEach(t -> check(t, ticket, order, problems).filter(a -> !t.awaits()
                .contains(ticket.handle()) || NotWaiting.of(t.fm(), ticket.handle()).isPresent())
                .ifPresent(a -> changes.add(change(t, ticket, null, "waits for " + ticket.handle()
                        + (reason == null || reason.isBlank() ? "" : ": " + reason.strip())))));
        for (var t : others.values()) {
            var a = check(t, ticket, order, problems);
            if (a.isPresent() && matched(ticket.handle(), globs(t.fm(), order))) {
                problems.add(t.handle() + " has " + ticket.handle() + " itself as an input, so it waits for it.");
            } else if (a.isPresent()) {
                var answer = new NotWaiting(ticket.handle(), ticket.revision(), ticket.amends(), a.get().inputs(),
                        reason.strip());
                if (t.awaits().contains(ticket.handle())
                        || !NotWaiting.of(t.fm(), ticket.handle()).equals(Optional.of(answer))) {
                    changes.add(change(t, ticket, answer, "does not wait for " + ticket.handle() + ": "
                            + reason.strip()));
                }
            }
        }
        if (!problems.isEmpty()) {
            throw new ToolException(Problem.rejected("Nothing was triaged: " + String.join(" ", problems))
                    .with("reasons", problems));
        }
        context.tasks().updateAll(changes);
        return affected(ticket.handle());
    }

    /** The Tasks by Document ID, each once. */
    private Map<String, Entry> tasks(List<String> refs) {
        var tasks = new LinkedHashMap<String, Entry>();
        refs.stream().map(context::task).forEach(t -> tasks.put(t.id(), t));
        return tasks;
    }

    private Optional<Amendment> check(Entry t, Amending ticket, PlannedOrder order, List<String> problems) {
        if (t.state().isFinal()) {
            problems.add(t.handle() + " is " + t.status() + ".");
            return Optional.empty();
        }
        var a = concerned(t, ticket, order);
        if (a.isEmpty()) {
            problems.add(ticket.handle() + " amends nothing " + t.handle() + " builds on.");
        }
        return a;
    }

    /** @param answer that the Task does not wait, or {@code null} when it does */
    private DocumentStore.Change change(Entry t, Amending ticket, NotWaiting answer, String history) {
        return new DocumentStore.Change(t.id(), t.revision(), context.edited(t, Operations.TRIAGE, List.of(), history,
                fm -> {
                    NotWaiting.put(fm, ticket.handle(), answer);
                    var refs = new ArrayList<Object>(Entry.maps(fm.get("refs")));
                    boolean awaited = refs.stream().map(Entry::map).anyMatch(r -> awaits(r, ticket));
                    if (answer != null) {
                        refs.removeIf(r -> awaits(Entry.map(r), ticket));
                    } else if (!awaited) {
                        refs.add(Entry.ordered("id", ticket.id(), "rel", Entry.AWAITS, "handle", ticket.handle()));
                    }
                    fm.put("refs", refs);
                }, null, false));
    }

    private static boolean awaits(Map<String, Object> ref, Amending ticket) {
        return Entry.AWAITS.equals(ref.get("rel"))
                && (ticket.id().equals(ref.get("id")) || ticket.handle().equals(ref.get("id")));
    }
}
