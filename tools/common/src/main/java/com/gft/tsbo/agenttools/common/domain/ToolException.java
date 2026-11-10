package com.gft.tsbo.agenttools.common.domain;

/** An expected failure of a Tool operation. Adapters turn it into their error response. */
public class ToolException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient Problem problem;

    public ToolException(Problem problem) {
        super(problem.detail());
        this.problem = problem;
    }

    public ToolException(Problem problem, Throwable cause) {
        super(problem.detail(), cause);
        this.problem = problem;
    }

    public Problem problem() {
        return problem;
    }

    public static ToolException usage(String detail) {
        return new ToolException(Problem.usage(detail));
    }
}
