package com.gft.tsbo.agenttools.common.port.operation;

import com.gft.tsbo.agenttools.common.domain.ToolException;

/**
 * Carries out one contract operation: adapts the request to a use case and its outcome to a result.
 * Expected failures are thrown as {@link ToolException}; anything else is an internal error.
 */
@FunctionalInterface
public interface OperationHandler {

    Result handle(OperationRequest request, InvocationContext context);
}
