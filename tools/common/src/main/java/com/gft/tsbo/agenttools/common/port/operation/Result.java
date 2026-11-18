package com.gft.tsbo.agenttools.common.port.operation;

import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.filter.FieldObjects;

/**
 * The outcome of an operation: a response body, or a stop reason (exit 10–19). A streaming operation always
 * ends with a stop reason; another operation may return one instead of a body, which the CLI writes as a
 * single {@code stopped} event line.
 */
public sealed interface Result {

    /**
     * @param body    a JSON tree, record, or anything else the {@code JsonCodec} writes
     * @param objects the Tasks, Groups or Documents of the body, for {@code --format fields:} and {@code print:};
     *                {@code null} unless the operation is marked {@code x-cli-objects}
     */
    record Ok(Object body, FieldObjects objects) implements Result {
    }

    /** @param data written as the {@code data} of the final {@code stopped} event; may be {@code null} */
    record Stopped(StopReason reason, Object data) implements Result {
    }

    static Result ok(Object body) {
        return new Ok(body, null);
    }

    /** A body together with the objects it shows (an operation marked {@code x-cli-objects}). */
    static Result ok(Object body, FieldObjects objects) {
        return new Ok(body, objects);
    }

    static Result stopped(StopReason reason, Object data) {
        return new Stopped(reason, data);
    }
}
