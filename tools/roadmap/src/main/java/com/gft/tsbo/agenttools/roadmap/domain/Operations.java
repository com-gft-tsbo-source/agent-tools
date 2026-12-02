package com.gft.tsbo.agenttools.roadmap.domain;

import com.gft.tsbo.agenttools.common.domain.document.History.Operation;

/**
 * The operations {@code at-roadmap} writes History for, named by their command path or, for an expired Lease, by its
 * cause; their classes follow Enforcing Preflight and ticket waits in at-task, item 6, and The class of the History
 * operations 0120 leaves open.
 */
public final class Operations {

    /** A Map created. */
    public static final Operation CREATE = Operation.content("create");
    /** A Map updated. */
    public static final Operation UPDATE = Operation.content("update");
    public static final Operation TICKET_CREATE = Operation.content("ticket create");
    public static final Operation TICKET_UPDATE = Operation.content("ticket update");
    public static final Operation CLAIM = Operation.lifecycle("claim");
    public static final Operation LOG = Operation.lifecycle("log");
    public static final Operation TICKET_RESOLVE = Operation.content("ticket resolve");
    public static final Operation RELEASE = Operation.lifecycle("release");
    public static final Operation RECOVER = Operation.lifecycle("recover");
    public static final Operation RULE_OUT = Operation.content("rule-out");
    public static final Operation TICKET_WITHDRAW = Operation.content("ticket withdraw");
    /** A Lease that expired, released before {@code frontier}, {@code next} or {@code claim}. */
    public static final Operation EXPIRE = Operation.lifecycle("expire");
    public static final Operation REACH = Operation.lifecycle("reach");
    /** Every line {@code import-batch} writes, the imported History included. */
    public static final Operation IMPORT = Operation.content("import");

    private Operations() {
    }
}
