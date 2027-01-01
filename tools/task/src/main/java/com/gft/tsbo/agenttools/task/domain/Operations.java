package com.gft.tsbo.agenttools.task.domain;

import com.gft.tsbo.agenttools.common.domain.document.History.Operation;

/**
 * The operations {@code at-task} writes History for, named by their command path or, for what no command does, by
 * their cause; their classes follow Enforcing Preflight and ticket waits in at-task, item 6, and The class of the
 * History operations 0120 leaves open.
 */
public final class Operations {

    public static final Operation CREATE = Operation.content("create");
    public static final Operation UPDATE = Operation.content("update");
    public static final Operation START = Operation.lifecycle("start");
    public static final Operation LOG = Operation.lifecycle("log");
    public static final Operation FINISH = Operation.lifecycle("finish");
    public static final Operation CANCEL = Operation.lifecycle("cancel");
    public static final Operation MOVE = Operation.lifecycle("move");
    public static final Operation BLOCKER_ADD = Operation.lifecycle("blocker add");
    public static final Operation BLOCKER_RESOLVE = Operation.lifecycle("blocker resolve");
    public static final Operation REVIEW_REQUEST = Operation.lifecycle("review request");
    /** A Run that takes the review of an {@code in-review} Task (The loop of at-prompt-runner item 3). */
    public static final Operation REVIEW_CLAIM = Operation.lifecycle("review claim");
    public static final Operation REVIEW_SUBMIT = Operation.lifecycle("review submit");
    public static final Operation RELEASE = Operation.lifecycle("release");
    public static final Operation RECOVER = Operation.lifecycle("recover");
    public static final Operation REDO = Operation.lifecycle("redo");
    public static final Operation APPROVE = Operation.lifecycle("approve");
    public static final Operation PREFLIGHT = Operation.lifecycle("preflight");
    public static final Operation QUALITY_CHECK = Operation.lifecycle("quality-check");
    /** The Interaction Mode of a Task or Group set or cleared; no precondition (Interaction Modes in the Tools item 1). */
    public static final Operation WORKMODE = Operation.lifecycle("workmode");
    /** The answer whether a Task waits for an undecided ticket that amends one of its inputs; no precondition. */
    public static final Operation TRIAGE = Operation.lifecycle("triage");
    public static final Operation REFINE = Operation.content("refine");
    /** A Run that asks the human, into {@code awaiting-human}. */
    public static final Operation CONSULT = Operation.lifecycle("consult");
    /** A round or the Decisions of a Dialogue; like {@link #LOG} no precondition and no revision. */
    public static final Operation DIALOGUE = Operation.lifecycle("dialogue");
    /** Back from {@code awaiting-human} to the entry status of the Stage that consulted. */
    public static final Operation RESUME = Operation.lifecycle("resume");
    /** An open Task whose Preflight Pin went stale, back in draft. */
    public static final Operation STALE = Operation.lifecycle("stale");
    /** A member's line when its Group's update changes its rendering. */
    public static final Operation GROUP_UPDATE = Operation.content("group update");
    /** A Lease that expired, released before {@code next} or {@code start}. */
    public static final Operation EXPIRE = Operation.lifecycle("expire");
    /** A Failed Run at {@code finish}, a failed Set production or Loop expansion. */
    public static final Operation FAIL = Operation.lifecycle("fail");
    /** A Loop expanded; the instances it creates are {@link #CREATE}. */
    public static final Operation EXPAND = Operation.lifecycle("expand");
    /** A Set produced. */
    public static final Operation PRODUCE = Operation.content("produce");
    /** A snapshot appended to a Set. */
    public static final Operation SNAPSHOT = Operation.content("snapshot");
    /**
     * A legacy Preflight Pin moved into the refs by {@code at-migrate preflight-pins}; changes no precondition
     * (Reference-native Preflight Pins item 16).
     */
    public static final Operation MIGRATE = Operation.lifecycle("migrate");

    private Operations() {
    }
}
