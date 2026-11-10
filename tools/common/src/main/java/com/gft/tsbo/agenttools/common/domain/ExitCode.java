package com.gft.tsbo.agenttools.common.domain;

/**
 * The exit-code table shared by all Tools (CLI conventions). Each code carries the HTTP status
 * the same outcome has in the contract, so the CLI, HTTP and MCP adapters agree.
 */
public enum ExitCode {
    OK(0, 200, "ok", "OK"),
    INTERNAL(1, 500, "internal", "Internal error"),
    USAGE(2, 400, "usage", "Usage error"),
    NOT_FOUND(3, 404, "not-found", "Not found"),
    CONFLICT(4, 409, "conflict", "Conflict"),
    REJECTED(5, 422, "rejected", "Rejected"),
    WAITING_FOR_HUMAN(10, 200, "waiting-for-human", "Waiting for the human"),
    DONE(11, 200, "done", "Done"),
    ITERATION_LIMIT(12, 200, "iteration-limit", "Iteration limit reached"),
    BUDGET_LIMIT(13, 200, "budget-limit", "Budget or time limit reached"),
    BUSY(14, 423, "busy", "Busy"),
    INTERRUPTED(130, 499, "interrupted", "Interrupted");

    private final int code;
    private final int httpStatus;
    private final String slug;
    private final String title;

    ExitCode(int code, int httpStatus, String slug, String title) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.slug = slug;
        this.title = title;
    }

    public int code() {
        return code;
    }

    public int httpStatus() {
        return httpStatus;
    }

    /** Kebab-case name, used in problem types and stop reasons. */
    public String slug() {
        return slug;
    }

    public String title() {
        return title;
    }

    /** Maps an HTTP error status from a contract to the exit code with the same meaning. */
    public static ExitCode forHttpStatus(int status) {
        return switch (status) {
            case 400 -> USAGE;
            case 404 -> NOT_FOUND;
            case 409, 412 -> CONFLICT;
            case 422 -> REJECTED;
            case 423 -> BUSY;
            default -> status < 400 ? OK : INTERNAL;
        };
    }
}
