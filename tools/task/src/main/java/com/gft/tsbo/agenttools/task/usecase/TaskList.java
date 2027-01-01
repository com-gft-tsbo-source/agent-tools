package com.gft.tsbo.agenttools.task.usecase;

import com.gft.tsbo.agenttools.common.port.References.Resolution;
import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.Page;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.domain.document.TypeRegistry;
import com.gft.tsbo.agenttools.common.domain.filter.FilterHelp;
import com.gft.tsbo.agenttools.common.domain.graph.GraphStyles;
import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.gft.tsbo.agenttools.common.port.TextFiles;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts.PromptData;
import com.gft.tsbo.agenttools.common.port.operation.TaskPrompts.Vars;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.common.usecase.DocumentStore;
import com.gft.tsbo.agenttools.common.usecase.TemplateSearchPath;
import com.gft.tsbo.agenttools.task.domain.InteractionMode;
import com.gft.tsbo.agenttools.task.port.Documents;
import com.gft.tsbo.agenttools.task.port.Shell;
import com.gft.tsbo.agenttools.task.port.Tickets;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;

/**
 * The Task List of one Workspace (Task model, Group definitions and variables): Groups and Tasks in
 * {@code <ws>/tasks/}, their Planned Order and derived readiness, the transitions, Reviews and Blockers.
 * State changes only through the transition methods. Other Documents (inputs, outputs, Review Reports) belong to
 * {@code at-doc} and are reached through the port {@link Documents}.
 *
 * <p>A facade over its parts: {@link ReadModel} (views), {@link TaskReadiness}, {@link Planning} (definitions and
 * order) and {@link Transitions} (Agent Commands, Runs, Blockers, Reviews), which share a {@link TaskListContext}.
 */
public final class TaskList {

    /**
     * Limits and identity of the caller, from the configuration.
     *
     * @param leaseMinutes how long a started Task stays claimed: the Run time limit plus a margin
     */
    /**
     * @param consultLimit    the {@code consult}s allowed per entry into a Stage ({@code task.consult-limit})
     * @param interactionMode the Workspace's default, {@code task.interaction-mode}
     */
    public record Settings(String author, long attemptsLimit, long reworkLimit, long consultLimit,
                           long leaseMinutes, String shell, InteractionMode interactionMode,
                           Map<String, Object> configVars) {
    }

    private final Amendments amendments;
    private final ReadModel read;
    private final Planning planning;
    private final Transitions transitions;
    private final Recovery recovery;
    private final Redo redo;
    private final TaskGraph graph;
    private final PinMigration migration;

    public TaskList(Workspace workspace, DocumentStore tasks, Documents documents, Tickets tickets, TextFiles files,
            Clock clock, Settings settings, TemplateSearchPath searchPath, DocumentCodec codec, JsonCodec json,
            Shell shell) {
        var context = new TaskListContext(workspace, tasks, documents, tickets, files, clock, settings, searchPath,
                codec, json, shell);
        var readiness = new TaskReadiness(context);
        this.amendments = readiness.amendments();
        this.read = new ReadModel(context, readiness);
        this.planning = new Planning(context, read);
        this.recovery = new Recovery(context, read);
        this.redo = new Redo(context, recovery, read);
        this.graph = new TaskGraph(context, read);
        var iteration = new Iteration(context, readiness);
        this.transitions = new Transitions(context, readiness, read, recovery, iteration);
        this.migration = new PinMigration(context);
    }

    /** What {@code at-migrate preflight-pins} reads and writes of the Task List. */
    public PinMigration pinMigration() {
        return migration;
    }

    public static Path directory(Workspace workspace) {
        return workspace.root().resolve("tasks");
    }

    // --- planning

    /**
     * @param draft   create the Task as a draft
     * @param omit    record {@code preflight: none}, the human's {@code --no-preflight}
     * @param asAgent whether an Agent calls
     */
    public Map<String, Object> create(Map<String, Object> body, boolean draft, boolean omit, boolean asAgent) {
        return planning.create(body, draft, omit, asAgent);
    }

    /** @param omit the human's {@code --preflight none} */
    /**
     * @param inputs   {@code --input <name>=<value>}, applied after the body's inputs
     * @param removals {@code --remove-input <name>}
     */
    public Map<String, Object> update(String ref, long revision, Map<String, Object> body, List<String> inputs,
            List<String> removals, boolean omit, boolean asAgent) {
        return planning.update(ref, revision, body, InputFlags.of(inputs, removals), omit, asAgent);
    }

    /**
     * @param inputs   {@code --input <name>=<value>}, applied after the body's inputs
     * @param removals {@code --remove-input <name>}
     */
    public Map<String, Object> refine(String ref, long revision, Map<String, Object> body, List<String> inputs,
            List<String> removals) {
        return planning.refine(ref, revision, body, InputFlags.of(inputs, removals));
    }

    public Map<String, Object> cancel(String ref, long revision, String reason) {
        return planning.cancel(ref, revision, reason);
    }

    public Map<String, Object> createGroup(Map<String, Object> body) {
        return planning.createGroup(body);
    }

    public Result groups(List<String> filter, Page page) {
        return read.groups(filter, page);
    }

    public Result showGroup(String ref) {
        return read.showGroup(ref);
    }

    public Map<String, Object> disableGroup(String ref, long revision, String reason) {
        return planning.switchGroup(ref, revision, false, reason);
    }

    public Map<String, Object> enableGroup(String ref, long revision) {
        return planning.switchGroup(ref, revision, true, null);
    }

    public Map<String, Object> deleteGroup(String ref, boolean cleanup, boolean dryRun) {
        return planning.deleteGroup(ref, cleanup, dryRun);
    }

    public Map<String, Object> updateGroup(String ref, long revision, Map<String, Object> body) {
        return planning.updateGroup(ref, revision, body);
    }

    /**
     * @param mode    the Interaction Mode to set, {@code null} to clear it
     * @param reason  the human's keyword, which an Agent has to give, or {@code null}
     * @param asAgent whether an Agent calls
     */
    public Map<String, Object> workmode(String ref, long revision, InteractionMode mode, String reason,
            boolean asAgent) {
        return planning.workmode(ref, revision, mode, reason, asAgent);
    }

    public Map<String, Object> reorder(String ref, String before, String after) {
        return planning.reorder(ref, before, after);
    }

    // --- Agent Commands and transitions

    public Result next(boolean claim, String run, String group) {
        return transitions.next(claim, run, group);
    }

    public Result ready(String group) {
        return transitions.ready(group);
    }

    public Map<String, Object> start(String ref, long revision, String run, Long leaseMinutes) {
        return transitions.start(ref, revision, run, leaseMinutes);
    }

    /** All but {@code message} only for a decision, {@code null} when not given. */
    public Map<String, Object> log(String ref, String message, String decidedBy, String session, String question,
            String reason, String proposed) {
        return transitions.log(ref, new Transitions.LogEntry(message, decidedBy, session, question, reason,
                proposed));
    }

    public Map<String, Object> finish(String ref, String summary) {
        return transitions.finish(ref, summary);
    }

    /**
     * @param condition {@code grilling}, {@code when:<n>}, {@code prompt:"<quote>"} or {@code null}
     */
    public Map<String, Object> consult(String ref, String run, String questions, String progress, String condition) {
        return transitions.consult(ref, run, questions, progress, condition);
    }

    public Map<String, Object> dialogue(String ref, String entry, boolean decisions) {
        return transitions.dialogue(ref, entry, decisions);
    }

    /**
     * @param reason  a human's reason to resume without Decisions, or {@code null}
     * @param asAgent whether an Agent acts, which gives no reason
     */
    public Map<String, Object> resume(String ref, long revision, String reason, boolean asAgent) {
        return transitions.resume(ref, revision, reason, asAgent);
    }

    public Map<String, Object> addBlocker(String ref, String question) {
        return transitions.addBlocker(ref, question);
    }

    public Map<String, Object> resolveBlocker(String ref, String blockerId, String answer) {
        return transitions.resolveBlocker(ref, blockerId, answer);
    }

    public Map<String, Object> requestReview(String ref, long revision, String review, String reason) {
        return transitions.requestReview(ref, revision, review, reason);
    }

    /** The Review Reports {@code review submit} has linked to the Task; it calls no Tool. */
    public Map<String, Object> reviews(String ref) {
        return read.reviews(ref);
    }

    /** @param leaseMinutes how long the Lease lasts; {@code null} for {@code task.lease-minutes} */
    public Map<String, Object> claimReview(String ref, long revision, String run, Long leaseMinutes) {
        return transitions.claimReview(ref, revision, run, leaseMinutes);
    }

    /** @param run the Run that submits, or {@code null} */
    public Map<String, Object> submitReview(String ref, String run, String reportRef, long reportRevision,
            String reopenTo) {
        return transitions.submitReview(ref, run, reportRef, reportRevision, reopenTo);
    }

    public Map<String, Object> approve(String ref, long revision, boolean asAgent) {
        return transitions.approve(ref, revision, asAgent);
    }

    public Map<String, Object> preflight(String ref, long revision, String reason, boolean asAgent) {
        return redo.preflight(ref, revision, reason, asAgent);
    }

    public Map<String, Object> qualityCheck(String ref, long revision, String reason, boolean asAgent) {
        return transitions.requestQualityCheck(ref, revision, reason, asAgent);
    }

    /**
     * @param waits      the Tasks that wait for the ticket
     * @param notWaiting the Tasks that do not, which takes a {@code reason}
     * @param asAgent    whether an Agent calls, which only lets Tasks wait
     */
    public Map<String, Object> triage(String ticket, List<String> waits, List<String> notWaiting, String reason,
            boolean asAgent) {
        return amendments.triage(ticket, waits, notWaiting, reason, asAgent);
    }

    /** The Tasks that build on a ticket this one amends, done ones included. */
    public Map<String, Object> affected(String ticket) {
        return amendments.affected(ticket);
    }

    // --- recovery

    public Map<String, Object> release(String ref, String run, String outcome, String reason) {
        return recovery.release(ref, run, outcome, reason);
    }

    public Map<String, Object> recover() {
        return recovery.recover();
    }

    /** @param to {@code draft} or {@code open}, {@code null} for {@code open} */
    public Map<String, Object> redo(String ref, String group, List<String> statuses, String to, boolean dryRun) {
        return redo.redo(ref, group, statuses, to, dryRun);
    }

    // --- views

    /**
     * What {@code at-template render --task} needs (see {@link PromptData}).
     *
     * @param stage {@code preflight}, {@code execute}, {@code quality-check}, or {@code null} for the one the Task's
     *              state calls for
     */
    public PromptData promptData(String ref, String stage) {
        return read.promptData(ref, stage);
    }

    /** What {@code at-template render} without a Task needs (see {@link Vars}). */
    public Vars workspaceVars() {
        return read.workspaceVars();
    }

    public Result show(String ref) {
        return read.show(ref);
    }

    /** The {@code --help} lines of the {@code --filter} of {@code list}, or of {@code group list} for Groups. */
    public static List<String> filterHelp(TypeRegistry types, boolean groups) {
        return FilterHelp.lines(ReadModel.filterTypes(types, groups ? ReadModel.GROUPS : ReadModel.LISTED));
    }

    /** @param all also entries that are done or cancelled */
    public Result list(List<String> filter, boolean all, Page page) {
        return read.list(filter, all, page);
    }

    /** The Task graph's own style classes, for {@code ToolModule.graphClasses}. */
    public static Map<String, String> graphClasses() {
        return TaskGraph.CLASSES;
    }

    /**
     * The Task graph as Mermaid, styled by the style catalogue and {@code common.graph.styles} of {@code config}.
     *
     * @param graphClasses the style classes of all installed Tools
     */
    public Map<String, Object> graph(List<String> filter, boolean inputs, boolean outputs, Config config,
            Map<String, String> graphClasses) {
        return graph.graph(filter, inputs, outputs, GraphStyles.of(config, graphClasses));
    }

    public Map<String, Object> progress() {
        return read.progress();
    }

    public Map<String, Object> reindex() {
        return read.reindex();
    }

    /** The Task List's answer for each ref, in the order given: {@code resolve}, from the index alone. */
    public List<Resolution> resolve(List<String> refs) {
        return read.resolve(refs);
    }

    /** The lint report of the entries {@code refs}, of the whole Task List without one. */
    public Map<String, Object> lint(List<String> refs) {
        return read.lint(refs);
    }
}
