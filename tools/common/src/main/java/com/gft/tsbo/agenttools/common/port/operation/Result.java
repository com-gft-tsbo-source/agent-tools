package com.gft.tsbo.agenttools.common.port.operation;

import com.gft.tsbo.agenttools.common.domain.ExitCode;
import com.gft.tsbo.agenttools.common.domain.StopReason;
import com.gft.tsbo.agenttools.common.domain.filter.FieldObjects;

/**
 * The outcome of an operation: a response body, a requested report with its exit code, or a stop reason
 * (exit 10–19). A streaming operation always ends with a stop reason; another operation may return one instead
 * of a body, which the CLI writes as a single {@code stopped} event line.
 */
public sealed interface Result {

    /**
     * @param body    a JSON tree, record, or anything else the {@code JsonCodec} writes
     * @param objects the Tasks, Groups or Documents of the body, for {@code --format fields:} and {@code print:};
     *                {@code null} unless the operation is marked {@code x-cli-objects}
     */
    record Ok(Object body, FieldObjects objects) implements Result {
    }

    /**
     * A requested report (e.g. {@code lint}) whose findings set a non-zero exit: the body is still the response,
     * rendered in the requested format, and the exit tells the outcome. In-process callers receive the body.
     *
     * @param exit only {@link ExitCode#REJECTED} so far
     */
    record Report(Object body, ExitCode exit) implements Result {
        public Report {
            if (exit != ExitCode.REJECTED) {
                throw new IllegalArgumentException("A report exits " + ExitCode.REJECTED.code() + ", not "
                        + exit.code() + ".");
            }
        }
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

    /** A requested report: exit 5 when it has errors, exit 0 otherwise. */
    static Result report(Object body, boolean errors) {
        return errors ? new Report(body, ExitCode.REJECTED) : new Ok(body, null);
    }

    static Result stopped(StopReason reason, Object data) {
        return new Stopped(reason, data);
    }
}
