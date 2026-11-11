package com.gft.tsbo.agenttools.common.port.operation;

import com.gft.tsbo.agenttools.common.domain.StopReason;

/**
 * The outcome of an operation: a response body, or a stop reason (exit 10–19). A streaming operation always
 * ends with a stop reason; another operation may return one instead of a body, which the CLI writes as a
 * single {@code stopped} event line.
 */
public sealed interface Result {

    /** @param body a JSON tree, record, or anything else the {@code JsonCodec} writes */
    record Ok(Object body) implements Result {
    }

    /** @param data written as the {@code data} of the final {@code stopped} event; may be {@code null} */
    record Stopped(StopReason reason, Object data) implements Result {
    }

    static Result ok(Object body) {
        return new Ok(body);
    }

    static Result stopped(StopReason reason, Object data) {
        return new Stopped(reason, data);
    }
}
