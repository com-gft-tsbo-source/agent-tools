package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.document.DocumentIndex;
import com.gft.tsbo.agenttools.common.domain.document.DocumentType;
import com.gft.tsbo.agenttools.common.domain.document.Handle;
import com.gft.tsbo.agenttools.common.domain.document.History;
import com.gft.tsbo.agenttools.common.domain.document.History.Operation;
import com.gft.tsbo.agenttools.common.domain.document.Pins;
import com.gft.tsbo.agenttools.common.domain.document.Revisions;
import com.gft.tsbo.agenttools.common.domain.template.PromptTemplate;
import com.gft.tsbo.agenttools.common.domain.template.TemplateException;
import com.gft.tsbo.agenttools.common.domain.template.Templates;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore.NewDocument;
import com.gft.tsbo.agenttools.task.domain.Consult;
import com.gft.tsbo.agenttools.task.domain.Decision;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.EntryFields;
import com.gft.tsbo.agenttools.task.domain.InteractionMode;
import com.gft.tsbo.agenttools.task.domain.LoopSteps;
import com.gft.tsbo.agenttools.task.domain.ObservedInputs;
import com.gft.tsbo.agenttools.task.domain.Operations;
import com.gft.tsbo.agenttools.task.domain.Outputs;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.Preflight;
import com.gft.tsbo.agenttools.task.domain.QualityCheck;
import com.gft.tsbo.agenttools.task.domain.ReviewAndClose;
import com.gft.tsbo.agenttools.task.domain.TaskBody;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.domain.TaskStatus;
import com.gft.tsbo.agenttools.task.domain.TaskType;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.Rendered;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Creating and changing Tasks and Groups, and their Planned Order; the checks keep the definitions consistent. */
final class Planning {

    /** The fields {@code update} may change; everything else is kept by transitions. */
    private static final List<String> UPDATABLE = List.of("title", "description", "display", "labels", "vars",
            "depends-on", "awaits", "inputs", "outputs", "group", "role", "template", "review", "preflight",
            "quality-check", "consult", TaskType.FIELD);
    private static final List<String> OPEN_ONLY = List.of("depends-on", "awaits", "inputs", "outputs", "group",
            "role", "template", "review", "preflight", "quality-check", "consult", TaskType.FIELD);
    /** The fields an edit keeps apart from the frontmatter: the body's description and the refs. */
    private static final List<String> NOT_IN_FRONTMATTER = List.of("description", "depends-on", "awaits");
    static final String ENABLED = "enabled";
    static final String DISABLED = "disabled";

    private final TaskListContext context;
    private final ReadModel read;

    Planning(TaskListContext context, ReadModel read) {
        this.context = context;
        this.read = read;
    }

    /** Creates the Default Group {@code G-0000} on the first write to a Task List. */
    private void ensureDefaultGroup() {
        if (context.order().group(Entry.DEFAULT_GROUP).isPresent()) {
            return;
        }
        var fields = new LinkedHashMap<String, Object>();
        fields.put("key", Entry.DEFAULT_GROUP);
        fields.put("vars", Map.of());
        fields.put("defaults", Map.of());
        context.tasks().create(new NewDocument(Entry.GROUP, "Default", ENABLED, context.settings().author(), null,
                List.of(), fields, "Tasks created without a group.\n", TaskList.directory(context.workspace())),
                new Handle("G", 0));
    }

    /**
     * @param draft     create a draft, which a human details and releases with {@code approve}
     * @param omit      the human's {@code --no-preflight}: record {@code preflight: none} over any block
     * @param asAgent   whether an Agent calls; only a human omits the Preflight
     */
    Map<String, Object> create(Map<String, Object> body, boolean draft, boolean omit, boolean asAgent) {
        if (omit && asAgent) {
            throw new ToolException(Problem.rejected("Only a human omits a Task's Preflight (--no-preflight)."));
        }
        ensureDefaultGroup();
        var order = context.order();
        String groupKey = body.get("group") instanceof String g ? g : Entry.DEFAULT_GROUP;
        var group = order.group(groupKey).orElseThrow(() -> new ToolException(Problem.rejected(
                "Group '" + groupKey + "' does not exist; create it with group create first.")));
        String type = body.get("type") instanceof String t ? t : Entry.TASK;
        List<String> allowed;
        try {
            allowed = EntryFields.of(type);
        } catch (IllegalArgumentException e) {
            throw ToolException.usage(e.getMessage());
        }
        if (body.containsKey(Preflight.FIELD) && !allowed.contains(Preflight.FIELD)) {
            throw new ToolException(Problem.rejected("Only a Task with a prompt or a Loop has a Preflight, not a "
                    + type + "."));
        }
        if (body.containsKey(QualityCheck.FIELD) && !allowed.contains(QualityCheck.FIELD)) {
            throw new ToolException(Problem.rejected("Only a Task with a prompt or a Loop has a Quality check, not a "
                    + type + "."));
        }
        if (body.containsKey(Consult.FIELD) && !allowed.contains(Consult.FIELD)) {
            throw new ToolException(Problem.rejected("Only a Task with a prompt or a Loop has Consult Levels, not a "
                    + type + "."));
        }
        var fields = new LinkedHashMap<String, Object>();
        fields.put("group", groupKey);
        // A Loop takes its Group's defaults as a Task does (A Loop and its Group's defaults); a Set takes none.
        var defaults = Entry.SET.equals(type) ? Map.<String, Object>of() : Entry.map(group.fm().get("defaults"));
        for (var key : allowed) {
            Object value = body.containsKey(key) ? body.get(key) : defaults.get(key);
            if (value != null) {
                fields.put(key, value);
            }
        }
        var foreign = body.keySet().stream().filter(k -> !allowed.contains(k) && !EntryFields.COMMON.contains(k))
                .toList();
        if (!foreign.isEmpty()) {
            throw ToolException.usage("A " + type + " has no " + foreign + ".");
        }
        checkIteration(type, fields);
        if (Entry.LOOP.equals(type)) {
            // The steps as written are checked above, the merged ones here, as a Task with its Group's defaults is.
            fields.put("do", LoopSteps.merged(Entry.maps(fields.get("do")), LoopSteps.withoutDeclined(body, defaults),
                    Entry.map(body.get("vars"))));
            checkIteration(type, fields);
        }
        refuseClarifications(body);
        preflightOnCreate(type, body, defaults, fields, omit);
        qualityCheckOnCreate(type, body, defaults, fields);
        consultOnCreate(type, body, defaults, fields);
        var status = TaskStatus.created(draft, Entry.TASK.equals(type) && Preflight.has(type, fields));
        if (status.status() == TaskState.DRAFT) {
            refuseDraft(type, fields);
        }
        if (Entry.TASK.equals(type)) {
            fields.put("rework", 0L);
        }
        fields.put("attempts", 0L);
        fields.put("blockers", List.of());
        var refs = dependencyRefs(body.get("depends-on"), groupKey, order, null);
        String description = body.get("description") instanceof String s ? s : "";
        var probe = new LinkedHashMap<String, Object>(fields);
        probe.put("handle", "T-NEW");
        probe.put("title", body.get("title"));
        var rendered = context.testRender(probe, description, order);
        if (Entry.TASK.equals(type)) {
            checkTemplateAndOutputs(rendered, groupKey, fields.get("role") instanceof String r ? r : null);
        }
        String author = context.settings().author();
        String text = History.append(description, context.now(), 1L, author, null, Operations.CREATE, "created");
        var stored = context.tasks().create(new NewDocument(type, String.valueOf(body.get("title")),
                status.status().text(), author, null, refs, fields, text, TaskList.directory(context.workspace())));
        return read.detail(stored.entry().id().toString());
    }

    /**
     * The Preflight block of a new Task or Loop: its own fields over a copy of its Group's block, which a Loop's
     * Instance Tasks inherit; {@code omit} records {@code none} over both. A Command or Update Task refuses a block of its
     * own (exit 5) and takes none from its Group; {@code none} comes only from {@code omit}.
     */
    private static void preflightOnCreate(String type, Map<String, Object> body, Map<String, Object> defaults,
            Map<String, Object> fields, boolean omit) {
        if (Entry.SET.equals(type) || !fields.containsKey(Preflight.FIELD) && !omit) {
            return;
        }
        Object own = body.get(Preflight.FIELD);
        if (own != null && !(own instanceof Map<?, ?>)) {
            throw new ToolException(Problem.rejected("Only a human omits a Task's Preflight, with --no-preflight."));
        }
        boolean noPrompt = Entry.TASK.equals(type) && !Entry.hasPrompt(type, fields);
        if (noPrompt && own != null) {
            refuseDraft(type, fields);
        }
        if (omit) {
            fields.put(Preflight.FIELD, Preflight.NONE);
        } else if (noPrompt) {
            fields.remove(Preflight.FIELD);
        } else {
            fields.put(Preflight.FIELD, Preflight.merged(defaults.get(Preflight.FIELD), own));
        }
    }

    /**
     * The Quality-check block of a new Task or Loop: the Task's own fields over a copy of its Group's block. A Command,
     * callable or Update Task refuses a block of its own (exit 5) and takes none from its Group; the block as merged
     * needs a {@code template} (exit 5).
     */
    private static void qualityCheckOnCreate(String type, Map<String, Object> body, Map<String, Object> defaults,
            Map<String, Object> fields) {
        if (!fields.containsKey(QualityCheck.FIELD)) {
            return;
        }
        Object own = body.get(QualityCheck.FIELD);
        if (own != null && !(own instanceof Map<?, ?>)) {
            throw new ToolException(Problem.rejected("A quality-check is a block {template, role, always}."));
        }
        if (Entry.TASK.equals(type) && !Entry.hasPrompt(type, fields)) {
            if (own != null) {
                throw new ToolException(Problem.rejected("Only a Task with a prompt or a Loop has a Quality check, "
                        + "not a " + (fields.containsKey("update") ? "Update Task." : "Command Task.")));
            }
            fields.remove(QualityCheck.FIELD);
            return;
        }
        var block = Preflight.merged(defaults.get(QualityCheck.FIELD), own);
        requireTemplate(block);
        fields.put(QualityCheck.FIELD, block);
    }

    /**
     * The Consult Levels of a new Task or Loop: the Task's own Stages and fields over a copy of its Group's block. A
     * Command, callable or Update Task refuses a block of its own (exit 5) and takes none from its Group.
     */
    private static void consultOnCreate(String type, Map<String, Object> body, Map<String, Object> defaults,
            Map<String, Object> fields) {
        if (!fields.containsKey(Consult.FIELD)) {
            return;
        }
        Object own = body.get(Consult.FIELD);
        if (own != null) {
            refuseConsult(own);
        }
        if (Entry.TASK.equals(type) && !Entry.hasPrompt(type, fields)) {
            if (own != null) {
                throw new ToolException(Problem.rejected("Only a Task with a prompt or a Loop has Consult Levels, "
                        + "not a " + (fields.containsKey("update") ? "Update Task." : "Command Task.")));
            }
            fields.remove(Consult.FIELD);
            return;
        }
        var block = Consult.merged(defaults.get(Consult.FIELD), own);
        refuseConsult(block);
        fields.put(Consult.FIELD, block);
    }

    /** A {@code consult} that is no block, names another Stage or field, or an unknown level (exit 5). */
    private static void refuseConsult(Object block) {
        Consult.problem(block).ifPresent(p -> {
            throw new ToolException(Problem.rejected(p));
        });
    }

    /** A Quality-check block has no default template (exit 5 without one). */
    private static void requireTemplate(Map<String, Object> block) {
        if (!QualityCheck.hasTemplate(block)) {
            throw new ToolException(Problem.rejected("A quality-check block needs a template; there is no "
                    + "default."));
        }
    }

    /** Only a Task with a prompt is a draft: no Set, Loop, Command, callable or Update Task (exit 5). */
    private static void refuseDraft(String type, Map<String, Object> fields) {
        String kind = !Entry.TASK.equals(type) ? type
                : fields.containsKey("command") ? "Command Task"
                : fields.containsKey("update") ? "Update Task" : null;
        if (kind != null) {
            throw new ToolException(Problem.rejected("Only a Task with a prompt can be a draft, not a " + kind + "."));
        }
    }

    /** The shape rules of Sets and iteration (exit 5), Loop steps recursively, plus the references they make. */
    /** A new description the Task's file could not tell from its Clarifications. */
    private static void refuseClarifications(Map<String, Object> body) {
        if (body.get("description") instanceof String s && TaskBody.readsAsClarifications(s)) {
            throw ToolException.usage("The description has a line '" + Decision.SECTION + "' followed by the heading "
                    + "of an entry, which would be read as the Task's Clarifications; use another heading. log "
                    + "records a decision.");
        }
    }

    private void checkIteration(String type, Map<String, Object> fields) {
        var problems = EntryFields.check(type, fields, "the new " + type);
        if (!problems.isEmpty()) {
            throw new ToolException(Problem.rejected(problems.get(0)).with("violations", problems));
        }
        if (Entry.LOOP.equals(type) && Entry.map(fields.get("for-each")).get("set") instanceof String set
                && !set.contains("{{")
                && context.tasks().index().find(set).map(Entry::new).filter(Entry::isSet).isEmpty()) {
            throw new ToolException(Problem.rejected("for-each.set " + set + " is not a Set."));
        }
        if (fields.get("update") instanceof String ref) {
            var set = context.tasks().index().find(ref).map(Entry::new).filter(Entry::isSet).orElseThrow(() ->
                    new ToolException(Problem.rejected("update names " + ref + ", which is not a Set.")));
            if ("static".equals(set.fm().get("mode"))) {
                throw new ToolException(Problem.rejected("update names the static Set " + set.handle()
                        + ", which is calculated only once."));
            }
        }
    }

    /**
     * @param omit    the human's {@code --preflight none}
     * @param asAgent whether an Agent calls; only a human omits the Preflight
     */
    Map<String, Object> update(String ref, long revision, Map<String, Object> body, InputFlags inputs, boolean omit,
            boolean asAgent) {
        if (omit) {
            if (asAgent) {
                throw new ToolException(Problem.rejected("Only a human omits a Task's Preflight (--preflight none)."));
            }
            if (body.containsKey(Preflight.FIELD)) {
                throw ToolException.usage("Give either a preflight block or --preflight none, not both.");
            }
            var withNone = new LinkedHashMap<>(body);
            withNone.put(Preflight.FIELD, Preflight.NONE);
            body = withNone;
        } else if (body.containsKey(Preflight.FIELD) && !(body.get(Preflight.FIELD) instanceof Map<?, ?>)) {
            throw new ToolException(Problem.rejected("Only a human omits a Task's Preflight, with --preflight none."));
        }
        if (body.get(QualityCheck.FIELD) != null && !(body.get(QualityCheck.FIELD) instanceof Map<?, ?>)) {
            throw new ToolException(Problem.rejected("A quality-check is a block {template, role, always}, or null "
                    + "to remove it."));
        }
        if (body.get(Consult.FIELD) != null) {
            refuseConsult(body.get(Consult.FIELD));
        }
        if (body.containsKey("status")) {
            throw ToolException.usage("A Task's status changes only through transitions (start, finish, "
                    + "review submit, blocker add, cancel), not through update.");
        }
        var unknown = body.keySet().stream().filter(k -> !UPDATABLE.contains(k)).toList();
        if (!unknown.isEmpty()) {
            throw ToolException.usage("update changes only " + UPDATABLE + "; " + unknown
                    + " are kept by at-task itself.");
        }
        refuseClarifications(body);
        var e = context.task(ref);
        body = withInputs(e, body, inputs);
        // A human details a draft through them (Drafts and Consult Levels item 2).
        var whileOpen = body.keySet().stream().filter(OPEN_ONLY::contains).toList();
        if (!whileOpen.isEmpty() && e.state() != TaskState.OPEN && e.state() != TaskState.DRAFT) {
            throw new ToolException(Problem.rejected(e.handle() + " is " + e.status() + "; " + whileOpen
                    + " change only while it is open or a draft."));
        }
        var order = context.order();
        String groupKey = body.get("group") instanceof String g ? g : e.group();
        if (order.group(groupKey).isEmpty()) {
            throw new ToolException(Problem.rejected("Group '" + groupKey + "' does not exist."));
        }
        List<Map<String, Object>> refs = body.containsKey("depends-on")
                ? dependencyRefs(body.get("depends-on"), groupKey, order, e) : null;
        List<Map<String, Object>> awaits = body.containsKey(Entry.AWAITS)
                ? new TicketWaits(context).refs(body.get(Entry.AWAITS)) : null;
        if (body.containsKey("group")) {
            checkDependants(e, groupKey, order);
        }
        if (body.get(Preflight.FIELD) instanceof Map<?, ?> && !e.hasPrompt()) {
            throw new ToolException(Problem.rejected("Only a Task with a prompt has a Preflight; " + e.handle()
                    + " has none."));
        }
        if (body.get(QualityCheck.FIELD) instanceof Map<?, ?> block) {
            if (!e.hasPrompt()) {
                throw new ToolException(Problem.rejected("Only a Task with a prompt has a Quality check; "
                        + e.handle() + " has none."));
            }
            requireTemplate(Preflight.merged(e.fm().get(QualityCheck.FIELD), block));
        } else if (body.containsKey(QualityCheck.FIELD) && e.taskStatus().isQualityCheck()) {
            // Without its block a pending Quality check has no Prompt to run.
            throw new ToolException(Problem.rejected(e.handle() + "'s Quality check is pending; its quality-check "
                    + "block can be removed once the check has run."));
        }
        if (body.containsKey(Consult.FIELD) && !e.hasPrompt()) {
            throw new ToolException(Problem.rejected("Only a Task with a prompt has Consult Levels; " + e.handle()
                    + " has none."));
        }
        if (body.containsKey("outputs") && e.isTask()) {
            var stored = context.tasks().read(e.id()).document();
            var probe = new LinkedHashMap<>(stored.frontmatter());
            body.forEach((key, value) -> {
                if (!NOT_IN_FRONTMATTER.contains(key)) {
                    probe.put(key, value);
                }
            });
            checkOutputs(context.testRender(probe, stored.body(), order).maps("outputs"));
        }
        var changed = new ArrayList<>(body.keySet());
        var changes = body;
        boolean precondition = changed.stream().anyMatch(Preflight.PRECONDITIONS::contains);
        return change(e, revision, Operations.UPDATE, changed, "updated", fm -> {
            // A changed precondition needs a new Preflight (Enforcing Preflight and ticket waits in at-task item 7).
            if (precondition && Preflight.reopens(fm)) {
                TaskStatus.writeDraft(fm);
            }
            changes.forEach((key, value) -> {
                if (key.equals(Preflight.FIELD)) {
                    setPreflight(fm, value);
                } else if (key.equals(QualityCheck.FIELD)) {
                    setQualityCheck(fm, value);
                } else if (key.equals(Consult.FIELD)) {
                    setConsult(fm, value);
                } else if (key.equals(TaskType.FIELD) && value == null) {
                    fm.remove(key);
                } else if (!NOT_IN_FRONTMATTER.contains(key)) {
                    fm.put(key, value);
                }
            });
            if (refs != null) {
                replaceRefs(fm, "depends-on", refs);
            }
            if (awaits != null) {
                replaceRefs(fm, Entry.AWAITS, awaits);
            }
        }, body.get("description") instanceof String s ? s : null, true);
    }

    /** Replaces the Task's refs of one rel, keeping the others. */
    private static void replaceRefs(Map<String, Object> fm, String rel, List<Map<String, Object>> refs) {
        var old = Entry.maps(fm.get("refs"));
        var kept = new ArrayList<Object>(old.stream().filter(r -> !rel.equals(r.get("rel"))).toList());
        // A ref that stays keeps its Pins of other contexts (Reference-native Preflight Pins item 9).
        for (var ref : refs) {
            var replaced = new LinkedHashMap<String, Object>(ref);
            old.stream().filter(r -> rel.equals(r.get("rel")) && Objects.equals(r.get("id"), ref.get("id"))
                    && r.get(Pins.CONTEXTS) != null).findFirst().ifPresent(r -> replaced.put(Pins.CONTEXTS,
                    r.get(Pins.CONTEXTS)));
            kept.add(replaced);
        }
        fm.put("refs", kept);
    }

    /**
     * A block is merged field by field over the Task's; turning the Preflight on puts an open Task into {@code draft}
     * (Enforcing Preflight and ticket waits in at-task item 2). {@code none} leaves a draft for the human's
     * {@code approve} (The Preflight in P3 item 3).
     */
    private static void setPreflight(Map<String, Object> fm, Object value) {
        if (Preflight.NONE.equals(value)) {
            fm.put(Preflight.FIELD, Preflight.NONE);
            return;
        }
        fm.put(Preflight.FIELD, Preflight.merged(fm.get(Preflight.FIELD), value));
        if (TaskState.OPEN.text().equals(fm.get("status"))) {
            TaskStatus.writeDraft(fm);
        }
    }

    /**
     * A block is merged field by field over the Task's, {@code null} removes it. The Quality check is no precondition:
     * an open Task stays open.
     */
    private static void setQualityCheck(Map<String, Object> fm, Object value) {
        if (value == null) {
            fm.remove(QualityCheck.FIELD);
        } else {
            fm.put(QualityCheck.FIELD, Preflight.merged(fm.get(QualityCheck.FIELD), value));
        }
    }

    /**
     * Stages and fields are merged over the Task's, {@code null} removes its own so the built-in values apply. The
     * Consult Levels are no precondition: an open Task stays open.
     */
    private static void setConsult(Map<String, Object> fm, Object value) {
        if (value == null) {
            fm.remove(Consult.FIELD);
        } else {
            fm.put(Consult.FIELD, Consult.merged(fm.get(Consult.FIELD), value));
        }
    }

    /** The fields {@code refine} changes (Preflight and Quality check item 4). */
    private static final List<String> REFINABLE = List.of("description", "inputs", "outputs", "awaits", "vars");

    /**
     * The Agent Command {@code refine}: changes the Task's own {@code description}, {@code inputs}, {@code outputs},
     * {@code awaits} and {@code vars}, only during its Preflight Run; a refine that changes nothing writes nothing.
     */
    Map<String, Object> refine(String ref, long revision, Map<String, Object> request, InputFlags inputs) {
        if (request.containsKey(Consult.FIELD)) {
            throw new ToolException(Problem.rejected("refine does not change the Consult Levels: how much a Task "
                    + "may hand back is the human's decision."));
        }
        var foreign = request.keySet().stream().filter(k -> !REFINABLE.contains(k)).toList();
        if (!foreign.isEmpty()) {
            throw ToolException.usage("refine changes only " + REFINABLE + ", not " + foreign + ".");
        }
        refuseClarifications(request);
        var e = context.task(ref);
        if (e.state() != TaskState.IN_PROGRESS || !Preflight.STAGE.equals(e.taskStatus().stage())) {
            throw new ToolException(Problem.rejected(e.handle() + " is " + e.status()
                    + e.stage().map(s -> " (stage " + s + ")").orElse("")
                    + "; refine changes a Task only during its Preflight Run."));
        }
        Revisions.require(e.handle(), e.revision(), revision);
        var body = withInputs(e, request, inputs);
        var stored = context.tasks().read(e.id()).document();
        List<Map<String, Object>> awaits = body.containsKey(Entry.AWAITS)
                ? new TicketWaits(context).refs(body.get(Entry.AWAITS)) : null;
        var changed = body.keySet().stream().filter(key -> switch (key) {
            case "description" -> !String.valueOf(body.get(key)).strip()
                    .equals(TaskBody.description(stored.body()).strip());
            case Entry.AWAITS -> !awaits.stream().map(r -> r.get("handle")).toList().equals(e.awaits());
            default -> !body.get(key).equals(stored.frontmatter().get(key));
        }).toList();
        if (changed.isEmpty()) {
            return read.detail(e.id());
        }
        if (changed.contains("outputs")) {
            var probe = new LinkedHashMap<>(stored.frontmatter());
            probe.put("outputs", body.get("outputs"));
            checkOutputs(context.testRender(probe, stored.body(), context.order()).maps("outputs"));
        }
        return change(e, revision, Operations.REFINE, changed, "refined", fm -> {
            changed.forEach(key -> {
                if (key.equals(Entry.AWAITS)) {
                    replaceRefs(fm, Entry.AWAITS, awaits);
                } else if (!key.equals("description")) {
                    fm.put(key, body.get(key));
                }
            });
            // What it newly selects is observed now, since start could not (Inputs a Preflight adds, creates or loses).
            new PreflightPins(context).refined(e, stored.frontmatter(), fm,
                            changed.contains("description") ? (String) body.get("description") : null)
                    .ifPresent(observed -> fm.put(ObservedInputs.FIELD, observed.toTree()));
        }, changed.contains("description") ? (String) body.get("description") : null, true);
    }

    /** The body with the input flags applied over the Task's stored inputs; an {@code id} value names a Document. */
    private Map<String, Object> withInputs(Entry e, Map<String, Object> body, InputFlags inputs) {
        for (var id : inputs.ids()) {
            if (context.documents().find(id).isEmpty()) {
                throw new ToolException(Problem.rejected("--input " + id + " names no Document; name a ticket by "
                        + "its file's glob, roadmap/ticket/TICKET-NNNN-*.md."));
            }
        }
        return inputs.applyTo(body, context.tasks().read(e.id()).document().frontmatter().get("inputs"));
    }

    Map<String, Object> cancel(String ref, long revision, String reason) {
        var e = context.task(ref);
        if (e.state() == TaskState.DONE) {
            throw new ToolException(Problem.rejected(e.handle() + " is done; it cannot be cancelled."));
        }
        return read.detail(context.leaving(e, revision, Operations.CANCEL, "cancelled"
                + (reason == null ? "" : ": " + reason), fm -> {
                    TaskListContext.put(e, fm, TaskStatus.cancel());
                    if (e.reviewClaimed()) {
                        TaskListContext.leaseOf(e).end(fm);
                    }
                }));
    }

    /**
     * Sets or clears the Interaction Mode of a Task or a Group (Interaction Modes in the Tools items 1 and 5). The
     * choice is the human's, so an Agent quotes the human's keyword. What is finished refuses it: a done or cancelled
     * Task, and a Group whose Tasks, Sets and Loops all are. A call that changes nothing writes nothing.
     *
     * @param mode   {@code null} to clear it
     * @param reason why, or {@code null}; an Agent has to give one
     */
    Map<String, Object> workmode(String ref, long revision, InteractionMode mode, String reason, boolean asAgent) {
        var order = context.order();
        var e = order.group(ref).orElseGet(() -> context.entry(ref));
        if (!e.isTask() && !e.isGroup()) {
            throw ToolException.usage(e.handle() + " is a " + e.index().type()
                    + "; only a Task or a Group has an Interaction Mode.");
        }
        if (asAgent && (reason == null || reason.isBlank())) {
            throw new ToolException(Problem.rejected("The Interaction Mode is the human's choice; an Agent sets it only "
                    + "on their keyword and quotes it with --reason."));
        }
        Revisions.require(e.handle(), e.revision(), revision);
        if (e.isTask() && e.state().isFinal()) {
            throw new ToolException(Problem.rejected(e.handle() + " is " + e.status()
                    + "; its Interaction Mode changes only before that, or after a redo."));
        }
        if (e.isGroup()) {
            var members = order.tasks().stream().filter(t -> t.group().equals(e.group())).toList();
            if (!members.isEmpty() && members.stream().allMatch(t -> finished(t, order))) {
                throw new ToolException(Problem.rejected("Everything in Group " + e.handle() + " is done or cancelled; "
                        + "its Interaction Mode changes only once a new Task is added."));
            }
        }
        if (Objects.equals(e.fm().get(InteractionMode.FIELD), mode == null ? null : mode.text())) {
            return read.detail(e.id());
        }
        String line = (mode == null ? "cleared" : mode.text())
                + (reason == null || reason.isBlank() ? "" : ": " + reason.strip());
        return change(e, revision, Operations.WORKMODE, List.of(), line, fm -> {
            if (mode == null) {
                fm.remove(InteractionMode.FIELD);
            } else {
                fm.put(InteractionMode.FIELD, mode.text());
            }
        }, null, false);
    }

    /** Whether nothing is left to work on: done or cancelled, an expanded Loop once its instances are. */
    private static boolean finished(Entry e, PlannedOrder order) {
        return e.state() == TaskState.CANCELLED || (e.isLoop() ? order.isDone(e) : e.state() == TaskState.DONE);
    }

    Map<String, Object> createGroup(Map<String, Object> body) {
        String key = String.valueOf(body.get("key"));
        String description = body.get("description") instanceof String s ? s : "";
        checkParses(key, description);
        ensureDefaultGroup();
        if (context.order().group(key).isPresent()) {
            throw new ToolException(Problem.rejected("Group '" + key + "' already exists."));
        }
        var fields = new LinkedHashMap<String, Object>();
        fields.put("key", key);
        fields.put("vars", body.getOrDefault("vars", Map.of()));
        fields.put("defaults", typedDefaults(Entry.map(body.get("defaults"))));
        if (body.get(ReviewAndClose.FIELD) != null) {
            fields.put(ReviewAndClose.FIELD, body.get(ReviewAndClose.FIELD));
        }
        var stored = context.tasks().create(new NewDocument(Entry.GROUP, String.valueOf(body.get("title")),
                ENABLED, context.settings().author(), null, List.of(), fields, description,
                TaskList.directory(context.workspace())));
        return read.detail(stored.entry().id().toString());
    }

    /**
     * {@code vars} and {@code defaults} are merged entry by entry; {@code unset} removes entries first. Every member
     * Task whose rendering changes gets its revision raised before the Group is written, so an abort leaves at most
     * a raise without a change, never a change without a raise. Making a member unrenderable is refused.
     */
    Map<String, Object> updateGroup(String ref, long revision, Map<String, Object> body) {
        var g = context.group(ref);
        var unset = body.get("unset") instanceof List<?> l ? l.stream().map(String::valueOf).toList() : List.<String>of();
        for (var entry : unset) {
            if (!entry.startsWith("var.") && !entry.startsWith("default.") && !entry.equals(ReviewAndClose.FIELD)) {
                throw ToolException.usage("--unset takes var.<key>, default.<field> or " + ReviewAndClose.FIELD
                        + ", not '" + entry + "'.");
            }
        }
        if (body.get("description") instanceof String description) {
            checkParses(g.group(), description);
        }
        Revisions.require(g.handle(), g.revision(), revision);
        var index = g.index();
        var after = new Entry(new DocumentIndex.Entry(index.id(), index.handle(), index.type(), index.path(),
                groupFields(g.fm(), body, unset)));
        var changed = rerendered(g, after);

        String history = "re-rendered by group update " + g.handle();
        var fields = groupFieldsChanged(body, unset);
        var raised = new ArrayList<Map<String, Object>>();
        try {
            for (var member : changed) {
                raised.add(item(member, "revision", raise(member.id(), fields, history)));
            }
            var stored = context.tasks().update(g.id(), revision, doc -> new Document(
                    groupFields(doc.frontmatter(), body, unset),
                    body.get("description") instanceof String s ? History.withDescription(doc.body(), s) : doc.body()));
            var view = read.detail(stored.entry().id().toString());
            view.put("re-rendered", raised);
            return view;
        } catch (ToolException e) {
            if (raised.isEmpty()) {
                throw e;
            }
            var p = e.problem();
            String done = raised.stream().map(r -> r.get("handle") + " to r" + r.get("revision"))
                    .collect(Collectors.joining(", "));
            throw new ToolException(new Problem(p.type(), p.title(), p.status(), p.detail() + " (group update "
                    + g.handle() + " stopped after raising " + done + "; the Group is unchanged)", p.exit(),
                    p.extensions()).with("re-rendered", raised), e);
        }
    }

    private Map<String, Object> groupFields(Map<String, Object> current, Map<String, Object> body,
            List<String> unset) {
        var fm = new LinkedHashMap<>(current);
        if (body.get("title") instanceof String title) {
            fm.put("title", title);
        }
        fm.put("vars", merged(fm.get("vars"), "var.", unset, Entry.map(body.get("vars"))));
        fm.put("defaults", merged(fm.get("defaults"), "default.", unset,
                typedDefaults(Entry.map(body.get("defaults")))));
        if (unset.contains(ReviewAndClose.FIELD)) {
            fm.remove(ReviewAndClose.FIELD);
        }
        if (body.get(ReviewAndClose.FIELD) != null) {
            fm.put(ReviewAndClose.FIELD, body.get(ReviewAndClose.FIELD));
        }
        return fm;
    }

    /** What rendering a Task gave: its rendered fields, body and vars, or the failure. */
    private record Outcome(List<Object> rendered, String error) {
    }

    /**
     * The member Tasks whose rendering against {@code after} differs from that against {@code before}, in Planned
     * Order; refused (exit 2) if one renders against {@code before} and fails against {@code after}.
     */
    private List<Entry> rerendered(Entry before, Entry after) {
        var brief = new AtomicReference<Map<String, Object>>();
        var renderer = new RenderTask(context.settings().configVars(), () -> {
            if (brief.get() == null) {
                brief.set(context.documents().briefVars());
            }
            return brief.get();
        });
        var inputs = new HashMap<List<Map<String, Object>>, Map<String, Object>>();
        Function<List<Map<String, Object>>, Map<String, Object>> inputData =
                list -> inputs.computeIfAbsent(list, context::inputData);

        var changed = new ArrayList<Entry>();
        var unrenderable = new ArrayList<Map<String, Object>>();
        for (var member : context.order().tasks()) {
            if (!member.isTask() || !member.group().equals(before.group())) {
                continue;
            }
            var doc = context.tasks().read(member.id()).document();
            var was = outcome(() -> renderer.render(doc.frontmatter(), doc.body(), before, inputData));
            var will = outcome(() -> renderer.render(doc.frontmatter(), doc.body(), after, inputData));
            if (was.error() == null && will.error() != null) {
                unrenderable.add(item(member, "error", will.error()));
            } else if (!was.equals(will)) {
                changed.add(member);
            }
        }
        if (!unrenderable.isEmpty()) {
            int n = unrenderable.size();
            throw new ToolException(Problem.usage("group update " + before.handle() + " would make " + n
                    + (n == 1 ? " Task" : " Tasks") + " unrenderable: " + unrenderable.stream()
                    .map(u -> u.get("handle") + ": " + u.get("error")).collect(Collectors.joining("; ")))
                    .with("unrenderable", unrenderable));
        }
        return changed;
    }

    /** {@code {handle, <key>}}, in that order. */
    private static Map<String, Object> item(Entry member, String key, Object value) {
        var item = new LinkedHashMap<String, Object>();
        item.put("handle", member.handle().toString());
        item.put(key, value);
        return item;
    }

    private static Outcome outcome(Supplier<Rendered> render) {
        try {
            var r = render.get();
            return new Outcome(List.of(r.fields(), r.description(), new LinkedHashMap<>(r.vars())), null);
        } catch (RenderException e) {
            return new Outcome(null, e.getMessage());
        }
    }

    /** The Group's keys a {@code group update} changes: those of its body, {@code unset} by what it removes. */
    private static List<String> groupFieldsChanged(Map<String, Object> body, List<String> unset) {
        var fields = new LinkedHashSet<String>();
        for (var key : body.keySet()) {
            if (!key.equals("unset")) {
                fields.add(key);
            }
        }
        for (var entry : unset) {
            fields.add(entry.startsWith("var.") ? "vars" : entry.startsWith("default.") ? "defaults" : entry);
        }
        return List.copyOf(fields);
    }

    /**
     * Raises a member's revision with a History line; a member written in between is read once more. A member with a
     * Preflight that is open or awaiting approval goes to {@code draft} in the same write, since its Group's
     * {@code vars} or {@code defaults} are its preconditions.
     */
    private long raise(String id, List<String> fields, String history) {
        try {
            return raiseOnce(id, fields, history);
        } catch (ToolException e) {
            if (e.problem().exit() != ExitCode.CONFLICT) {
                throw e;
            }
            return raiseOnce(id, fields, history);
        }
    }

    private long raiseOnce(String id, List<String> fields, String history) {
        var current = context.entry(id);
        var stored = context.tasks().update(id, current.revision(), doc -> {
            long next = ((Number) doc.frontmatter().get("revision")).longValue() + 1; // what the store writes
            var fm = new LinkedHashMap<>(doc.frontmatter());
            String from = null;
            String to = null;
            if (Preflight.reopens(fm)) {
                from = String.valueOf(fm.get("status"));
                TaskStatus.writeDraft(fm);
                to = String.valueOf(fm.get("status"));
            }
            if (current.isTask()) {
                TaskStatus.settle(doc.frontmatter(), fm); // the final pass of edited, which this write does not use
            }
            return new Document(fm, History.append(doc.body(), context.now(), next,
                    context.settings().author(), null, from, to, Operations.GROUP_UPDATE, fields, history));
        });
        return new Entry(stored.entry()).revision();
    }

    /** A Group's description is a template, rendered when a Prompt is built; it must parse. */
    private static void checkParses(String key, String description) {
        String where = "(Group " + key + ") description";
        try {
            Templates.builder().build().parse(where, description);
        } catch (TemplateException e) {
            throw ToolException.usage("Group '" + key + "': the description does not parse: " + e.getMessage());
        }
    }

    private static Map<String, Object> merged(Object current, String prefix, List<String> unset,
            Map<String, Object> changes) {
        var out = new LinkedHashMap<>(Entry.map(current));
        unset.stream().filter(u -> u.startsWith(prefix)).forEach(u -> out.remove(u.substring(prefix.length())));
        out.putAll(changes);
        return out;
    }

    /** {@code --default} values arrive as text; they take the type the Task schema declares for the field. */
    private Map<String, Object> typedDefaults(Map<String, Object> defaults) {
        var schema = context.tasks().types().type(Entry.TASK).map(DocumentType::schema).orElse(null);
        var out = new LinkedHashMap<String, Object>();
        defaults.forEach((field, value) -> {
            var declared = schema == null ? null : schema.properties().get(field);
            if (declared == null) {
                throw ToolException.usage("Default '" + field + "' is not a Task field.");
            }
            if (field.equals(TaskType.FIELD) || field.equals(InteractionMode.FIELD)) {
                throw new ToolException(Problem.rejected("'" + field + "' is no default of a Group: "
                        + (field.equals(TaskType.FIELD) ? "it marks a single Task."
                        : "set the Group's own mode with workmode.")));
            }
            if (field.equals(Preflight.FIELD) && !(value instanceof Map<?, ?>)) {
                throw new ToolException(Problem.rejected("No Group omits the Preflight for its Tasks; a default "
                        + "preflight is a block."));
            }
            if (field.equals(QualityCheck.FIELD) && !(value instanceof Map<?, ?>)) {
                throw new ToolException(Problem.rejected("A default quality-check is a block {template, role, "
                        + "always}."));
            }
            if (field.equals(Consult.FIELD)) {
                refuseConsult(value);
            }
            out.put(field, value instanceof String text && declared.type() != null
                    ? typed(field, declared.type(), text) : value);
        });
        return out;
    }

    private static Object typed(String field, String type, String text) {
        try {
            return switch (type) {
                case "integer" -> Long.parseLong(text.strip());
                case "number" -> Double.parseDouble(text.strip());
                case "boolean" -> switch (text.strip()) {
                    case "true" -> true;
                    case "false" -> false;
                    default -> throw new NumberFormatException(text);
                };
                case "array" -> text.isBlank() ? List.of() : Arrays.stream(text.split(",")).map(String::strip).toList();
                default -> text;
            };
        } catch (NumberFormatException e) {
            throw ToolException.usage("Default '" + field + "' expects " + type + ", not '" + text + "'.");
        }
    }

    /** {@code enabled} switches a Group on, otherwise off; the reason is kept while it is off. */
    Map<String, Object> switchGroup(String ref, long revision, boolean enabled, String reason) {
        var g = context.group(ref);
        if (g.disabled() != enabled) {
            throw new ToolException(Problem.rejected("Group " + g.handle() + " is already "
                    + (enabled ? ENABLED : DISABLED) + "."));
        }
        var stored = context.tasks().update(g.id(), revision, doc -> {
            var fm = new LinkedHashMap<>(doc.frontmatter());
            fm.put("status", enabled ? ENABLED : DISABLED);
            fm.remove("reason");
            if (!enabled && reason != null) {
                fm.put("reason", reason);
            }
            return new Document(fm, doc.body());
        });
        return read.detail(stored.entry().id().toString());
    }

    /**
     * Deletes a disabled Group with its Tasks, Sets, Loops and their snapshots; refused while one of them runs or
     * awaits review, is done (unless {@code cleanup}), or is referred to from outside the Group.
     */
    Map<String, Object> deleteGroup(String ref, boolean cleanup, boolean dryRun) {
        var g = context.group(ref);
        if (Entry.DEFAULT_GROUP.equals(g.group())) {
            throw new ToolException(Problem.rejected("The Default Group cannot be deleted."));
        }
        if (!g.disabled()) {
            throw new ToolException(Problem.rejected("Group " + g.handle() + " is enabled; disable it first."));
        }
        var entries = context.entries();
        var byId = context.byIdOrHandle(entries);
        var members = new PlannedOrder(entries).tasks().stream().filter(e -> e.group().equals(g.group())).toList();
        var memberIds = members.stream().map(Entry::id).toList();
        var violations = new ArrayList<String>();
        for (var m : members) {
            if (m.state() == TaskState.IN_PROGRESS || m.state() == TaskState.IN_REVIEW) {
                violations.add(m.handle() + " is " + m.status() + ".");
            } else if (m.state() == TaskState.DONE && !cleanup) {
                violations.add(m.handle() + " is done; --cleanup deletes completed work too.");
            }
        }
        for (var e : entries) {
            if (!e.isWork() || e.group().equals(g.group())) {
                continue;
            }
            for (var target : references(e)) {
                var t = byId.get(target);
                if (t != null && memberIds.contains(t.id())) {
                    violations.add(e.handle() + " in '" + e.group() + "' refers to " + t.handle() + ".");
                }
            }
        }
        if (!violations.isEmpty()) {
            throw new ToolException(Problem.rejected("Group " + g.handle() + " cannot be deleted.")
                    .with("violations", violations));
        }
        var snapshots = members.stream().filter(Entry::isSet).flatMap(s -> context.snapshots(s).stream()).toList();
        if (!dryRun) {
            snapshots.forEach(context.files()::delete);
            for (var m : members) {
                context.tasks().delete(m.id(), context.settings().author());
            }
            context.tasks().delete(g.id(), context.settings().author());
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("group", g.handle().toString());
        result.put("deleted", members.stream().map(m -> m.handle().toString()).toList());
        result.put("snapshots", snapshots.stream().map(context.workspace()::relativize).toList());
        result.put("dry-run", dryRun);
        return result;
    }

    /** What an entry names by ID or Handle: dependencies, Loop inputs, Sets, generators and Update targets. */
    private static List<String> references(Entry e) {
        var out = new ArrayList<>(e.dependsOn());
        for (var input : e.fm().get("inputs") instanceof List<?> l ? l : List.of()) {
            if (Entry.map(input).get("from") instanceof String from) {
                out.add(from);
            }
        }
        var generator = Entry.map(e.fm().get("generator"));
        for (var key : List.of("outputs-of", "task")) {
            if (generator.get(key) instanceof String target) {
                out.add(target);
            }
        }
        if (Entry.map(e.fm().get("for-each")).get("set") instanceof String set) {
            out.add(set);
        }
        e.string("update").ifPresent(out::add);
        return out;
    }

    Map<String, Object> reorder(String ref, String before, String after) {
        if ((before == null) == (after == null)) {
            throw ToolException.usage("Give exactly one of --before and --after.");
        }
        var moving = context.entry(ref);
        var target = context.entry(before != null ? before : after);
        if (moving.isGroup() != target.isGroup()) {
            throw ToolException.usage("Reorder moves a Task among Tasks or a Group among Groups.");
        }
        if (moving.isWork() && !moving.group().equals(target.group())) {
            throw ToolException.usage("Tasks are ordered within their Group; " + moving.handle() + " is in '"
                    + moving.group() + "', " + target.handle() + " in '" + target.group()
                    + "'. Move the Task with update --group, or reorder the Groups.");
        }
        var order = context.order();
        var siblings = new ArrayList<>(moving.isGroup() ? order.groups() : order.tasks().stream()
                .filter(t -> t.group().equals(moving.group())).toList());
        siblings.removeIf(s -> s.id().equals(moving.id()));
        siblings.sort(Comparator.comparingDouble(Entry::order).thenComparing(Entry::handle));
        int at = indexOf(siblings, target);
        double value;
        if (before != null) {
            double previous = at == 0 ? siblings.get(0).order() - 2 : siblings.get(at - 1).order();
            value = (previous + target.order()) / 2;
        } else {
            double next = at == siblings.size() - 1 ? target.order() + 2 : siblings.get(at + 1).order();
            value = (target.order() + next) / 2;
        }
        if (moving.isGroup()) {
            var ranks = new HashMap<String, Double>();
            order.groups().forEach(g -> ranks.put(g.group(), g.id().equals(moving.id()) ? value : g.order()));
            checkGroupOrder(ranks);
        }
        context.change(moving, moving.revision(), Operations.MOVE, "moved " + (before != null ? "before " : "after ")
                + target.handle(), fm -> fm.put("order", value), null, false);
        var reordered = context.order();
        var list = (moving.isGroup() ? reordered.groups() : reordered.tasks()).stream()
                .map(x -> x.handle().toString()).toList();
        return Map.of("order", list);
    }

    private static int indexOf(List<Entry> list, Entry target) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(target.id())) {
                return i;
            }
        }
        throw ToolException.usage("Cannot place an entry relative to itself.");
    }

    private List<Map<String, Object>> dependencyRefs(Object raw, String groupKey, PlannedOrder order, Entry self) {
        var refs = new ArrayList<Map<String, Object>>();
        if (!(raw instanceof List<?> deps)) {
            return refs;
        }
        var byId = context.byIdOrHandle(context.entries());
        for (var dep : deps) {
            var target = byId.get(String.valueOf(dep));
            if (target == null || !target.isWork()) {
                throw new ToolException(Problem.rejected("depends-on names " + dep
                        + ", which is not a Task, Set or Loop."));
            }
            if (order.rank(target.group()) > order.rank(groupKey)) {
                throw new ToolException(Problem.rejected("depends-on " + target.handle() + " is in the later Group '"
                        + target.group() + "'; a Task may depend only on its own or earlier Groups."));
            }
            if (self != null && TaskReadiness.dependencies(order).closesCycle(self, target, byId)) {
                throw new ToolException(Problem.rejected("depends-on " + target.handle() + " would make a cycle."));
            }
            refs.add(Entry.ordered("id", target.id(), "rel", "depends-on"));
        }
        return refs;
    }

    /** Tasks depending on {@code moved} must stay in its new Group or a later one. */
    private static void checkDependants(Entry moved, String newGroup, PlannedOrder order) {
        for (var t : order.tasks()) {
            if (t.dependsOn().contains(moved.id()) && order.rank(t.group()) < order.rank(newGroup)) {
                throw new ToolException(Problem.rejected(t.handle() + " depends on " + moved.handle()
                        + " and is in an earlier Group than '" + newGroup + "'."));
            }
        }
    }

    private void checkGroupOrder(Map<String, Double> ranks) {
        var entries = context.entries();
        var byId = context.byIdOrHandle(entries);
        for (var t : entries.stream().filter(Entry::isTask).toList()) {
            for (var dep : t.dependsOn()) {
                var d = byId.get(dep);
                if (d != null && ranks.getOrDefault(d.group(), 0.0) > ranks.getOrDefault(t.group(), 0.0)) {
                    throw new ToolException(Problem.rejected("The move would put Group '" + d.group() + "' after '"
                            + t.group() + "', but " + t.handle() + " depends on " + d.handle() + "."));
                }
            }
        }
    }

    /** An {@code enrich} output extends an existing draft Document; an approved one is frozen (exit 5). */
    private void checkEnrichTarget(Map<String, Object> output) {
        if (!"enrich".equals(output.get("mode")) || !(output.get("id") instanceof String id)) {
            throw new ToolException(Problem.rejected("Output " + output + ": mode must be 'enrich', with an id."));
        }
        var target = context.documents().find(id).orElseThrow(() -> new ToolException(Problem.rejected(
                "The enrich target " + id + " does not exist.")));
        if (!"draft".equals(target.status())) {
            throw new ToolException(Problem.rejected("The enrich target " + target.handle() + " is "
                    + target.status() + "; only a draft can be extended."));
        }
    }

    /** Finding Kinds exist; the template resolves and agrees with the Task's role and outputs (exit 5). */
    private void checkTemplateAndOutputs(Rendered rendered, String group, String role) {
        var outputs = rendered.maps("outputs");
        checkOutputs(outputs);
        if (!(rendered.fields().get("template") instanceof String name)) {
            return;
        }
        checkTemplate(name, outputs, group, role);
    }

    /** Each output has one of the shapes (Outputs as a contract), names a Finding Kind and a draft to enrich. */
    private void checkOutputs(List<Map<String, Object>> outputs) {
        var findingKinds = context.tasks().types().findingKinds();
        for (var output : outputs) {
            Outputs.problem(output).ifPresent(problem -> {
                throw new ToolException(Problem.rejected(problem));
            });
            if (output.get("kind") instanceof String kind && findingKinds.kind(kind).isEmpty()) {
                throw new ToolException(Problem.rejected("Output kind '" + kind + "' is not a Finding Kind "
                        + findingKinds.names() + "."));
            }
            if (output.get("mode") != null) {
                checkEnrichTarget(output);
            }
        }
    }

    private void checkTemplate(String name, List<Map<String, Object>> outputs, String group, String role) {
        var fields = new HashMap<String, String>();
        fields.put("group", group);
        if (role != null) {
            fields.put("role", role);
        }
        var searchPath = context.searchPath();
        var file = searchPath.find(name, fields).found().orElseThrow(() -> new ToolException(Problem.rejected(
                "Template '" + name + "' is not found along the search path " + searchPath.entries() + ".")));
        var template = PromptTemplate.of(context.codec().parse(context.files().read(file).orElse("")));
        if (template.role() != null && role != null && !template.role().equals(role)) {
            throw new ToolException(Problem.rejected("Template '" + name + "' is for the role " + template.role()
                    + ", not " + role + "."));
        }
        if (!template.outputs().isEmpty()) {
            for (var output : outputs) {
                if (output.get("type") instanceof String type && !template.outputTypes().contains(type)) {
                    throw new ToolException(Problem.rejected("Template '" + name + "' produces "
                            + template.outputTypes() + ", not " + type + "."));
                }
            }
        }
    }

    private Map<String, Object> change(Entry e, long revision, Operation operation, List<String> fields,
            String history, Consumer<Map<String, Object>> edit, String description, boolean testRender) {
        return read.detail(context.change(e, revision, operation, fields, history, edit, description,
                testRender));
    }
}
