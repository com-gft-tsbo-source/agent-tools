package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Durations;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.task.domain.Consult;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.EntryFields;
import com.gft.tsbo.agenttools.task.domain.Items;
import com.gft.tsbo.agenttools.task.domain.Operations;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.QualityCheck;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.domain.TaskStatus;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Sets and iteration, inside {@code next} and {@code ready}: Sets are produced into frozen snapshots
 * ({@code <file>.items.<n>.jsonl}), Loops are expanded into Instance Tasks, Sets and Loops, Update Tasks produce
 * a new snapshot. {@code static} Sets come first; everything else happens when the walk through Planned Order
 * reaches it, before any ready Task further down.
 */
final class Iteration {

    /** A production or expansion that failed; {@code next} stops with it. */
    private static final class Failure extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Failure(String message) {
            super(message, null, false, false);
        }
    }

    private final TaskListContext context;
    private final TaskReadiness readiness;

    Iteration(TaskListContext context, TaskReadiness readiness) {
        this.context = context;
        this.readiness = readiness;
    }

    /**
     * Produces the static Sets, then walks Planned Order and handles every reachable Set, Loop and Update Task
     * until a ready Task comes first.
     *
     * @param scope the entries looked at, those of the Group {@code next} is limited to
     * @return a stop (exit 10) when a production or expansion failed
     */
    Optional<Result> advance(Predicate<Entry> scope) {
        for (var e : context.order().tasks()) {
            if (scope.test(e) && e.isSet() && e.state() == TaskState.OPEN && "static".equals(e.fm().get("mode"))
                    && e.openBlockers().isEmpty()) {
                var failure = attempt(e, () -> produceAndClose(e));
                if (failure.isPresent()) {
                    return failure;
                }
            }
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            var entries = context.entries();
            var order = new PlannedOrder(entries);
            var byId = context.byIdOrHandle(entries);
            for (var e : order.tasks()) {
                if (!scope.test(e) || e.state() != TaskState.OPEN || !e.openBlockers().isEmpty()) {
                    continue;
                }
                boolean pending = e.isSet() || e.isLoop() || (e.isTask() && e.string("update").isPresent());
                var turn = readiness.turn(e, byId, order);
                if (e.isTask() && turn.filter(triage -> !triage.isEmpty()).isPresent()) {
                    return Optional.empty(); // next stops at it for its triage, so nothing after it runs
                }
                boolean ready = turn.isPresent();
                if (!pending) {
                    if (ready && !e.callable()) {
                        return Optional.empty();
                    }
                    continue;
                }
                if (!ready) {
                    continue;
                }
                var failure = attempt(e, () -> {
                    if (e.isSet()) {
                        produceAndClose(e);
                    } else if (e.isLoop()) {
                        expand(e, order);
                    } else {
                        update(e, byId);
                    }
                });
                if (failure.isPresent()) {
                    return failure;
                }
                changed = true;
                break;
            }
        }
        return Optional.empty();
    }

    /** Runs a step; a failure counts an attempt (a Blocker above the limit) and stops {@code next} with exit 10. */
    private Optional<Result> attempt(Entry e, Runnable step) {
        try {
            step.run();
            return Optional.empty();
        } catch (RuntimeException f) {
            // Any failure of a production or expansion is a Failed Run of the entry, never exit 1.
            String reason = f.getMessage();
            long attempts = e.counter("attempts") + 1;
            boolean blocked = attempts > context.settings().attemptsLimit();
            var current = context.entry(e.id());
            context.change(current, current.revision(), Operations.FAIL, "failed: " + reason, fm -> {
                fm.put("attempts", attempts);
                if (blocked) {
                    fm.put("blockers", context.withBlocker(Entry.maps(fm.get("blockers")), "at-task",
                            "Failed " + attempts + " times: " + reason));
                }
            }, null, false);
            var data = new LinkedHashMap<String, Object>();
            data.put("failed", e.handle().toString());
            data.put("reason", reason);
            data.put("attempts", attempts);
            data.put("blocked", blocked);
            return Optional.of(Result.stopped(StopReason.WAITING_FOR_HUMAN, data));
        }
    }

    // --- Sets

    private void produceAndClose(Entry set) {
        String history;
        if ("dynamic".equals(set.fm().get("mode"))) {
            history = "passed; a dynamic Set is produced for every Loop expansion";
        } else {
            var snapshot = produce(set, Map.of());
            history = snapshot.summary();
        }
        var current = context.entry(set.id());
        context.change(current, current.revision(), Operations.PRODUCE, history,
                fm -> fm.put("status", TaskState.DONE.text()), null, false);
    }

    /** One frozen calculation of a Set. */
    record Snapshot(int number, List<Map<String, Object>> items, String summary) {
    }

    /**
     * Calculates the Set's items in its scope plus {@code extra} (a Loop round's values) and freezes them.
     *
     * @throws Failure when the generator fails
     */
    Snapshot produce(Entry set, Map<String, Object> extra) {
        var stored = context.tasks().read(set.id());
        var fm = stored.document().frontmatter();
        var group = context.order().group(set.group()).orElse(null);
        var generator = Entry.map(context.renderer().renderValue(fm, group, fm.get("generator"), extra,
                "generator"));
        String format = fm.get("format") instanceof String f ? f : "lines";
        String separator = fm.get("separator") instanceof String s ? s : "newline";
        List<Map<String, Object>> items;
        String how;
        if (generator.get("list") instanceof List<?> list) {
            items = new ArrayList<>();
            for (var value : list) {
                items.add(value instanceof Map<?, ?> ? Entry.map(value) : Map.of("value", String.valueOf(value)));
            }
            how = "list";
        } else if (generator.get("template") instanceof String text) {
            items = Items.parse(text, "lines", "newline", context.json()::parse);
            how = "template";
        } else if (generator.get("outputs-of") instanceof String loopRef) {
            var loop = context.tasks().index().find(loopRef).map(Entry::new)
                    .filter(Entry::isLoop).orElseThrow(() -> new Failure("outputs-of " + loopRef + " is not a Loop."));
            items = context.outputsOf(loop, context.order());
            how = "outputs-of " + loop.handle();
        } else {
            String script = script(generator, fm, group, extra);
            var outcome = context.shell().run(context.settings().shell(), script, context.workspace().root(),
                    timeout(fm.get("timeout")));
            if (outcome.timedOut()) {
                throw new Failure("the generator timed out: " + script);
            }
            if (outcome.exit() != 0) {
                throw new Failure("the generator exited " + outcome.exit() + ": " + script
                        + (outcome.stderr().isBlank() ? "" : " — " + outcome.stderr().strip()));
            }
            try {
                items = Items.parse(outcome.stdout(), format, separator, context.json()::parse);
            } catch (IllegalArgumentException e) {
                throw new Failure("the generator's output is not " + format + ": " + e.getMessage());
            }
            how = "command " + script + ", exit 0";
        }
        var lines = new StringBuilder();
        items.forEach(item -> lines.append(context.json().write(item)).append('\n'));
        int number = snapshots(set).size() + 1;
        context.files().write(snapshotPath(set, number), lines.toString());
        String summary = "produced snapshot " + number + ": " + items.size() + " items via " + how + ", "
                + sha256(lines.toString());
        return new Snapshot(number, items, summary);
    }

    private String script(Map<String, Object> generator, Map<String, Object> setFm, Entry group,
            Map<String, Object> extra) {
        if (generator.get("command") instanceof String command) {
            return command;
        }
        Object task = generator.get("task");
        if (task instanceof Map<?, ?> inline && inline.get("command") instanceof String command) {
            return command;
        }
        if (task instanceof String ref) {
            var callable = context.tasks().index().find(ref).map(Entry::new)
                    .orElseThrow(() -> new Failure("generator task " + ref + " does not exist."));
            if (!callable.callable() || !(callable.fm().get("command") instanceof String command)) {
                throw new Failure("generator task " + callable.handle() + " is not a callable Command Task.");
            }
            // Rendered in the Set's scope: Group vars, enclosing Loop values, Set vars.
            return String.valueOf(context.renderer().renderValue(setFm, group, command, extra, "generator task"));
        }
        throw new Failure("the generator names none of command, task, template, list, outputs-of.");
    }

    private List<Path> snapshots(Entry set) {
        return context.snapshots(set);
    }

    private Path snapshotPath(Entry set, int number) {
        var base = context.workspace().root().resolve(set.index().path());
        return base.resolveSibling(base.getFileName().toString().replaceFirst("\\.md$", "") + ".items." + number
                + ".jsonl");
    }

    /** The items of the Set's latest snapshot. */
    List<Map<String, Object>> latest(Entry set) {
        int number = snapshots(set).size();
        if (number == 0) {
            throw new Failure(set.handle() + " has no snapshot yet.");
        }
        var text = context.files().read(snapshotPath(set, number)).orElse("");
        return Items.parse(text, "jsonl", null, context.json()::parse);
    }

    private static Duration timeout(Object raw) {
        if (raw == null) {
            return null;
        }
        return Durations.parse(raw).orElseThrow(() -> new Failure("timeout '" + raw
                + "' is not a number of seconds, or like 30s, 10m, 1h."));
    }

    // --- Loops

    private void expand(Entry loop, PlannedOrder order) {
        var stored = context.tasks().read(loop.id());
        var fm = stored.document().frontmatter();
        var group = order.group(loop.group()).orElse(null);
        var outer = Entry.map(Entry.map(fm.get("iteration")).get("vars"));
        var forEach = Entry.map(fm.get("for-each"));
        String setRef = String.valueOf(context.renderer().renderValue(fm, group, forEach.get("set"), outer,
                "for-each.set"));
        var set = context.tasks().index().find(setRef).map(Entry::new).filter(Entry::isSet)
                .orElseThrow(() -> new Failure("for-each names " + setRef + ", which is not a Set."));
        List<Map<String, Object>> items;
        if ("dynamic".equals(set.fm().get("mode"))) {
            var snapshot = produce(set, outer);
            appendHistory(set, snapshot.summary() + " for " + loop.handle());
            items = snapshot.items();
        } else {
            items = latest(set);
        }
        String as = forEach.get("as") instanceof String a ? a : "item";
        int batch = forEach.get("batch") instanceof Number n ? n.intValue() : 0;
        String batchAs = forEach.get("batch-as") instanceof String b ? b : "items";
        String indexAs = forEach.get("index-as") instanceof String i ? i : "index";
        var kept = new ArrayList<Map<String, Object>>();
        for (var item : items) {
            if (keep(fm, group, forEach.get("filter"), merged(outer, Map.of(as, item)))) {
                kept.add(item);
            }
        }
        var rounds = Items.rounds(kept, batch);
        var steps = Entry.maps(fm.get("do"));
        // All steps are checked, recursively, before the first instance exists: a failure creates nothing.
        var problems = EntryFields.checkSteps(steps, loop.handle().toString());
        if (!problems.isEmpty()) {
            throw new Failure(String.join(" ", problems));
        }
        int total = rounds.size() * steps.size();
        double gap = gapAfter(loop, order);
        int position = 0;
        var created = new ArrayList<String>();
        try {
            for (int r = 0; r < rounds.size(); r++) {
                var round = new LinkedHashMap<String, Object>(outer);
                var items0 = rounds.get(r);
                if (batch > 0) {
                    round.put(batchAs, items0);
                } else {
                    round.put(as, items0.get(0));
                }
                round.put(indexAs, (long) r);
                round.put("loop", Entry.ordered("count", (long) rounds.size(), "index", (long) r));
                String previous = null;
                for (var step : steps) {
                    position++;
                    double instanceOrder = loop.order() + gap * position / (total + 1.0);
                    previous = instance(loop, step, round, r, previous, instanceOrder);
                    created.add(previous);
                }
            }
        } catch (RuntimeException e) {
            for (var id : created) {
                var instance = context.entry(id);
                context.change(instance, instance.revision(), Operations.FAIL, "cancelled: the expansion of "
                        + loop.handle() + " failed", f -> TaskListContext.put(instance, f, TaskStatus.cancel()),
                        null, false);
            }
            throw new Failure("expanding " + loop.handle() + " failed after " + created.size() + " instances: "
                    + e.getMessage());
        }
        // The History is the only record of a filter command (Run records for the commands of Sets and Loops); it has
        // the command as defined, since each item renders its own.
        String command = forEach.get("filter") instanceof Map<?, ?> filter
                ? "; filter command " + String.valueOf(filter.get("command")).strip() : "";
        var current = context.entry(loop.id());
        context.change(current, current.revision(), Operations.EXPAND, "expanded " + rounds.size() + " rounds of "
                + set.handle() + " snapshot " + snapshots(set).size() + " (" + items.size() + " items, " + kept.size()
                + " kept, " + (items.size() - kept.size()) + " skipped) into " + total + " instances" + command,
                f -> f.put("status", TaskState.IN_PROGRESS.text()), null, false);
    }

    private boolean keep(Map<String, Object> loopFm, Entry group, Object filter, Map<String, Object> extra) {
        if (filter == null) {
            return true;
        }
        if (filter instanceof Map<?, ?> map && map.get("command") instanceof String command) {
            String script = String.valueOf(context.renderer().renderValue(loopFm, group, command, extra, "filter"));
            var outcome = context.shell().run(context.settings().shell(), script, context.workspace().root(), null);
            if (outcome.exit() == 127 && outcome.stdout().isEmpty() && outcome.stderr().startsWith("Cannot start")) {
                throw new Failure("the filter command cannot run: " + outcome.stderr());
            }
            return outcome.succeeded();
        }
        if (filter instanceof String) {
            return "true".equals(String.valueOf(context.renderer().renderValue(loopFm, group, filter, extra,
                    "filter")).strip());
        }
        throw new Failure("filter must be a template string or {command: …}.");
    }

    private static Map<String, Object> merged(Map<String, Object> a, Map<String, Object> b) {
        var out = new LinkedHashMap<String, Object>(a);
        out.putAll(b);
        return out;
    }

    /**
     * The room in Planned Order between the Loop and the next live entry of its Group; earlier instances of the
     * Loop, and their own instances, do not count.
     */
    private static double gapAfter(Entry loop, PlannedOrder order) {
        return order.tasks().stream()
                .filter(e -> e.group().equals(loop.group()) && e.order() > loop.order())
                .filter(e -> e.state() != TaskState.CANCELLED && !descendsFrom(e, loop, order))
                .mapToDouble(e -> e.order() - loop.order()).min().orElse(1.0);
    }

    private static boolean descendsFrom(Entry e, Entry loop, PlannedOrder order) {
        for (var candidate : order.tasks()) {
            if (e.derivesFrom(candidate) && (candidate.id().equals(loop.id()) || descendsFrom(candidate, loop, order))) {
                return true;
            }
        }
        return e.derivesFrom(loop);
    }

    /** Creates one instance of a step; returns its ID, on which the round's next step depends. */
    private String instance(Entry loop, Map<String, Object> step, Map<String, Object> round, int roundIndex,
            String previous, double order) {
        String type = step.get("type") instanceof String t ? t : Entry.TASK;
        var allowed = EntryFields.of(type);
        var fields = new LinkedHashMap<String, Object>();
        fields.put("group", loop.group());
        fields.put("order", order);
        for (var key : allowed) {
            if (step.containsKey(key)) {
                fields.put(key, step.get(key));
            }
        }
        if (!Entry.LOOP.equals(type)) {
            fields.put("attempts", 0L);
            fields.put("blockers", List.of());
        }
        if (Entry.TASK.equals(type)) {
            fields.put("rework", 0L);
        }
        // An Instance Task with a prompt, and a nested Loop, take the Loop's Preflight block.
        // Without one, an Instance Task with a prompt has the default.
        boolean prompt = !fields.containsKey("command") && !fields.containsKey("update");
        if (loop.fm().containsKey(Preflight.FIELD) && !Entry.SET.equals(type) && prompt) {
            fields.put(Preflight.FIELD, loop.fm().get(Preflight.FIELD));
        }
        // Likewise its Quality-check block, which has no default.
        if (loop.fm().containsKey(QualityCheck.FIELD) && !Entry.SET.equals(type) && prompt) {
            fields.put(QualityCheck.FIELD, loop.fm().get(QualityCheck.FIELD));
        }
        // And its Consult Levels.
        if (loop.fm().containsKey(Consult.FIELD) && !Entry.SET.equals(type) && prompt) {
            fields.put(Consult.FIELD, loop.fm().get(Consult.FIELD));
        }
        fields.put("iteration", Entry.ordered("loop", loop.handle().toString(), "round", (long) roundIndex,
                "vars", round));
        var refs = new ArrayList<Map<String, Object>>();
        refs.add(Entry.ordered("id", loop.id(), "rel", "derives-from"));
        if (previous != null) {
            refs.add(Entry.ordered("id", previous, "rel", "depends-on"));
        }
        String title = step.get("title") instanceof String t ? t : loop.title() + " " + type;
        String description = step.get("description") instanceof String d ? d : "";
        String body = History.append(description, context.now(), 1L, context.settings().author(), null,
                Operations.CREATE, "created by expanding " + loop.handle() + ", round " + roundIndex);
        var status = TaskStatus.created(false, Entry.TASK.equals(type) && Preflight.has(type, fields));
        var stored = context.tasks().create(new NewDocument(type, title, status.status().text(),
                context.settings().author(), null, refs, fields, body, TaskList.directory(context.workspace())));
        return stored.entry().id().toString();
    }

    // --- Update Tasks

    private void update(Entry task, Map<String, Entry> byId) {
        String ref = task.string("update").orElseThrow();
        var set = byId.get(ref);
        if (set == null || !set.isSet()) {
            throw new Failure("update names " + ref + ", which is not a Set.");
        }
        if ("static".equals(set.fm().get("mode"))) {
            throw new Failure("update names the static Set " + set.handle() + ", which is calculated only once.");
        }
        var snapshot = produce(set, Map.of());
        appendHistory(set, snapshot.summary() + " (Update Task " + task.handle() + ")");
        var current = context.entry(task.id());
        context.change(current, current.revision(), Operations.SNAPSHOT,
                "updated " + set.handle() + ": snapshot " + snapshot.number(), fm -> TaskStatus.done().write(fm),
                null, false);
    }

    private void appendHistory(Entry entry, String line) {
        var current = context.entry(entry.id());
        context.change(current, current.revision(), Operations.SNAPSHOT, line, fm -> { }, null, false);
    }

    private static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return "sha256:" + HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every JDK", e);
        }
    }
}
