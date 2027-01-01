package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.domain.Page;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIssue;
import com.gft.tsbo.agenttools.common.domain.document.LintReport;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.domain.filter.FieldData;
import com.gft.tsbo.agenttools.common.domain.filter.FieldKind;
import com.gft.tsbo.agenttools.common.domain.filter.FieldObjects;
import com.gft.tsbo.agenttools.common.domain.filter.FilterExpression;
import com.gft.tsbo.agenttools.common.domain.filter.FilterType;
import com.gft.tsbo.agenttools.common.domain.listing.Listing;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Cell;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Halves;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Mark;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Plain;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Ref;
import com.gft.tsbo.agenttools.common.domain.listing.Listing.Refs;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException;
import com.gft.tsbo.agenttools.common.domain.template.Templates;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts.Execute;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts.PromptData;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts.Vars;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.Stored;
import com.gft.tsbo.agenttools.task.domain.Consult;
import com.gft.tsbo.agenttools.task.domain.Decision;
import com.gft.tsbo.agenttools.task.domain.Dialogue;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.Interaction;
import com.gft.tsbo.agenttools.task.domain.InteractionMode;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.QualityCheck;
import com.gft.tsbo.agenttools.task.domain.TaskBody;
import com.gft.tsbo.agenttools.task.domain.ReviewAndClose;
import com.gft.tsbo.agenttools.task.domain.TaskHistory;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.domain.TaskStatus;
import com.gft.tsbo.agenttools.task.domain.TaskType;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** The views of the Task List: summaries with the derived state, details, progress, lint and the Prompt data. */
final class ReadModel {

    /** The built-in Prompt of the Agent that reviews a Task, and the role it is looked up with. */
    private static final String REVIEW_TEMPLATE = "review-task";
    private static final String REVIEWER = "reviewer";

    private final TaskListContext context;
    private final TaskReadiness readiness;

    ReadModel(TaskListContext context, TaskReadiness readiness) {
        this.context = context;
        this.readiness = readiness;
    }

    /** The status a running manual Quality check returns to, as the one value reads it. */
    private static Optional<String> checkReturn(Entry e) {
        return e.isTask() ? Optional.ofNullable(e.taskStatus().checkReturn()).map(TaskState::text)
                : Optional.empty();
    }

    Map<String, Object> summary(Entry e, Map<String, Entry> byId, PlannedOrder order) {
        var view = new LinkedHashMap<String, Object>();
        view.put("handle", e.handle().toString());
        view.put("id", e.id());
        view.put("type", e.index().type());
        view.put("title", e.title());
        if (e.isGroup()) {
            view.put("key", e.group());
            view.put("status", e.status());
            view.put(Interaction.FIELD, context.interaction(e, byId, order).toMap());
        } else {
            displayOf(e, order).ifPresent(d -> view.put("display", d));
            view.put("status", e.status());
            e.stage().ifPresent(s -> view.put(TaskStatus.FIELD, s));
            checkReturn(e).ifPresent(r -> view.put(TaskStatus.CHECK_RETURN, r));
            Object preflight = Preflight.shown(e.index().type(), e.fm());
            if (preflight != null) {
                view.put(Preflight.FIELD, preflight);
            }
            Object qualityCheck = QualityCheck.shown(e.index().type(), e.fm());
            if (qualityCheck != null) {
                view.put(QualityCheck.FIELD, qualityCheck);
            }
            view.put("state", derived(e, byId, order));
            view.put("group", e.group());
            e.string("role").ifPresent(r -> view.put("role", r));
            if (e.isTask()) {
                e.string(TaskType.FIELD).ifPresent(t -> view.put(TaskType.FIELD, t));
                view.put(Interaction.FIELD, context.interaction(e, byId, order).toMap());
                e.string(InteractionMode.RUN_FIELD).ifPresent(m -> view.put(InteractionMode.RUN_FIELD, m));
            }
            if (!e.labels().isEmpty()) {
                view.put("labels", e.labels());
            }
            if (!e.dependsOn().isEmpty()) {
                view.put("depends-on", e.dependsOn().stream()
                        .map(d -> byId.containsKey(d) ? byId.get(d).handle().toString() : d).toList());
            }
        }
        view.put("revision", e.revision());
        return view;
    }

    /** The rendered {@code display}; the raw one when the entry does not render. */
    private Optional<String> displayOf(Entry e, PlannedOrder order) {
        if (e.string("display").isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable((String) context.render(e.fm(), "", order).fields().get("display"));
        } catch (RenderException ex) {
            return e.string("display");
        }
    }

    String derived(Entry e, Map<String, Entry> byId, PlannedOrder order) {
        if (!e.openBlockers().isEmpty()) {
            return "blocked";
        }
        // A pending manual Quality check keeps the state of its status (done · quality-check).
        if (!e.readyStatus() || e.pendingManualCheck()) {
            return order.derivedStatus(e);
        }
        if (order.group(e.group()).map(Entry::disabled).orElse(false)) {
            return "blocked";
        }
        try {
            return readiness.notReady(e, byId, order).isEmpty() ? "ready" : "waiting";
        } catch (RenderException ex) {
            return "waiting";
        }
    }

    Map<String, Object> detail(String ref) {
        var stored = context.tasks().read(ref);
        var e = new Entry(stored.entry());
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        var view = summary(e, byId, order);
        var fm = stored.document().frontmatter();
        if (e.isGroup()) {
            e.string("reason").ifPresent(r -> view.put("reason", r));
            view.put("vars", fm.getOrDefault("vars", Map.of()));
            view.put("defaults", fm.getOrDefault("defaults", Map.of()));
            e.string(ReviewAndClose.FIELD).ifPresent(r -> view.put(ReviewAndClose.FIELD, r));
            view.put("description", History.description(stored.document().body()));
            view.put("tasks", order.tasks().stream().filter(t -> t.group().equals(e.group()))
                    .map(t -> t.handle().toString()).toList());
            view.put("history", History.entries(stored.document().body()));
        } else {
            var inputs = Entry.maps(fm.get("inputs"));
            try {
                var rendered = context.render(fm, stored.document().body(), order);
                inputs = rendered.maps("inputs");
                view.putAll(rendered.fields());
                Object preflight = Preflight.shown(e.index().type(), fm);
                if (preflight != null) {
                    view.put(Preflight.FIELD, preflight);
                }
                Object qualityCheck = QualityCheck.shown(e.index().type(), fm);
                if (qualityCheck != null) {
                    view.put(QualityCheck.FIELD, qualityCheck);
                }
                Object consult = Consult.shown(e.index().type(), fm, rendered.fields().get(Consult.FIELD));
                if (consult != null) {
                    view.put(Consult.FIELD, consult);
                }
                view.put("vars", rendered.vars());
                view.put("description", rendered.description());
            } catch (RenderException ex) {
                view.put("render-error", ex.getMessage());
                // The raw one: what kind of Task it is does not depend on whether it renders.
                e.string("command").ifPresent(c -> view.put("command", c));
            }
            e.string("update").ifPresent(set -> view.put("update", set));
            if (e.isLoop()) {
                // As stored: each item renders them for its own instances.
                view.put("do", fm.getOrDefault("do", List.of()));
            }
            var dialogue = dialogue(stored.document().body());
            if (!dialogue.isEmpty()) {
                view.put(Dialogue.FIELD, dialogue);
            }
            var decisions = decisions(stored.document().body());
            if (!decisions.isEmpty()) {
                view.put(Decision.FIELD, decisions);
            }
            view.put("depends-on", e.dependsOn().stream()
                    .map(d -> byId.containsKey(d) ? byId.get(d).handle().toString() : d).toList());
            if (!e.awaits().isEmpty()) {
                view.put(Entry.AWAITS, readiness.waits().awaits(e));
            }
            if (e.state() != TaskState.DONE && e.state() != TaskState.CANCELLED) {
                var waits = readiness.waits().of(e, inputs);
                var reasons = new ArrayList<>(waits.stream().map(TicketWaits.Wait::reason).toList());
                readiness.amendments().untriaged(e, order).forEach(a -> reasons.add(a.reason()));
                if (!reasons.isEmpty()) {
                    view.put("waits", reasons);
                }
                if (!waits.isEmpty()) {
                    view.put("waits-on", waits.stream().map(TicketWaits.Wait::toTree).toList());
                }
                if (e.isTask()) {
                    var triage = readiness.amendments().shown(e, order);
                    if (!triage.isEmpty()) {
                        view.put("triage", triage);
                    }
                }
            }
            view.put("blockers", e.blockers());
            for (var field : List.of("rework", "attempts")) {
                view.put(field, e.counter(field));
            }
            e.string("run").ifPresent(r -> view.put("run", r));
            e.string("started").ifPresent(s -> view.put("started", s));
            // The Preflight Pin: the Validation Record and the refs that carry the Pins (Reference-native Preflight
            // Pins item 12).
            if (fm.get(Preflight.VALIDATION) != null) {
                view.put(Preflight.VALIDATION, fm.get(Preflight.VALIDATION));
            }
            if (!Entry.maps(fm.get("refs")).isEmpty()) {
                view.put("refs", fm.get("refs"));
            }
            view.put("history", History.entries(stored.document().body()));
        }
        view.put("path", stored.entry().path());
        return view;
    }

    Result show(String ref) {
        return shown(context.entry(ref).id());
    }

    Result showGroup(String ref) {
        return shown(context.group(ref).id());
    }

    /** The detail of one Task or Group, with its fields for {@code --format fields:} and {@code print:}. */
    Result shown(String id) {
        return shown(id, Map.of());
    }

    /** {@link #shown(String)} with what {@code next} tells beside it: {@code stale} or {@code action}. */
    Result shown(String id, Map<String, Object> more) {
        var view = detail(id);
        view.putAll(more);
        return Result.ok(view, objectOf(id));
    }

    /** The fields of one Task or Group, its {@code state} derived as in {@link #summary}. */
    private FieldObjects objectOf(String id) {
        var e = new Entry(context.tasks().read(id).entry());
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        return new FieldObjects(filterTypes(context.tasks().types(), List.of(e.index().type())),
                List.of(fields(e, byId, order, e.isGroup() ? null : () -> derived(e, byId, order))));
    }

    /** The entry types {@code list} filters: Tasks, Sets and Loops. */
    static final List<String> LISTED = List.of("task", "set", "loop");
    /** The entry type {@code group list} filters. */
    static final List<String> GROUPS = List.of("group");

    /** The statuses {@code list} leaves out without {@code --all} (Listing and linting by name). */
    static final Set<String> FINISHED = Set.of("done", "cancelled");

    /**
     * The types as a Filter Expression sees them: the effective schema plus the Virtual Fields {@code path},
     * {@code mtime}, {@code ctime}, {@code ftime} and {@code description}, {@code state} unless a Group, and for a
     * Task or Group {@code interaction} with its parts as dot paths.
     */
    static List<FilterType> filterTypes(TypeRegistry types, List<String> names) {
        var out = new ArrayList<FilterType>();
        for (var name : names) {
            types.type(name).ifPresent(type -> {
                var virtuals = new LinkedHashMap<>(FieldData.commonKinds());
                virtuals.put(FieldData.DESCRIPTION, FieldKind.TEXT);
                if (!name.equals("group")) {
                    virtuals.put(FieldData.STATE, TaskState.KIND);
                }
                if (name.equals(Entry.TASK) || name.equals(Entry.GROUP)) {
                    virtuals.put(Interaction.FIELD, FieldKind.STRUCTURE);
                    virtuals.put(part(Interaction.MODE), FieldKind.enumOf(InteractionMode.texts()));
                    virtuals.put(part(Interaction.SOURCE), FieldKind.enumOf(name.equals(Entry.TASK)
                            ? List.of(Entry.TASK, Entry.GROUP, Interaction.CONFIG)
                            : List.of(Entry.GROUP, Interaction.CONFIG)));
                }
                if (name.equals(Entry.TASK)) {
                    virtuals.put(part(Interaction.HUMAN), FieldKind.BOOLEAN);
                }
                out.add(new FilterType(name, type.schema(), virtuals));
            });
        }
        return out;
    }

    /** The dot path of a part of {@code interaction} in Filter Expressions. */
    private static String part(String name) {
        return Interaction.FIELD + "." + name;
    }

    FilterExpression filter(List<String> expressions, List<String> types) {
        return FilterExpression.of(expressions, filterTypes(context.tasks().types(), types), context.clock());
    }

    /** The fields of an entry; {@code state} and {@code description} are computed only when tested. */
    FieldData fields(Entry e, Map<String, Entry> byId, PlannedOrder order, Supplier<Object> state) {
        var index = e.index();
        var fm = withStage(e);
        var virtuals = FieldData.common(fm, index.path(), index.modified());
        virtuals.put(FieldData.DESCRIPTION, () -> TaskBody.description(context.tasks().read(e.id()).document()
                .body()));
        if (state != null) {
            virtuals.put(FieldData.STATE, state);
        }
        if (e.isTask() || e.isGroup()) {
            var interaction = context.interaction(e, byId, order).toMap();
            virtuals.put(Interaction.FIELD, () -> interaction);
            interaction.forEach((name, value) -> virtuals.put(part(name), () -> value));
        }
        return new FieldData(index.type(), fm, virtuals);
    }

    /**
     * The frontmatter as filters, field selection and Print Templates read it: a Task's {@code stage} is the derived
     * one, absent where its status has none (Task status and Stage as one value item 4).
     */
    private static Map<String, Object> withStage(Entry e) {
        if (!e.isTask()) {
            return e.fm();
        }
        var fm = new LinkedHashMap<>(e.fm());
        fm.remove(TaskStatus.FIELD);
        e.stage().ifPresent(s -> fm.put(TaskStatus.FIELD, s));
        fm.remove(TaskStatus.CHECK_RETURN);
        checkReturn(e).ifPresent(r -> fm.put(TaskStatus.CHECK_RETURN, r));
        return fm;
    }

    /**
     * The matching Tasks, Sets and Loops under their Groups, both in Planned Order. The page counts them across
     * Groups; a Group's {@code total} counts all its matches. A Group without matches on the page is left out.
     */
    /** @param all also entries that are done or cancelled; without it, a filter never brings them back */
    Result list(List<String> expressions, boolean all, Page page) {
        var filter = filter(expressions, LISTED);
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        var groups = new ArrayList<Object>();
        var shown = new ArrayList<FieldData>();
        var rows = new ArrayList<Entry>();
        long index = 0;
        long matched = 0;
        for (var g : order.groups()) {
            long total = 0;
            var tasks = new ArrayList<Object>();
            for (var t : order.tasks()) {
                if (!t.group().equals(g.group()) || !all && FINISHED.contains(t.status())) {
                    continue;
                }
                var view = summary(t, byId, order);
                var fields = fields(t, byId, order, () -> view.get("state"));
                if (filter.matches(fields)) {
                    total++;
                    if (page.includes(index++)) {
                        tasks.add(view);
                        shown.add(fields);
                        rows.add(t);
                    }
                }
            }
            matched += total;
            if (!tasks.isEmpty()) {
                var view = groupHeader(g);
                view.put("total", total);
                view.put("tasks", tasks);
                groups.add(view);
            }
        }
        long listed = matched;
        return Result.ok(Map.of("groups", groups), objects(LISTED, shown),
                () -> listing(listed, rows, byId, order));
    }

    /** The columns of {@code list}'s Markdown view. */
    static final List<String> COLUMNS = List.of("group", "handle", "revision", "type/kind", "status/state",
            "stages", "mode/source", "title", "role", "refs", "labels");

    /**
     * The state as the Markdown views of Tasks show it in the column {@code status/state}: with the Stage of the
     * Task's current or next Run appended while it is not Execute (Task status and Stage as one value item 6). That
     * is the derived Stage ({@code ready · preflight}, {@code in-progress · quality-check}), and the Preflight for an
     * {@code open} Task bound for Execute whose Preflight Pin is stale or missing, as {@code next}, {@code start} and
     * {@code render --task} find it; one Pin check per such Task. {@code list} is its only caller while no
     * {@code find} lists Tasks.
     */
    private static String shownState(Entry t, String state, PreflightPins pins) {
        String stage = t.stage().orElse(null);
        if (t.state() == TaskState.OPEN && !t.taskStatus().isQualityCheck() && t.hasPreflight()
                && !pins.stale(t).isEmpty()) {
            stage = Preflight.STAGE;
        }
        // awaiting-human names either Stage, since its status implies none (Stages and Dialogues in the one value
        // item 3).
        boolean shown = stage != null && (!Preflight.EXECUTE.equals(stage) || t.state() == TaskState.AWAITING_HUMAN);
        return shown ? state + " · " + stage : state;
    }

    /** The Markdown view of {@code list}: one table across Groups, in Planned Order. */
    private Listing listing(long total, List<Entry> tasks, Map<String, Entry> byId, PlannedOrder order) {
        var pins = new PreflightPins(context);
        var rows = new ArrayList<List<Cell>>();
        for (var t : tasks) {
            var refs = new ArrayList<Ref>();
            for (var ref : Entry.maps(t.fm().get("refs"))) {
                if (!"depends-on".equals(ref.get("rel")) || ref.get("id") == null) {
                    continue;
                }
                var target = byId.get(String.valueOf(ref.get("id")));
                refs.add(target != null ? new Ref(target.handle().toString(), Mark.of(target.status()))
                        : new Ref(String.valueOf(ref.getOrDefault("handle", ref.get("id"))), Mark.UNRESOLVED));
            }
            var interaction = context.interaction(t, byId, order);
            rows.add(List.of(new Plain(t.group()), new Plain(t.handle().toString()), new Plain(t.revision()),
                    new Halves(t.index().type(), t.string("kind").orElse(null)),
                    new Halves(t.status(), shownState(t, derived(t, byId, order), pins)),
                    new Plain(stages(t)), interaction == null ? new Plain(null)
                            : new Halves(interaction.mode().text(), interaction.source()), new Plain(t.title()),
                    new Plain(t.string("role").orElse(null)), new Refs(refs), new Plain(t.labels())));
        }
        return new Listing(total, null, COLUMNS, rows);
    }

    /** The column {@code stages}: P for a Preflight, Q for a Quality check, PQ for both, nothing for neither. */
    private static String stages(Entry t) {
        String letters = (t.hasPreflight() ? "P" : "") + (QualityCheck.has(t.index().type(), t.fm()) ? "Q" : "");
        return letters.isEmpty() ? null : letters;
    }

    /** The objects of a response, checked against the types {@code names}. */
    FieldObjects objects(List<String> names, List<FieldData> items) {
        return new FieldObjects(filterTypes(context.tasks().types(), names), items);
    }

    /**
     * The matching Groups in Planned Order with their counts per derived state, limited to {@code page}, with their
     * fields.
     */
    Result groups(List<String> expressions, Page page) {
        var filter = filter(expressions, GROUPS);
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        var out = new ArrayList<Object>();
        var matched = new ArrayList<FieldData>();
        for (var g : order.groups()) {
            var fields = fields(g, byId, order, null);
            if (!filter.matches(fields)) {
                continue;
            }
            matched.add(fields);
            var counts = new LinkedHashMap<String, Long>();
            order.tasks().stream().filter(t -> t.group().equals(g.group()))
                    .forEach(t -> counts.merge(derived(t, byId, order), 1L, Long::sum));
            var view = groupHeader(g);
            view.put(Interaction.FIELD, context.interaction(g, byId, order).toMap());
            view.put("total", counts.values().stream().mapToLong(Long::longValue).sum());
            view.put("states", counts);
            out.add(view);
        }
        return Result.ok(page.apply(out), objects(GROUPS, page.apply(matched)));
    }

    private static Map<String, Object> groupHeader(Entry g) {
        var view = new LinkedHashMap<String, Object>();
        view.put("handle", g.handle().toString());
        view.put("key", g.group());
        view.put("title", g.title());
        view.put("status", g.status());
        return view;
    }

    Map<String, Object> progress() {
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        var states = new LinkedHashMap<String, Long>();
        var groups = new LinkedHashMap<String, Map<String, Long>>();
        var labels = new LinkedHashMap<String, Map<String, Long>>();
        var blockers = new ArrayList<Map<String, Object>>();
        var inReview = new ArrayList<Object>();
        var decisions = new LinkedHashMap<String, Long>();
        Decision.MARKS.forEach(mark -> decisions.put(mark, 0L));
        var log = new ArrayList<String>();
        order.groups().forEach(g -> groups.put(g.group(), new LinkedHashMap<>()));
        for (var t : order.tasks()) {
            String state = derived(t, byId, order);
            states.merge(state, 1L, Long::sum);
            groups.computeIfAbsent(t.group(), k -> new LinkedHashMap<>()).merge(state, 1L, Long::sum);
            t.labels().forEach(l -> labels.computeIfAbsent(l, k -> new LinkedHashMap<>()).merge(state, 1L, Long::sum));
            for (var b : t.openBlockers()) {
                var view = new LinkedHashMap<String, Object>();
                view.put("task", t.handle().toString());
                view.putAll(b);
                blockers.add(view);
            }
            if (t.state() == TaskState.IN_REVIEW) {
                inReview.add(Map.of("task", t.handle().toString(), "title", t.label()));
            }
            String body = context.tasks().read(t.id()).document().body();
            Decision.all(body).forEach(d -> decisions.merge(d.decidedBy(), 1L, Long::sum));
            History.entries(body).forEach(line -> log.add(t.handle() + " " + line));
        }
        blockers.sort(Comparator.comparing(b -> String.valueOf(b.get("raised"))));
        log.sort(Comparator.comparing((String line) -> line.substring(line.indexOf(' ') + 1)).reversed());
        var report = new LinkedHashMap<String, Object>();
        report.put("states", states);
        report.put("groups", groups);
        report.put("labels", labels);
        report.put("open-blockers", blockers);
        report.put("in-review", inReview);
        report.put(Decision.FIELD, decisions);
        report.put("latest", log.subList(0, Math.min(10, log.size())));
        return report;
    }

    Map<String, Object> reindex() {
        var result = context.tasks().reindex();
        return Map.of("entries", (long) result.index().entries().size(), "skipped", result.skipped());
    }

    /** {@code {task, reviews: [{report, submitted, author, message}]}}, oldest first; it calls no Tool. */
    Map<String, Object> reviews(String ref) {
        var t = context.task(ref);
        var reviews = TaskHistory.reviews(context.tasks().read(t.id()).document().body()).stream().map(r -> {
            var row = new LinkedHashMap<String, Object>();
            row.put("report", r.report());
            row.put("submitted", r.line().instant());
            row.put("author", r.line().author());
            row.put("message", r.line().text());
            return row;
        }).toList();
        var out = new LinkedHashMap<String, Object>();
        out.put("task", t.handle().toString());
        out.put("reviews", reviews);
        return out;
    }

    /** The answer of the Task List's index for each ref, in the order given; it calls no Tool. */
    List<Resolution> resolve(List<String> refs) {
        return context.tasks().resolve(refs);
    }

    /**
     * The {@link LintReport} of the entries {@code refs}, of all without one, counting the entries checked; the
     * adapter turns errors into exit 5.
     *
     * @throws ToolException not found (exit 3) for a ref that names no entry
     */
    Map<String, Object> lint(List<String> refs) {
        var tasks = context.tasks();
        var issues = new ArrayList<DocumentIssue>();
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        var reviewAndClose = new ReviewAndClose(order.tasks(), byId);
        var named = new HashSet<String>();
        refs.forEach(ref -> named.add(context.entry(ref).id()));
        int checked = 0;
        for (var e : entries) {
            if (!named.isEmpty() && !named.contains(e.id())) {
                continue;
            }
            checked++;
            Stored stored;
            try {
                stored = tasks.read(e.id());
            } catch (ToolException ex) {
                issues.add(DocumentIssue.error(e.handle().toString(), ex.problem().detail()));
                continue;
            }
            issues.addAll(tasks.lint(stored));
            String h = e.handle().toString();
            if (!e.isWork()) {
                reviewAndClose.missing(e).forEach(m -> issues.add(DocumentIssue.warning(h, m)));
                continue;
            }
            var group = order.group(e.group());
            if (group.isEmpty()) {
                issues.add(DocumentIssue.error(h, "group '" + e.group() + "' does not exist."));
            }
            boolean enabled = group.map(g -> !g.disabled()).orElse(false);
            for (var dep : e.dependsOn()) {
                var d = byId.get(dep);
                if (d == null) {
                    issues.add(DocumentIssue.error(h, "depends-on " + dep + " is not a Task, Set or Loop."));
                    continue;
                }
                if (order.rank(d.group()) > order.rank(e.group())) {
                    issues.add(DocumentIssue.error(h, "depends-on " + d.handle() + " is in a later Group."));
                }
                // a Backlog, A Group for open points (TICKET-0094): whatever the target's state
                order.group(d.group()).filter(Entry::disabled).filter(g -> enabled).ifPresent(g -> issues.add(
                        DocumentIssue.warning(h, "depends-on " + d.handle() + " is in the disabled Group "
                                + g.handle() + ".")));
            }
            if (e.isTask() && !e.state().isFinal()) {
                var outputs = Entry.maps(stored.document().frontmatter().get("outputs"));
                outputs.stream().filter(o -> o.containsKey("glob")).forEach(o -> issues.add(DocumentIssue.error(h,
                        "output " + o.get("glob") + " is a glob; outputs name files by path (Outputs as a contract).")));
                if (outputs.isEmpty() && "none".equals(String.valueOf(stored.document().frontmatter()
                        .getOrDefault("review", "none")))) {
                    issues.add(DocumentIssue.warning(h, "has neither outputs nor a review; nothing checks it."));
                }
            }
            if (e.isTask()) {
                sameType(e, order, byId).ifPresent(m -> issues.add(DocumentIssue.warning(h, m)));
                reviewAndClose.disorder(e).ifPresent(m -> issues.add(DocumentIssue.warning(h, m)));
                var fm = stored.document().frontmatter();
                TaskStatus.offRule(fm).ifPresent(m -> issues.add(DocumentIssue.warning(h, m)));
                if (TaskStatus.of(fm).isQualityCheck() && !QualityCheck.has(e.index().type(), fm)) {
                    issues.add(DocumentIssue.error(h, "stores stage quality-check without a quality-check block, "
                            + "so its Quality check has no Prompt; give it a block with update, or remove the stage "
                            + "by hand to make it an Execute Task."));
                }
                if (fm.containsKey(Preflight.PIN)) {
                    issues.add(DocumentIssue.error(h, "still has the legacy " + Preflight.PIN + ", which only "
                            + "at-migrate reads; next and start refuse it until a human runs at-migrate preflight-pins."));
                }
            }
            if (e.state() == TaskState.OPEN) {
                try {
                    context.render(stored.document().frontmatter(), stored.document().body(), order);
                } catch (RenderException ex) {
                    issues.add(DocumentIssue.error(h, ex.getMessage()));
                }
            }
        }
        return LintReport.of(checked, issues);
    }

    /**
     * That an earlier Task of the Group has the same {@code group-…} type, of which a Group has one (Interaction Modes
     * in the Tools item 3); cancelled Tasks and those that detail another Group do not count.
     */
    private static Optional<String> sameType(Entry task, PlannedOrder order, Map<String, Entry> byId) {
        var type = TaskType.of(task).filter(TaskType.OF_A_GROUP::contains);
        if (type.isEmpty()) {
            return Optional.empty();
        }
        var same = order.tasks().stream().filter(t -> t.isTask() && t.group().equals(task.group())
                && TaskType.of(t).equals(type) && t.state() != TaskState.CANCELLED
                && !TaskType.detailsAnotherGroup(t, byId)).toList();
        return same.contains(task) && !same.get(0).id().equals(task.id())
                ? Optional.of(TaskType.FIELD + " " + type.get().text() + " is " + same.get(0).handle()
                        + "'s already; the Group '" + task.group() + "' has one such Task.")
                : Optional.empty();
    }

    /** The entries of the Task's {@code ## Dialogue} section, as {@code show} and the Prompt data carry them. */
    private static List<Map<String, Object>> dialogue(String body) {
        return Dialogue.entries(body).stream().map(Dialogue.Item::toMap).toList();
    }

    /** The decisions recorded with {@code log}, as {@code show} and the Prompt data carry them. */
    private static List<Map<String, Object>> decisions(String body) {
        return Decision.all(body).stream().map(Decision::toMap).toList();
    }

    /**
     * What {@code at-template render --task} needs (see {@link PromptData}). A Task awaiting the human gets the
     * Prompt of its Dialogue, {@code dialogue/consult}, with the Prompt of the Stage that consulted to include and
     * {@code consulted}: the History lines since the Task entered that Stage and the last Dialogue entry (Drafts and
     * Consult Levels item 10); {@code requested} renders the Stage's own Prompt instead.
     * A Task in review whose review an Agent does gets {@link #REVIEW_TEMPLATE} the same way, with the Task's own Prompt
     * to include and {@code review.history}, the History lines since the Task last entered Execute (Interaction Modes
     * in the Tools item 14).
     */
    PromptData promptData(String ref, String requested) {
        var t = context.task(ref);
        var prompt = stagePrompt(t, stage(t, requested));
        if (requested != null) {
            return prompt;
        }
        var all = context.entries();
        if (context.agentReviews(t, context.byIdOrHandle(all), new PlannedOrder(all))) {
            return reviewPrompt(t, prompt);
        }
        if (t.state() != TaskState.AWAITING_HUMAN) {
            return prompt;
        }
        var body = context.tasks().read(t.id()).document().body();
        var entries = Dialogue.entries(body);
        var consulted = new LinkedHashMap<String, Object>();
        consulted.put("history", TaskHistory.linesSinceStageEntry(body));
        consulted.put("entry", entries.isEmpty() ? Map.of() : entries.get(entries.size() - 1).toMap());
        var data = new LinkedHashMap<>(prompt.data());
        data.put("consulted", consulted);
        return new PromptData(data, prompt.sources(), Consult.TEMPLATE, prompt.group(), prompt.role(), prompt.stage(),
                null, prompt, null);
    }

    private PromptData reviewPrompt(Entry t, PromptData own) {
        var data = new LinkedHashMap<>(own.data());
        data.put("review", Map.of("history",
                TaskHistory.linesSinceStageEntry(context.tasks().read(t.id()).document().body())));
        return new PromptData(data, own.sources(), REVIEW_TEMPLATE, own.group(), REVIEWER, own.stage(), null, null,
                own);
    }

    private PromptData stagePrompt(Entry t, String stage) {
        var stored = context.tasks().read(t.id());
        var order = context.order();
        var rendered = context.testRender(stored.document().frontmatter(), stored.document().body(), order);
        var task = new LinkedHashMap<String, Object>();
        var fm = stored.document().frontmatter();
        for (var key : List.of("id", "handle", "type", "title", "status", "group", "role", "command",
                TaskType.FIELD, InteractionMode.RUN_FIELD)) {
            if (fm.get(key) != null) {
                task.put(key, fm.get(key));
            }
        }
        task.putAll(rendered.fields());
        task.putIfAbsent("labels", List.of()); // so that a Group description can test .task.labels
        task.put("description", rendered.description());
        // a Blocker resolved without an answer carries nothing for the Task (Drafts and Consult Levels item 16)
        task.put("blockers", t.blockers().stream()
                .filter(b -> b.get("resolved") == null || b.get("answer") != null).toList());
        task.put("rework", t.counter("rework"));
        task.put("attempts", t.counter("attempts"));
        task.put("revision", t.revision());
        task.put("stage", stage);
        var interaction = context.interaction(t, context.byIdOrHandle(context.entries()), order);
        task.put(Interaction.FIELD, interaction.toMap());
        // the Run in progress keeps its mode; the Prompt of any other Stage is for a Run yet to start
        boolean running = t.state() == TaskState.IN_PROGRESS && stage.equals(t.taskStatus().stage());
        task.put(Interaction.HUMAN, running ? Interaction.humanInRun(t) : interaction.human());
        task.put(Dialogue.FIELD, dialogue(stored.document().body()));
        task.put(Decision.FIELD, decisions(stored.document().body()));
        if (t.hasPreflight()) {
            task.put(Preflight.FIELD, Preflight.resolved(fm));
        }
        if (QualityCheck.has(t.index().type(), fm)) {
            task.put(QualityCheck.FIELD, QualityCheck.resolved(fm));
        }
        task.remove(Consult.FIELD);
        if (t.hasPrompt()) {
            task.put(Consult.FIELD, Consult.resolved(rendered.fields().get(Consult.FIELD)));
        }
        var group = order.group(t.group());
        var data = new LinkedHashMap<String, Object>();
        data.put("task", task);
        data.put("group", group.<Map<String, Object>>map(g -> Map.of("key", g.group(), "title", g.title()))
                .orElse(Map.of("key", t.group(), "title", t.group())));
        data.put("vars", rendered.vars());
        data.put("inputs", context.inputData(rendered.maps("inputs")));
        data.put("amending", readiness.amendments().prompted(t, order));
        String description = group.map(g -> History.description(context.tasks().read(g.id())
                .document().body()).strip()).orElse("");
        var withDescription = new LinkedHashMap<>(Entry.map(data.get("group")));
        withDescription.put("description", groupDescription(t.group(), description, data));
        data.put("group", withDescription);
        String template = rendered.fields().get("template") instanceof String s ? s : null;
        String role = t.string("role").orElse(null);
        if (TaskPrompts.QUALITY_CHECK.equals(stage)) {
            var block = QualityCheck.resolved(fm);
            return new PromptData(data, rendered.sources(), String.valueOf(block.get("template")), t.group(),
                    block.get("role") instanceof String r ? r : null, stage, null);
        }
        if (!TaskPrompts.PREFLIGHT.equals(stage)) {
            return new PromptData(data, rendered.sources(), template, t.group(), role, stage, null);
        }
        var block = Preflight.resolved(fm);
        return new PromptData(data, rendered.sources(), String.valueOf(block.get("template")), t.group(),
                block.get("role") instanceof String r ? r : null, stage, new Execute(template, role));
    }

    /**
     * The Stage whose Prompt a Task gets: the Quality check while it is pending or running; the Preflight while one
     * is due, i.e. for a Task
     * with a Preflight that is a draft or running its Preflight Run, or open with a Pin that {@code next} and
     * {@code start} would find missing or stale (checked here without writing); Execute otherwise,
     * {@code awaiting-approval} included. {@code requested} overrides it; a Task without a Preflight has no
     * Preflight Prompt (exit 5).
     */
    private String stage(Entry t, String requested) {
        if (TaskPrompts.EXECUTE.equals(requested)) {
            return TaskPrompts.EXECUTE;
        }
        if (TaskPrompts.PREFLIGHT.equals(requested)) {
            if (!t.hasPreflight()) {
                throw new ToolException(Problem.rejected(t.handle() + " has no Preflight; render its Prompt with "
                        + "--stage execute."));
            }
            return TaskPrompts.PREFLIGHT;
        }
        if (TaskPrompts.QUALITY_CHECK.equals(requested)) {
            if (!QualityCheck.has(t.index().type(), t.fm())) {
                throw new ToolException(Problem.rejected(t.handle() + " has no Quality check; render its Prompt "
                        + "with --stage execute."));
            }
            return TaskPrompts.QUALITY_CHECK;
        }
        if (requested != null) {
            throw ToolException.usage("--stage is preflight, execute or quality-check, not '" + requested + "'.");
        }
        if (t.taskStatus().isQualityCheck()) {
            return TaskPrompts.QUALITY_CHECK;
        }
        if (!t.hasPreflight()) {
            return TaskPrompts.EXECUTE;
        }
        boolean preflightStage = Preflight.STAGE.equals(t.taskStatus().stage());
        boolean due = switch (t.state()) {
            case DRAFT, IN_PROGRESS, AWAITING_HUMAN -> preflightStage;
            case OPEN -> !new PreflightPins(context).stale(t).isEmpty();
            default -> false;
        };
        return due ? TaskPrompts.PREFLIGHT : TaskPrompts.EXECUTE;
    }

    /**
     * A Group's description rendered against the Prompt's data ({@code task}, {@code group}, {@code vars},
     * {@code inputs}); a failure is a usage error naming the Group.
     */
    private static String groupDescription(String key, String text, Map<String, Object> data) {
        if (!text.contains("{{")) {
            return text;
        }
        String where = "(Group " + key + ") description";
        try {
            return Templates.builder().build().parse(where, text).execute(where, data);
        } catch (TemplateException e) {
            throw ToolException.usage("The Group's description does not render: " + e.getMessage());
        }
    }

    /** What {@code at-template render} without a Task needs (see {@link Vars}). */
    Vars workspaceVars() {
        return context.renderer().workspaceVars();
    }
}
