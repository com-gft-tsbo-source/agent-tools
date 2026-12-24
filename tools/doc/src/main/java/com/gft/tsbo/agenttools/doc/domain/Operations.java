package com.gft.tsbo.agenttools.doc.domain;

import com.gft.tsbo.agenttools.common.domain.document.History.Operation;

/**
 * The operations {@code at-doc}'s store writes History lines for (A History for at-doc's Documents). A new Document's
 * line is a {@code content} line; the class of a later write's line follows whether it changes content, as
 * {@code content-revision} counts it, so the store gives it and these are names only.
 */
public final class Operations {

    /** A new draft: {@code create}, or the successor {@code supersede} creates. */
    public static final Operation CREATE = Operation.content("create");
    public static final Operation SUPERSEDE = Operation.content("supersede");
    public static final Operation IMPORT = Operation.content("import");

    public static final String REVISE = "revise";
    public static final String REANCHOR = "reanchor";
    public static final String ITEM_ADD = "item add";
    public static final String ITEM_REPLACE = "item replace";
    public static final String SUBMIT = "submit";
    public static final String APPROVE = "approve";
    public static final String REWORK = "rework";
    /** A predecessor that becomes {@code superseded} when its successor is approved. */
    public static final String SUPERSEDED = "supersede";

    private Operations() {
    }
}
