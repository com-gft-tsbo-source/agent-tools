package com.gft.tsbo.agenttools.workspace.adapter.cli;

import com.gft.tsbo.agenttools.common.adapter.markdown.CommonmarkMarkdownParser;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.Config;
import com.gft.tsbo.agenttools.common.domain.ToolException;
import com.gft.tsbo.agenttools.common.domain.Workspace;
import com.gft.tsbo.agenttools.common.port.operation.InvocationContext;
import com.gft.tsbo.agenttools.common.port.operation.OperationHandler;
import com.gft.tsbo.agenttools.common.port.operation.OperationRequest;
import com.gft.tsbo.agenttools.common.port.operation.Result;
import com.gft.tsbo.agenttools.common.port.operation.ToolModule;
import com.gft.tsbo.agenttools.common.usecase.DocumentCodec;
import com.gft.tsbo.agenttools.workspace.adapter.doc.AtDocBriefs;
import com.gft.tsbo.agenttools.workspace.adapter.facts.AtSourceInventoryFactBase;
import com.gft.tsbo.agenttools.workspace.adapter.promptrunner.AtPromptRunnerNext;
import com.gft.tsbo.agenttools.workspace.adapter.roadmap.AtRoadmapRoadmap;
import com.gft.tsbo.agenttools.workspace.adapter.system.NioUndo;
import com.gft.tsbo.agenttools.workspace.adapter.task.AtTaskTasks;
import com.gft.tsbo.agenttools.workspace.domain.TargetArchitecture;
import com.gft.tsbo.agenttools.workspace.domain.TransformationKind;
import com.gft.tsbo.agenttools.workspace.usecase.InitWorkspace;
import com.gft.tsbo.agenttools.workspace.usecase.WorkspaceStatus;
import java.util.Map;

/** Composition root of the workspace Tool, which writes and reads the stores only through their Tools. */
public final class WorkspaceModule implements ToolModule {

    @Override
    public String name() {
        return "workspace";
    }

    @Override
    public Map<String, OperationHandler> handlers() {
        return Map.of("init", this::init, "status", this::status);
    }

    private Result init(OperationRequest request, InvocationContext context) {
        var directory = context.environment().workingDirectory();
        var outer = context.workspace().orElse(null);
        if (context.workspaceNamed() && outer != null && !outer.root().equals(directory)) {
            throw ToolException.usage("init makes the current directory " + directory + " a Workspace, but "
                    + "--workspace or AGENT_TOOLS_WORKSPACE names " + outer.root() + ".");
        }
        var init = new InitWorkspace(context.files(), new DocumentCodec(new SnakeYamlCodec(),
                new CommonmarkMarkdownParser()), new NioUndo(), created -> stores(context.in(created)));
        return Result.ok(init.init(directory, context.environment().userHome(), outer,
                TransformationKind.of(request.string("kind").orElseThrow()),
                request.string("target-architecture").map(TargetArchitecture::of).orElse(null)));
    }

    private static InitWorkspace.Stores stores(InvocationContext context) {
        return new InitWorkspace.Stores(new AtDocBriefs(context), new AtRoadmapRoadmap(context),
                new AtTaskTasks(context));
    }

    private Result status(OperationRequest request, InvocationContext context) {
        Workspace workspace = context.requireWorkspace();
        return Result.ok(new WorkspaceStatus(new AtDocBriefs(context), new AtRoadmapRoadmap(context),
                new AtTaskTasks(context), new AtPromptRunnerNext(context), new AtSourceInventoryFactBase(context))
                .status(workspace, context.config().getString(Config.COMMON, "vars.kind").orElse(null)));
    }
}
