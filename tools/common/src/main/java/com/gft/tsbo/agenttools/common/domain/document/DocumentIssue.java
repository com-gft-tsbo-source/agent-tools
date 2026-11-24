package com.gft.tsbo.agenttools.common.domain.document;

/** One {@code lint} finding about a Document. */
public record DocumentIssue(Severity severity, String handle, String message) {

    /** An info never fails a {@code lint}; it reports what could not be checked fully. */
    public enum Severity { ERROR, WARNING, INFO }

    public static DocumentIssue error(String handle, String message) {
        return new DocumentIssue(Severity.ERROR, handle, message);
    }

    public static DocumentIssue warning(String handle, String message) {
        return new DocumentIssue(Severity.WARNING, handle, message);
    }

    public static DocumentIssue info(String handle, String message) {
        return new DocumentIssue(Severity.INFO, handle, message);
    }
}
