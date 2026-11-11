package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.domain.Document;
import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.task.domain.Entry;
import com.gft.tsbo.agenttools.task.domain.History;
import com.gft.tsbo.agenttools.task.domain.PlannedOrder;
import com.gft.tsbo.agenttools.task.domain.TaskState;
import com.gft.tsbo.agenttools.task.usecase.RenderTask.RenderException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** The Agent Commands and the transitions of a Task: the stop rules, Runs, Blockers and Reviews. */
final class Transitions {

    private final TaskListContext context;
    private final Readiness readiness;
    private final ReadModel read;

    Transitions(TaskListContext context, Readiness readiness, ReadModel read) {
        this.context = context;
        this.readiness = readiness;
        this.read = read;
    }

    Result next(boolean claim, String run) {
        blockUnrenderable();
        var stop = stopped(true);
        if (stop.isPresent()) {
            return stop.get();
        }
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        for (var t : order.tasks()) {
            if (t.state() == TaskState.OPEN && readiness.ready(t, byId, order)) {
                return Result.ok(claim ? start(t.id(), t.revision(), run) : read.detail(t.id()));
            }
        }
        return stopped(false).orElseGet(() -> nothingReady(order));
    }

    Result ready() {
        blockUnrenderable();
        var stop = stopped(false);
        if (stop.isPresent()) {
            return stop.get();
        }
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        var byId = context.byIdOrHandle(entries);
        var ready = new ArrayList<Object>();
        for (var t : order.tasks()) {
            if (t.state() == TaskState.OPEN && readiness.ready(t, byId, order)) {
                ready.add(read.summary(t, byId, order));
            }
        }
        if (!ready.isEmpty()) {
            return Result.ok(ready);
        }
        var running = order.tasks().stream().filter(t -> t.state() == TaskState.IN_PROGRESS).toList();
        if (!running.isEmpty()) {
            return Result.stopped(StopReason.BUSY, Map.of("running", handles(running)));
        }
        return stopped(false).orElseGet(() -> nothingReady(order));
    }

    /**
     * Raises a Blocker on every open Task that no longer renders (Templated Task definitions), before the stop
     * check, so the line stops on it.
     */
    private void blockUnrenderable() {
        var order = context.order();
        for (var t : order.tasks()) {
            if (t.state() != TaskState.OPEN || !t.openBlockers().isEmpty()) {
                continue;
            }
            try {
                var stored = context.tasks().read(t.id());
                context.render(stored.document().frontmatter(), stored.document().body(), order);
            } catch (RenderException e) {
                raiseBlocker(t, "at-task", "The Task no longer renders: " + e.getMessage());
            }
        }
    }

    /** Stop the line: an open Blocker anywhere (exit 10); with {@code busy}, a running Task (exit 14). */
    private Optional<Result> stopped(boolean busy) {
        var all = context.order().tasks();
        var blockers = new ArrayList<Object>();
        for (var t : all) {
            for (var b : t.openBlockers()) {
                blockers.add(Map.of("task", t.handle().toString(), "blocker", String.valueOf(b.get("id")),
                        "question", String.valueOf(b.get("question"))));
            }
        }
        if (!blockers.isEmpty()) {
            return Optional.of(Result.stopped(StopReason.WAITING_FOR_HUMAN, Map.of("blockers", blockers)));
        }
        var running = all.stream().filter(t -> t.state() == TaskState.IN_PROGRESS).toList();
        if (busy && !running.isEmpty()) {
            return Optional.of(Result.stopped(StopReason.BUSY, Map.of("running", handles(running))));
        }
        return Optional.empty();
    }

    private static Result nothingReady(PlannedOrder order) {
        var inReview = order.tasks().stream().filter(t -> t.state() == TaskState.IN_REVIEW).toList();
        var waiting = order.tasks().stream().filter(t -> t.state() == TaskState.OPEN && !t.callable()).toList();
        if (inReview.isEmpty() && waiting.isEmpty()) {
            return Result.stopped(StopReason.DONE, Map.of());
        }
        return Result.stopped(StopReason.WAITING_FOR_HUMAN, Map.of("in-review", handles(inReview),
                "waiting", handles(waiting)));
    }

    private static List<String> handles(List<Entry> entries) {
        return entries.stream().map(e -> e.handle().toString()).toList();
    }

    Map<String, Object> start(String ref, long revision, String run) {
        var t = context.task(ref);
        if (t.revision() != revision) {
            throw new ToolException(Problem.conflict(t.handle() + " is at revision " + t.revision() + ", not "
                    + revision + "; read it again.").with("revision", t.revision()));
        }
        var entries = context.entries();
        var order = new PlannedOrder(entries);
        List<String> reasons;
        try {
            reasons = readiness.notReady(t, context.byIdOrHandle(entries), order);
        } catch (RenderException e) {
            raiseBlocker(t, "at-task", "The Task no longer renders: " + e.getMessage());
            throw new ToolException(Problem.rejected(t.handle() + " does not render; a Blocker was raised."));
        }
        if (!reasons.isEmpty()) {
            throw new ToolException(Problem.rejected(t.handle() + " is not ready.").with("reasons", reasons));
        }
        return change(t, revision, "started", fm -> {
            fm.put("status", TaskState.IN_PROGRESS.text());
            fm.put("started", context.now());
            if (run != null) {
                fm.put("run", run);
            } else {
                fm.remove("run");
            }
        });
    }

    Map<String, Object> log(String ref, String message) {
        var t = context.task(ref);
        var stored = context.tasks().amend(t.id(), doc -> {
            String run = doc.frontmatter().get("run") instanceof String r ? r : null;
            return new Document(doc.frontmatter(), History.append(doc.body(), context.now(),
                    context.settings().author(), run, message));
        });
        return read.detail(stored.entry().id().toString());
    }

    Map<String, Object> finish(String ref, String summary) {
        var t = context.task(ref);
        if (t.state() != TaskState.IN_PROGRESS) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + ", not in-progress."));
        }
        var order = context.order();
        var stored = context.tasks().read(t.id());
        var rendered = context.render(stored.document().frontmatter(), stored.document().body(), order);
        var violations = new ArrayList<String>();
        var findings = new ArrayList<DocumentStore.Stored>();
        Instant started = t.string("started").map(Instant::parse).orElse(Instant.EPOCH);
        for (var output : rendered.maps("outputs")) {
            checkOutput(t, output, started, violations, findings);
        }
        if (!violations.isEmpty()) {
            failedRun(t, violations);
        }
        boolean review = !"none".equals(rendered.review());
        String history = "finished" + (summary == null ? "" : ": " + summary) + (review ? "; waiting for review" : "");
        var result = change(t, t.revision(), history, fm -> {
            fm.put("status", (review ? TaskState.IN_REVIEW : TaskState.DONE).text());
            fm.remove("started");
        });
        for (var finding : findings) {
            context.documents().update(finding.entry().id().toString(), finding.revision(), doc -> {
                var fm = new LinkedHashMap<>(doc.frontmatter());
                fm.put("status", "approved");
                return new Document(fm, doc.body());
            });
        }
        return result;
    }

    private void checkOutput(Entry t, Map<String, Object> output, Instant started, List<String> violations,
            List<DocumentStore.Stored> findings) {
        var files = context.files();
        var root = context.workspace().root();
        var documents = context.documents();
        if (output.get("mode") != null) {
            violations.add("Output " + output + ": enrich outputs arrive in P1b.");
        } else if (output.get("glob") instanceof String glob) {
            boolean changed = files.glob(root, glob).stream()
                    .anyMatch(p -> files.modified(p).map(m -> m.isAfter(started)).orElse(false));
            if (!changed) {
                violations.add("No file matching " + glob + " changed since the Run started.");
            }
        } else if (output.get("type") instanceof String type) {
            var produced = documents.index().entries().stream()
                    .filter(d -> type.equals(d.type()) && refersTo(d.frontmatter(), "derives-from", t)).toList();
            if (!"finding".equals(type)) {
                if (produced.isEmpty()) {
                    violations.add("No " + type + " Document has a derives-from reference to " + t.handle() + ".");
                }
                return;
            }
            // Findings are approved on finish: check the drafts written in this Run; earlier approved ones count.
            String kind = output.get("kind") instanceof String k ? k : null;
            var fresh = produced.stream().filter(d -> "draft".equals(d.frontmatter().get("status")))
                    .filter(d -> files.modified(root.resolve(d.path())).map(m -> m.isAfter(started)).orElse(false))
                    .toList();
            boolean approved = produced.stream().anyMatch(d -> "approved".equals(d.frontmatter().get("status")));
            if (fresh.isEmpty() && !approved) {
                violations.add("No finding Document written in this Run has a derives-from reference to "
                        + t.handle() + ".");
            }
            for (var d : fresh) {
                var stored = documents.read(d.id().toString());
                documents.types().findingKinds().check(stored.document().frontmatter(), kind)
                        .forEach(v -> violations.add(d.handle() + ": " + v));
                findings.add(stored);
            }
        } else {
            violations.add("Output " + output + " names neither a type nor a glob.");
        }
    }

    /** A Document's frontmatter has a reference with {@code rel} to {@code t}, by Document ID or Handle. */
    private static boolean refersTo(Map<String, Object> fm, String rel, Entry t) {
        return Entry.maps(fm.get("refs")).stream().anyMatch(r -> rel.equals(r.get("rel"))
                && (t.id().equals(r.get("id")) || t.handle().toString().equals(r.get("id"))));
    }

    /** A Failed Run: attempts raised, back to open, the violations in the History; a Blocker above the limit. */
    private void failedRun(Entry t, List<String> violations) {
        long attempts = t.counter("attempts") + 1;
        long limit = context.settings().attemptsLimit();
        context.tasks().update(t.id(), t.revision(), context.edited(t, "failed run: " + String.join(" ", violations),
                fm -> {
                    fm.put("status", TaskState.OPEN.text());
                    fm.put("attempts", attempts);
                    fm.remove("started");
                    if (attempts > limit) {
                        fm.put("blockers", withBlocker(Entry.maps(fm.get("blockers")), "at-task",
                                "Failed " + attempts + " times; last: " + String.join(" ", violations)));
                    }
                }, null, false));
        var problem = Problem.rejected("The outputs of " + t.handle() + " fail their checks; this Run failed.")
                .with("violations", violations).with("attempts", attempts);
        throw new ToolException(attempts > limit ? problem.with("blocked", true) : problem);
    }

    private List<Map<String, Object>> withBlocker(List<Map<String, Object>> blockers, String raisedBy,
            String question) {
        var list = new ArrayList<>(blockers);
        var blocker = new LinkedHashMap<String, Object>();
        blocker.put("id", "B" + (list.size() + 1));
        blocker.put("question", question);
        blocker.put("raised-by", raisedBy);
        blocker.put("raised", context.now());
        list.add(blocker);
        return list;
    }

    private void raiseBlocker(Entry t, String raisedBy, String question) {
        context.tasks().update(t.id(), t.revision(), context.edited(t, "blocker raised: " + question, fm -> {
            fm.put("blockers", withBlocker(Entry.maps(fm.get("blockers")), raisedBy, question));
            if (TaskState.IN_PROGRESS.text().equals(fm.get("status"))) {
                fm.put("status", TaskState.OPEN.text());
                fm.remove("started");
            }
        }, null, false));
    }

    Map<String, Object> addBlocker(String ref, String question) {
        var t = context.task(ref);
        if (t.state().isFinal()) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + "."));
        }
        raiseBlocker(t, context.settings().author(), question);
        return read.detail(t.id());
    }

    Map<String, Object> resolveBlocker(String ref, String blockerId, String answer) {
        var t = context.task(ref);
        var blocker = t.blockers().stream().filter(b -> blockerId.equals(b.get("id"))).findFirst()
                .orElseThrow(() -> new ToolException(Problem.notFound(t.handle() + " has no Blocker " + blockerId
                        + ".")));
        if (blocker.get("resolved") != null) {
            throw new ToolException(Problem.rejected(blockerId + " of " + t.handle() + " is already resolved."));
        }
        return change(t, t.revision(), "blocker " + blockerId + " resolved: " + answer, fm -> {
            var list = new ArrayList<Map<String, Object>>();
            for (var b : Entry.maps(fm.get("blockers"))) {
                var copy = new LinkedHashMap<>(b);
                if (blockerId.equals(b.get("id"))) {
                    copy.put("answer", answer);
                    copy.put("resolved-by", context.settings().author());
                    copy.put("resolved", context.now());
                }
                list.add(copy);
            }
            fm.put("blockers", list);
        });
    }

    Map<String, Object> submitReview(String ref, String reportRef) {
        var t = context.task(ref);
        if (t.state() != TaskState.IN_REVIEW) {
            throw new ToolException(Problem.rejected(t.handle() + " is " + t.status() + ", not in-review."));
        }
        var report = context.documents().index().find(reportRef).orElseThrow(() -> new ToolException(
                Problem.notFound("No Review Report " + reportRef + ".")));
        var fm = report.frontmatter();
        if (!"review-report".equals(report.type())) {
            throw new ToolException(Problem.rejected(report.handle() + " is a " + report.type()
                    + ", not a review-report."));
        }
        if (!refersTo(fm, "reviews", t)) {
            throw new ToolException(Problem.rejected(report.handle() + " has no 'reviews' reference to "
                    + t.handle() + "."));
        }
        String verdict = String.valueOf(fm.get("verdict"));
        boolean byHuman = String.valueOf(fm.get("author")).startsWith("human:");
        String review = context.render(context.tasks().read(t.id()).document().frontmatter(), "", context.order())
                .review();
        String reportId = report.id().toString();
        if ("approved".equals(verdict)) {
            boolean bothNeeded = review.equals("agent+human");
            if (!byHuman && (bothNeeded || review.equals("human"))) {
                if (!bothNeeded) {
                    throw new ToolException(Problem.rejected(t.handle() + " needs a human's review; "
                            + report.handle() + " is by " + fm.get("author") + "."));
                }
                return change(t, t.revision(), "approved by an Agent in " + report.handle()
                        + "; waiting for the human", f -> f.put("agent-approval", reportId));
            }
            if (bothNeeded && t.string("agent-approval").isEmpty()) {
                throw new ToolException(Problem.rejected(t.handle() + " is reviewed by an Agent, then by the human; "
                        + "no Agent has approved it yet."));
            }
            return change(t, t.revision(), "approved in " + report.handle(),
                    f -> f.put("status", TaskState.DONE.text()));
        }
        if (!"changes-requested".equals(verdict)) {
            throw new ToolException(Problem.rejected(report.handle() + " has the verdict '" + verdict
                    + "', not approved or changes-requested."));
        }
        long rework = t.counter("rework") + 1;
        return change(t, t.revision(), "changes requested in " + report.handle(), f -> {
            f.put("status", TaskState.OPEN.text());
            f.put("rework", rework);
            f.remove("agent-approval");
            var inputs = new ArrayList<Object>(Entry.maps(f.get("inputs")).stream()
                    .filter(i -> !"review".equals(i.get("name"))).toList());
            inputs.add(Map.of("id", reportId, "name", "review", "min-status", "draft"));
            f.put("inputs", inputs);
            if (rework > context.settings().reworkLimit()) {
                f.put("blockers", withBlocker(Entry.maps(f.get("blockers")), "at-task",
                        "Changes were requested " + rework + " times; decide how to go on."));
            }
        });
    }

    /** A transition: no new description, no test render (the definition is unchanged). */
    private Map<String, Object> change(Entry e, long revision, String history, Consumer<Map<String, Object>> edit) {
        return read.detail(context.change(e, revision, history, edit, null, false));
    }
}
