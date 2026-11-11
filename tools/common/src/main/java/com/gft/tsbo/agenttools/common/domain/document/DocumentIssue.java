package com.gft.tsbo.agenttools.common.domain.document;

/** One {@code lint} finding about a Document. */
public record DocumentIssue(Severity severity, String handle, String message) {

    public enum Severity { ERROR, WARNING }

    public static DocumentIssue error(String handle, String message) {
        return new DocumentIssue(Severity.ERROR, handle, message);
    }

    public static DocumentIssue warning(String handle, String message) {
        return new DocumentIssue(Severity.WARNING, handle, message);
    }
}
