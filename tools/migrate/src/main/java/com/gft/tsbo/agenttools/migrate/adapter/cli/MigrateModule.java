package com.gft.tsbo.agenttools.migrate.adapter.cli;

import com.gft.tsbo.agenttools.common.domain.Problem;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.migrate.domain.Report.Outcome;
import com.gft.tsbo.agenttools.migrate.usecase.MigratePreflightPins;
import com.gft.tsbo.agenttools.task.adapter.cli.TaskModule;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Composition root of {@code at-migrate}: converting a Workspace's Documents to a new model through their owners'
 * code. {@code preflight-pins} reaches the Task List through {@code at-task}'s own module (Reference-native Preflight
 * Pins item 13), the one Tool that imports another's code, until it is dropped.
 */
public final class MigrateModule implements ToolModule {

    @Override
    public String name() {
        return "migrate";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of("preflight-pins", this::preflightPins);
    }

    private Result preflightPins(OperationRequest request, InvocationContext context) {
        if (context.actsAsAgent()) {
            throw new ToolException(Problem.rejected("Only a human migrates the Preflight Pins (at-migrate "
                    + "preflight-pins)."));
        }
        var report = request.string("report")
                .map(p -> context.environment().workingDirectory().resolve(p).normalize()).orElse(null);
        boolean apply = request.flag("apply");
        var run = new MigratePreflightPins(new TaskModule().pinMigration(context), context.files()).run(apply, report);
        var r = run.report();
        var body = new LinkedHashMap<String, Object>();
        body.put("apply", apply);
        body.put("tasks", (long) r.tasks().size());
        body.put(apply ? "migrated" : "planned", r.count(apply ? Outcome.MIGRATED : Outcome.PLANNED));
        body.put("refused", r.count(Outcome.REFUSED));
        body.put("conservative", r.conservative());
        if (report != null) {
            body.put("report-file", context.environment().workingDirectory().relativize(report).toString()
                    .replace('\\', '/'));
        }
        body.put("report", r.markdown());
        return Result.report(body, run.failed());
    }
}
